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
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * Patch Sealife : tâche "mobkillingregion" — tuer des mobs DANS une région WorldGuard.
 *
 * tasks:
 *   t1:
 *     type: "mobkillingregion"
 *     mob: IRON_GOLEM             # ou mobs: [IRON_GOLEM, CREEPER]
 *     region: "dimension"         # ou regions: [a, b]
 *     amount: 500
 */
public final class MobkillingRegionTaskType extends BukkitTaskType {

    private final BukkitQuestsPlugin plugin;

    public MobkillingRegionTaskType(BukkitQuestsPlugin plugin) {
        super("mobkillingregion", "Sealife", "Tuer des mobs dans une région WorldGuard.");
        this.plugin = plugin;
    }

    @Override
    public List<ConfigProblem> validateConfig(String root, HashMap<String, Object> config) {
        ArrayList<ConfigProblem> problems = new ArrayList<>();
        Object mob = config.get("mob") != null ? config.get("mob") : config.get("mobs");
        Object region = config.get("region") != null ? config.get("region") : config.get("regions");
        TaskUtils.configValidateExists(root + ".mob", mob, problems, "mob", getType());
        TaskUtils.configValidateExists(root + ".region", region, problems, "region", getType());
        if (TaskUtils.configValidateExists(root + ".amount", config.get("amount"), problems, "amount", getType())) {
            TaskUtils.configValidateInt(root + ".amount", config.get("amount"), problems, false, true, "amount");
        }
        return problems;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMobKill(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity == null || entity instanceof Player) return;
        Player killer = entity.getKiller();
        if (killer == null || killer.hasMetadata("NPC")) return;

        QPlayer qPlayer = this.plugin.getPlayerManager().getPlayer(killer.getUniqueId());
        if (qPlayer == null) return;

        Location loc = entity.getLocation();
        RegionManager regionManager = null;
        boolean regionManagerLoaded = false;

        for (Quest quest : getRegisteredQuests()) {
            if (!qPlayer.hasStartedQuest(quest)) continue;
            QuestProgress questProgress = qPlayer.getQuestProgressFile().getQuestProgress(quest);

            for (Task task : quest.getTasksOfType(getType())) {
                TaskProgress taskProgress = questProgress.getTaskProgress(task.getId());
                if (taskProgress.isCompleted()) continue;

                boolean validMob = false;
                for (String m : list(task, "mob", "mobs")) {
                    if (entity.getType().name().equalsIgnoreCase(m.trim())) {
                        validMob = true;
                        break;
                    }
                }
                if (!validMob) continue;

                if (!regionManagerLoaded) {
                    regionManager = WGBukkit.getRegionManager(loc.getWorld());
                    regionManagerLoaded = true;
                }
                if (regionManager == null) return;

                boolean inRegion = false;
                for (String id : list(task, "region", "regions")) {
                    ProtectedRegion region = regionManager.getRegion(id);
                    if (region == null) region = regionManager.getRegion(id.toLowerCase());
                    if (region != null && region.contains(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ())) {
                        inRegion = true;
                        break;
                    }
                }
                if (!inRegion) continue;

                int needed = (Integer) task.getConfigValue("amount");
                int progress = taskProgress.getProgress() == null ? 0 : (Integer) taskProgress.getProgress();
                taskProgress.setProgress(progress + 1);
                if (progress + 1 >= needed) {
                    taskProgress.setCompleted(true);
                }
            }
        }
    }

    private static List<String> list(Task task, String single, String plural) {
        Object cfg = task.getConfigValue(single);
        if (cfg == null) cfg = task.getConfigValue(plural);
        if (cfg == null) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        if (cfg instanceof List) {
            for (Object o : (List<?>) cfg) out.add(String.valueOf(o));
        } else {
            out.add(String.valueOf(cfg));
        }
        return out;
    }
}
