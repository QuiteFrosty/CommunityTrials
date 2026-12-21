package com.communitytrials.manager;

import com.communitytrials.data.SuggestionStorage;
import com.communitytrials.model.CommunityGoal;
import com.communitytrials.model.PluginSuggestion;
import com.communitytrials.model.SuggestionStatus;
import com.communitytrials.model.VoteState;
import com.communitytrials.util.DataWriter;
import com.communitytrials.util.MessageUtil;
import com.communitytrials.util.SoundManager;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class VoteManager implements GoalManager.GoalListener {

    private final Plugin plugin;
    private final SuggestionStorage storage;
    private final SoundManager sounds;
    private final List<PluginSuggestion> suggestions = new ArrayList<>();
    private VoteState state;
    private int nextId;

    private int maxNameLength;
    private int maxPendingPerPlayer;
    private boolean autoOpenOnSuccess;

    public VoteManager(Plugin plugin, File dataFolder, DataWriter writer, SoundManager sounds) {
        this.plugin = plugin;
        this.sounds = sounds;
        this.storage = new SuggestionStorage(dataFolder, writer, plugin.getLogger());
    }

    public void loadData() {
        suggestions.clear();
        suggestions.addAll(storage.loadSuggestions());
        state = storage.loadVoteState();
        nextId = storage.loadNextId();
        for (PluginSuggestion suggestion : suggestions) {
            nextId = Math.max(nextId, suggestion.getId() + 1);
        }
    }

    public void reloadSettings() {
        FileConfiguration config = plugin.getConfig();
        maxNameLength = Math.max(3, config.getInt("suggestions.max-name-length", 48));
        maxPendingPerPlayer = Math.max(0, config.getInt("suggestions.max-pending-per-player", 3));
        autoOpenOnSuccess = config.getBoolean("vote.auto-open-on-success", false);
    }

    public void save() {
        storage.save(suggestions, state, nextId);
    }

    public VoteState getState() {
        return state;
    }

    public List<PluginSuggestion> getAll() {
        return suggestions;
    }

    /** All suggestions ordered pending first, then approved, then denied (each oldest first). */
    public List<PluginSuggestion> getAllSorted() {
        List<PluginSuggestion> sorted = new ArrayList<>(suggestions);
        sorted.sort(Comparator.comparing(PluginSuggestion::getStatus).thenComparingInt(PluginSuggestion::getId));
        return sorted;
    }

    public List<PluginSuggestion> getPending() {
        return byStatus(SuggestionStatus.PENDING);
    }

    public List<PluginSuggestion> getApproved() {
        return byStatus(SuggestionStatus.APPROVED);
    }

    private List<PluginSuggestion> byStatus(SuggestionStatus status) {
        List<PluginSuggestion> list = new ArrayList<>();
        for (PluginSuggestion suggestion : suggestions) {
            if (suggestion.getStatus() == status) {
                list.add(suggestion);
            }
        }
        return list;
    }

    public Optional<PluginSuggestion> get(int id) {
        for (PluginSuggestion suggestion : suggestions) {
            if (suggestion.getId() == id) {
                return Optional.of(suggestion);
            }
        }
        return Optional.empty();
    }

    public enum SubmitStatus {
        SUCCESS,
        EMPTY,
        TOO_LONG,
        DUPLICATE,
        TOO_MANY_PENDING
    }

    public record SubmitResult(SubmitStatus status, String cleanedName, int limit) {
    }

    /**
     * Submits a suggestion from a player. Colour codes are stripped, the length is capped, and a
     * name that is already pending or approved (case-insensitive) is rejected.
     */
    public SubmitResult submit(UUID submitterUuid, String submitterName, String rawName) {
        String name = MessageUtil.stripColorCodes(rawName).trim().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            return new SubmitResult(SubmitStatus.EMPTY, name, 0);
        }
        if (name.length() > maxNameLength) {
            return new SubmitResult(SubmitStatus.TOO_LONG, name, maxNameLength);
        }
        int pendingByPlayer = 0;
        for (PluginSuggestion existing : suggestions) {
            if (existing.getStatus() == SuggestionStatus.DENIED) {
                continue;
            }
            if (existing.getName().equalsIgnoreCase(name)) {
                return new SubmitResult(SubmitStatus.DUPLICATE, name, 0);
            }
            if (existing.getStatus() == SuggestionStatus.PENDING && existing.getSubmitterUuid().equals(submitterUuid)) {
                pendingByPlayer++;
            }
        }
        if (maxPendingPerPlayer > 0 && pendingByPlayer >= maxPendingPerPlayer) {
            return new SubmitResult(SubmitStatus.TOO_MANY_PENDING, name, maxPendingPerPlayer);
        }
        suggestions.add(new PluginSuggestion(nextId++, submitterUuid, submitterName, name, SuggestionStatus.PENDING));
        save();
        return new SubmitResult(SubmitStatus.SUCCESS, name, 0);
    }

    public void approve(int id) {
        get(id).ifPresent(s -> {
            s.setStatus(SuggestionStatus.APPROVED);
            save();
        });
    }

    public void deny(int id) {
        get(id).ifPresent(s -> {
            s.setStatus(SuggestionStatus.DENIED);
            save();
        });
    }

    public boolean isVotingUnlocked() {
        return state.isUnlocked();
    }

    public boolean isVotingOpen() {
        return state.isOpen();
    }

    public enum StartResult {
        STARTED,
        LOCKED,
        ALREADY_OPEN,
        NO_OPTIONS
    }

    public StartResult startVote() {
        if (state.isOpen()) {
            return StartResult.ALREADY_OPEN;
        }
        if (!state.isUnlocked()) {
            return StartResult.LOCKED;
        }
        if (getApproved().isEmpty()) {
            return StartResult.NO_OPTIONS;
        }
        state.setOpen(true);
        state.getVotes().clear();
        save();
        MessageUtil.broadcast("&aPlugin voting is now open! Use &f/trials_vote &ato cast your vote.");
        sounds.playAll(SoundManager.Cue.VOTE_OPEN);
        return StartResult.STARTED;
    }

    public enum CastResult {
        SUCCESS,
        CLOSED,
        INVALID_OPTION
    }

    public CastResult castVote(UUID voter, int suggestionId) {
        if (!state.isOpen()) {
            return CastResult.CLOSED;
        }
        if (get(suggestionId).filter(s -> s.getStatus() == SuggestionStatus.APPROVED).isEmpty()) {
            return CastResult.INVALID_OPTION;
        }
        state.getVotes().put(voter, suggestionId);
        save();
        return CastResult.SUCCESS;
    }

    public enum EndStatus {
        NOT_OPEN,
        NO_VOTES,
        WINNER
    }

    /**
     * Result of ending a vote. For a tie, {@code tied} lists every option that shared the top
     * count and {@code winner} is the one chosen by the tie-break.
     */
    public record EndResult(EndStatus status, PluginSuggestion winner, long votes, List<PluginSuggestion> tied) {
        public boolean isTie() {
            return tied.size() > 1;
        }
    }

    /**
     * Closes voting and announces the outcome.
     * <ul>
     *   <li>NOT_OPEN: nothing happens.</li>
     *   <li>NO_VOTES: voting closes, but it stays unlocked so an admin can open it again.</li>
     *   <li>WINNER: the winner is announced and voting locks until the next successful goal.
     *       Ties are broken deterministically in favour of the option that was suggested first
     *       (lowest suggestion ID); the tie itself is announced.</li>
     * </ul>
     */
    public EndResult endVote() {
        if (!state.isOpen()) {
            return new EndResult(EndStatus.NOT_OPEN, null, 0, List.of());
        }
        state.setOpen(false);
        Map<Integer, Long> tally = tally();
        if (tally.isEmpty()) {
            save();
            MessageUtil.broadcast("&eVoting has closed, but no votes were cast. No plugin was chosen this time.");
            return new EndResult(EndStatus.NO_VOTES, null, 0, List.of());
        }
        long top = tally.values().stream().mapToLong(Long::longValue).max().orElse(0);
        List<PluginSuggestion> tied = tally.entrySet().stream()
                .filter(e -> e.getValue() == top)
                .map(e -> get(e.getKey()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparingInt(PluginSuggestion::getId))
                .collect(Collectors.toList());
        PluginSuggestion winner = tied.getFirst();
        state.setUnlocked(false);
        state.setLastWinnerName(winner.getName());
        save();
        if (tied.size() > 1) {
            String names = tied.stream().map(PluginSuggestion::getName).collect(Collectors.joining("&7, &f"));
            MessageUtil.broadcast("&eIt's a tie between &f" + names + " &ewith " + top + " vote" + (top == 1 ? "" : "s")
                    + " each! The earliest suggestion wins the tie-break.");
        }
        MessageUtil.broadcast("&6&lVOTE RESULT: &r&fThe community has chosen &b" + winner.getName()
                + " &f(" + top + " vote" + (top == 1 ? "" : "s") + ")!");
        sounds.playAll(SoundManager.Cue.VOTE_RESULT);
        return new EndResult(EndStatus.WINNER, winner, top, tied);
    }

    /** Counts votes for options that are still approved, highest first. */
    public Map<Integer, Long> tally() {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (Integer suggestionId : state.getVotes().values()) {
            if (get(suggestionId).filter(s -> s.getStatus() == SuggestionStatus.APPROVED).isPresent()) {
                counts.merge(suggestionId, 1L, Long::sum);
            }
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    /** Removes all approved/denied suggestions and votes for the next cycle (pending ones stay). */
    public void clearOptions() {
        suggestions.removeIf(s -> s.getStatus() != SuggestionStatus.PENDING);
        state.getVotes().clear();
        state.setOpen(false);
        save();
    }

    @Override
    public void onGoalSuccess(CommunityGoal goal) {
        state.setUnlocked(true);
        save();
        if (autoOpenOnSuccess) {
            StartResult result = startVote();
            if (result == StartResult.NO_OPTIONS) {
                plugin.getLogger().info("vote.auto-open-on-success is on, but there are no approved suggestions yet; "
                        + "an admin needs to approve some and start the vote.");
            }
        }
    }

    @Override
    public void onGoalFailure(CommunityGoal goal) {
    }
}
