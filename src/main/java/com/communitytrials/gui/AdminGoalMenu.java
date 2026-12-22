package com.communitytrials.gui;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.GoalManager;
import com.communitytrials.model.CommunityGoal;
import com.communitytrials.util.ItemBuilder;
import com.communitytrials.util.MenuUtil;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.TimeUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

/** Goal Manager (4 rows). */
public class AdminGoalMenu extends Menu {

    private static final int INFO = 4;
    private static final int NAME = 10;
    private static final int TARGET = 12;
    private static final int DEADLINE = 14;
    private static final int TYPE = 16;
    private static final int START = 19;
    private static final int RESUME = 21;
    private static final int STOP = 23;
    private static final int RESET = 25;
    private static final int BACK = 31;

    public AdminGoalMenu(CommunityTrialsPlugin plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override
    protected int rows() {
        return 4;
    }

    @Override
    protected String title() {
        return "&8Goal Manager";
    }

    @Override
    protected void draw(Inventory inventory) {
        GoalManager manager = plugin.getGoalManager();
        CommunityGoal goal = manager.getGoal();
        long now = System.currentTimeMillis();
        String deadline = goal.getDeadline() <= 0 ? "not set"
                : goal.getDeadline() <= now ? "passed" : "in " + TimeUtil.formatDuration(goal.getDeadline() - now);

        List<String> info = new ArrayList<>();
        info.add("&7Name: &f" + goal.getName());
        info.add("&7Type: &f" + goal.getType() + " &7(" + goal.getType().getDescription() + ")");
        info.add("&7Progress: &f" + MessageUtil.formatNumber(goal.getCurrent()) + " / " + MessageUtil.formatNumber(goal.getTarget())
                + " &7(" + goal.getPercent() + "%)");
        info.add("&7Deadline: &f" + deadline + (goal.isDeadlineExplicit() ? " &7(set by admin)" : ""));
        info.add("&7Status: " + (goal.isActive() ? "&aactive" : goal.getCurrent() > 0 && !goal.isComplete() ? "&epaused" : "&cinactive"));
        inventory.setItem(INFO, new ItemBuilder(Material.TARGET).name("&bCurrent Goal").lore(info).build());

        inventory.setItem(NAME, new ItemBuilder(Material.NAME_TAG).name("&eSet Name")
                .lore("&7Current: &f" + goal.getName(), "&7Click to change in chat", "&7Colour codes (&&7a etc.) allowed").build());
        inventory.setItem(TARGET, new ItemBuilder(Material.GOLD_INGOT).name("&eSet Target")
                .lore("&7Current: &f" + MessageUtil.formatNumber(goal.getTarget()), "&7Click to change in chat").build());
        double defaultDays = manager.getDefaultDeadlineMillis() / 86_400_000d;
        inventory.setItem(DEADLINE, new ItemBuilder(Material.CLOCK).name("&eSet Deadline")
                .lore("&7Current: &f" + deadline,
                        "&7Click and type the number of days from now.",
                        "&7If you don't set one, starting a goal uses",
                        "&7the default of &f" + MessageUtil.formatNumber(defaultDays) + " &7days.").build());
        List<String> typeLore = new ArrayList<>();
        typeLore.add("&7Current: &f" + goal.getType() + " &7(" + goal.getType().getDescription() + ")");
        typeLore.add(goal.isActive() ? "&cStop the goal before changing its type" : "&7Click to cycle MINE / KILL / CRAFT / FISH");
        inventory.setItem(TYPE, new ItemBuilder(Material.COMPASS).name("&eGoal Type").lore(typeLore).build());

        inventory.setItem(START, new ItemBuilder(Material.LIME_DYE).name("&aStart New Goal")
                .lore("&7Resets progress to 0, starts a new", "&7contribution cycle and the timer.",
                        goal.isActive() ? "&cA goal is running: shift-click to restart it" : "&7Click to start").build());
        inventory.setItem(RESUME, new ItemBuilder(Material.LIGHT_BLUE_DYE).name("&bResume Goal")
                .lore("&7Continues a paused goal with its", "&7current progress and deadline.").build());
        inventory.setItem(STOP, new ItemBuilder(Material.YELLOW_DYE).name("&eStop (Pause) Goal")
                .lore("&7Pauses the goal. No punishment fires.").build());
        inventory.setItem(RESET, new ItemBuilder(Material.RED_DYE).name("&cReset Goal")
                .lore("&7Stops the goal, clears progress", "&7and the deadline.", "&cShift-click to confirm").build());

        inventory.setItem(BACK, new ItemBuilder(Material.ARROW).name("&7Back").build());
        MenuUtil.fillEmpty(inventory);
    }

    @Override
    public void onClick(MenuClick click) {
        GoalManager manager = plugin.getGoalManager();
        switch (click.slot()) {
            case NAME -> prompt("&eType the new goal name in chat:", input -> {
                manager.setName(input);
                MessageUtil.send(viewer, "&aGoal name updated.");
            });
            case TARGET -> prompt("&eType the new goal target amount in chat:", input -> {
                try {
                    int target = Integer.parseInt(input.replace(",", "").replace("_", ""));
                    if (target < 1) {
                        MessageUtil.send(viewer, "&cThe target must be at least 1.");
                        return;
                    }
                    manager.setTarget(target);
                    MessageUtil.send(viewer, "&aGoal target updated.");
                } catch (NumberFormatException e) {
                    MessageUtil.send(viewer, "&cThat isn't a valid whole number.");
                }
            });
            case DEADLINE -> prompt("&eType the number of days from now for the deadline (e.g. 30 or 0.5):", input -> {
                try {
                    double days = Double.parseDouble(input);
                    if (!(days > 0) || days > 3650) {
                        MessageUtil.send(viewer, "&cEnter a number of days between 0 and 3650.");
                        return;
                    }
                    manager.setDeadlineFromNow(days);
                    MessageUtil.send(viewer, "&aDeadline updated.");
                } catch (NumberFormatException e) {
                    MessageUtil.send(viewer, "&cThat isn't a valid number.");
                }
            });
            case TYPE -> {
                if (!manager.cycleType()) {
                    MessageUtil.send(viewer, "&cStop the goal before changing its type.");
                }
                refresh();
            }
            case START -> {
                if (manager.getGoal().isActive() && !click.isShift()) {
                    MessageUtil.send(viewer, "&eA goal is already running. Shift-click to restart it (progress will be lost).");
                    return;
                }
                manager.start();
                refresh();
            }
            case RESUME -> {
                switch (manager.resume()) {
                    case RESUMED -> MessageUtil.send(viewer, "&aGoal resumed.");
                    case ALREADY_ACTIVE -> MessageUtil.send(viewer, "&eThe goal is already running.");
                    case NOTHING_TO_RESUME -> MessageUtil.send(viewer, "&eThere is no paused goal to resume; use Start instead.");
                    case DEADLINE_PASSED -> MessageUtil.send(viewer, "&cThe deadline has passed. Set a new deadline first, then resume.");
                }
                refresh();
            }
            case STOP -> {
                if (!manager.getGoal().isActive()) {
                    MessageUtil.send(viewer, "&eThe goal isn't running.");
                    return;
                }
                manager.stop();
                refresh();
            }
            case RESET -> {
                if (!click.isShift()) {
                    MessageUtil.send(viewer, "&eShift-click to confirm resetting the goal.");
                    return;
                }
                manager.reset();
                MessageUtil.send(viewer, "&aGoal reset.");
                refresh();
            }
            case BACK -> new AdminMasterMenu(plugin, viewer).open();
            default -> {
            }
        }
    }
}
