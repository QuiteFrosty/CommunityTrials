package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.WorldBorderManager;
import com.communitytrials.model.CommunityGoal;
import com.communitytrials.model.PlayerData;
import com.communitytrials.model.VoteState;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/** /trials hub (4 rows). */
public class TrialsHubMenu extends Menu {

    private static final int GOAL_SLOT = 11;
    private static final int CONTRIBUTION_SLOT = 13;
    private static final int VOTE_SLOT = 15;
    private static final int QUESTS_SLOT = 20;
    private static final int SUGGEST_SLOT = 22;
    private static final int HELP_SLOT = 24;
    private static final int BORDER_SLOT = 31;

    public TrialsHubMenu(CommunityTrialsPlugin plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    protected int rows() {
        return 4;
    }

    @Override
    protected String title() {
        return "&8Community Trials";
    }

    @Override
    protected void draw(Inventory inventory) {
        CommunityGoal goal = plugin.getGoalManager().getGoal();
        List<String> goalLore = new ArrayList<>();
        goalLore.add("&7Type: &f" + goal.getType().getDescription());
        goalLore.add("&7Progress: &f" + MessageUtil.formatNumber(goal.getCurrent()) + " / "
                + MessageUtil.formatNumber(goal.getTarget()) + " &7(" + goal.getPercent() + "%)");
        goalLore.add(progressBar(goal.getPercent()));
        if (goal.isActive()) {
            goalLore.add("&7Time left: &f" + TimeUtil.formatDuration(goal.getDeadline() - System.currentTimeMillis()));
            goalLore.add("&aActive");
        } else {
            goalLore.add("&cNot active");
        }
        inventory.setItem(GOAL_SLOT, new ItemBuilder(Material.TARGET).name("&b" + goal.getName()).lore(goalLore).build());

        PlayerData data = plugin.getPlayerDataManager().get(viewer.getUniqueId());
        ItemStack head = new ItemBuilder(Material.PLAYER_HEAD)
                .name("&bYour Contribution")
                .lore("&7This goal: &f" + MessageUtil.formatNumber(data.getGoalContribution(goal.getCycle())),
                        "&7All time: &f" + MessageUtil.formatNumber(data.getTotalContribution()))
                .build();
        if (head.getItemMeta() instanceof SkullMeta skull) {
            skull.setOwningPlayer(viewer);
            head.setItemMeta(skull);
        }
        inventory.setItem(CONTRIBUTION_SLOT, head);

        VoteState voteState = plugin.getVoteManager().getState();
        String status;
        if (voteState.isOpen()) {
            status = "&aOpen - click or use /trials_vote";
        } else if (voteState.isUnlocked()) {
            status = "&eUnlocked - waiting for an admin to open voting";
        } else {
            status = "&cLocked - complete the community goal first";
        }
        List<String> voteLore = new ArrayList<>();
        voteLore.add("&7Status: " + status);
        if (voteState.getLastWinnerName() != null) {
            voteLore.add("&7Last winner: &f" + voteState.getLastWinnerName());
        }
        inventory.setItem(VOTE_SLOT, new ItemBuilder(Material.PAPER).name("&bPlugin Vote").lore(voteLore)
                .glow(voteState.isOpen()).build());

        inventory.setItem(QUESTS_SLOT, new ItemBuilder(Material.CHEST).name("&bSide Quests")
                .lore("&7Click to open /sidequests").build());
        inventory.setItem(SUGGEST_SLOT, new ItemBuilder(Material.WRITABLE_BOOK).name("&bSuggest a Plugin")
                .lore("&7Click to suggest a plugin in chat").build());
        inventory.setItem(HELP_SLOT, new ItemBuilder(Material.BOOK).name("&bHelp")
                .lore("&7Click for the help page").build());

        WorldBorderManager border = plugin.getWorldBorderManager();
        double size = border.getCurrentSize();
        List<String> borderLore = new ArrayList<>();
        borderLore.add("&7Current size: &f" + (size >= 0 ? MessageUtil.formatNumber(Math.round(size)) + " x "
                + MessageUtil.formatNumber(Math.round(size)) + " blocks" : "unknown"));
        borderLore.add("&7Next weekly expansion: &f+" + MessageUtil.formatNumber(border.getConfig().getWeeklyAmount())
                + " &7in &f" + TimeUtil.formatDuration(border.getMillisUntilNextExpansion()));
        borderLore.add("&7Goal success bonus: &f+" + MessageUtil.formatNumber(border.getConfig().getSuccessBonus()));
        inventory.setItem(BORDER_SLOT, new ItemBuilder(Material.FILLED_MAP).name("&bWorld Border").lore(borderLore).build());

        MenuUtil.fillEmpty(inventory);
    }

    private static String progressBar(int percent) {
        int filled = Math.round(percent / 5f);
        return "&a" + "|".repeat(filled) + "&8" + "|".repeat(20 - filled);
    }

    @Override
    public void onClick(MenuClick click) {
        switch (click.slot()) {
            case QUESTS_SLOT -> new SideQuestsMenu(plugin, viewer, 0).open();
            case VOTE_SLOT -> new PluginVoteMenu(plugin, viewer).open();
            case SUGGEST_SLOT -> {
                viewer.closeInventory();
                viewer.performCommand("suggestplugin");
            }
            case HELP_SLOT -> {
                viewer.closeInventory();
                viewer.performCommand("trialshelp");
            }
            default -> {
            }
        }
    }
}
