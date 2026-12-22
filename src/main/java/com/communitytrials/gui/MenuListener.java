package com.communitytrials.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

/**
 * Routes clicks to {@link Menu}s. Every click (including shift-clicks and number keys from the
 * player's own inventory) is cancelled while a menu is open, but only clicks on the menu's own
 * (top) slots are handled. Handling runs on the next tick, because opening or closing
 * inventories inside InventoryClickEvent is unsafe.
 */
public class MenuListener implements Listener {

    private final Plugin plugin;

    public MenuListener(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof Menu menu)) {
            return;
        }
        event.setCancelled(true);
        int rawSlot = event.getRawSlot();
        if (rawSlot < 0 || rawSlot >= top.getSize() || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        MenuClick click = new MenuClick(rawSlot, event.getClick());
        Bukkit.getScheduler().runTask(plugin, () -> {
            // Ignore the click if the player closed this menu or switched to another one meanwhile.
            if (!player.isOnline() || player.getOpenInventory().getTopInventory() != top) {
                return;
            }
            menu.onClick(click);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Menu) {
            event.setCancelled(true);
        }
    }
}
