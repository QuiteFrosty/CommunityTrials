package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/** /trialsadmin master panel (3 rows). */
public class AdminMasterMenu extends Menu {

    public AdminMasterMenu(CommunityTrialsPlugin plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    protected int rows() {
        return 3;
    }

    @Override
    protected String title() {
        return "&8Trials Admin Panel";
    }

    @Override
    protected void draw(Inventory inventory) {
        int pending = plugin.getVoteManager().getPending().size();
        inventory.setItem(10, new ItemBuilder(Material.TARGET).name("&bGoal Manager")
                .lore("&7Set name, type, target, deadline", "&7Start / resume / stop / reset the goal").build());
        inventory.setItem(11, new ItemBuilder(Material.LAVA_BUCKET).name("&bPunishment Setup")
                .lore("&7Set the failure message and command").build());
        inventory.setItem(12, new ItemBuilder(Material.CHEST).name("&bSide Quest Manager")
                .lore("&7Create, edit, delete and toggle quests").build());
        inventory.setItem(14, new ItemBuilder(Material.WRITABLE_BOOK).name("&bPlugin Submissions")
                .lore("&7Approve or deny plugin suggestions", "&7Pending: &f" + pending)
                .glow(pending > 0).build());
        inventory.setItem(15, new ItemBuilder(Material.PAPER).name("&bVote Manager")
                .lore("&7Start / end voting, view results").build());
        inventory.setItem(16, new ItemBuilder(Material.GRASS_BLOCK).name("&bWorld Border")
                .lore("&7Configure weekly growth and bonuses").build());
        MenuUtil.fillEmpty(inventory);
    }

    @Override
    public void onClick(MenuClick click) {
        switch (click.slot()) {
            case 10 -> new AdminGoalMenu(plugin, viewer).open();
            case 11 -> new AdminPunishmentMenu(plugin, viewer).open();
            case 12 -> new AdminSideQuestMenu(plugin, viewer, 0).open();
            case 14 -> new AdminPluginSubmissionsMenu(plugin, viewer, 0).open();
            case 15 -> new AdminVoteManagerMenu(plugin, viewer).open();
            case 16 -> new AdminWorldBorderMenu(plugin, viewer).open();
            default -> {
            }
        }
    }
}
