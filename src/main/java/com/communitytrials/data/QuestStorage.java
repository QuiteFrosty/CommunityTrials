package com.communitytrials.data;

import com.communitytrials.model.Quest;
import com.communitytrials.model.QuestType;
import com.communitytrials.util.DataWriter;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Logger;

public class QuestStorage {

    private final File file;
    private final DataWriter writer;
    private final Logger logger;

    public QuestStorage(File dataFolder, DataWriter writer, Logger logger) {
        this.file = new File(dataFolder, "quests.yml");
        this.writer = writer;
        this.logger = logger;
    }

    public List<Quest> loadAll() {
        List<Quest> quests = new ArrayList<>();
        YamlConfiguration yaml = writer.read(file);
        ConfigurationSection section = yaml.getConfigurationSection("quests");
        if (section == null) {
            return quests;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection q = section.getConfigurationSection(id);
            if (q == null) {
                continue;
            }
            if (!q.contains("type", true)) {
                // Usually a hand-edited ID containing '.', which YAML splits into nested sections.
                logger.warning("Skipping quest '" + id + "' in quests.yml: it has no type. Quest IDs may only contain a-z, 0-9, _ and -.");
                continue;
            }
            String name = q.getString("name", id);
            String description = q.getString("description", "");
            QuestType type = QuestType.fromString(q.getString("type"), QuestType.MANUAL);
            int target = Math.max(1, q.getInt("target", 1));
            boolean active = q.getBoolean("active", true);
            long created = q.getLong("created", 0L);
            ItemStack reward;
            try {
                reward = q.getItemStack("reward");
            } catch (RuntimeException e) {
                logger.warning("Quest '" + id + "' has an unreadable reward item; using paper instead.");
                reward = null;
            }
            if (reward == null || reward.getType().isAir()) {
                reward = new ItemStack(Material.PAPER, 1);
            }
            NamespacedKey filter = null;
            String rawFilter = q.getString("filter", "");
            if (rawFilter != null && !rawFilter.isBlank()) {
                filter = NamespacedKey.fromString(rawFilter);
                if (filter == null) {
                    logger.warning("Quest '" + id + "' has an invalid filter '" + rawFilter + "'; treating it as 'any'.");
                }
            }
            quests.add(new Quest(id, created, name, description, type, target, reward, active, filter));
        }
        return quests;
    }

    public void saveAll(Collection<Quest> quests) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of("CommunityTrials side quests. Manage these via /trialsadmin."));
        for (Quest quest : quests) {
            ConfigurationSection q = yaml.createSection("quests." + quest.getId());
            q.set("name", quest.getName());
            q.set("description", quest.getDescription());
            q.set("type", quest.getType().name());
            q.set("target", quest.getTarget());
            q.set("active", quest.isActive());
            q.set("created", quest.getCreated());
            q.set("filter", quest.getFilter() == null ? "" : quest.getFilter().toString());
            q.set("reward", quest.getReward());
        }
        writer.write(file, yaml);
    }
}
