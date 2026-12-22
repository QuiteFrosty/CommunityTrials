package com.communitytrials.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Captures the next chat message of a player ("chat-input capture"). A pending prompt is
 * cancelled when the player types 'cancel', when it times out, when the player opens another
 * menu, or when they quit.
 */
public class ChatInputManager {

    private static final class Pending {
        private final Consumer<String> onInput;
        private final Runnable onCancel;
        private BukkitTask timeoutTask;

        private Pending(Consumer<String> onInput, Runnable onCancel) {
            this.onInput = onInput;
            this.onCancel = onCancel;
        }
    }

    private final Plugin plugin;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();
    private long timeoutTicks = 20L * 60L;

    public ChatInputManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public void setTimeoutSeconds(int seconds) {
        this.timeoutTicks = 20L * Math.max(5, seconds);
    }

    /**
     * Waits for the player's next chat message.
     *
     * @param onInput  called on the main thread with the typed text (never "cancel")
     * @param onCancel called on the main thread if the player types "cancel" (may be null)
     */
    public void await(Player player, Consumer<String> onInput, Runnable onCancel) {
        UUID uuid = player.getUniqueId();
        cancel(uuid, false);
        Pending entry = new Pending(onInput, onCancel);
        entry.timeoutTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (pending.remove(uuid, entry)) {
                Player online = Bukkit.getPlayer(uuid);
                if (online != null) {
                    MessageUtil.send(online, "&cYou didn't answer in time; input cancelled.");
                }
            }
        }, timeoutTicks);
        pending.put(uuid, entry);
    }

    public boolean isAwaiting(UUID uuid) {
        return pending.containsKey(uuid);
    }

    /** Cancels a pending prompt, optionally telling the player. */
    public void cancel(UUID uuid, boolean notify) {
        Pending entry = pending.remove(uuid);
        if (entry == null) {
            return;
        }
        if (entry.timeoutTask != null) {
            entry.timeoutTask.cancel();
        }
        if (notify) {
            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                MessageUtil.send(online, "&7Chat input cancelled.");
            }
        }
    }

    public void cancel(Player player, boolean notify) {
        cancel(player.getUniqueId(), notify);
    }

    /**
     * Called from the (async) chat thread. Atomically claims the pending prompt and schedules its
     * handler on the main thread. Returns false if no prompt was pending.
     */
    public boolean handle(UUID uuid, String message) {
        Pending entry = pending.remove(uuid);
        if (entry == null) {
            return false;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (entry.timeoutTask != null) {
                entry.timeoutTask.cancel();
            }
            Player online = Bukkit.getPlayer(uuid);
            if (online == null) {
                return;
            }
            String trimmed = message.trim();
            if (trimmed.equalsIgnoreCase("cancel")) {
                MessageUtil.send(online, "&7Cancelled.");
                if (entry.onCancel != null) {
                    entry.onCancel.run();
                }
                return;
            }
            entry.onInput.accept(trimmed);
        });
        return true;
    }

    public void cancelAll() {
        for (UUID uuid : pending.keySet()) {
            cancel(uuid, false);
        }
    }
}
