package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.model.PunishmentConfig;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/** Punishment setup (3 rows). */
public class AdminPunishmentMenu extends Menu {

    public AdminPunishmentMenu(CommunityTrialsPlugin plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    protected int rows() {
        return 3;
    }

    @Override
    protected String title() {
        return "&8Punishment Setup";
    }

    @Override
    protected void draw(Inventory inventory) {
        PunishmentConfig punishment = plugin.getGoalManager().getPunishment();
        inventory.setItem(11, new ItemBuilder(Material.LAVA_BUCKET).name("&eSet Punishment Message")
                .lore("&7Current:")
                .loreLine(MessageUtil.component(punishment.getMessage()))
                .lore("&7Broadcast to everyone when a goal fails.",
                        punishment.getMessageOverride() != null ? "&8(set in-game)" : "&8(from config.yml)",
                        "&7Click to change in chat").build());
        inventory.setItem(13, new ItemBuilder(Material.WATER_BUCKET).name("&eReset to config.yml")
                .lore("&7Discard in-game punishment changes", "&7and use the config.yml values again.", "&cShift-click to confirm").build());
        String command = punishment.getCommand();
        inventory.setItem(15, new ItemBuilder(Material.COMMAND_BLOCK).name("&eSet Punishment Command")
                .lore("&7Current: &f" + (command.isBlank() ? "(none)" : "/" + command),
                        "&7Run once from the console when a goal fails.",
                        punishment.getCommandOverride() != null ? "&8(set in-game)" : "&8(from config.yml)",
                        "&7Click to change in chat").build());
        inventory.setItem(22, new ItemBuilder(Material.ARROW).name("&7Back").build());
        MenuUtil.fillEmpty(inventory);
    }

    @Override
    public void onClick(MenuClick click) {
        switch (click.slot()) {
            case 11 -> prompt("&eType the new punishment message in chat (colour codes allowed):", input -> {
                plugin.getGoalManager().setPunishmentMessage(input);
                MessageUtil.send(viewer, "&aPunishment message updated.");
            });
            case 13 -> {
                if (!click.isShift()) {
                    MessageUtil.send(viewer, "&eShift-click to confirm.");
                    return;
                }
                plugin.getGoalManager().resetPunishmentToConfig();
                MessageUtil.send(viewer, "&aPunishment reset to the config.yml values.");
                refresh();
            }
            case 15 -> prompt("&eType the console command to run on failure (no leading slash), or &fnone &eto clear:", input -> {
                String command = input.startsWith("/") ? input.substring(1) : input;
                plugin.getGoalManager().setPunishmentCommand(command.equalsIgnoreCase("none") ? "" : command);
                MessageUtil.send(viewer, "&aPunishment command updated.");
            });
            case 22 -> new AdminMasterMenu(plugin, viewer).open();
            default -> {
            }
        }
    }
}
