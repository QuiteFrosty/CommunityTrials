package com.communitytrials.command;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.VoteManager;
import com.communitytrials.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SuggestPluginCommand implements CommandExecutor {

    private final CommunityTrialsPlugin plugin;

    public SuggestPluginCommand(CommunityTrialsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "&cThis command can only be used in-game.");
            return true;
        }
        if (args.length > 0) {
            submit(player, String.join(" ", args));
            return true;
        }
        MessageUtil.send(player, "&eType the plugin name you'd like to suggest in chat &7(type &fcancel &7to abort)");
        plugin.getChatInputManager().await(player, input -> submit(player, input), null);
        return true;
    }

    private void submit(Player player, String name) {
        VoteManager.SubmitResult result = plugin.getVoteManager().submit(player.getUniqueId(), player.getName(), name);
        switch (result.status()) {
            case SUCCESS -> MessageUtil.send(player, "&aThanks! Your suggestion &f\"" + result.cleanedName()
                    + "\" &ahas been submitted for admin review.");
            case EMPTY -> MessageUtil.send(player, "&cPlease enter a plugin name.");
            case TOO_LONG -> MessageUtil.send(player, "&cThat name is too long (max " + result.limit() + " characters).");
            case DUPLICATE -> MessageUtil.send(player, "&e\"" + result.cleanedName() + "\" has already been suggested.");
            case TOO_MANY_PENDING -> MessageUtil.send(player, "&cYou already have " + result.limit()
                    + " suggestions waiting for review. Please wait for an admin to look at them.");
        }
    }
}
