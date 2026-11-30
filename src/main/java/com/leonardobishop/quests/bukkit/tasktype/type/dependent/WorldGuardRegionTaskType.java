package com.leonardobishop.quests.bukkit.tasktype.type.dependent;

import com.leonardobishop.quests.bukkit.BukkitQuestsPlugin;
import com.leonardobishop.quests.bukkit.tasktype.BukkitTaskType;
import com.leonardobishop.quests.bukkit.util.TaskUtils;
import com.leonardobishop.quests.common.config.ConfigProblem;
import com.leonardobishop.quests.common.player.QPlayer;
import com.leonardobishop.quests.common.player.questprogressfile.QuestProgress;
import com.leonardobishop.quests.common.player.questprogressfile.TaskProgress;
import com.leonardobishop.quests.common.quest.Quest;
import com.leonardobishop.quests.common.quest.Task;
import com.sk89q.worldguard.bukkit.WGBukkit;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * Patch Sealife : tâche "worldguardregion" (WorldGuard 6).
 *
 * tasks:
 *   t1:
 *     type: "worldguardregion"
 *     region: "farmzone"          # ou regions: [farmzone, farmzone2]
 *     world: "world"              # optionnel
 *
 * Validée dès que le joueur entre dans la région (à pied ou par téléportation).
 */
public final class WorldGuardRegionTaskType extends BukkitTaskType {

    private final BukkitQuestsPlugin plugin;

    public WorldGuardRegionTaskType(BukkitQuestsPlugin plugin) {
        super("worldguardregion", "Sealife", "Entrer dans une région WorldGuard.");
        this.plugin = plugin;
    }

    @Override
    public List<ConfigProblem> validateConfig(String root, HashMap<String, Object> config) {
        ArrayList<ConfigProblem> problems = new ArrayList<>();
        Object region = config.get("region") != null ? config.get("region") : config.get("regions");
        TaskUtils.configValidateExists(root + ".region", region, problems, "region", getType());
        return problems;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        check(event.getPlayer(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() == null) return;
        check(event.getPlayer(), event.getTo());
    }

    private void check(Player player, Location to) {
        if (player.hasMetadata("NPC") || to.getWorld() == null) return;

        QPlayer qPlayer = this.plugin.getPlayerManager().getPlayer(player.getUniqueId());
        if (qPlayer == null) return;

        RegionManager regionManager = null;
        boolean regionManagerLoaded = false;

        for (Quest quest : getRegisteredQuests()) {
            if (!qPlayer.hasStartedQuest(quest)) continue;
            QuestProgress questProgress = qPlayer.getQuestProgressFile().getQuestProgress(quest);

            for (Task task : quest.getTasksOfType(getType())) {
                TaskProgress taskProgress = questProgress.getTaskProgress(task.getId());
                if (taskProgress.isCompleted()) continue;

                Object worldCfg = task.getConfigValue("world");
                if (worldCfg != null && !String.valueOf(worldCfg).equalsIgnoreCase(to.getWorld().getName())) continue;

                if (!regionManagerLoaded) {
                    regionManager = WGBukkit.getRegionManager(to.getWorld());
                    regionManagerLoaded = true;
                }
                if (regionManager == null) return;

                for (String id : regionIds(task)) {
                    ProtectedRegion region = regionManager.getRegion(id);
                    if (region != null && region.contains(to.getBlockX(), to.getBlockY(), to.getBlockZ())) {
                        taskProgress.setCompleted(true);
                        break;
                    }
                }
            }
        }
    }

    private static List<String> regionIds(Task task) {
        Object cfg = task.getConfigValue("region");
        if (cfg == null) cfg = task.getConfigValue("regions");
        if (cfg == null) return Collections.emptyList();
        List<String> ids = new ArrayList<>();
        if (cfg instanceof List) {
            for (Object o : (List<?>) cfg) ids.add(String.valueOf(o));
        } else {
            ids.add(String.valueOf(cfg));
        }
        return ids;
    }
}
