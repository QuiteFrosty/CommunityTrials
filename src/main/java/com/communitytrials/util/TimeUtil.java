package com.communitytrials.util;

public final class TimeUtil {

    private TimeUtil() {
    }

    public static String formatDuration(long millis) {
        if (millis <= 0) {
            return "0s";
        }
        long seconds = millis / 1000L;
        long days = seconds / 86400L;
        seconds %= 86400L;
        long hours = seconds / 3600L;
        seconds %= 3600L;
        long minutes = seconds / 60L;
        seconds %= 60L;

        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append("d ");
        }
        if (hours > 0 || days > 0) {
            sb.append(hours).append("h ");
        }
        if (days == 0 && (minutes > 0 || hours > 0)) {
            sb.append(minutes).append("m ");
        }
        if (days == 0 && hours == 0) {
            sb.append(seconds).append("s");
        }
        return sb.toString().trim();
    }
}
