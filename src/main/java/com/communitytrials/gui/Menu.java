package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public abstract class Menu implements InventoryHolder {

    protected final CommunityTrialsPlugin plugin;
    protected final Player viewer;
    private Inventory inventory;

    protected Menu(CommunityTrialsPlugin plugin, Player viewer) {
        this.plugin = plugin;
        this.viewer = viewer;
    }

    protected abstract int rows();

    protected abstract String title();

    /** Fills the (already cleared) inventory. */
    protected abstract void draw(Inventory inventory);

    public abstract void onClick(MenuClick click);

    @Override
    public @NotNull Inventory getInventory() {
        if (inventory == null) {
            inventory = Bukkit.createInventory(this, rows() * 9, MessageUtil.component(title()));
        }
        return inventory;
    }

    /** Opens (or re-opens) this menu. Any pending chat prompt for the viewer is cancelled. */
    public void open() {
        if (!viewer.isOnline()) {
            return;
        }
        plugin.getChatInputManager().cancel(viewer, true);
        inventory = Bukkit.createInventory(this, rows() * 9, MessageUtil.component(title()));
        draw(inventory);
        viewer.openInventory(inventory);
    }

    /** Redraws the contents in place without reopening the window. */
    protected void refresh() {
        if (inventory == null) {
            open();
            return;
        }
        inventory.clear();
        draw(inventory);
    }

    /**
     * Closes the menu and asks the viewer to type a value in chat. After the handler runs (or the
     * viewer types 'cancel'), this menu is reopened.
     */
    protected void prompt(String message, Consumer<String> onInput) {
        viewer.closeInventory();
        MessageUtil.send(viewer, message + " &7(type &fcancel &7to abort)");
        plugin.getChatInputManager().await(viewer, input -> {
            onInput.accept(input);
            open();
        }, this::open);
    }
}
