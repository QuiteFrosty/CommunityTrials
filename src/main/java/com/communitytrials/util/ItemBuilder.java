package com.communitytrials.util;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Builds GUI icons. Names and lore are non-italic unless the text explicitly asks for italics. */
public class ItemBuilder {

    private final ItemStack stack;
    private final ItemMeta meta;
    private final List<Component> lore = new ArrayList<>();
    private boolean loreSet;

    public ItemBuilder(Material material) {
        this(new ItemStack(safeIcon(material)));
    }

    public ItemBuilder(ItemStack base) {
        ItemStack copy = base == null || base.getType().isAir() || !base.getType().isItem()
                ? new ItemStack(Material.PAPER)
                : base.clone();
        this.stack = copy;
        this.meta = stack.getItemMeta();
    }

    /** Returns the material if it can be shown as an item in a GUI, otherwise PAPER. */
    public static Material safeIcon(Material material) {
        if (material == null || material.isAir() || !material.isItem()) {
            return Material.PAPER;
        }
        return material;
    }

    private static Component noItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public ItemBuilder name(String name) {
        return name(MessageUtil.component(name));
    }

    public ItemBuilder name(Component name) {
        if (meta != null) {
            meta.displayName(noItalic(name));
        }
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        for (String line : lines) {
            lore.add(noItalic(MessageUtil.component(line)));
        }
        loreSet = true;
        return this;
    }

    public ItemBuilder lore(String... lines) {
        return lore(List.of(lines));
    }

    public ItemBuilder loreLine(Component line) {
        lore.add(noItalic(line));
        loreSet = true;
        return this;
    }

    public ItemBuilder amount(int amount) {
        stack.setAmount(Math.max(1, Math.min(amount, stack.getMaxStackSize())));
        return this;
    }

    public ItemBuilder glow(boolean glow) {
        if (meta != null && glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        return this;
    }

    public ItemStack build() {
        if (meta != null) {
            if (loreSet) {
                meta.lore(lore);
            }
            stack.setItemMeta(meta);
        }
        // Hide vanilla attribute lines (e.g. "+5 Attack Damage" on sword icons) so menus stay clean.
        stack.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS)
                .build());
        return stack;
    }
}
