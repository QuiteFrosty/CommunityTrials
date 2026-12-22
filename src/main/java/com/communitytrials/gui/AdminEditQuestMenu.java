package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.QuestManager;
import com.communitytrials.model.Quest;
import com.communitytrials.model.QuestType;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Edit Quest (4 rows). */
public class AdminEditQuestMenu extends Menu {

    private static final int NAME = 10;
    private static final int DESCRIPTION = 11;
    private static final int TYPE = 12;
    private static final int TARGET = 13;
    private static final int REWARD = 14;
    private static final int FILTER = 15;
    private static final int ACTIVE = 16;
    private static final int DELETE = 22;
    private static final int BACK = 31;

    private final String questId;
    private final int returnPage;

    public AdminEditQuestMenu(CommunityTrialsPlugin plugin, Player viewer, String questId, int returnPage) {
        super(plugin, viewer);
        this.questId = questId;
        this.returnPage = returnPage;
    }

    @Override
    protected int rows() {
        return 4;
    }

    @Override
    protected String title() {
        return "&8Edit Quest: " + questId;
    }

    @Override
    protected void draw(Inventory inventory) {
        Quest quest = plugin.getQuestManager().get(questId).orElse(null);
        inventory.setItem(BACK, new ItemBuilder(Material.ARROW).name("&7Back").build());
        if (quest == null) {
            inventory.setItem(13, new ItemBuilder(Material.BARRIER).name("&cThis quest no longer exists.").build());
            MenuUtil.fillEmpty(inventory);
            return;
        }

        inventory.setItem(NAME, new ItemBuilder(Material.NAME_TAG).name("&eSet Name")
                .lore("&7Current: &f" + quest.getName(), "&7Click to change in chat").build());
        inventory.setItem(DESCRIPTION, new ItemBuilder(Material.BOOK).name("&eSet Description")
                .lore("&7Current: &f" + quest.getDescription(), "&7Click to change in chat").build());
        inventory.setItem(TYPE, new ItemBuilder(Material.COMPASS).name("&eCycle Type")
                .lore("&7Current: &f" + quest.getType(), "&7Click to cycle (clears the filter)").build());
        inventory.setItem(TARGET, new ItemBuilder(Material.GOLD_INGOT).name("&eSet Target")
                .lore("&7Current: &f" + MessageUtil.formatNumber(quest.getTarget()), "&7Click to change in chat").build());

        ItemStack reward = quest.getReward();
        inventory.setItem(REWARD, new ItemBuilder(reward).name("&eSet Reward")
                .loreLine(SideQuestsMenu.rewardLine(reward))
                .lore("&7Click while holding an item to make", "&7that stack (with its amount) the reward").build());

        inventory.setItem(FILTER, new ItemBuilder(Material.HOPPER).name("&eSet Filter")
                .lore("&7Current: &f" + quest.describeFilter(),
                        switch (quest.getType()) {
                            case MINE -> "&7Only count this block (e.g. diamond_ore)";
                            case KILL -> "&7Only count this mob (e.g. zombie)";
                            case CRAFT -> "&7Only count this crafted item (e.g. bread)";
                            case FISH -> "&7Only count this caught item (e.g. salmon)";
                            case MANUAL -> "&7Manual quests have no filter";
                        },
                        quest.getType() == QuestType.MANUAL ? "" : "&7Click to change ('any' = no filter)").build());

        inventory.setItem(ACTIVE, new ItemBuilder(quest.isActive() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name("&eToggle Active")
                .lore("&7Current: " + (quest.isActive() ? "&aactive" : "&cinactive")).build());

        inventory.setItem(DELETE, new ItemBuilder(Material.TNT).name("&cDelete Quest")
                .lore("&cShift-click to confirm deletion").build());
        MenuUtil.fillEmpty(inventory);
    }

    @Override
    public void onClick(MenuClick click) {
        if (click.slot() == BACK) {
            new AdminSideQuestMenu(plugin, viewer, returnPage).open();
            return;
        }
        QuestManager manager = plugin.getQuestManager();
        Quest quest = manager.get(questId).orElse(null);
        if (quest == null) {
            return;
        }
        switch (click.slot()) {
            case NAME -> prompt("&eType the new quest name (colour codes allowed):", input -> {
                quest.setName(input);
                manager.save();
            });
            case DESCRIPTION -> prompt("&eType the new quest description:", input -> {
                quest.setDescription(input);
                manager.save();
            });
            case TYPE -> {
                manager.cycleType(quest);
                refresh();
            }
            case TARGET -> prompt("&eType the new target amount:", input -> {
                try {
                    int target = Integer.parseInt(input.replace(",", "").replace("_", ""));
                    if (target < 1) {
                        MessageUtil.send(viewer, "&cThe target must be at least 1.");
                        return;
                    }
                    quest.setTarget(target);
                    manager.save();
                } catch (NumberFormatException e) {
                    MessageUtil.send(viewer, "&cThat isn't a valid whole number.");
                }
            });
            case REWARD -> {
                ItemStack hand = viewer.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    MessageUtil.send(viewer, "&cHold the reward item in your main hand first.");
                    return;
                }
                quest.setReward(hand.clone());
                manager.save();
                MessageUtil.send(viewer, "&aReward updated.");
                refresh();
            }
            case FILTER -> {
                if (quest.getType() == QuestType.MANUAL) {
                    MessageUtil.send(viewer, "&eManual quests can't have a filter.");
                    return;
                }
                prompt("&eType a " + switch (quest.getType()) {
                    case MINE -> "block id (e.g. diamond_ore)";
                    case KILL -> "mob id (e.g. zombie)";
                    default -> "item id (e.g. bread)";
                } + ", or &fany &eto count everything:", input -> {
                    QuestManager.FilterParse parsed = QuestManager.parseFilter(quest.getType(), input);
                    if (!parsed.valid()) {
                        MessageUtil.send(viewer, "&c" + parsed.error());
                        return;
                    }
                    manager.setFilter(quest, parsed.key());
                    MessageUtil.send(viewer, "&aFilter set to &f" + quest.describeFilter() + "&a.");
                });
            }
            case ACTIVE -> {
                manager.toggleActive(questId);
                refresh();
            }
            case DELETE -> {
                if (!click.isShift()) {
                    MessageUtil.send(viewer, "&cShift-click to confirm deletion.");
                    return;
                }
                manager.delete(questId);
                MessageUtil.send(viewer, "&cQuest '" + questId + "' deleted.");
                new AdminSideQuestMenu(plugin, viewer, returnPage).open();
            }
            default -> {
            }
        }
    }
}
