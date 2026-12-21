package com.communitytrials.util;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes YAML data files off the main thread. YAML is serialised on the caller's (main) thread,
 * so the written snapshot is always consistent; only the disk I/O is asynchronous. Writes are
 * coalesced per file, performed atomically (temp file + move), and reads consult the queue so
 * a file that is still waiting to be written is never read stale.
 */
public final class DataWriter {

    private final Logger logger;
    private final Map<Path, String> pendingContent = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CommunityTrials-IO");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean closed;

    public DataWriter(Logger logger) {
        this.logger = logger;
    }

    public void write(File file, YamlConfiguration yaml) {
        Path path = file.toPath().toAbsolutePath();
        String content = yaml.saveToString();
        if (closed) {
            writeNow(path, content);
            return;
        }
        pendingContent.put(path, content);
        executor.execute(() -> {
            String latest = pendingContent.get(path);
            if (latest == null) {
                return;
            }
            writeNow(path, latest);
            pendingContent.remove(path, latest);
        });
    }

    /** Loads a YAML file, preferring content that is queued but not yet on disk. */
    public YamlConfiguration read(File file) {
        String queued = pendingContent.get(file.toPath().toAbsolutePath());
        if (queued == null) {
            return YamlConfiguration.loadConfiguration(file);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(queued);
        } catch (InvalidConfigurationException e) {
            logger.log(Level.WARNING, "Queued data for " + file.getName() + " was invalid; reading from disk", e);
            return YamlConfiguration.loadConfiguration(file);
        }
        return yaml;
    }

    private void writeNow(Path path, String content) {
        try {
            Files.createDirectories(path.getParent());
            Path temp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Failed to save " + path.getFileName(), e);
        }
    }

    /** Flushes all queued writes and switches to synchronous writing. Call from onDisable. */
    public void close() {
        closed = true;
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                logger.severe("Timed out waiting for data files to be written.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        // Anything still queued (e.g. after a timeout) is written synchronously now.
        for (Map.Entry<Path, String> entry : pendingContent.entrySet()) {
            writeNow(entry.getKey(), entry.getValue());
        }
        pendingContent.clear();
    }
}
