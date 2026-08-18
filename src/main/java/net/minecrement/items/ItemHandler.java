package net.minecrement.items;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.abilities.PickaxeAbility;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.util.CustomMiniMessage;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Loads item definitions (tiered gear and talismans) from the {@code items} config folder and builds
 * their display {@link ItemStack}s, stat lists and costs. Also serves item lookups by id, and owns the
 * per-player inventory refresh that re-equips the player's gear for their current tiers, lays out the
 * ability slots, expires active abilities, and places hunt items.
 */
public class ItemHandler {

    private static final String ITEMS_PATH = "items/";
    private static final HashMap<String, ItemStack> PHYSICAL_ITEMS = new HashMap<>();
    private static final HashMap<String, List<ItemStat>> ITEM_DATA = new HashMap<>();
    private static final HashMap<String, List<ItemCost>> ITEM_COST = new HashMap<>();
    private static final MiniMessage MINI_MESSAGE = CustomMiniMessage.INSTANCE;
    private static final Tag<String> ITEM_ID_TAG = Tag.String("item_id");
    private static final Logger log = LoggerFactory.getLogger(ItemHandler.class);
    private static final List<String> REGISTERED_TALISMANS = new ArrayList<>();
    private static final Set<String> SECRET_TALISMANS = new HashSet<>();

    /**
     * Loads every item JSON under the items folder, registering tiered items and talismans. Creates the
     * folder if it does not exist; individual parse failures are logged and skipped.
     *
     * @throws IOException if the items folder cannot be created or walked
     */
    public static void loadItems() throws IOException {

        Path startPath = Paths.get(ITEMS_PATH);

        if (!Files.exists(startPath)) {
            log.warn("Items folder not found, creating...");
            Files.createDirectories(startPath);
            log.info("Items folder created");
        }

        Files.walk(startPath)
                .filter(Files::isRegularFile)
                .forEach(path -> {
                    if (path.toString().endsWith(".json")) {

                        log.info("Loading item file: {}", path);

                        try {

                            String content = Files.readString(path);
                            JSONObject json = new JSONObject(content);

                            for (String key : json.keySet()) {

                                JSONObject item = json.getJSONObject(key);

                                String type = item.getString("type");

                                boolean isTiered = item.optBoolean("tiered", false);

                                if (isTiered) {
                                    loadTieredItem(key, item, type);
                                }

                                if (type.equals("talisman")) {
                                    loadTalisman(key, item);
                                }

                            }

                        } catch (Exception e) {
                            e.printStackTrace();
                        }

                    }
                });

    }

    /**
     * Loads one tier of a tiered item (e.g. {@code pickaxe_3}), building its stats, lore, optional cost
     * and display item, and registering them under {@code type_tier}.
     *
     * @param key  the tier number as a string (the JSON key)
     * @param item the item's JSON definition
     * @param type the item type (e.g. "pickaxe", "helmet")
     */
    private static void loadTieredItem(String key, JSONObject item, String type) {

        String materialString = item.getString("material");
        Material material;

        try {
            material = Material.fromKey(Key.key(materialString));
        } catch (IllegalArgumentException e) {
            material = Material.AIR;
        }

        if (material == null) {
            material = Material.AIR;
        }

        String rarityString = item.getString("rarity").toUpperCase();
        ItemRarity rarity = ItemRarity.valueOf(rarityString);

        long tier = Long.parseLong(key);

        String mapId = type.toLowerCase() + "_" + tier;

        String capitalizedType = type.toUpperCase().charAt(0) + type.toLowerCase().substring(1);

        String unformattedName = capitalizedType + " Tier " + tier;
        Component formattedName = MINI_MESSAGE.deserialize("<!italic>" + rarity.getColor() + unformattedName);

        List<ItemStat> stats = new ArrayList<>();

        JSONObject statsJson = item.getJSONObject("stats");

        for (String statKey : statsJson.keySet()) {

            JSONObject stat = statsJson.getJSONObject(statKey);

            double value = stat.optDouble("value", 0);
            ItemStatKey itemStatKey = ItemStatKey.valueOf(statKey.toUpperCase());
            ItemStatModifier itemStatModifier = ItemStatModifier.valueOf(stat.optString("operation", "add").toUpperCase());
            stats.add(new ItemStat(itemStatKey, itemStatModifier, value));
        }

        ArrayList<Component> lore = new ArrayList<>();

        lore.add(Component.text(""));

        for (ItemStat stat : stats) {
            if (stat.value() == 0) continue;

            String statName = stat.statKey().name();
            String formattedStatName = formatName(statName);

            lore.add(MINI_MESSAGE.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>"
                    + formattedStatName
                    + ": <" + stat.statKey().name().toLowerCase() + ":"
                    + stat.value() + ":"
                    + stat.modifier().name().toLowerCase() + ">"
            ));
        }

        if (item.has("cost")) {
            JSONObject costJson = item.getJSONObject("cost");
            double amount = costJson.getDouble("amount");
            PlayerDataKey<?> currency = PlayerDataKey.valueOf(costJson.getString("currency").toUpperCase());
            List<ItemCost> costs = new ArrayList<>();
            costs.add(new ItemCost(currency, amount));
            ITEM_COST.put(mapId, costs);
        }

        lore.add(Component.text(""));

        lore.add(MINI_MESSAGE.deserialize("<!italic>" + rarity.getColor() + "<bold>" + rarity.name()));

        ItemStack itemStack = ItemStack.builder(material)
                .customName(formattedName)
                .lore(lore)
                .hideExtraTooltip()
                .build()
                .withTag(ITEM_ID_TAG, mapId);

        PHYSICAL_ITEMS.put(mapId, itemStack);
        ITEM_DATA.put(mapId, stats);
    }

    /**
     * Loads a talisman, building its stats (including its drop chance and id), lore and display item,
     * and registering it (marking it secret if configured).
     *
     * @param key  the talisman id (the JSON key)
     * @param item the talisman's JSON definition
     */
    private static void loadTalisman(String key, JSONObject item) {
        String materialString = item.getString("material");
        Material material;

        try {
            material = Material.fromKey(Key.key(materialString));
        } catch (IllegalArgumentException e) {
            material = Material.AIR;
        }

        if (material == null) {
            material = Material.AIR;
        }

        String rarityString = item.getString("rarity").toUpperCase();
        ItemRarity rarity = ItemRarity.valueOf(rarityString);

        String nameString = key;
        String[] arrayName = nameString.split("_");
        for (int i = 0; i < arrayName.length; i++) {
            arrayName[i] = arrayName[i].substring(0, 1).toUpperCase() + arrayName[i].substring(1);
        }
        nameString = String.join(" ", arrayName);
        Component formattedName = MINI_MESSAGE.deserialize("<!italic>" + rarity.getColor() + nameString);

        List<ItemStat> stats = new ArrayList<>();

        JSONObject statsJson = item.getJSONObject("stats");

        long id = item.getLong("id");

        for (String statKey : statsJson.keySet()) {

            JSONObject stat = statsJson.getJSONObject(statKey);

            double value = stat.optDouble("value", 0);
            ItemStatKey itemStatKey = ItemStatKey.valueOf(statKey.toUpperCase());
            ItemStatModifier itemStatModifier = ItemStatModifier.valueOf(stat.optString("operation", "add").toUpperCase());
            stats.add(new ItemStat(itemStatKey, itemStatModifier, value));
        }

        double chance = item.optDouble("chance", 100);

        stats.add(new ItemStat(ItemStatKey.TALISMAN_DROP_CHANCE, ItemStatModifier.ADD, chance));
        stats.add(new ItemStat(ItemStatKey.ID, ItemStatModifier.ADD, id));

        ArrayList<Component> lore = new ArrayList<>();

        lore.add(Component.text(""));

        for (ItemStat stat : stats) {

            if (stat.statKey().equals(ItemStatKey.TALISMAN_DROP_CHANCE) || stat.statKey().equals(ItemStatKey.ID)) {
                continue;
            }

            if (stat.value() == 0) continue;

            String statName = stat.statKey().name();
            String formattedStatName = formatName(statName);

            lore.add(MINI_MESSAGE.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>"
                    + formattedStatName
                    + ": <" + stat.statKey().name().toLowerCase() + ":"
                    + stat.value() + ":"
                    + stat.modifier().name().toLowerCase() + ">"
            ));
        }

        lore.add(Component.text(""));

        lore.add(MINI_MESSAGE.deserialize("<!italic>" + rarity.getColor() + "<bold>" + rarity.name()));

        ItemStack itemStack = ItemStack.builder(material)
                .customName(formattedName)
                .lore(lore)
                .hideExtraTooltip()
                .build()
                .withTag(ITEM_ID_TAG, key);

        boolean secret = item.optBoolean("secret", false);

        PHYSICAL_ITEMS.put(key, itemStack);
        ITEM_DATA.put(key, stats);
        REGISTERED_TALISMANS.add(key);
        if (secret) SECRET_TALISMANS.add(key);
    }

    /**
     * @param mapId the item id
     * @return the display item registered under that id, or {@code null} if none
     */
    public static ItemStack getPhysicalItemFromString(String mapId) {
        return PHYSICAL_ITEMS.get(mapId);
    }

    /**
     * @param mapId the item id
     * @return the item's stat list, or {@code null} if none is registered
     */
    public static List<ItemStat> getItemDataFromString(String mapId) {
        return ITEM_DATA.get(mapId);
    }

    /**
     * @param itemStack an item carrying an item-id tag
     * @return the item's stat list, or {@code null} if it has no recognised id
     */
    public static List<ItemStat> getItemDataFromItemStack(ItemStack itemStack) {
        String id = itemStack.getTag(ITEM_ID_TAG);
        return getItemDataFromString(id);
    }

    /**
     * Turns an UPPER_SNAKE_CASE stat name into a "Title Case" label, keeping {@code XP} upper-cased.
     *
     * @param input the raw name
     * @return the formatted label
     */
    private static String formatName(String input) {
        String[] words = input.toLowerCase().split("_");
        StringBuilder result = new StringBuilder();

        for (String word : words) {
            if (word.isEmpty()) continue;


            if (word.equals("xp")) {
                result.append("XP");
            } else {
                result.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1));
            }

            result.append(" ");
        }

        return result.toString().trim();
    }

    /**
     * @param itemStack an item carrying an item-id tag
     * @return the item's costs, or {@code null} if it has no cost
     */
    public static List<ItemCost> getItemCostsFromItemStack(ItemStack itemStack) {
        String id = itemStack.getTag(ITEM_ID_TAG);
        return ITEM_COST.get(id);
    }

    /**
     * @param mapId the item id
     * @return the item's costs, or {@code null} if it has no cost
     */
    public static List<ItemCost> getItemCostsFromString(String mapId) {
        return ITEM_COST.get(mapId);
    }

    /**
     * Refreshes a player's inventory to match their current state: recomputes their stats, expires any
     * elapsed active abilities (resetting their stacks), re-equips their gear for each slot's current
     * tier, places hunt items when applicable, and lays out the ability hotbar (locked/empty slots and
     * the icons of equipped abilities up to the player's slot count).
     *
     * @param player the player to refresh
     */
    public static void updateInventoryItems(Player player) {

        PlayerData.updateTemporaryData(player);

        Map<String, Long> activeMap = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);
        long now = System.currentTimeMillis();
        boolean changed = false;


        if (activeMap != null) {
            Iterator<Map.Entry<String, Long>> it = activeMap.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Long> entry = it.next();
                if (now >= entry.getValue()) {
                    if (entry.getKey().equals("fortune")) {
                        PlayerData.setData(player, PlayerDataKey.FORTUNE_ABILITY_STACKS, 0L);
                        PlayerData.updateTemporaryData(player);
                    }
                    if (entry.getKey().equals("xp")) {
                        PlayerData.setData(player, PlayerDataKey.XP_ABILITY_STACKS, 0L);
                        PlayerData.updateTemporaryData(player);
                    }
                    if (entry.getKey().equals("rune_bulk") || entry.getKey().equals("rune_luck")) {
                        PlayerData.updateTemporaryData(player);
                    }
                    it.remove();
                    changed = true;
                }
            }
        }

        if (changed) {
            PlayerData.setData(player, PlayerDataKey.ACTIVE_ABILITIES, activeMap);
        }


        long pickaxeTier = PlayerData.getData(player, PlayerDataKey.PICKAXE_TIER);
        ItemStack newPickaxe = ItemHandler.getPhysicalItemFromString("pickaxe_" + pickaxeTier);
        player.getInventory().setItemStack(0, newPickaxe);
        player.setItemInMainHand(newPickaxe);

        long helmetTier = PlayerData.getData(player, PlayerDataKey.HELMET_TIER);
        player.setHelmet(ItemHandler.getPhysicalItemFromString("helmet_" + helmetTier));

        long chestplateTier = PlayerData.getData(player, PlayerDataKey.CHESTPLATE_TIER);
        player.setChestplate(ItemHandler.getPhysicalItemFromString("chestplate_" + chestplateTier));

        long leggingsTier = PlayerData.getData(player, PlayerDataKey.LEGGINGS_TIER);
        player.setLeggings(ItemHandler.getPhysicalItemFromString("leggings_" + leggingsTier));

        long bootsTier = PlayerData.getData(player, PlayerDataKey.BOOTS_TIER);
        player.setBoots(ItemHandler.getPhysicalItemFromString("boots_" + bootsTier));

        boolean hasPaper = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS).equals("OBTAINED_PAPER");

        if (hasPaper) {
            ItemStack paper = ItemStack.builder(Material.PAPER)
                    .set(DataComponents.CUSTOM_NAME, MINI_MESSAGE.deserialize("<!italic><gray>Mysterious Invite"))
                    .set(DataComponents.LORE, List.of(
                            MINI_MESSAGE.deserialize("<!italic><dark_gray>Something feels off about this."),
                            MINI_MESSAGE.deserialize("<!italic><dark_gray>Some sort of invite to <black><obfuscated>ritual")
                    )).build();
            player.getInventory().setItemStack(9, paper);
        }

        boolean hasBook = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS).equals("RITUALIST_2");

        if (hasBook) {
            ItemStack book = BookHandler.getRitualBook();
            player.getInventory().setItemStack(9, book);
        }


        int abilitySlots = PlayerData.getData(player, PlayerDataKey.ABILITY_SLOTS);

        ItemStack lockedSlot = ItemStack.builder(Material.RED_STAINED_GLASS_PANE)
                .customName(MINI_MESSAGE.deserialize("<!italic><red>Locked Ability"))
                .build();

        ItemStack noAbility = ItemStack.builder(Material.BLACK_STAINED_GLASS_PANE)
                .customName(MINI_MESSAGE.deserialize("<!italic><dark_gray>Empty Slot"))
                .build();

        for (int i = 1; i <= 6; i++) {
            if (i <= abilitySlots) {
                player.getInventory().setItemStack(i, noAbility);
            } else {
                player.getInventory().setItemStack(i, lockedSlot);
            }
        }


        List<String> equippedAbilities = PlayerData.getData(player, PlayerDataKey.EQUIPED_ABILITIES);

        int iteration = 1;
        for (String abilityId : equippedAbilities) {
            if (iteration > 6 || iteration > abilitySlots) break;

            PickaxeAbility ability = AbilityHandler.get(abilityId);
            if (ability == null) continue;

            ItemStack icon = ability.getIcon();

            player.getInventory().setItemStack(iteration, icon);
            iteration++;
        }
    }

    /**
     * @return the ids of every registered talisman
     */
    public static List<String> getAllTalismanKeys() {
        return new ArrayList<>(REGISTERED_TALISMANS);
    }

    /**
     * @param key a talisman id
     * @return whether that talisman is marked secret
     */
    public static boolean isSecretTalisman(String key) {
        return SECRET_TALISMANS.contains(key);
    }

}
