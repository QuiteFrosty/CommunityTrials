package com.communitytrials.command;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/** Reloads config.yml. In-memory game state (goal progress, quests, votes) is kept and saved. */
public class TrialsReloadCommand implements CommandExecutor {

    private final CommunityTrialsPlugin plugin;

    public TrialsReloadCommand(CommunityTrialsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        plugin.reloadSettings();
        plugin.saveAllData();
        MessageUtil.send(sender, "&aCommunityTrials configuration reloaded.");
        return true;
    }
}
