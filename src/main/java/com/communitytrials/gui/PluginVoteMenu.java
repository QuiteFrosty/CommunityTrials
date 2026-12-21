package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.VoteManager;
import com.communitytrials.model.PluginSuggestion;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** /trials_vote (3 rows). Each player has one vote and may change it while voting is open. */
public class PluginVoteMenu extends Menu {

    private final Map<Integer, Integer> slotToSuggestionId = new HashMap<>();

    public PluginVoteMenu(CommunityTrialsPlugin plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    protected int rows() {
        return 3;
    }

    @Override
    protected String title() {
        return "&8Plugin Vote";
    }

    @Override
    protected void draw(Inventory inventory) {
        slotToSuggestionId.clear();
        VoteManager voteManager = plugin.getVoteManager();
        List<PluginSuggestion> approved = voteManager.getApproved();
        Integer myVote = voteManager.getState().getVotes().get(viewer.getUniqueId());

        if (!voteManager.isVotingOpen()) {
            inventory.setItem(13, new ItemBuilder(Material.BARRIER)
                    .name("&cVoting is not open right now")
                    .lore(voteManager.isVotingUnlocked()
                            ? "&7Voting is unlocked; an admin will open it soon."
                            : "&7Complete the community goal to unlock voting.")
                    .build());
        } else if (approved.isEmpty()) {
            inventory.setItem(13, new ItemBuilder(Material.BARRIER).name("&cNo approved options yet").build());
        } else {
            int slot = 0;
            for (PluginSuggestion suggestion : approved) {
                if (slot >= 27) {
                    break;
                }
                boolean isMyVote = myVote != null && myVote == suggestion.getId();
                inventory.setItem(slot, new ItemBuilder(isMyVote ? Material.LIME_DYE : Material.PAPER)
                        .name((isMyVote ? "&a" : "&b") + suggestion.getName())
                        .lore("&7Suggested by &f" + suggestion.getSubmitterName(),
                                isMyVote ? "&aYour current vote" : "&7Click to vote for this")
                        .glow(isMyVote)
                        .build());
                slotToSuggestionId.put(slot, suggestion.getId());
                slot++;
            }
        }
        MenuUtil.fillEmpty(inventory);
    }

    @Override
    public void onClick(MenuClick click) {
        Integer suggestionId = slotToSuggestionId.get(click.slot());
        if (suggestionId == null) {
            return;
        }
        switch (plugin.getVoteManager().castVote(viewer.getUniqueId(), suggestionId)) {
            case SUCCESS -> MessageUtil.send(viewer, "&aVote cast! You can change it until voting closes.");
            case CLOSED -> MessageUtil.send(viewer, "&cVoting is not open.");
            case INVALID_OPTION -> MessageUtil.send(viewer, "&cThat option is no longer available.");
        }
        refresh();
    }
}
