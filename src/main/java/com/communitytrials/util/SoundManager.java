package com.communitytrials.util;

import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** Plays the configurable sound effects from the {@code sounds} section of config.yml. */
public class SoundManager {

    public enum Cue {
        GOAL_START("goal-start"),
        MILESTONE("milestone"),
        GOAL_SUCCESS("goal-success"),
        GOAL_FAILURE("goal-failure"),
        BORDER_EXPAND("border-expand"),
        BORDER_BONUS("border-bonus"),
        QUEST_COMPLETE("quest-complete"),
        VOTE_OPEN("vote-open"),
        VOTE_RESULT("vote-result");

        private final String path;

        Cue(String path) {
            this.path = path;
        }
    }

    private final Logger logger;
    private final Map<Cue, Sound> sounds = new EnumMap<>(Cue.class);
    private boolean enabled;

    public SoundManager(Logger logger) {
        this.logger = logger;
    }

    public void load(FileConfiguration config) {
        sounds.clear();
        enabled = config.getBoolean("sounds.enabled", true);
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            return;
        }
        float volume = (float) section.getDouble("volume", 1.0);
        for (Cue cue : Cue.values()) {
            String raw = section.getString(cue.path, "");
            if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("none")) {
                continue;
            }
            try {
                sounds.put(cue, Sound.sound(Key.key(raw.trim().toLowerCase(Locale.ROOT)), Sound.Source.MASTER, volume, 1.0f));
            } catch (InvalidKeyException e) {
                logger.warning("Invalid sound '" + raw + "' at sounds." + cue.path + " in config.yml; ignoring it.");
            }
        }
    }

    /** Plays a cue to every online player at their own location. */
    public void playAll(Cue cue) {
        Sound sound = enabled ? sounds.get(cue) : null;
        if (sound == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(sound);
        }
    }

    public void play(Player player, Cue cue) {
        Sound sound = enabled ? sounds.get(cue) : null;
        if (sound != null) {
            player.playSound(sound);
        }
    }
}
