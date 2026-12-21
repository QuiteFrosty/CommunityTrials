package com.communitytrials.command;

import com.communitytrials.CommunityTrialsPlugin;
import com.communitytrials.manager.QuestManager;
import com.communitytrials.model.Quest;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** /trialsgrant &lt;questId&gt; &lt;player&gt; &lt;amount&gt; — works from the console too. */
public class TrialsGrantCommand implements TabExecutor {

    private final CommunityTrialsPlugin plugin;

    public TrialsGrantCommand(CommunityTrialsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (args.length != 3) {
            MessageUtil.send(sender, "&cUsage: /" + label + " <questId> <player> <amount>");
            return true;
        }
        Optional<Quest> quest = plugin.getQuestManager().get(args[0]);
        if (quest.isEmpty()) {
            MessageUtil.send(sender, "&cNo quest exists with ID '" + args[0] + "'.");
            return true;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            MessageUtil.send(sender, "&cAmount must be a whole number (negative values remove progress).");
            return true;
        }

        // Never trigger a blocking web lookup: only online players or players this server knows.
        Player online = Bukkit.getPlayerExact(args[1]);
        OfflinePlayer target = online != null ? online : Bukkit.getOfflinePlayerIfCached(args[1]);
        if (target == null || (online == null && !target.hasPlayedBefore())) {
            MessageUtil.send(sender, "&cNo player named '" + args[1] + "' has joined this server.");
            return true;
        }
        String targetName = target.getName() != null ? target.getName() : args[1];

        Optional<QuestManager.GrantResult> result = plugin.getQuestManager().grantProgress(quest.get().getId(), target.getUniqueId(), amount);
        if (online == null) {
            // Offline edit: write the file and don't keep the data cached.
            plugin.getPlayerDataManager().unloadIfOffline(target.getUniqueId());
        }
        if (result.isEmpty()) {
            MessageUtil.send(sender, "&cThat quest no longer exists.");
            return true;
        }
        QuestManager.GrantResult grant = result.get();
        MessageUtil.send(sender, "&aGranted " + amount + " progress on '" + quest.get().getId() + "' to " + targetName
                + " &7(now " + grant.progress() + "/" + grant.target() + (grant.completed() ? ", completed" : "") + ")");
        if (online != null && online != sender) {
            if (grant.newlyCompleted()) {
                MessageUtil.send(online, "&aQuest complete: &f" + quest.get().getName() + " &7- visit &f/sidequests &7to claim your reward!");
                plugin.getSoundManager().play(online, SoundManager.Cue.QUEST_COMPLETE);
            } else if (amount != 0) {
                MessageUtil.send(online, "&7An admin " + (amount > 0 ? "granted you " : "removed ") + Math.abs(amount)
                        + " progress on &f" + quest.get().getName() + " &7(" + grant.progress() + "/" + grant.target() + ").");
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String @NotNull [] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            for (Quest quest : plugin.getQuestManager().getAll()) {
                options.add(quest.getId());
            }
        } else if (args.length == 2) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!(sender instanceof Player self) || self.canSee(player)) {
                    options.add(player.getName());
                }
            }
        } else if (args.length == 3) {
            options.addAll(List.of("1", "10", "100"));
        }
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(prefix));
        return options;
    }
}
