package com.communitytrials.model;

import java.util.Locale;

public enum QuestType {
    MINE,
    KILL,
    CRAFT,
    FISH,
    MANUAL;

    public QuestType next() {
        QuestType[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static QuestType fromString(String value, QuestType fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return QuestType.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
