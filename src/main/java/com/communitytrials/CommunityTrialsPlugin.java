package com.communitytrials;

import com.communitytrials.command.SideQuestsCommand;
import com.communitytrials.command.SuggestPluginCommand;
import com.communitytrials.command.TrialsAdminCommand;
import com.communitytrials.command.TrialsCommand;
import com.communitytrials.command.TrialsGrantCommand;
import com.communitytrials.command.TrialsHelpCommand;
import com.communitytrials.command.TrialsReloadCommand;
import com.communitytrials.command.TrialsVoteCommand;
import com.communitytrials.gui.Menu;
import com.communitytrials.gui.MenuListener;
import com.communitytrials.listener.ChatInputListener;
import com.communitytrials.listener.PlayerDataListener;
import com.communitytrials.listener.ProgressListener;
import com.communitytrials.manager.GoalManager;
import com.communitytrials.manager.PlayerDataManager;
import com.communitytrials.manager.QuestManager;
import com.communitytrials.manager.VoteManager;
import com.communitytrials.manager.WorldBorderManager;
import com.communitytrials.tracking.PlacedBlockTracker;
import com.communitytrials.util.ChatInputManager;
import com.communitytrials.util.DataWriter;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.SoundManager;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;

public class CommunityTrialsPlugin extends JavaPlugin {

    private DataWriter dataWriter;
    private SoundManager soundManager;
    private ChatInputManager chatInputManager;
    private PlayerDataManager playerDataManager;
    private GoalManager goalManager;
    private QuestManager questManager;
    private VoteManager voteManager;
    private WorldBorderManager worldBorderManager;
    private PlacedBlockTracker placedBlockTracker;
    private ProgressListener progressListener;
    private BukkitTask autosaveTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        File dataFolder = new File(getDataFolder(), "data");
        dataWriter = new DataWriter(getLogger());
        soundManager = new SoundManager(getLogger());
        chatInputManager = new ChatInputManager(this);
        playerDataManager = new PlayerDataManager(dataFolder, dataWriter);
        goalManager = new GoalManager(this, dataFolder, dataWriter, playerDataManager, soundManager);
        questManager = new QuestManager(dataFolder, dataWriter, getLogger(), playerDataManager, soundManager);
        voteManager = new VoteManager(this, dataFolder, dataWriter, soundManager);
        worldBorderManager = new WorldBorderManager(this, dataFolder, dataWriter, soundManager);
        placedBlockTracker = new PlacedBlockTracker(this);
        progressListener = new ProgressListener(this, goalManager, questManager, placedBlockTracker);

        goalManager.loadData();
        questManager.loadData();
        voteManager.loadData();
        worldBorderManager.loadData();
        reloadSettings();
        // Make sure every data file exists from the first start on.
        saveAllData();

        goalManager.addListener(voteManager);
        goalManager.addListener(worldBorderManager);

        var pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(progressListener, this);
        pluginManager.registerEvents(placedBlockTracker, this);
        pluginManager.registerEvents(new PlayerDataListener(playerDataManager, chatInputManager), this);
        pluginManager.registerEvents(new ChatInputListener(chatInputManager), this);
        pluginManager.registerEvents(new MenuListener(this), this);

        registerCommand("trials", new TrialsCommand(this));
        registerCommand("sidequests", new SideQuestsCommand(this));
        registerCommand("suggestplugin", new SuggestPluginCommand(this));
        registerCommand("trialshelp", new TrialsHelpCommand());
        registerCommand("trials_vote", new TrialsVoteCommand(this));
        registerCommand("trialsadmin", new TrialsAdminCommand(this));
        registerCommand("trialsgrant", new TrialsGrantCommand(this));
        registerCommand("trialsreload", new TrialsReloadCommand(this));

        // Players already online (e.g. after a plugin reload) get their data loaded now.
        for (Player player : getServer().getOnlinePlayers()) {
            playerDataManager.get(player.getUniqueId());
        }

        worldBorderManager.startScheduler();
        getServer().getScheduler().runTaskTimer(this, goalManager::checkDeadline, 20L * 30L, 20L * 60L);

        getLogger().info("CommunityTrials enabled.");
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Command '" + name + "' is missing from plugin.yml");
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter completer) {
            command.setTabCompleter(completer);
        }
    }

    @Override
    public void onDisable() {
        // Close plugin menus so nobody keeps an inventory whose handlers no longer exist.
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) {
                player.closeInventory();
            }
        }
        if (chatInputManager != null) {
            chatInputManager.cancelAll();
        }
        if (worldBorderManager != null) {
            worldBorderManager.stopScheduler();
        }
        if (dataWriter != null) {
            if (goalManager != null && questManager != null && voteManager != null && worldBorderManager != null) {
                saveAllData();
            }
            dataWriter.close();
        }
        getLogger().info("CommunityTrials disabled; all data saved.");
    }

    /** Re-reads config.yml. Game state in memory is untouched. */
    public void reloadSettings() {
        reloadConfig();
        MessageUtil.setPrefix(getConfig().getString("messages.prefix", "&8[&bTrials&8] &r"));
        soundManager.load(getConfig());
        chatInputManager.setTimeoutSeconds(getConfig().getInt("chat-input.timeout-seconds", 60));
        goalManager.reloadSettings();
        voteManager.reloadSettings();
        worldBorderManager.reloadSettings();
        progressListener.reloadSettings(getConfig());
        scheduleAutosave();
    }

    private void scheduleAutosave() {
        if (autosaveTask != null) {
            autosaveTask.cancel();
        }
        long minutes = Math.max(1, getConfig().getLong("storage.autosave-minutes", 5));
        long period = 20L * 60L * minutes;
        autosaveTask = getServer().getScheduler().runTaskTimer(this, () -> {
            goalManager.saveIfDirty();
            playerDataManager.saveDirty();
        }, period, period);
    }

    /** Writes every data file (used on enable, reload and disable). */
    public void saveAllData() {
        goalManager.saveNow();
        questManager.save();
        voteManager.save();
        worldBorderManager.save();
        playerDataManager.saveAll();
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public GoalManager getGoalManager() {
        return goalManager;
    }

    public QuestManager getQuestManager() {
        return questManager;
    }

    public VoteManager getVoteManager() {
        return voteManager;
    }

    public WorldBorderManager getWorldBorderManager() {
        return worldBorderManager;
    }

    public ChatInputManager getChatInputManager() {
        return chatInputManager;
    }

    public SoundManager getSoundManager() {
        return soundManager;
    }
}
