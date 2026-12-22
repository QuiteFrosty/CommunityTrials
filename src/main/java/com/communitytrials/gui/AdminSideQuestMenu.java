package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.QuestManager;
import com.communitytrials.model.Quest;
import com.communitytrials.model.QuestType;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Side Quest Manager (6 rows, paginated). */
public class AdminSideQuestMenu extends Menu {

    private static final int CREATE_SLOT = 53;

    private int page;
    private final Map<Integer, String> slotToQuestId = new HashMap<>();

    public AdminSideQuestMenu(CommunityTrialsPlugin plugin, Player viewer, int page) {
        super(plugin, viewer);
        this.page = page;
    }

    @Override
    protected int rows() {
        return 6;
    }

    @Override
    protected String title() {
        return "&8Side Quest Manager";
    }

    @Override
    protected void draw(Inventory inventory) {
        slotToQuestId.clear();
        List<Quest> quests = new ArrayList<>(plugin.getQuestManager().getAll());
        page = Pagination.clamp(page, quests.size());
        int slot = 0;
        for (Quest quest : Pagination.slice(quests, page)) {
            inventory.setItem(slot, buildIcon(quest));
            slotToQuestId.put(slot, quest.getId());
            slot++;
        }
        MenuUtil.drawPaginationRow(inventory, page, quests.size(), "&7Back");
        inventory.setItem(CREATE_SLOT, new ItemBuilder(Material.EMERALD).name("&aCreate New Quest")
                .lore("&7Click to create a quest in chat").build());
    }

    private ItemStack buildIcon(Quest quest) {
        return new ItemBuilder(SideQuestsMenu.iconFor(quest))
                .name((quest.isActive() ? "&a" : "&7") + quest.getName())
                .lore("&7ID: &f" + quest.getId(),
                        "&7Type: &f" + quest.getType() + " &7(filter: &f" + quest.describeFilter() + "&7)",
                        "&7Target: &f" + MessageUtil.formatNumber(quest.getTarget()),
                        "&7Active: " + (quest.isActive() ? "&ayes" : "&cno"))
                .loreLine(SideQuestsMenu.rewardLine(quest.getReward()))
                .lore("",
                        "&eLeft-click: &7edit",
                        "&eRight-click: &7toggle active",
                        "&eShift-right-click: &7delete")
                .glow(quest.isActive())
                .build();
    }

    @Override
    public void onClick(MenuClick click) {
        int slot = click.slot();
        if (slot == Pagination.BACK_SLOT) {
            new AdminMasterMenu(plugin, viewer).open();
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
        if (slot == CREATE_SLOT) {
            promptCreate();
            return;
        }
        String questId = slotToQuestId.get(slot);
        if (questId == null) {
            return;
        }
        switch (click.type()) {
            case LEFT -> new AdminEditQuestMenu(plugin, viewer, questId, page).open();
            case RIGHT -> {
                plugin.getQuestManager().toggleActive(questId);
                refresh();
            }
            case SHIFT_RIGHT -> {
                plugin.getQuestManager().delete(questId);
                MessageUtil.send(viewer, "&cQuest '" + questId + "' deleted.");
                refresh();
            }
            default -> {
            }
        }
    }

    private void promptCreate() {
        viewer.closeInventory();
        MessageUtil.send(viewer, "&eType a unique ID for the new quest (letters, numbers, _ and - only) &7(type &fcancel &7to abort)");
        plugin.getChatInputManager().await(viewer, input -> {
            String id = QuestManager.sanitizeId(input);
            if (id.isEmpty()) {
                MessageUtil.send(viewer, "&cThat ID has no usable characters. Use letters, numbers, _ or -.");
                open();
                return;
            }
            if (plugin.getQuestManager().get(id).isPresent()) {
                MessageUtil.send(viewer, "&cA quest with the ID '" + id + "' already exists.");
                open();
                return;
            }
            if (!id.equals(input)) {
                MessageUtil.send(viewer, "&7The ID was adjusted to &f" + id + "&7.");
            }
            plugin.getQuestManager().create(id, id, "A new side quest.", QuestType.MANUAL, 1, new ItemStack(Material.PAPER));
            MessageUtil.send(viewer, "&aQuest created. Opening the editor...");
            new AdminEditQuestMenu(plugin, viewer, id, page).open();
        }, this::open);
    }
}
