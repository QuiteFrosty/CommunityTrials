package com.communitytrials.model;

import java.util.Locale;

public enum GoalType {
    MINE("Mine blocks"),
    KILL("Kill mobs"),
    CRAFT("Craft items"),
    FISH("Catch fish");

    private final String description;

    GoalType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public GoalType next() {
        GoalType[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static GoalType fromString(String value, GoalType fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return GoalType.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
