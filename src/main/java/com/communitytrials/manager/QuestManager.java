package com.communitytrials.manager;

import com.communitytrials.data.QuestStorage;
import com.communitytrials.model.PlayerData;
import com.communitytrials.model.Quest;
import com.communitytrials.model.QuestProgress;
import com.communitytrials.model.QuestType;
import com.communitytrials.util.DataWriter;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.SoundManager;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public class QuestManager {

    /** Quest IDs double as YAML keys, so they are restricted to this character set. */
    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9_-]{1,32}");

    private final QuestStorage storage;
    private final PlayerDataManager playerDataManager;
    private final SoundManager sounds;
    private final Logger logger;
    private final Map<String, Quest> quests = new LinkedHashMap<>();

    public QuestManager(File dataFolder, DataWriter writer, Logger logger, PlayerDataManager playerDataManager, SoundManager sounds) {
        this.storage = new QuestStorage(dataFolder, writer, logger);
        this.playerDataManager = playerDataManager;
        this.sounds = sounds;
        this.logger = logger;
    }

    public void loadData() {
        quests.clear();
        for (Quest quest : storage.loadAll()) {
            if (!VALID_ID.matcher(quest.getId()).matches()) {
                logger.warning("Ignoring quest with invalid ID '" + quest.getId() + "' (allowed: a-z, 0-9, _ and -).");
                continue;
            }
            quests.put(quest.getId(), quest);
        }
    }

    public void save() {
        storage.saveAll(quests.values());
    }

    /**
     * Turns free text into a valid quest ID: lower-case, spaces to underscores, anything outside
     * [a-z0-9_-] removed, max 32 characters. Returns an empty string if nothing usable is left.
     */
    public static String sanitizeId(String input) {
        if (input == null) {
            return "";
        }
        String id = MessageUtil.stripColorCodes(input).trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        id = id.replaceAll("[^a-z0-9_-]", "");
        return id.length() > 32 ? id.substring(0, 32) : id;
    }

    public Collection<Quest> getAll() {
        return Collections.unmodifiableCollection(quests.values());
    }

    public List<Quest> getActive() {
        List<Quest> active = new ArrayList<>();
        for (Quest quest : quests.values()) {
            if (quest.isActive()) {
                active.add(quest);
            }
        }
        return active;
    }

    public Optional<Quest> get(String id) {
        return Optional.ofNullable(id == null ? null : quests.get(id.toLowerCase(Locale.ROOT)));
    }

    public Quest create(String id, String name, String description, QuestType type, int target, ItemStack reward) {
        if (!VALID_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid quest id: " + id);
        }
        Quest quest = new Quest(id, System.currentTimeMillis(), name, description, type, target, reward, true, null);
        quests.put(id, quest);
        save();
        return quest;
    }

    public void delete(String id) {
        if (quests.remove(id) != null) {
            save();
        }
    }

    public void toggleActive(String id) {
        Quest quest = quests.get(id);
        if (quest != null) {
            quest.setActive(!quest.isActive());
            save();
        }
    }

    /** Cycles the quest type. The filter is cleared because it may not fit the new type. */
    public void cycleType(Quest quest) {
        quest.setType(quest.getType().next());
        quest.setFilter(null);
        save();
    }

    /**
     * Parses a filter for the quest's type. MINE accepts block ids, CRAFT and FISH accept item ids,
     * KILL accepts living entity type ids. "any" (or blank) clears the filter.
     *
     * @return empty if the input is invalid; Optional.of(null-key holder) semantics are expressed via
     * {@link FilterParse}.
     */
    public static FilterParse parseFilter(QuestType type, String input) {
        String raw = input == null ? "" : input.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (raw.isEmpty() || raw.equals("any") || raw.equals("none")) {
            return FilterParse.ok(null);
        }
        NamespacedKey key = NamespacedKey.fromString(raw);
        if (key == null) {
            return FilterParse.error("'" + input + "' is not a valid id.");
        }
        switch (type) {
            case MINE -> {
                Material material = Registry.MATERIAL.get(key);
                if (material == null || !material.isBlock() || material.isAir()) {
                    return FilterParse.error("'" + raw + "' is not a block.");
                }
                return FilterParse.ok(material.getKey());
            }
            case CRAFT, FISH -> {
                Material material = Registry.MATERIAL.get(key);
                if (material == null || !material.isItem() || material.isAir()) {
                    return FilterParse.error("'" + raw + "' is not an item.");
                }
                return FilterParse.ok(material.getKey());
            }
            case KILL -> {
                EntityType entityType = Registry.ENTITY_TYPE.get(key);
                if (entityType == null || !entityType.isAlive()) {
                    return FilterParse.error("'" + raw + "' is not a living entity type.");
                }
                return FilterParse.ok(entityType.getKey());
            }
            default -> {
                return FilterParse.error("Manual quests can't have a filter.");
            }
        }
    }

    public record FilterParse(boolean valid, NamespacedKey key, String error) {
        static FilterParse ok(NamespacedKey key) {
            return new FilterParse(true, key, null);
        }

        static FilterParse error(String error) {
            return new FilterParse(false, null, error);
        }
    }

    public void setFilter(Quest quest, NamespacedKey filter) {
        quest.setFilter(filter);
        save();
    }

    public void addProgress(QuestType type, Player player, NamespacedKey subject, int amount) {
        if (amount <= 0 || type == QuestType.MANUAL) {
            return;
        }
        PlayerData data = null;
        for (Quest quest : quests.values()) {
            if (!quest.isActive() || quest.getType() != type || !quest.matches(subject)) {
                continue;
            }
            if (data == null) {
                data = playerDataManager.get(player.getUniqueId());
            }
            QuestProgress progress = data.getOrCreateQuestProgress(quest);
            if (progress.isCompleted()) {
                continue;
            }
            progress.setProgress((int) Math.min(quest.getTarget(), (long) progress.getProgress() + amount));
            data.markDirty();
            if (progress.getProgress() >= quest.getTarget()) {
                progress.setCompleted(true);
                MessageUtil.send(player, "&aQuest complete: &f" + quest.getName() + " &7- visit &f/sidequests &7to claim your reward!");
                sounds.play(player, SoundManager.Cue.QUEST_COMPLETE);
            }
        }
    }

    public record GrantResult(int progress, int target, boolean completed, boolean newlyCompleted) {
    }

    /**
     * Adds (or with a negative amount, removes) progress. Saves immediately. Returns empty if the
     * quest doesn't exist.
     */
    public Optional<GrantResult> grantProgress(String questId, UUID uuid, int amount) {
        Quest quest = quests.get(questId);
        if (quest == null) {
            return Optional.empty();
        }
        PlayerData data = playerDataManager.get(uuid);
        QuestProgress progress = data.getOrCreateQuestProgress(quest);
        boolean wasCompleted = progress.isCompleted();
        long updated = Math.max(0, Math.min(quest.getTarget(), (long) progress.getProgress() + amount));
        progress.setProgress((int) updated);
        progress.setCompleted(updated >= quest.getTarget());
        data.markDirty();
        playerDataManager.saveNow(uuid);
        return Optional.of(new GrantResult(progress.getProgress(), quest.getTarget(), progress.isCompleted(),
                progress.isCompleted() && !wasCompleted));
    }

    public ClaimResult claim(Player player, String questId) {
        Quest quest = quests.get(questId);
        if (quest == null) {
            return ClaimResult.NOT_FOUND;
        }
        PlayerData data = playerDataManager.get(player.getUniqueId());
        QuestProgress progress = data.getOrCreateQuestProgress(quest);
        if (!progress.isCompleted()) {
            return ClaimResult.NOT_COMPLETE;
        }
        if (progress.isClaimed()) {
            return ClaimResult.ALREADY_CLAIMED;
        }
        // Mark claimed and persist before handing out the item so a crash can't duplicate rewards.
        progress.setClaimed(true);
        data.markDirty();
        playerDataManager.saveNow(player.getUniqueId());
        ItemStack reward = quest.getReward().clone();
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(reward);
        for (ItemStack leftover : overflow.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }
        return overflow.isEmpty() ? ClaimResult.SUCCESS : ClaimResult.SUCCESS_DROPPED;
    }

    public QuestProgress getProgress(UUID uuid, Quest quest) {
        return playerDataManager.get(uuid).getOrCreateQuestProgress(quest);
    }

    public enum ClaimResult {
        SUCCESS,
        SUCCESS_DROPPED,
        NOT_FOUND,
        NOT_COMPLETE,
        ALREADY_CLAIMED
    }
}
