package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.model.PluginSuggestion;
import com.communitytrials.model.SuggestionStatus;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Plugin submissions (6 rows, paginated). Pending suggestions are listed first. */
public class AdminPluginSubmissionsMenu extends Menu {

    private int page;
    private final Map<Integer, Integer> slotToSuggestionId = new HashMap<>();

    public AdminPluginSubmissionsMenu(CommunityTrialsPlugin plugin, Player viewer, int page) {
        super(plugin, viewer);
        this.page = page;
    }

    @Override
    protected int rows() {
        return 6;
    }

    @Override
    protected String title() {
        return "&8Plugin Submissions";
    }

    @Override
    protected void draw(Inventory inventory) {
        slotToSuggestionId.clear();
        List<PluginSuggestion> all = plugin.getVoteManager().getAllSorted();
        page = Pagination.clamp(page, all.size());
        int slot = 0;
        for (PluginSuggestion suggestion : Pagination.slice(all, page)) {
            inventory.setItem(slot, buildIcon(suggestion));
            slotToSuggestionId.put(slot, suggestion.getId());
            slot++;
        }
        if (all.isEmpty()) {
            inventory.setItem(22, new ItemBuilder(Material.BARRIER).name("&7No suggestions yet").build());
        }
        MenuUtil.drawPaginationRow(inventory, page, all.size(), "&7Back");
    }

    private ItemStack buildIcon(PluginSuggestion suggestion) {
        Material material = switch (suggestion.getStatus()) {
            case PENDING -> Material.PAPER;
            case APPROVED -> Material.LIME_DYE;
            case DENIED -> Material.RED_DYE;
        };
        ItemBuilder builder = new ItemBuilder(material).name("&b" + suggestion.getName())
                .lore("&7Suggested by &f" + suggestion.getSubmitterName(), "&7Status: &f" + suggestion.getStatus());
        if (suggestion.getStatus() == SuggestionStatus.PENDING) {
            builder.lore("", "&aLeft-click: &7approve", "&cRight-click: &7deny");
        }
        return builder.build();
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
        Integer suggestionId = slotToSuggestionId.get(slot);
        if (suggestionId == null) {
            return;
        }
        plugin.getVoteManager().get(suggestionId).ifPresent(suggestion -> {
            if (suggestion.getStatus() != SuggestionStatus.PENDING) {
                return;
            }
            if (click.isLeft()) {
                plugin.getVoteManager().approve(suggestionId);
                MessageUtil.send(viewer, "&aApproved: " + suggestion.getName());
            } else if (click.isRight()) {
                plugin.getVoteManager().deny(suggestionId);
                MessageUtil.send(viewer, "&cDenied: " + suggestion.getName());
            }
            refresh();
        });
    }
}
