package com.communitytrials.model;

import java.util.List;

/**
 * Effective world border settings: config.yml values with any in-game overrides applied.
 * All amounts are added to the border's DIAMETER (WorldBorder#getSize), so +100 moves each
 * edge outward by 50 blocks.
 */
public class WorldBorderConfig {

    private List<String> worlds;
    private double weeklyAmount;
    private double successBonus;
    private boolean failureShrinkEnabled;
    private double failureShrinkAmount;
    private int transitionSeconds;
    private long nextExpansion;

    public List<String> getWorlds() {
        return worlds;
    }

    public void setWorlds(List<String> worlds) {
        this.worlds = worlds;
    }

    public double getWeeklyAmount() {
        return weeklyAmount;
    }

    public void setWeeklyAmount(double weeklyAmount) {
        this.weeklyAmount = weeklyAmount;
    }

    public double getSuccessBonus() {
        return successBonus;
    }

    public void setSuccessBonus(double successBonus) {
        this.successBonus = successBonus;
    }

    public boolean isFailureShrinkEnabled() {
        return failureShrinkEnabled;
    }

    public void setFailureShrinkEnabled(boolean failureShrinkEnabled) {
        this.failureShrinkEnabled = failureShrinkEnabled;
    }

    public double getFailureShrinkAmount() {
        return failureShrinkAmount;
    }

    public void setFailureShrinkAmount(double failureShrinkAmount) {
        this.failureShrinkAmount = failureShrinkAmount;
    }

    public int getTransitionSeconds() {
        return transitionSeconds;
    }

    public void setTransitionSeconds(int transitionSeconds) {
        this.transitionSeconds = transitionSeconds;
    }

    public long getNextExpansion() {
        return nextExpansion;
    }

    public void setNextExpansion(long nextExpansion) {
        this.nextExpansion = nextExpansion;
    }
}
