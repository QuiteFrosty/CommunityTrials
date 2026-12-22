package com.communitytrials.data;

import com.communitytrials.model.CommunityGoal;
import com.communitytrials.model.GoalType;
import com.communitytrials.model.PunishmentConfig;
import com.communitytrials.util.DataWriter;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class GoalStorage {

    private final File file;
    private final DataWriter writer;

    public GoalStorage(File dataFolder, DataWriter writer) {
        this.file = new File(dataFolder, "goal.yml");
        this.writer = writer;
    }

    public CommunityGoal loadGoal() {
        YamlConfiguration yaml = writer.read(file);
        CommunityGoal goal = new CommunityGoal();
        goal.setName(yaml.getString("goal.name", goal.getName()));
        goal.setType(GoalType.fromString(yaml.getString("goal.type"), GoalType.MINE));
        goal.setTarget(Math.max(1, yaml.getInt("goal.target", goal.getTarget())));
        goal.setCurrent(Math.max(0, yaml.getInt("goal.current", 0)));
        goal.setDeadline(yaml.getLong("goal.deadline", 0L));
        goal.setActive(yaml.getBoolean("goal.active", false));
        goal.setLastMilestoneAnnounced(yaml.getInt("goal.last-milestone", 0));
        goal.setCycle(yaml.getInt("goal.cycle", 0));
        goal.setDeadlineExplicit(yaml.getBoolean("goal.deadline-explicit", false));
        return goal;
    }

    public PunishmentConfig loadPunishment(String defaultMessage, String defaultCommand) {
        YamlConfiguration yaml = writer.read(file);
        return new PunishmentConfig(defaultMessage, defaultCommand,
                yaml.getString("punishment-override.message", null),
                yaml.getString("punishment-override.command", null));
    }

    public void save(CommunityGoal goal, PunishmentConfig punishment) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(java.util.List.of(
                "CommunityTrials community goal state. Edit via /trialsadmin rather than by hand.",
                "punishment-override values were set in-game and take priority over config.yml."));
        yaml.set("goal.name", goal.getName());
        yaml.set("goal.type", goal.getType().name());
        yaml.set("goal.target", goal.getTarget());
        yaml.set("goal.current", goal.getCurrent());
        yaml.set("goal.deadline", goal.getDeadline());
        yaml.set("goal.active", goal.isActive());
        yaml.set("goal.last-milestone", goal.getLastMilestoneAnnounced());
        yaml.set("goal.cycle", goal.getCycle());
        yaml.set("goal.deadline-explicit", goal.isDeadlineExplicit());
        yaml.set("punishment-override.message", punishment.getMessageOverride());
        yaml.set("punishment-override.command", punishment.getCommandOverride());
        writer.write(file, yaml);
    }
}
