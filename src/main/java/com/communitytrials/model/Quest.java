package com.communitytrials.model;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

public class Quest {

    private final String id;
    private final long created;
    private String name;
    private String description;
    private QuestType type;
    private int target;
    private ItemStack reward;
    private boolean active;
    /** Optional block/item/entity filter; null means "any". */
    private NamespacedKey filter;

    public Quest(String id, long created, String name, String description, QuestType type, int target,
                 ItemStack reward, boolean active, NamespacedKey filter) {
        this.id = id;
        this.created = created;
        this.name = name;
        this.description = description;
        this.type = type;
        this.target = target;
        this.reward = reward;
        this.active = active;
        this.filter = filter;
    }

    public String getId() {
        return id;
    }

    public long getCreated() {
        return created;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public QuestType getType() {
        return type;
    }

    public void setType(QuestType type) {
        this.type = type;
    }

    public int getTarget() {
        return target;
    }

    public void setTarget(int target) {
        this.target = target;
    }

    public ItemStack getReward() {
        return reward;
    }

    public void setReward(ItemStack reward) {
        this.reward = reward;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public NamespacedKey getFilter() {
        return filter;
    }

    public void setFilter(NamespacedKey filter) {
        this.filter = filter;
    }

    public boolean matches(NamespacedKey subject) {
        return filter == null || filter.equals(subject);
    }

    public String describeFilter() {
        if (type == QuestType.MANUAL) {
            return "n/a";
        }
        return filter == null ? "any" : (filter.getNamespace().equals(NamespacedKey.MINECRAFT) ? filter.getKey() : filter.toString());
    }
}
