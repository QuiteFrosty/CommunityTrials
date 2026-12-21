package com.communitytrials.model;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerData {

    private final UUID uuid;
    /** Contribution to the goal cycle {@link #contributionCycle}. */
    private int goalContribution;
    private int contributionCycle;
    /** Lifetime contribution across all goals. */
    private long totalContribution;
    private final Map<String, QuestProgress> questProgress = new HashMap<>();
    private boolean dirty;

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID getUuid() {
        return uuid;
    }

    /** Contribution to the given goal cycle (0 if the stored value belongs to an older goal). */
    public int getGoalContribution(int cycle) {
        return contributionCycle == cycle ? goalContribution : 0;
    }

    public int getRawGoalContribution() {
        return goalContribution;
    }

    public int getContributionCycle() {
        return contributionCycle;
    }

    public void setGoalContribution(int cycle, int amount) {
        this.contributionCycle = cycle;
        this.goalContribution = amount;
    }

    public long getTotalContribution() {
        return totalContribution;
    }

    public void setTotalContribution(long totalContribution) {
        this.totalContribution = totalContribution;
    }

    public void addGoalContribution(int cycle, int amount) {
        if (contributionCycle != cycle) {
            contributionCycle = cycle;
            goalContribution = 0;
        }
        goalContribution = (int) Math.min(Integer.MAX_VALUE, (long) goalContribution + amount);
        totalContribution += amount;
        dirty = true;
    }

    public Map<String, QuestProgress> getQuestProgress() {
        return questProgress;
    }

    /**
     * Returns this player's progress for the quest, discarding stale progress left over from a
     * deleted quest that has since been re-created with the same ID.
     */
    public QuestProgress getOrCreateQuestProgress(Quest quest) {
        QuestProgress progress = questProgress.get(quest.getId());
        if (progress == null || progress.getQuestCreated() != quest.getCreated()) {
            progress = new QuestProgress(0, false, false, quest.getCreated());
            questProgress.put(quest.getId(), progress);
        }
        return progress;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void clearDirty() {
        this.dirty = false;
    }
}
