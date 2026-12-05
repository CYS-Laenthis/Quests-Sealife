package com.leonardobishop.quests.common.player;

import com.leonardobishop.quests.common.logger.QuestsLogger;
import com.leonardobishop.quests.common.player.questprogressfile.QuestProgressFile;
import com.leonardobishop.quests.common.plugin.Quests;
import com.leonardobishop.quests.common.questcontroller.QuestController;
import com.leonardobishop.quests.common.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sealife : les joueurs portant la métadonnée "fake-player" sont ignorés
 * (aucun chargement, aucune sauvegarde => aucun fichier playerdata créé).
 */
public class QPlayerManager {

    public static final String FAKE_PLAYER_METADATA = "fake-player";

    private final Map<UUID, QPlayer> qPlayers = new ConcurrentHashMap<>();
    private final Quests plugin;
    private final StorageProvider storageProvider;
    private QuestController activeQuestController;

    public QPlayerManager(Quests plugin, StorageProvider storageProvider, QuestController activeQuestController) {
        this.plugin = plugin;
        this.storageProvider = storageProvider;
        this.activeQuestController = activeQuestController;
    }

    /**
     * Retourne true si le joueur en ligne correspondant porte la métadonnée "fake-player".
     */
    public static boolean isFakePlayer(UUID uuid) {
        if (uuid == null) return false;
        try {
            Player player = Bukkit.getPlayer(uuid);
            return player != null && player.hasMetadata(FAKE_PLAYER_METADATA);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public QPlayer getPlayer(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        QPlayer qPlayer = qPlayers.get(uuid);
        if (qPlayer == null) {
            plugin.getQuestsLogger().debug("QPlayer of " + uuid + " is null, but was requested:");
            if (plugin.getQuestsLogger().getServerLoggingLevel() == QuestsLogger.LoggingLevel.DEBUG) {
                Thread.dumpStack();
            }
        }
        return qPlayer;
    }

    public void removePlayer(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        if (isFakePlayer(uuid)) {
            dropPlayer(uuid);
            return;
        }
        plugin.getQuestsLogger().debug("Unloading and saving player " + uuid + ".");
        qPlayers.computeIfPresent(uuid, (mapUUID, qPlayer) -> {
            savePlayer(uuid);
            return null;
        });
    }

    public void savePlayer(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        QPlayer qPlayer = getPlayer(uuid);
        if (qPlayer == null) return;
        savePlayer(uuid, qPlayer.getQuestProgressFile());
    }

    public void savePlayer(UUID uuid, QuestProgressFile originalProgressFile) {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        Objects.requireNonNull(originalProgressFile, "originalProgressFile cannot be null");
        if (isFakePlayer(uuid)) return;

        QuestProgressFile clonedProgressFile = new QuestProgressFile(originalProgressFile);
        originalProgressFile.resetModified();
        plugin.getScheduler().doAsync(() -> save(uuid, clonedProgressFile));
    }

    public void savePlayerSync(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        QPlayer qPlayer = getPlayer(uuid);
        if (qPlayer == null) return;
        savePlayerSync(uuid, qPlayer.getQuestProgressFile());
    }

    public void savePlayerSync(UUID uuid, QuestProgressFile questProgressFile) {
        if (isFakePlayer(uuid)) return;
        save(uuid, questProgressFile);
    }

    private void save(UUID uuid, QuestProgressFile questProgressFile) {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        Objects.requireNonNull(questProgressFile, "questProgressFile cannot be null");

        plugin.getQuestsLogger().debug("Saving player " + uuid + ".");
        storageProvider.saveProgressFile(uuid, questProgressFile);
    }

    public void dropPlayer(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        plugin.getQuestsLogger().debug("Dropping player " + uuid + ".");
        qPlayers.remove(uuid);
    }

    public Collection<QPlayer> getQPlayers() {
        return Collections.unmodifiableCollection(qPlayers.values());
    }

    public void loadPlayer(UUID uuid) {
        if (isFakePlayer(uuid)) {
            plugin.getQuestsLogger().debug("Ignoring fake player " + uuid + ".");
            return;
        }
        plugin.getQuestsLogger().debug("Loading player " + uuid + ".");
        qPlayers.computeIfAbsent(uuid, s -> {
            QuestProgressFile questProgressFile = storageProvider.loadProgressFile(uuid);
            if (questProgressFile == null) return null;
            return new QPlayer(plugin, uuid, new QPlayerPreferences(null), questProgressFile, activeQuestController);
        });
    }

    public StorageProvider getStorageProvider() {
        return storageProvider;
    }

    public QuestController getActiveQuestController() {
        return activeQuestController;
    }

    public void setActiveQuestController(QuestController activeQuestController) {
        this.activeQuestController = activeQuestController;
        for (QPlayer qPlayer : qPlayers.values()) {
            qPlayer.setQuestController(activeQuestController);
        }
    }
}
