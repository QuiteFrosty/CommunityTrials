package com.communitytrials.manager;

import com.communitytrials.data.GoalStorage;
import com.communitytrials.model.CommunityGoal;
import com.communitytrials.model.GoalType;
import com.communitytrials.model.PunishmentConfig;
import com.communitytrials.util.DataWriter;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.SoundManager;
import com.communitytrials.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class GoalManager {

    public interface GoalListener {
        void onGoalSuccess(CommunityGoal goal);

        void onGoalFailure(CommunityGoal goal);
    }

    public enum ResumeResult {
        RESUMED,
        ALREADY_ACTIVE,
        NOTHING_TO_RESUME,
        DEADLINE_PASSED
    }

    private final Plugin plugin;
    private final GoalStorage storage;
    private final PlayerDataManager playerDataManager;
    private final SoundManager sounds;
    private final List<GoalListener> listeners = new ArrayList<>();

    private CommunityGoal goal;
    private PunishmentConfig punishment;
    private int milestoneInterval;
    private int milestonePercent;
    private long defaultDeadlineMillis;
    private boolean dirty;

    public GoalManager(Plugin plugin, File dataFolder, DataWriter writer, PlayerDataManager playerDataManager, SoundManager sounds) {
        this.plugin = plugin;
        this.playerDataManager = playerDataManager;
        this.sounds = sounds;
        this.storage = new GoalStorage(dataFolder, writer);
    }

    /** Loads persistent state. Called once on enable. */
    public void loadData() {
        FileConfiguration config = plugin.getConfig();
        this.goal = storage.loadGoal();
        this.punishment = storage.loadPunishment(
                config.getString("punishment.message", "&cThe community failed its goal."),
                config.getString("punishment.command", ""));
    }

    /** Re-reads config.yml settings without touching in-memory state. */
    public void reloadSettings() {
        FileConfiguration config = plugin.getConfig();
        this.milestoneInterval = Math.max(0, config.getInt("goal.milestone-interval", 1000));
        this.milestonePercent = Math.max(0, Math.min(100, config.getInt("goal.milestone-percent", 10)));
        double deadlineDays = config.getDouble("goal.default-deadline-days", 30);
        this.defaultDeadlineMillis = (long) (Math.max(0.01, deadlineDays) * TimeUnit.DAYS.toMillis(1));
        punishment.setDefaults(
                config.getString("punishment.message", "&cThe community failed its goal."),
                config.getString("punishment.command", ""));
    }

    public void addListener(GoalListener listener) {
        listeners.add(listener);
    }

    public void saveNow() {
        storage.save(goal, punishment);
        dirty = false;
    }

    public void saveIfDirty() {
        if (dirty) {
            saveNow();
        }
    }

    public CommunityGoal getGoal() {
        return goal;
    }

    public PunishmentConfig getPunishment() {
        return punishment;
    }

    public long getDefaultDeadlineMillis() {
        return defaultDeadlineMillis;
    }

    public void setPunishmentMessage(String message) {
        punishment.setMessageOverride(message);
        saveNow();
    }

    public void setPunishmentCommand(String command) {
        punishment.setCommandOverride(command);
        saveNow();
    }

    public void resetPunishmentToConfig() {
        punishment.setMessageOverride(null);
        punishment.setCommandOverride(null);
        saveNow();
    }

    public void setName(String name) {
        goal.setName(name);
        saveNow();
    }

    /** Changes the goal type. Only allowed while the goal is not running. */
    public boolean cycleType() {
        if (goal.isActive()) {
            return false;
        }
        goal.setType(goal.getType().next());
        saveNow();
        return true;
    }

    public void setTarget(int target) {
        goal.setTarget(Math.max(1, target));
        saveNow();
        if (goal.isActive() && goal.isComplete()) {
            complete(true);
        }
    }

    public void setDeadlineFromNow(double days) {
        goal.setDeadline(System.currentTimeMillis() + (long) (days * TimeUnit.DAYS.toMillis(1)));
        goal.setDeadlineExplicit(true);
        saveNow();
    }

    /**
     * Starts a fresh goal: progress is wiped and a new contribution cycle begins. The deadline is
     * now + the configured default, unless an admin explicitly set a (still future) deadline since
     * the last completion/reset.
     */
    public void start() {
        long now = System.currentTimeMillis();
        goal.setCycle(goal.getCycle() + 1);
        goal.setCurrent(0);
        goal.setLastMilestoneAnnounced(0);
        if (!goal.isDeadlineExplicit() || goal.getDeadline() <= now) {
            goal.setDeadline(now + defaultDeadlineMillis);
            goal.setDeadlineExplicit(false);
        }
        goal.setActive(true);
        saveNow();
        MessageUtil.broadcast("&aA new community goal has begun: &f" + goal.getName()
                + " &7(" + goal.getType().getDescription().toLowerCase() + ", target: &f" + MessageUtil.formatNumber(goal.getTarget())
                + "&7, deadline in &f" + TimeUtil.formatDuration(goal.getDeadline() - now) + "&7)");
        sounds.playAll(SoundManager.Cue.GOAL_START);
    }

    /** Resumes a goal that was paused with {@link #stop()}, keeping its progress and deadline. */
    public ResumeResult resume() {
        if (goal.isActive()) {
            return ResumeResult.ALREADY_ACTIVE;
        }
        if (goal.getCurrent() <= 0 || goal.isComplete()) {
            return ResumeResult.NOTHING_TO_RESUME;
        }
        if (goal.isExpired() || goal.getDeadline() <= 0) {
            return ResumeResult.DEADLINE_PASSED;
        }
        goal.setActive(true);
        saveNow();
        MessageUtil.broadcast("&aThe community goal &f" + goal.getName() + " &ahas resumed!");
        return ResumeResult.RESUMED;
    }

    /** Pauses the goal. No punishment fires. */
    public void stop() {
        if (!goal.isActive()) {
            return;
        }
        goal.setActive(false);
        saveNow();
        MessageUtil.broadcast("&eThe community goal &f" + goal.getName() + " &ehas been paused by an admin.");
    }

    public void reset() {
        goal.setActive(false);
        goal.setCurrent(0);
        goal.setLastMilestoneAnnounced(0);
        goal.setDeadline(0L);
        goal.setDeadlineExplicit(false);
        saveNow();
    }

    public void addProgress(GoalType type, UUID contributor, int amount) {
        if (!goal.isActive() || goal.getType() != type || amount <= 0) {
            return;
        }
        if (goal.isExpired()) {
            // Don't count progress made after the deadline; resolve the failure right away.
            checkDeadline();
            return;
        }
        goal.addCurrent(amount);
        playerDataManager.addContribution(contributor, goal.getCycle(), amount);
        dirty = true;
        checkMilestone();
        if (goal.isComplete()) {
            complete(true);
        }
    }

    private void checkMilestone() {
        int step = milestoneInterval > 0 ? milestoneInterval : Integer.MAX_VALUE;
        if (milestonePercent > 0) {
            int percentStep = (int) Math.max(1, ((long) goal.getTarget() * milestonePercent) / 100);
            step = Math.min(step, percentStep);
        }
        if (step == Integer.MAX_VALUE) {
            return;
        }
        int reached = (goal.getCurrent() / step) * step;
        if (reached > goal.getLastMilestoneAnnounced() && reached < goal.getTarget()) {
            goal.setLastMilestoneAnnounced(reached);
            MessageUtil.broadcast("&bMilestone! &f" + goal.getName() + " &7is now at &f"
                    + MessageUtil.formatNumber(goal.getCurrent()) + "&7/&f" + MessageUtil.formatNumber(goal.getTarget())
                    + " &7(" + goal.getPercent() + "%)");
            sounds.playAll(SoundManager.Cue.MILESTONE);
        }
    }

    public void checkDeadline() {
        if (goal.isActive() && goal.isExpired() && !goal.isComplete()) {
            complete(false);
        }
    }

    private void complete(boolean success) {
        goal.setActive(false);
        goal.setDeadlineExplicit(false);
        saveNow();
        // Contributions are part of the outcome; persist them now rather than at the next autosave.
        playerDataManager.saveDirty();
        if (success) {
            MessageUtil.broadcast("&a&lGOAL COMPLETE! &r&fThe community reached &b" + goal.getName()
                    + "&f! Plugin voting is now unlocked.");
            sounds.playAll(SoundManager.Cue.GOAL_SUCCESS);
        } else {
            MessageUtil.broadcast(punishment.getMessage());
            sounds.playAll(SoundManager.Cue.GOAL_FAILURE);
            String command = punishment.getCommand().trim();
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            if (!command.isEmpty()) {
                String toRun = command;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), toRun);
                    } catch (RuntimeException e) {
                        plugin.getLogger().log(Level.WARNING, "Punishment command '" + toRun + "' failed", e);
                    }
                });
            }
        }
        for (GoalListener listener : listeners) {
            try {
                if (success) {
                    listener.onGoalSuccess(goal);
                } else {
                    listener.onGoalFailure(goal);
                }
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "Goal listener failed", e);
            }
        }
    }
}
