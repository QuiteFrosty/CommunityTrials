package com.communitytrials.manager;

import com.communitytrials.data.PlayerDataStorage;
import com.communitytrials.model.PlayerData;
import com.communitytrials.util.DataWriter;
import org.bukkit.Bukkit;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches per-player data while players are online. Frequent changes (contributions, quest
 * progress) only mark the data dirty; it is written by the autosave task, on quit and on
 * disable. Admin actions and reward claims save immediately.
 */
public class PlayerDataManager {

    private final PlayerDataStorage storage;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();

    public PlayerDataManager(File dataFolder, DataWriter writer) {
        this.storage = new PlayerDataStorage(dataFolder, writer);
    }

    public PlayerData get(UUID uuid) {
        return cache.computeIfAbsent(uuid, storage::load);
    }

    public void unload(UUID uuid) {
        PlayerData data = cache.remove(uuid);
        if (data != null && data.isDirty()) {
            storage.save(data);
        }
    }

    /** Saves and evicts the player's data if they are not online (used after offline edits). */
    public void unloadIfOffline(UUID uuid) {
        if (Bukkit.getPlayer(uuid) == null) {
            PlayerData data = cache.remove(uuid);
            if (data != null) {
                storage.save(data);
            }
        }
    }

    public void addContribution(UUID uuid, int cycle, int amount) {
        get(uuid).addGoalContribution(cycle, amount);
    }

    public void saveNow(UUID uuid) {
        PlayerData data = cache.get(uuid);
        if (data != null) {
            storage.save(data);
        }
    }

    public void saveDirty() {
        for (PlayerData data : cache.values()) {
            if (data.isDirty()) {
                storage.save(data);
            }
        }
    }

    public void saveAll() {
        for (PlayerData data : cache.values()) {
            storage.save(data);
        }
    }
}
