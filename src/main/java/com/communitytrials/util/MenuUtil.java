package com.communitytrials.util;

import com.communitytrials.gui.Pagination;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class MenuUtil {

    private MenuUtil() {
    }

    private static ItemStack filler() {
        return new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
    }

    public static void fillEmpty(Inventory inventory) {
        ItemStack filler = filler();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (inventory.getItem(slot) == null) {
                inventory.setItem(slot, filler);
            }
        }
    }

    /** Draws the bottom navigation row of a paginated 6-row menu. */
    public static void drawPaginationRow(Inventory inventory, int page, int totalItems, String backLabel) {
        ItemStack filler = filler();
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, filler);
        }
        int pageCount = Pagination.pageCount(totalItems);
        inventory.setItem(Pagination.BACK_SLOT, new ItemBuilder(Material.ARROW).name(backLabel).build());
        if (page > 0) {
            inventory.setItem(Pagination.PREV_SLOT, new ItemBuilder(Material.SPECTRAL_ARROW).name("&ePrevious Page").build());
        }
        inventory.setItem(Pagination.PAGE_INFO_SLOT, new ItemBuilder(Material.PAPER)
                .name("&7Page " + (page + 1) + " / " + pageCount).build());
        if (page + 1 < pageCount) {
            inventory.setItem(Pagination.NEXT_SLOT, new ItemBuilder(Material.SPECTRAL_ARROW).name("&eNext Page").build());
        }
    }
}
