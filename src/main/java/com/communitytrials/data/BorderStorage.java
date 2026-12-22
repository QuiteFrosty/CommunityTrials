package com.communitytrials.data;

import com.communitytrials.util.DataWriter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persists the world border schedule (next expansion time) and any values an admin changed
 * in-game. In-game overrides take priority over config.yml until reset from the admin GUI.
 */
public class BorderStorage {

    private final File file;
    private final DataWriter writer;

    public BorderStorage(File dataFolder, DataWriter writer) {
        this.file = new File(dataFolder, "border.yml");
        this.writer = writer;
    }

    public long loadNextExpansion() {
        return writer.read(file).getLong("next-expansion", 0L);
    }

    public Map<String, Object> loadOverrides() {
        Map<String, Object> overrides = new LinkedHashMap<>();
        ConfigurationSection section = writer.read(file).getConfigurationSection("overrides");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                overrides.put(key, section.get(key));
            }
        }
        return overrides;
    }

    public void save(long nextExpansion, Map<String, Object> overrides) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "CommunityTrials world border state.",
                "'overrides' holds values changed in-game via /trialsadmin; they take priority over config.yml."));
        yaml.set("next-expansion", nextExpansion);
        yaml.createSection("overrides", overrides);
        writer.write(file, yaml);
    }
}
