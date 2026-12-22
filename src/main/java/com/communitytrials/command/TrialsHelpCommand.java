package com.communitytrials.command;

import com.communitytrials.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public class TrialsHelpCommand implements CommandExecutor {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        MessageUtil.sendRaw(sender, "&8&m----------&r &bCommunity Trials &8&m----------");
        MessageUtil.sendRaw(sender, "&7Work together to reach the community goal before the deadline.");
        MessageUtil.sendRaw(sender, "&7Succeed and you unlock a vote on the next plugin, and the world border grows!");
        MessageUtil.sendRaw(sender, "&f/trials &7- open the Community Trials hub");
        MessageUtil.sendRaw(sender, "&f/sidequests &7- browse and claim side quests");
        MessageUtil.sendRaw(sender, "&f/suggestplugin <name> &7- suggest a plugin for the next vote");
        MessageUtil.sendRaw(sender, "&f/trials_vote &7- vote for the next plugin (once voting opens)");
        MessageUtil.sendRaw(sender, "&f/trialshelp &7- show this page");
        if (sender.hasPermission("communitytrials.admin")) {
            MessageUtil.sendRaw(sender, "&8&m----------&r &cAdmin&r &8&m----------");
            MessageUtil.sendRaw(sender, "&f/trialsadmin &7- open the admin panel");
            MessageUtil.sendRaw(sender, "&f/trialsgrant <questId> <player> <amount> &7- grant quest progress");
            MessageUtil.sendRaw(sender, "&f/trialsreload &7- reload config.yml");
        }
        MessageUtil.sendRaw(sender, "&8&m--------------------------------------");
        return true;
    }
}
