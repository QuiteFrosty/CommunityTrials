package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.WorldBorderManager;
import com.communitytrials.model.WorldBorderConfig;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** World border settings (3 rows). Shift-click a value to drop the in-game override. */
public class AdminWorldBorderMenu extends Menu {

    public AdminWorldBorderMenu(CommunityTrialsPlugin plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    protected int rows() {
        return 3;
    }

    @Override
    protected String title() {
        return "&8World Border";
    }

    private String source(String key) {
        return plugin.getWorldBorderManager().isOverridden(key)
                ? "&8(set in-game; shift-click to use config.yml)" : "&8(from config.yml)";
    }

    @Override
    protected void draw(Inventory inventory) {
        WorldBorderManager manager = plugin.getWorldBorderManager();
        WorldBorderConfig config = manager.getConfig();

        List<String> info = new ArrayList<>();
        for (String worldName : config.getWorlds()) {
            World world = Bukkit.getWorld(worldName);
            info.add("&7" + worldName + ": &f" + (world == null ? "&cnot loaded"
                    : MessageUtil.formatNumber(Math.round(world.getWorldBorder().getSize())) + " blocks wide"));
        }
        info.add("&7Next weekly expansion in: &f" + TimeUtil.formatDuration(manager.getMillisUntilNextExpansion()));
        info.add("&8Amounts are added to the border's diameter.");
        inventory.setItem(4, new ItemBuilder(Material.FILLED_MAP).name("&bWorld Border Status").lore(info).build());

        inventory.setItem(10, new ItemBuilder(Material.LIME_CONCRETE).name("&eSet Weekly Amount")
                .lore("&7Current: &f" + MessageUtil.formatNumber(config.getWeeklyAmount()), "&7Added every 7 days",
                        source(WorldBorderManager.WEEKLY_AMOUNT)).build());
        inventory.setItem(11, new ItemBuilder(Material.GOLD_BLOCK).name("&eSet Success Bonus")
                .lore("&7Current: &f" + MessageUtil.formatNumber(config.getSuccessBonus()), "&7Added when a community goal succeeds",
                        source(WorldBorderManager.SUCCESS_BONUS)).build());
        inventory.setItem(12, new ItemBuilder(config.isFailureShrinkEnabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name("&eToggle Failure Shrink")
                .lore("&7Current: " + (config.isFailureShrinkEnabled() ? "&aenabled" : "&cdisabled"),
                        source(WorldBorderManager.FAILURE_SHRINK_ENABLED)).build());
        inventory.setItem(13, new ItemBuilder(Material.RED_CONCRETE).name("&eSet Failure Shrink Amount")
                .lore("&7Current: &f" + MessageUtil.formatNumber(config.getFailureShrinkAmount()),
                        source(WorldBorderManager.FAILURE_SHRINK_AMOUNT)).build());
        inventory.setItem(15, new ItemBuilder(Material.NETHER_STAR).name("&aForce Weekly Expansion Now")
                .lore("&7Applies the weekly amount immediately", "&7and restarts the 7-day timer", "&cShift-click to confirm").build());
        inventory.setItem(22, new ItemBuilder(Material.ARROW).name("&7Back").build());
        MenuUtil.fillEmpty(inventory);
    }

    @Override
    public void onClick(MenuClick click) {
        WorldBorderManager manager = plugin.getWorldBorderManager();
        switch (click.slot()) {
            case 10 -> editDouble(click, WorldBorderManager.WEEKLY_AMOUNT, "weekly amount", manager::setWeeklyAmount);
            case 11 -> editDouble(click, WorldBorderManager.SUCCESS_BONUS, "success bonus", manager::setSuccessBonus);
            case 12 -> {
                if (click.isShift()) {
                    manager.resetToConfig(WorldBorderManager.FAILURE_SHRINK_ENABLED);
                } else {
                    manager.setFailureShrinkEnabled(!manager.getConfig().isFailureShrinkEnabled());
                }
                refresh();
            }
            case 13 -> editDouble(click, WorldBorderManager.FAILURE_SHRINK_AMOUNT, "failure shrink amount", manager::setFailureShrinkAmount);
            case 15 -> {
                if (!click.isShift()) {
                    MessageUtil.send(viewer, "&eShift-click to confirm the expansion.");
                    return;
                }
                manager.forceWeeklyExpansion();
                MessageUtil.send(viewer, "&aWeekly expansion applied.");
                refresh();
            }
            case 22 -> new AdminMasterMenu(plugin, viewer).open();
            default -> {
            }
        }
    }

    private void editDouble(MenuClick click, String key, String fieldName, DoubleConsumer setter) {
        if (click.isShift()) {
            plugin.getWorldBorderManager().resetToConfig(key);
            MessageUtil.send(viewer, "&aThe " + fieldName + " now uses the config.yml value.");
            refresh();
            return;
        }
        prompt("&eType the new " + fieldName + " in blocks (added to the border diameter):", input -> {
            try {
                double value = Double.parseDouble(input);
                if (!Double.isFinite(value) || value < 0 || value > 1_000_000) {
                    MessageUtil.send(viewer, "&cEnter a number between 0 and 1,000,000.");
                    return;
                }
                setter.accept(value);
                MessageUtil.send(viewer, "&aUpdated.");
            } catch (NumberFormatException e) {
                MessageUtil.send(viewer, "&cThat isn't a valid number.");
            }
        });
    }
}
