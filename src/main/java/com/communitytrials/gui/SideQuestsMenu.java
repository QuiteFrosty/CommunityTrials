package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.QuestManager;
import com.communitytrials.model.Quest;
import com.communitytrials.model.QuestProgress;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** /sidequests browser (6 rows, paginated). */
public class SideQuestsMenu extends Menu {

    private int page;
    private final Map<Integer, String> slotToQuestId = new HashMap<>();

    public SideQuestsMenu(CommunityTrialsPlugin plugin, Player viewer, int page) {
        super(plugin, viewer);
        this.page = page;
    }

    @Override
    protected int rows() {
        return 6;
    }

    @Override
    protected String title() {
        return "&8Side Quests";
    }

    @Override
    protected void draw(Inventory inventory) {
        slotToQuestId.clear();
        List<Quest> active = plugin.getQuestManager().getActive();
        page = Pagination.clamp(page, active.size());

        int slot = 0;
        for (Quest quest : Pagination.slice(active, page)) {
            QuestProgress progress = plugin.getQuestManager().getProgress(viewer.getUniqueId(), quest);
            inventory.setItem(slot, buildQuestIcon(quest, progress));
            slotToQuestId.put(slot, quest.getId());
            slot++;
        }
        if (active.isEmpty()) {
            inventory.setItem(22, new ItemBuilder(Material.BARRIER).name("&7No side quests right now")
                    .lore("&7Check back later!").build());
        }
        MenuUtil.drawPaginationRow(inventory, page, active.size(), "&cClose");
    }

    static Material iconFor(Quest quest) {
        return switch (quest.getType()) {
            case MINE -> Material.IRON_PICKAXE;
            case KILL -> Material.IRON_SWORD;
            case CRAFT -> Material.CRAFTING_TABLE;
            case FISH -> Material.FISHING_ROD;
            case MANUAL -> Material.NAME_TAG;
        };
    }

    static Component rewardLine(ItemStack reward) {
        return Component.text("Reward: ", NamedTextColor.GRAY)
                .append(Component.text(reward.getAmount() + "x ", NamedTextColor.WHITE))
                .append(reward.effectiveName().colorIfAbsent(NamedTextColor.WHITE));
    }

    private ItemStack buildQuestIcon(Quest quest, QuestProgress progress) {
        boolean claimable = progress.isCompleted() && !progress.isClaimed();
        ItemBuilder builder = new ItemBuilder(iconFor(quest))
                .name((claimable ? "&a" : "&b") + quest.getName())
                .lore("&7" + quest.getDescription(),
                        "&7Type: &f" + quest.getType() + (quest.getFilter() != null ? " &7(" + quest.describeFilter() + ")" : ""),
                        "&7Progress: &f" + MessageUtil.formatNumber(progress.getProgress()) + " / " + MessageUtil.formatNumber(quest.getTarget()))
                .loreLine(rewardLine(quest.getReward()))
                .lore("");
        if (progress.isClaimed()) {
            builder.lore("&aReward claimed");
        } else if (progress.isCompleted()) {
            builder.lore("&e&lClick to claim your reward!");
        } else {
            builder.lore("&7In progress...");
        }
        return builder.glow(claimable).build();
    }

    @Override
    public void onClick(MenuClick click) {
        int slot = click.slot();
        if (slot == Pagination.BACK_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (slot == Pagination.PREV_SLOT && page > 0) {
            page--;
            refresh();
            return;
        }
        if (slot == Pagination.NEXT_SLOT) {
            page++;
            refresh();
            return;
        }
        String questId = slotToQuestId.get(slot);
        if (questId == null) {
            return;
        }
        QuestManager.ClaimResult result = plugin.getQuestManager().claim(viewer, questId);
        switch (result) {
            case SUCCESS -> MessageUtil.send(viewer, "&aReward claimed!");
            case SUCCESS_DROPPED -> MessageUtil.send(viewer, "&aReward claimed! &7Your inventory was full, so some items were dropped at your feet.");
            case NOT_COMPLETE -> MessageUtil.send(viewer, "&cYou haven't completed this quest yet.");
            case ALREADY_CLAIMED -> MessageUtil.send(viewer, "&cYou've already claimed this reward.");
            case NOT_FOUND -> MessageUtil.send(viewer, "&cThat quest no longer exists.");
        }
        refresh();
    }
}
