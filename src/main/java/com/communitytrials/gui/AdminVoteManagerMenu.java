package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.VoteManager;
import com.communitytrials.model.PluginSuggestion;
import com.communitytrials.model.VoteState;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Vote Manager (3 rows). */
public class AdminVoteManagerMenu extends Menu {

    public AdminVoteManagerMenu(CommunityTrialsPlugin plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    protected int rows() {
        return 3;
    }

    @Override
    protected String title() {
        return "&8Vote Manager";
    }

    @Override
    protected void draw(Inventory inventory) {
        VoteManager manager = plugin.getVoteManager();
        VoteState state = manager.getState();
        inventory.setItem(4, new ItemBuilder(Material.PAPER).name("&bVote Status")
                .lore("&7Unlocked: " + (state.isUnlocked() ? "&ayes" : "&cno (complete a goal first)"),
                        "&7Open: " + (state.isOpen() ? "&ayes" : "&cno"),
                        "&7Approved options: &f" + manager.getApproved().size(),
                        "&7Votes cast: &f" + state.getVotes().size(),
                        "&7Last winner: &f" + (state.getLastWinnerName() == null ? "-" : state.getLastWinnerName()))
                .build());
        inventory.setItem(10, new ItemBuilder(Material.LIME_DYE).name("&aStart Vote")
                .lore("&7Requires a successful goal", "&7and at least one approved option").build());
        inventory.setItem(12, new ItemBuilder(Material.RED_DYE).name("&cEnd Vote")
                .lore("&7Tallies votes and announces the winner.", "&7Ties go to the earliest suggestion.").build());
        inventory.setItem(14, new ItemBuilder(Material.BOOK).name("&eCurrent Results").lore(buildResultsLore()).build());
        inventory.setItem(16, new ItemBuilder(Material.BARRIER).name("&cClear Options")
                .lore("&7Removes approved and denied suggestions", "&7and all votes. Pending ones stay.", "&cShift-click to confirm").build());
        inventory.setItem(22, new ItemBuilder(Material.ARROW).name("&7Back").build());
        MenuUtil.fillEmpty(inventory);
    }

    private List<String> buildResultsLore() {
        List<String> lore = new ArrayList<>();
        Map<Integer, Long> tally = plugin.getVoteManager().tally();
        if (tally.isEmpty()) {
            lore.add("&7No votes cast yet.");
            return lore;
        }
        for (Map.Entry<Integer, Long> entry : tally.entrySet()) {
            String name = plugin.getVoteManager().get(entry.getKey()).map(PluginSuggestion::getName).orElse("Unknown");
            lore.add("&7" + name + ": &f" + entry.getValue());
        }
        return lore;
    }

    @Override
    public void onClick(MenuClick click) {
        VoteManager manager = plugin.getVoteManager();
        switch (click.slot()) {
            case 10 -> {
                switch (manager.startVote()) {
                    case STARTED -> MessageUtil.send(viewer, "&aVoting started.");
                    case ALREADY_OPEN -> MessageUtil.send(viewer, "&eVoting is already open.");
                    case LOCKED -> MessageUtil.send(viewer, "&cVoting is locked until the community completes a goal.");
                    case NO_OPTIONS -> MessageUtil.send(viewer, "&cApprove at least one plugin suggestion first.");
                }
                refresh();
            }
            case 12 -> {
                VoteManager.EndResult result = manager.endVote();
                switch (result.status()) {
                    case NOT_OPEN -> MessageUtil.send(viewer, "&cVoting isn't open.");
                    case NO_VOTES -> MessageUtil.send(viewer, "&eVoting closed with no votes cast. It is still unlocked, so you can start it again.");
                    case WINNER -> MessageUtil.send(viewer, "&aVoting ended. Winner: &f" + result.winner().getName()
                            + (result.isTie() ? " &7(won a " + result.tied().size() + "-way tie-break)" : ""));
                }
                refresh();
            }
            case 16 -> {
                if (!click.isShift()) {
                    MessageUtil.send(viewer, "&eShift-click to confirm clearing all vote options.");
                    return;
                }
                manager.clearOptions();
                MessageUtil.send(viewer, "&aVote options cleared.");
                refresh();
            }
            case 22 -> new AdminMasterMenu(plugin, viewer).open();
            default -> {
            }
        }
    }
}
