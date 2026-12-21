package com.communitytrials.model;

public class CommunityGoal {

    private String name = "Community Goal";
    private GoalType type = GoalType.MINE;
    private int target = 50000;
    private int current;
    private long deadline;
    private boolean active;
    private int lastMilestoneAnnounced;
    /** Incremented every time a goal is (re)started; player contributions are scoped to a cycle. */
    private int cycle;
    /** True if an admin explicitly set the deadline since the last completion/reset. */
    private boolean deadlineExplicit;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public GoalType getType() {
        return type;
    }

    public void setType(GoalType type) {
        this.type = type;
    }

    public int getTarget() {
        return target;
    }

    public void setTarget(int target) {
        this.target = target;
    }

    public int getCurrent() {
        return current;
    }

    public void setCurrent(int current) {
        this.current = current;
    }

    public void addCurrent(int amount) {
        long sum = (long) current + amount;
        this.current = (int) Math.min(Integer.MAX_VALUE, Math.max(0, sum));
    }

    public long getDeadline() {
        return deadline;
    }

    public void setDeadline(long deadline) {
        this.deadline = deadline;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getLastMilestoneAnnounced() {
        return lastMilestoneAnnounced;
    }

    public void setLastMilestoneAnnounced(int lastMilestoneAnnounced) {
        this.lastMilestoneAnnounced = lastMilestoneAnnounced;
    }

    public int getCycle() {
        return cycle;
    }

    public void setCycle(int cycle) {
        this.cycle = cycle;
    }

    public boolean isDeadlineExplicit() {
        return deadlineExplicit;
    }

    public void setDeadlineExplicit(boolean deadlineExplicit) {
        this.deadlineExplicit = deadlineExplicit;
    }

    public boolean isComplete() {
        return current >= target;
    }

    public boolean isExpired() {
        return deadline > 0 && System.currentTimeMillis() >= deadline;
    }

    public int getPercent() {
        if (target <= 0) {
            return 0;
        }
        return (int) Math.min(100, (current * 100L) / target);
    }
}
