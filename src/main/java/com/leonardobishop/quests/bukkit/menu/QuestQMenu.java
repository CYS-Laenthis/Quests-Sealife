package com.leonardobishop.quests.bukkit.menu;

import com.leonardobishop.quests.bukkit.BukkitQuestsPlugin;
import com.leonardobishop.quests.bukkit.config.BukkitQuestsConfig;
import com.leonardobishop.quests.bukkit.hook.itemgetter.ItemGetter;
import com.leonardobishop.quests.bukkit.menu.element.CustomMenuElement;
import com.leonardobishop.quests.bukkit.menu.element.MenuElement;
import com.leonardobishop.quests.bukkit.menu.element.QuestMenuElement;
import com.leonardobishop.quests.bukkit.menu.element.SpacerMenuElement;
import com.leonardobishop.quests.bukkit.util.MenuUtils;
import com.leonardobishop.quests.bukkit.util.chat.Chat;
import com.leonardobishop.quests.common.enums.QuestStartResult;
import com.leonardobishop.quests.common.player.QPlayer;
import com.leonardobishop.quests.common.player.questprogressfile.QuestProgress;
import com.leonardobishop.quests.common.quest.Quest;
import org.apache.commons.lang.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu d'une catégorie de quêtes.
 *
 * Patch Sealife :
 *  - bouton retour configurable (gui.category-back-button) affiché quand la catégorie
 *    est ouverte par commande (/quests c <catégorie>), ex. depuis DeluxeMenus.
 *    Supporte les têtes HeadDatabase (type: "hdb-<id>") et exécute des commandes.
 *  - correction : les custom-elements avec "display" n'étaient jamais ajoutés au menu.
 */
public class QuestQMenu implements QMenu {

    private static final String BACK_PATH = "gui.category-back-button";

    private final BukkitQuestsPlugin plugin;
    private final BukkitQuestsConfig config;
    private final HashMap<Integer, MenuElement> menuElements = new HashMap<>();
    private final CategoryQMenu superMenu;
    private final String categoryName;
    private final int pageSize = 45;
    private final QPlayer owner;
    private final ClickType startClickType;
    private final ClickType trackClickType;
    private final ClickType cancelClickType;
    private int maxElement = 0;
    private int backButtonLocation = -1;
    private int customBackLocation = -1;
    private int pagePrevLocation = -1;
    private int pageNextLocation = -1;
    private int currentPage = -1;
    private boolean backButtonEnabled = true;

    public QuestQMenu(BukkitQuestsPlugin plugin, QPlayer owner, String categoryName, CategoryQMenu superMenu) {
        this.plugin = plugin;
        this.config = (BukkitQuestsConfig) plugin.getQuestsConfig();
        this.owner = owner;
        this.categoryName = categoryName;
        this.superMenu = superMenu;

        this.startClickType = MenuUtils.getClickType(this.config, "options.gui-actions.start-quest", "LEFT");
        this.trackClickType = MenuUtils.getClickType(this.config, "options.gui-actions.track-quest", "MIDDLE");
        this.cancelClickType = MenuUtils.getClickType(this.config, "options.gui-actions.cancel-quest", "RIGHT");
    }

    public void populate(List<Quest> quests) {
        String path;
        if (this.config.getBoolean("options.categories-enabled")) {
            path = "custom-elements.c:" + this.categoryName;
        } else {
            path = "custom-elements.quests";
        }
        if (this.plugin.getConfig().isConfigurationSection(path)) {
            for (String s : this.plugin.getConfig().getConfigurationSection(path).getKeys(false)) {
                if (!NumberUtils.isNumber(s)) continue;
                int j = Integer.parseInt(s);
                int repeat = this.plugin.getConfig().getInt(path + "." + s + ".repeat");
                MenuElement element;
                if (this.plugin.getConfig().contains(path + "." + s + ".display")) {
                    ItemStack is = this.plugin.getConfiguredItemStack(path + "." + s + ".display",
                            (ConfigurationSection) this.plugin.getConfig(), new ItemGetter.Filter[0]);
                    List<String> commands = this.plugin.getConfig().getStringList(path + "." + s + ".commands");
                    element = new CustomMenuElement(this.plugin, this.owner.getPlayerUUID(), is, commands);
                } else if (this.plugin.getConfig().getBoolean(path + "." + s + ".spacer", false)) {
                    element = new SpacerMenuElement();
                } else {
                    continue;
                }
                for (int i = 0; i <= repeat; i++) {
                    this.menuElements.put(j + i, element);
                }
            }
        }

        Collections.sort(quests);
        int slot = 0;
        for (Quest quest : quests) {
            while (this.menuElements.containsKey(slot)) slot++;
            if (this.config.getBoolean("options.gui-hide-locked")) {
                QuestProgress questProgress = this.owner.getQuestProgressFile().getQuestProgress(quest);
                long cooldown = this.owner.getQuestProgressFile().getCooldownFor(quest);
                if (!this.owner.getQuestProgressFile().hasMetRequirements(quest)
                        || (!quest.isRepeatable() && questProgress.isCompletedBefore()) || cooldown > 0L) {
                    continue;
                }
            }
            if (this.config.getBoolean("options.gui-hide-quests-nopermission") && quest.isPermissionRequired()
                    && !Bukkit.getPlayer(this.owner.getPlayerUUID()).hasPermission("quests.quest." + quest.getId())) {
                continue;
            }
            this.menuElements.put(slot, new QuestMenuElement(this.plugin, this.owner, quest));
            slot++;
        }

        for (Integer integer : this.menuElements.keySet()) {
            if (integer + 1 > this.maxElement) this.maxElement = integer + 1;
        }
    }

    public QPlayer getOwner() {
        return this.owner;
    }

    public String getCategoryName() {
        return this.categoryName;
    }

    public int getPagePrevLocation() {
        return this.pagePrevLocation;
    }

    public int getPageNextLocation() {
        return this.pageNextLocation;
    }

    public int getCurrentPage() {
        return this.currentPage;
    }

    public int getPageSize() {
        return 45;
    }

    /** Bouton retour custom actif : catégorie ouverte par commande + activé dans la config. */
    private boolean isCustomBackActive() {
        return !this.backButtonEnabled && this.plugin.getConfig().getBoolean(BACK_PATH + ".enabled", false);
    }

    /** Colonne (0-8) du bouton retour custom dans la dernière ligne. */
    private int customBackColumn() {
        int slot = this.plugin.getConfig().getInt(BACK_PATH + ".slot", 45);
        if (slot >= 45 && slot <= 53) return slot - 45;
        if (slot >= 0 && slot <= 8) return slot;
        return 0;
    }

    private ItemStack customBackItem() {
        // Pas de cache : les têtes HeadDatabase ne sont prêtes qu'après le chargement d'HDB.
        ItemStack is = this.plugin.getConfiguredItemStack(BACK_PATH, (ConfigurationSection) this.plugin.getConfig(), new ItemGetter.Filter[0]);
        return MenuUtils.applyPlaceholders(this.plugin, this.owner.getPlayerUUID(), is);
    }

    public Inventory toInventory(int page) {
        this.currentPage = page;
        int pageMin = 45 * (page - 1);
        int pageMax = 45 * page;
        String title = Chat.color(this.config.getString("options.guinames.quests-menu"));

        ItemStack back = this.config.getItem("gui.back-button");
        boolean customBack = isCustomBackActive();
        this.customBackLocation = -1;

        Inventory inventory = Bukkit.createInventory(null, 54, title);

        int highestOnPage = 0;
        for (int pointer = pageMin; pointer < pageMax; pointer++) {
            if (this.menuElements.containsKey(pointer)) {
                inventory.setItem(pointer - (page - 1) * 45, this.menuElements.get(pointer).asItemStack());
                if (pointer + 1 > highestOnPage) highestOnPage = pointer + 1;
            }
        }
        this.pageNextLocation = -1;
        this.pagePrevLocation = -1;

        Map<String, String> pageplaceholders = new HashMap<>();
        pageplaceholders.put("{prevpage}", String.valueOf(page - 1));
        pageplaceholders.put("{nextpage}", String.valueOf(page + 1));
        pageplaceholders.put("{page}", String.valueOf(page));
        ItemStack pageIs = MenuUtils.applyPlaceholders(this.plugin, this.owner.getPlayerUUID(), this.config.getItem("gui.page-desc"), pageplaceholders);
        pageIs.setAmount(Math.min(page, 64));
        ItemStack pagePrevIs = MenuUtils.applyPlaceholders(this.plugin, this.owner.getPlayerUUID(), this.config.getItem("gui.page-prev"), pageplaceholders);
        ItemStack pageNextIs = MenuUtils.applyPlaceholders(this.plugin, this.owner.getPlayerUUID(), this.config.getItem("gui.page-next"), pageplaceholders);

        if (this.config.getBoolean("options.categories-enabled") && this.backButtonEnabled) {
            inventory.setItem(45, back);
            this.backButtonLocation = 45;
        }
        if (this.maxElement > 45) {
            inventory.setItem(49, pageIs);
            if (page != 1) {
                inventory.setItem(48, pagePrevIs);
                this.pagePrevLocation = 48;
            }
            if (Math.ceil(this.maxElement / 45.0D) != page) {
                inventory.setItem(50, pageNextIs);
                this.pageNextLocation = 50;
            }
            if (customBack) {
                int s = 45 + customBackColumn();
                inventory.setItem(s, customBackItem());
                this.customBackLocation = s;
                if (this.pagePrevLocation == s) this.pagePrevLocation = -1;
                if (this.pageNextLocation == s) this.pageNextLocation = -1;
            }
        } else if (this.config.getBoolean("options.trim-gui-size") && page == 1) {
            boolean bottomRow = (this.config.getBoolean("options.categories-enabled") && this.backButtonEnabled) || customBack;
            int inventorySize = highestOnPage + (9 - highestOnPage % 9) * Math.min(1, highestOnPage % 9);
            inventorySize = (inventorySize <= 0) ? 9 : inventorySize;
            if (inventorySize == 54) {
                return inventory;
            }
            if (bottomRow) {
                inventorySize += 9;
            }

            Inventory trimmedInventory = Bukkit.createInventory(null, inventorySize, title);
            int lastRow = trimmedInventory.getSize() - 9;
            for (int slot = 0; slot < lastRow || (!bottomRow && slot < trimmedInventory.getSize()); slot++) {
                trimmedInventory.setItem(slot, inventory.getItem(slot));
            }
            if (bottomRow) {
                if (customBack) {
                    int s = lastRow + customBackColumn();
                    trimmedInventory.setItem(s, customBackItem());
                    this.customBackLocation = s;
                } else {
                    trimmedInventory.setItem(lastRow, back);
                    this.backButtonLocation = lastRow;
                }
            }
            return trimmedInventory;
        } else if (customBack) {
            int s = 45 + customBackColumn();
            inventory.setItem(s, customBackItem());
            this.customBackLocation = s;
        }

        return inventory;
    }

    public boolean handleClick(InventoryClickEvent event, MenuController controller) {
        if (this.customBackLocation != -1 && this.customBackLocation == event.getSlot() && isCustomBackActive()) {
            final Player player = (Player) event.getWhoClicked();
            final List<String> commands = new ArrayList<>(this.plugin.getConfig().getStringList(BACK_PATH + ".commands"));
            Bukkit.getScheduler().runTask(this.plugin, () -> {
                player.closeInventory();
                for (String command : commands) {
                    String cmd = command.replace("{player}", player.getName());
                    if (cmd.toLowerCase().startsWith("[player]")) {
                        cmd = cmd.substring("[player]".length()).trim();
                        if (cmd.startsWith("/")) cmd = cmd.substring(1);
                        player.performCommand(cmd);
                    } else {
                        if (cmd.toLowerCase().startsWith("[console]")) cmd = cmd.substring("[console]".length()).trim();
                        if (cmd.startsWith("/")) cmd = cmd.substring(1);
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    }
                }
            });
            return true;
        }
        if (this.pagePrevLocation == event.getSlot()) {
            controller.openMenu(event.getWhoClicked(), this, this.currentPage - 1);
            return true;
        }
        if (this.pageNextLocation == event.getSlot()) {
            controller.openMenu(event.getWhoClicked(), this, this.currentPage + 1);
            return true;
        }
        if (this.config.getBoolean("options.categories-enabled") && this.backButtonEnabled && this.backButtonLocation == event.getSlot()) {
            controller.openMenu(event.getWhoClicked(), this.superMenu, 1);
            return true;
        }
        if (event.getSlot() < 45 && this.menuElements.containsKey(event.getSlot() + (this.currentPage - 1) * 45)) {
            MenuElement menuElement = this.menuElements.get(event.getSlot() + (this.currentPage - 1) * 45);
            if (menuElement instanceof QuestMenuElement) {
                QuestMenuElement questMenuElement = (QuestMenuElement) menuElement;
                Quest quest = questMenuElement.getQuest();
                if (event.getClick() == this.startClickType) {
                    if (this.config.getBoolean("options.quest-autostart") || quest.isAutoStartEnabled()) return false;
                    if (this.owner.startQuest(quest) == QuestStartResult.QUEST_SUCCESS) {
                        event.getWhoClicked().closeInventory();
                    }
                    return true;
                }
                if (event.getClick() == this.trackClickType) {
                    MenuUtils.handleMiddleClick(this.plugin, this, quest, Bukkit.getPlayer(this.owner.getPlayerUUID()), controller);
                    return true;
                }
                if (event.getClick() == this.cancelClickType) {
                    MenuUtils.handleRightClick(this.plugin, this, quest, Bukkit.getPlayer(this.owner.getPlayerUUID()), controller);
                    return true;
                }
            } else if (menuElement instanceof CustomMenuElement) {
                CustomMenuElement customMenuElement = (CustomMenuElement) menuElement;
                for (String command : customMenuElement.getCommands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("{player}", event.getWhoClicked().getName()));
                }
            }
        }
        return false;
    }

    public boolean isBackButtonEnabled() {
        return this.backButtonEnabled;
    }

    public void setBackButtonEnabled(boolean backButtonEnabled) {
        this.backButtonEnabled = backButtonEnabled;
    }

    public int getBackButtonLocation() {
        return this.backButtonLocation;
    }

    public CategoryQMenu getSuperMenu() {
        return this.superMenu;
    }
}
