package com.communitytrials.util;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;

import java.util.regex.Pattern;

/**
 * Text helpers. All user-editable text (config.yml, data files, admin chat input) uses
 * '&amp;' legacy colour codes, which are converted to Adventure components here.
 */
public final class MessageUtil {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final Pattern COLOR_CODES = Pattern.compile("(?i)[&\u00A7]([0-9a-fk-orx]|#[0-9a-f]{6})");

    private static String prefix = "&8[&bTrials&8] &r";

    private MessageUtil() {
    }

    public static void setPrefix(String rawPrefix) {
        prefix = rawPrefix == null ? "" : rawPrefix;
    }

    /** Parses a string containing '&amp;' colour codes into a component. */
    public static Component component(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        return LEGACY.deserialize(raw);
    }

    public static Component prefixed(String raw) {
        return component(prefix + (raw == null ? "" : raw));
    }

    public static void send(Audience target, String raw) {
        target.sendMessage(prefixed(raw));
    }

    /** Sends a line without the plugin prefix. */
    public static void sendRaw(Audience target, String raw) {
        target.sendMessage(component(raw));
    }

    public static void broadcast(String raw) {
        Bukkit.broadcast(prefixed(raw));
    }

    public static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    /** Removes '&amp;x' / '\u00A7x' formatting codes and any stray section signs from untrusted input. */
    public static String stripColorCodes(String input) {
        if (input == null) {
            return "";
        }
        return COLOR_CODES.matcher(input).replaceAll("").replace("\u00A7", "");
    }

    /** Formats a number without a trailing ".0" when it is whole. */
    public static String formatNumber(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value)) {
            return String.format("%,d", (long) value);
        }
        return String.format("%,.2f", value);
    }
}
