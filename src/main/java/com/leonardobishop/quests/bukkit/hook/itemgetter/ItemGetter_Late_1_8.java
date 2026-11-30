package com.leonardobishop.quests.bukkit.hook.itemgetter;

import com.leonardobishop.quests.bukkit.util.chat.Chat;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import org.apache.commons.lang.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Patch Sealife : support des têtes HeadDatabase avec type: "hdb-<id>".
 */
public class ItemGetter_Late_1_8 implements ItemGetter {

    private Field profileField;

    public ItemStack getItem(String path, ConfigurationSection config, ItemGetter.Filter... excludes) {
        if (path != null && !path.equals("")) {
            path = path + ".";
        }
        List<ItemGetter.Filter> filters = Arrays.asList(excludes);

        String cName = config.getString(path + "name");
        String cType = config.getString(path + "item", config.getString(path + "type", path + "item"));
        List<String> cLore = config.getStringList(path + "lore");
        List<String> cItemFlags = config.getStringList(path + "itemflags");

        ItemStack is = getItemStack(cType);
        ItemMeta ism = is.getItemMeta();

        if (is.getType().toString().equals("SKULL_ITEM") && ism instanceof SkullMeta) {
            SkullMeta sm = (SkullMeta) ism;
            String cOwnerBase64 = config.getString(path + "owner-base64");
            String cOwnerUsername = config.getString(path + "owner-username");
            String cOwnerUuid = config.getString(path + "owner-uuid");
            if (cOwnerBase64 != null || cOwnerUsername != null || cOwnerUuid != null) {
                if (cOwnerUsername != null) {
                    sm.setOwner(cOwnerUsername);
                } else if (cOwnerUuid != null) {
                    try {
                        OfflinePlayer op = Bukkit.getOfflinePlayer(UUID.fromString(cOwnerUuid));
                        try {
                            Method m = sm.getClass().getMethod("setOwningPlayer", OfflinePlayer.class);
                            m.invoke(sm, op);
                        } catch (NoSuchMethodException e) {
                            if (op.getName() != null) sm.setOwner(op.getName());
                        }
                    } catch (Exception ignored) {
                    }
                } else {
                    GameProfile profile = new GameProfile(UUID.randomUUID(), "");
                    profile.getProperties().put("textures", new Property("textures", cOwnerBase64));
                    if (this.profileField == null) {
                        try {
                            this.profileField = sm.getClass().getDeclaredField("profile");
                            this.profileField.setAccessible(true);
                        } catch (NoSuchFieldException e) {
                            e.printStackTrace();
                        }
                    }
                    try {
                        this.profileField.set(sm, profile);
                    } catch (IllegalAccessException e) {
                        e.printStackTrace();
                    }
                }
            }
        }

        if (!filters.contains(ItemGetter.Filter.LORE)) {
            ism.setLore(Chat.color(cLore));
        }

        if (!filters.contains(ItemGetter.Filter.DISPLAY_NAME) && cName != null) {
            ism.setDisplayName(Chat.color(cName));
        }

        if (!filters.contains(ItemGetter.Filter.ITEM_FLAGS) && config.isSet(path + "itemflags")) {
            for (String flag : cItemFlags) {
                for (ItemFlag iflag : ItemFlag.values()) {
                    if (iflag.toString().equals(flag)) {
                        ism.addItemFlags(iflag);
                        break;
                    }
                }
            }
        }

        if (!filters.contains(ItemGetter.Filter.ENCHANTMENTS) && config.isSet(path + "enchantments")) {
            for (String key : config.getStringList(path + "enchantments")) {
                String[] split = key.split(":");
                String ench = split[0];
                String levelName = split.length >= 2 ? split[1] : "1";

                Enchantment enchantment;
                if ((enchantment = Enchantment.getByName(ench)) == null) {
                    continue;
                }
                int level;
                try {
                    level = Integer.parseInt(levelName);
                } catch (NumberFormatException e) {
                    level = 1;
                }
                ism.addEnchant(enchantment, level, true);
            }
        }

        is.setItemMeta(ism);
        return is;
    }

    public ItemStack getItemStack(String material) {
        if (isHdb(material)) {
            return getHdbHead(material.substring(4).trim());
        }

        Material type = null;
        int data = 0;

        if (Material.getMaterial(material) != null) {
            type = Material.getMaterial(material);
        } else if (material.contains(":")) {
            String[] parts = material.split(Pattern.quote(":"));
            if (parts.length > 1) {
                if (Material.getMaterial(parts[0]) != null) {
                    type = Material.getMaterial(parts[0]);
                }
                if (StringUtils.isNumeric(parts[1])) {
                    data = Integer.parseInt(parts[1]);
                }
            }
        }

        if (type == null) {
            type = Material.STONE;
        }
        return new ItemStack(type, 1, (short) data);
    }

    public boolean isValidMaterial(String material) {
        if (isHdb(material)) return true;

        Material type = null;
        if (Material.getMaterial(material) != null) {
            type = Material.getMaterial(material);
        } else if (material.contains(":")) {
            String[] parts = material.split(Pattern.quote(":"));
            if (parts.length > 1 && Material.getMaterial(parts[0]) != null) {
                type = Material.getMaterial(parts[0]);
            }
        }
        return type != null;
    }

    private static boolean isHdb(String material) {
        return material != null && material.length() > 4 && material.regionMatches(true, 0, "hdb-", 0, 4);
    }

    /** Tête HeadDatabase (par réflexion, HDB reste optionnel). Tête Steve si HDB absent ou pas encore chargé. */
    private static ItemStack getHdbHead(String id) {
        try {
            if (Bukkit.getPluginManager().isPluginEnabled("HeadDatabase")) {
                Class<?> apiClass = Class.forName("me.arcaniax.hdb.api.HeadDatabaseAPI");
                Object api = apiClass.newInstance();
                Object head = apiClass.getMethod("getItemHead", String.class).invoke(api, id);
                if (head instanceof ItemStack) {
                    return ((ItemStack) head).clone();
                }
            }
        } catch (Throwable ignored) {
        }
        return new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
    }
}
