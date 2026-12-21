package com.communitytrials.gui;

import org.bukkit.event.inventory.ClickType;

/**
 * Snapshot of a click in a menu's top inventory, handed to {@link Menu#onClick(MenuClick)} on the
 * tick after the click (opening/closing inventories inside InventoryClickEvent is unsafe).
 */
public record MenuClick(int slot, ClickType type) {

    public boolean isShift() {
        return type.isShiftClick();
    }

    public boolean isLeft() {
        return type.isLeftClick();
    }

    public boolean isRight() {
        return type.isRightClick();
    }
}
