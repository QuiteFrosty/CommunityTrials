package com.communitytrials.model;

public class QuestProgress {

    private int progress;
    private boolean completed;
    private boolean claimed;
    /** {@link Quest#getCreated()} of the quest this progress belongs to. */
    private final long questCreated;

    public QuestProgress(int progress, boolean completed, boolean claimed, long questCreated) {
        this.progress = progress;
        this.completed = completed;
        this.claimed = claimed;
        this.questCreated = questCreated;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public void setClaimed(boolean claimed) {
        this.claimed = claimed;
    }

    public long getQuestCreated() {
        return questCreated;
    }
}
