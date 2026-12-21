package com.communitytrials.data;

import com.communitytrials.model.PluginSuggestion;
import com.communitytrials.model.SuggestionStatus;
import com.communitytrials.model.VoteState;
import com.communitytrials.util.DataWriter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

public class SuggestionStorage {

    private final File file;
    private final DataWriter writer;
    private final Logger logger;

    public SuggestionStorage(File dataFolder, DataWriter writer, Logger logger) {
        this.file = new File(dataFolder, "vote.yml");
        this.writer = writer;
        this.logger = logger;
    }

    public List<PluginSuggestion> loadSuggestions() {
        List<PluginSuggestion> list = new ArrayList<>();
        YamlConfiguration yaml = writer.read(file);
        ConfigurationSection section = yaml.getConfigurationSection("suggestions");
        if (section == null) {
            return list;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            try {
                int id = Integer.parseInt(key);
                UUID submitter = UUID.fromString(s.getString("submitter-uuid", ""));
                String submitterName = s.getString("submitter-name", "Unknown");
                String name = s.getString("name", "Unknown");
                SuggestionStatus status = SuggestionStatus.valueOf(s.getString("status", "PENDING"));
                list.add(new PluginSuggestion(id, submitter, submitterName, name, status));
            } catch (IllegalArgumentException e) {
                logger.warning("Skipping malformed plugin suggestion '" + key + "' in vote.yml: " + e.getMessage());
            }
        }
        return list;
    }

    public VoteState loadVoteState() {
        VoteState state = new VoteState();
        YamlConfiguration yaml = writer.read(file);
        state.setOpen(yaml.getBoolean("vote.open", false));
        state.setUnlocked(yaml.getBoolean("vote.unlocked", false));
        state.setLastWinnerName(yaml.getString("vote.last-winner", null));
        ConfigurationSection votes = yaml.getConfigurationSection("vote.votes");
        if (votes != null) {
            for (String uuidKey : votes.getKeys(false)) {
                try {
                    state.getVotes().put(UUID.fromString(uuidKey), votes.getInt(uuidKey));
                } catch (IllegalArgumentException e) {
                    logger.warning("Skipping malformed vote entry '" + uuidKey + "' in vote.yml.");
                }
            }
        }
        return state;
    }

    public int loadNextId() {
        return Math.max(1, writer.read(file).getInt("next-id", 1));
    }

    public void save(List<PluginSuggestion> suggestions, VoteState state, int nextId) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("next-id", nextId);
        for (PluginSuggestion suggestion : suggestions) {
            ConfigurationSection s = yaml.createSection("suggestions." + suggestion.getId());
            s.set("submitter-uuid", suggestion.getSubmitterUuid().toString());
            s.set("submitter-name", suggestion.getSubmitterName());
            s.set("name", suggestion.getName());
            s.set("status", suggestion.getStatus().name());
        }
        yaml.set("vote.open", state.isOpen());
        yaml.set("vote.unlocked", state.isUnlocked());
        yaml.set("vote.last-winner", state.getLastWinnerName());
        for (Map.Entry<UUID, Integer> entry : state.getVotes().entrySet()) {
            yaml.set("vote.votes." + entry.getKey(), entry.getValue());
        }
        writer.write(file, yaml);
    }
}
