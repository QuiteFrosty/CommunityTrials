package com.communitytrials.data;

import com.communitytrials.model.PlayerData;
import com.communitytrials.model.QuestProgress;
import com.communitytrials.util.DataWriter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Map;
import java.util.UUID;

public class PlayerDataStorage {

    private final File playersFolder;
    private final DataWriter writer;

    public PlayerDataStorage(File dataFolder, DataWriter writer) {
        this.playersFolder = new File(dataFolder, "players");
        this.writer = writer;
    }

    private File fileFor(UUID uuid) {
        return new File(playersFolder, uuid + ".yml");
    }

    public PlayerData load(UUID uuid) {
        PlayerData data = new PlayerData(uuid);
        File file = fileFor(uuid);
        YamlConfiguration yaml = writer.read(file);
        data.setGoalContribution(yaml.getInt("contribution.cycle", 0), yaml.getInt("contribution.amount", 0));
        data.setTotalContribution(yaml.getLong("contribution.total", 0L));
        ConfigurationSection quests = yaml.getConfigurationSection("quests");
        if (quests != null) {
            for (String questId : quests.getKeys(false)) {
                ConfigurationSection q = quests.getConfigurationSection(questId);
                if (q == null) {
                    continue;
                }
                data.getQuestProgress().put(questId, new QuestProgress(
                        q.getInt("progress", 0),
                        q.getBoolean("completed", false),
                        q.getBoolean("claimed", false),
                        q.getLong("quest-created", 0L)));
            }
        }
        return data;
    }

    public void save(PlayerData data) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("contribution.cycle", data.getContributionCycle());
        yaml.set("contribution.amount", data.getRawGoalContribution());
        yaml.set("contribution.total", data.getTotalContribution());
        for (Map.Entry<String, QuestProgress> entry : data.getQuestProgress().entrySet()) {
            // Quest IDs are restricted to [a-z0-9_-], so they are always safe YAML path keys.
            ConfigurationSection q = yaml.createSection("quests." + entry.getKey());
            QuestProgress progress = entry.getValue();
            q.set("progress", progress.getProgress());
            q.set("completed", progress.isCompleted());
            q.set("claimed", progress.isClaimed());
            q.set("quest-created", progress.getQuestCreated());
        }
        data.clearDirty();
        writer.write(fileFor(data.getUuid()), yaml);
    }
}
