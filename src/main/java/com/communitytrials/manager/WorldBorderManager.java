package com.communitytrials.manager;

import com.communitytrials.data.BorderStorage;
import com.communitytrials.model.CommunityGoal;
import com.communitytrials.model.WorldBorderConfig;
import com.communitytrials.util.DataWriter;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Grows the world border every 7 real-world days and on community goal success.
 * <p>
 * All amounts are added to the border's DIAMETER ({@link WorldBorder#getSize()}).
 * <p>
 * Downtime catch-up: if the server was offline when an expansion was due (even for several
 * weeks), the weekly amount is applied ONCE when the server is back and the next expansion is
 * scheduled 7 days from that moment. Missed weeks are not stacked, so a long outage can't cause
 * a sudden huge jump.
 */
public class WorldBorderManager implements GoalManager.GoalListener {

    public static final String WEEKLY_AMOUNT = "weekly-amount";
    public static final String SUCCESS_BONUS = "success-bonus";
    public static final String FAILURE_SHRINK_ENABLED = "failure-shrink-enabled";
    public static final String FAILURE_SHRINK_AMOUNT = "failure-shrink-amount";

    private static final long WEEKLY_PERIOD_MILLIS = TimeUnit.DAYS.toMillis(7);
    private static final long CHECK_PERIOD_TICKS = 20L * 60L;

    private final Plugin plugin;
    private final BorderStorage storage;
    private final SoundManager sounds;
    private final WorldBorderConfig config = new WorldBorderConfig();
    private final Map<String, Object> overrides = new LinkedHashMap<>();
    private final Set<String> warnedMissingWorlds = new HashSet<>();
    private BukkitTask task;

    public WorldBorderManager(Plugin plugin, File dataFolder, DataWriter writer, SoundManager sounds) {
        this.plugin = plugin;
        this.sounds = sounds;
        this.storage = new BorderStorage(dataFolder, writer);
    }

    public void loadData() {
        overrides.clear();
        overrides.putAll(storage.loadOverrides());
        config.setNextExpansion(storage.loadNextExpansion());
    }

    public void reloadSettings() {
        FileConfiguration file = plugin.getConfig();
        List<String> worlds = new ArrayList<>(file.getStringList("border.worlds"));
        if (worlds.isEmpty()) {
            worlds.add(Bukkit.getWorlds().isEmpty() ? "world" : Bukkit.getWorlds().getFirst().getName());
        }
        config.setWorlds(worlds);
        config.setTransitionSeconds(Math.max(1, file.getInt("border.transition-seconds", 20)));
        config.setWeeklyAmount(doubleSetting(WEEKLY_AMOUNT, file.getDouble("border.weekly-amount", 100)));
        config.setSuccessBonus(doubleSetting(SUCCESS_BONUS, file.getDouble("border.success-bonus", 500)));
        config.setFailureShrinkEnabled(boolSetting(FAILURE_SHRINK_ENABLED, file.getBoolean("border.failure-shrink-enabled", false)));
        config.setFailureShrinkAmount(doubleSetting(FAILURE_SHRINK_AMOUNT, file.getDouble("border.failure-shrink-amount", 0)));
        warnedMissingWorlds.clear();
        if (config.getNextExpansion() <= 0) {
            config.setNextExpansion(System.currentTimeMillis() + WEEKLY_PERIOD_MILLIS);
            save();
        }
    }

    private double doubleSetting(String key, double fallback) {
        Object value = overrides.get(key);
        return value instanceof Number number ? number.doubleValue() : fallback;
    }

    private boolean boolSetting(String key, boolean fallback) {
        Object value = overrides.get(key);
        return value instanceof Boolean bool ? bool : fallback;
    }

    public void save() {
        storage.save(config.getNextExpansion(), overrides);
    }

    public WorldBorderConfig getConfig() {
        return config;
    }

    public boolean isOverridden(String key) {
        return overrides.containsKey(key);
    }

    /** Warns once per world (per load) about configured worlds that don't exist. */
    public void validateWorlds() {
        for (String worldName : config.getWorlds()) {
            if (Bukkit.getWorld(worldName) == null && warnedMissingWorlds.add(worldName)) {
                plugin.getLogger().warning("World '" + worldName + "' listed under border.worlds in config.yml does not exist; "
                        + "its border will not be changed.");
            }
        }
    }

    public void startScheduler() {
        stopScheduler();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            validateWorlds();
            checkWeeklyExpansion();
        }, 20L * 10L, CHECK_PERIOD_TICKS);
    }

    public void stopScheduler() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void checkWeeklyExpansion() {
        long now = System.currentTimeMillis();
        if (now < config.getNextExpansion()) {
            return;
        }
        long missed = (now - config.getNextExpansion()) / WEEKLY_PERIOD_MILLIS;
        if (missed > 0) {
            plugin.getLogger().info("The server was offline for " + missed + " scheduled border expansion(s); "
                    + "applying a single expansion and rescheduling from now.");
        }
        expand(config.getWeeklyAmount(), false);
        config.setNextExpansion(now + WEEKLY_PERIOD_MILLIS);
        save();
    }

    public void forceWeeklyExpansion() {
        expand(config.getWeeklyAmount(), false);
        config.setNextExpansion(System.currentTimeMillis() + WEEKLY_PERIOD_MILLIS);
        save();
    }

    private void expand(double amount, boolean celebratory) {
        if (amount == 0) {
            return;
        }
        long transitionTicks = 20L * Math.max(1, config.getTransitionSeconds());
        boolean changed = false;
        boolean anyWorld = false;
        for (String worldName : config.getWorlds()) {
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                continue;
            }
            anyWorld = true;
            WorldBorder border = world.getWorldBorder();
            // During an ongoing transition getSize() is the current (interim) size, so base the change on it.
            double newSize = Math.max(1, Math.min(border.getMaxSize(), border.getSize() + amount));
            if (newSize == border.getSize()) {
                continue;
            }
            border.changeSize(newSize, transitionTicks);
            changed = true;
        }
        if (!changed) {
            if (!anyWorld) {
                validateWorlds();
            } else {
                plugin.getLogger().info("World border change of " + MessageUtil.formatNumber(amount)
                        + " skipped: the border is already at its limit. Set a starting size with /worldborder set <diameter>.");
            }
            return;
        }
        if (celebratory) {
            MessageUtil.broadcast("&6&lTHE WORLD GROWS! &r&fThe world border has expanded by &b"
                    + MessageUtil.formatNumber(amount) + " blocks &fas a reward for the community's success!");
            sounds.playAll(SoundManager.Cue.BORDER_BONUS);
        } else {
            String verb = amount > 0 ? "grown" : "shrunk";
            MessageUtil.broadcast("&bThe world border has " + verb + " by " + MessageUtil.formatNumber(Math.abs(amount)) + " blocks!");
            sounds.playAll(SoundManager.Cue.BORDER_EXPAND);
        }
    }

    private void setOverride(String key, Object value) {
        overrides.put(key, value);
        reloadSettings();
        save();
    }

    public void setWeeklyAmount(double amount) {
        setOverride(WEEKLY_AMOUNT, amount);
    }

    public void setSuccessBonus(double amount) {
        setOverride(SUCCESS_BONUS, amount);
    }

    public void setFailureShrinkEnabled(boolean enabled) {
        setOverride(FAILURE_SHRINK_ENABLED, enabled);
    }

    public void setFailureShrinkAmount(double amount) {
        setOverride(FAILURE_SHRINK_AMOUNT, Math.abs(amount));
    }

    /** Drops an in-game override so the config.yml value applies again. */
    public void resetToConfig(String key) {
        if (overrides.remove(key) != null) {
            reloadSettings();
            save();
        }
    }

    /** Border diameter of the first configured world that exists, or -1. */
    public double getCurrentSize() {
        for (String worldName : config.getWorlds()) {
            World world = Bukkit.getWorld(worldName);
            if (world != null) {
                return world.getWorldBorder().getSize();
            }
        }
        return -1;
    }

    public long getMillisUntilNextExpansion() {
        return Math.max(0, config.getNextExpansion() - System.currentTimeMillis());
    }

    @Override
    public void onGoalSuccess(CommunityGoal goal) {
        expand(config.getSuccessBonus(), true);
    }

    @Override
    public void onGoalFailure(CommunityGoal goal) {
        if (config.isFailureShrinkEnabled() && config.getFailureShrinkAmount() > 0) {
            expand(-config.getFailureShrinkAmount(), false);
        }
    }
}
