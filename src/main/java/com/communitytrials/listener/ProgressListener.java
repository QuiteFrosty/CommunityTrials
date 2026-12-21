package com.communitytrials.listener;

import com.communitytrials.manager.GoalManager;
import com.communitytrials.manager.QuestManager;
import com.communitytrials.model.GoalType;
import com.communitytrials.model.QuestType;
import com.communitytrials.tracking.PlacedBlockTracker;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;

/** Feeds gameplay events into the community goal and side quests. */
public class ProgressListener implements Listener {

    private final Plugin plugin;
    private final GoalManager goalManager;
    private final QuestManager questManager;
    private final PlacedBlockTracker placedBlocks;
    private boolean ignorePlacedBlocks = true;
    private boolean ignoreCreative = true;

    public ProgressListener(Plugin plugin, GoalManager goalManager, QuestManager questManager, PlacedBlockTracker placedBlocks) {
        this.plugin = plugin;
        this.goalManager = goalManager;
        this.questManager = questManager;
        this.placedBlocks = placedBlocks;
    }

    public void reloadSettings(FileConfiguration config) {
        ignorePlacedBlocks = config.getBoolean("goal.ignore-player-placed-blocks", true);
        ignoreCreative = config.getBoolean("goal.ignore-creative-mode", true);
        placedBlocks.setEnabled(ignorePlacedBlocks);
    }

    private boolean excluded(Player player) {
        if (!ignoreCreative) {
            return false;
        }
        GameMode mode = player.getGameMode();
        return mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        boolean placed = false;
        if (ignorePlacedBlocks) {
            placed = placedBlocks.isPlaced(block);
            if (placed) {
                placedBlocks.unmark(block);
            }
        }
        Player player = event.getPlayer();
        if (placed || excluded(player)) {
            return;
        }
        track(GoalType.MINE, QuestType.MINE, player, block.getType().getKey(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();
        if (killer == null || entity.getType() == EntityType.ARMOR_STAND || excluded(killer)) {
            return;
        }
        track(GoalType.KILL, QuestType.KILL, killer, entity.getType().getKey(), 1);
    }

    /**
     * A shift-click craft fires a single event no matter how many items it produces, so for
     * shift-clicks the result count in the player's inventory is compared one tick later.
     * Other clicks craft exactly one recipe result, provided the result can actually go
     * somewhere (cursor / hotbar / off-hand slot).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || excluded(player)) {
            return;
        }
        ItemStack result = event.getInventory().getResult();
        if (result == null || result.getType().isAir()) {
            return;
        }
        Material type = result.getType();
        NamespacedKey subject = type.getKey();
        int crafted;
        switch (event.getClick()) {
            case SHIFT_LEFT, SHIFT_RIGHT -> {
                int before = count(player.getInventory(), type);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    int gained = count(player.getInventory(), type) - before;
                    if (gained > 0) {
                        track(GoalType.CRAFT, QuestType.CRAFT, player, subject, gained);
                    }
                });
                return;
            }
            case LEFT, RIGHT -> {
                ItemStack cursor = event.getCursor();
                boolean fits = cursor.getType().isAir()
                        || (cursor.isSimilar(result) && cursor.getAmount() + result.getAmount() <= cursor.getMaxStackSize());
                crafted = fits ? result.getAmount() : 0;
            }
            case NUMBER_KEY -> {
                int hotbar = event.getHotbarButton();
                ItemStack target = hotbar >= 0 ? player.getInventory().getItem(hotbar) : null;
                crafted = target == null || target.getType().isAir() ? result.getAmount() : 0;
            }
            case SWAP_OFFHAND -> {
                ItemStack offHand = player.getInventory().getItemInOffHand();
                crafted = offHand.getType().isAir() ? result.getAmount() : 0;
            }
            case DROP, CONTROL_DROP -> crafted = event.getCursor().getType().isAir() ? result.getAmount() : 0;
            default -> crafted = 0;
        }
        if (crafted > 0) {
            track(GoalType.CRAFT, QuestType.CRAFT, player, subject, crafted);
        }
    }

    private static int count(PlayerInventory inventory, Material type) {
        int total = 0;
        for (ItemStack stack : inventory.getStorageContents()) {
            if (stack != null && stack.getType() == type) {
                total += stack.getAmount();
            }
        }
        ItemStack offHand = inventory.getItemInOffHand();
        if (offHand.getType() == type) {
            total += offHand.getAmount();
        }
        return total;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || excluded(event.getPlayer())) {
            return;
        }
        NamespacedKey subject = event.getCaught() instanceof Item item
                ? item.getItemStack().getType().getKey()
                : Material.COD.getKey();
        track(GoalType.FISH, QuestType.FISH, event.getPlayer(), subject, 1);
    }

    private void track(GoalType goalType, QuestType questType, Player player, NamespacedKey subject, int amount) {
        goalManager.addProgress(goalType, player.getUniqueId(), amount);
        questManager.addProgress(questType, player, subject, amount);
    }
}
