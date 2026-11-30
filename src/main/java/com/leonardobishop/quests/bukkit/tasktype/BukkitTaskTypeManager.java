package com.leonardobishop.quests.bukkit.tasktype;

import com.leonardobishop.quests.bukkit.BukkitQuestsPlugin;
import com.leonardobishop.quests.common.tasktype.TaskType;
import com.leonardobishop.quests.common.tasktype.TaskTypeManager;
import org.bukkit.Bukkit;

import java.util.List;

/**
 * Patch Sealife : enregistre les types de tâches ajoutés (worldguardregion)
 * juste avant la fermeture des enregistrements.
 */
public class BukkitTaskTypeManager extends TaskTypeManager {

    private final BukkitQuestsPlugin plugin;

    public BukkitTaskTypeManager(BukkitQuestsPlugin plugin) {
        this.plugin = plugin;
    }

    public BukkitTaskTypeManager(BukkitQuestsPlugin plugin, List<String> exclusions) {
        super(exclusions);
        this.plugin = plugin;
    }

    @Override
    public boolean registerTaskType(TaskType taskType) {
        if (!(taskType instanceof BukkitTaskType)) {
            throw new RuntimeException("BukkitTaskTypeManager implementation can only accept instances of BukkitTaskType!");
        }
        BukkitTaskType bukkitTaskType = (BukkitTaskType) taskType;
        if (super.registerTaskType(taskType)) {
            this.plugin.getServer().getPluginManager().registerEvents(bukkitTaskType, this.plugin);
            return true;
        }
        return false;
    }

    @Override
    public void closeRegistrations() {
        if (areRegistrationsAccepted() && Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
            for (String name : new String[] { "WorldGuardRegionTaskType", "MobkillingRegionTaskType" }) {
                try {
                    Class<?> c = Class.forName("com.leonardobishop.quests.bukkit.tasktype.type.dependent." + name);
                    registerTaskType((TaskType) c.getConstructor(BukkitQuestsPlugin.class).newInstance(this.plugin));
                } catch (Throwable t) {
                    this.plugin.getLogger().warning("[Sealife] Impossible d'activer la tâche " + name + " : " + t);
                }
            }
        }
        super.closeRegistrations();
    }
}
