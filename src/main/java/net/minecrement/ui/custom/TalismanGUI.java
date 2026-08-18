package net.minecrement.ui.custom;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.items.ItemHandler;
import net.minecrement.items.ItemStat;
import net.minecrement.items.ItemStatKey;
import net.minecrement.items.ItemStatModifier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Opens the paginated talisman collection menu, showing which talismans the player owns.
 */
public class TalismanGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final int ITEMS_PER_PAGE = 28;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        return open(player, 0);
    }

    public Inventory open(Player player, int page) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, "Talismans! (Page " + (page + 1) + ")");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                        .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                        .build());
            }
        }

        List<String> playerTalismanKeys = PlayerData.getData(player, PlayerDataKey.TALISMANS);
        List<String> allTalismanKeys = ItemHandler.getAllTalismanKeys();
        List<TalismanEntry> sortedEntries = new ArrayList<>();

        double talismanFortuneMultiplier = 1.0;
        double talismanMiningSpeedMultiplier = 1.0;
        double talismanXPYieldMultiplier = 1.0;

        for (String key : allTalismanKeys) {
            ItemStack item = ItemHandler.getPhysicalItemFromString(key);
            List<ItemStat> stats = ItemHandler.getItemDataFromItemStack(item);
            long idValue = 0;

            for (ItemStat stat : stats) {
                if (stat.statKey().equals(ItemStatKey.ID)) idValue = (long) stat.value();
            }

            boolean isLocked = !playerTalismanKeys.contains(key);
            if (isLocked && ItemHandler.isSecretTalisman(key)) continue;
            sortedEntries.add(new TalismanEntry(key, idValue, item, stats, isLocked));

            if (!isLocked) {
                for (ItemStat stat : stats) {
                    boolean isFortune = PlayerDataKey.FORTUNE.equals(stat.statKey().getKey());
                    boolean isMiningSpeed = PlayerDataKey.MINING_SPEED.equals(stat.statKey().getKey());
                    boolean isXPYield = PlayerDataKey.XP_YIELD.equals(stat.statKey().getKey());

                    if (stat.modifier().equals(ItemStatModifier.ADD)) {
                        if (isFortune) talismanFortuneMultiplier += stat.value();
                        else if (isMiningSpeed) talismanMiningSpeedMultiplier += stat.value();
                        else if (isXPYield) talismanXPYieldMultiplier += stat.value();
                    } else if (stat.modifier().equals(ItemStatModifier.MULTIPLY)) {
                        if (isFortune) talismanFortuneMultiplier *= stat.value();
                        else if (isMiningSpeed) talismanMiningSpeedMultiplier *= stat.value();
                        else if (isXPYield) talismanXPYieldMultiplier *= stat.value();
                    }
                }
            }
        }

        sortedEntries.sort(Comparator.comparingLong(a -> a.id));

        int totalPages = (int) Math.ceil((double) sortedEntries.size() / ITEMS_PER_PAGE);
        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, sortedEntries.size());

        int[] validSlots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };

        for (int i = 0; i < (end - start); i++) {
            TalismanEntry entry = sortedEntries.get(start + i);
            inventory.setItemStack(validSlots[i], createDisplayItem(player, entry));
        }

        if (page > 0) {
            inventory.setItemStack(48, ItemStack.builder(Material.ARROW)
                    .customName(miniMessage.deserialize("<!italic><full_green>Previous Page"))
                    .build());
        }

        if (end < sortedEntries.size()) {
            inventory.setItemStack(50, ItemStack.builder(Material.ARROW)
                    .customName(miniMessage.deserialize("<!italic><full_green>Next Page"))
                    .build());
        }

        ItemStack finalMulti = ItemStack.builder(Material.LIME_DYE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green><bold>TOTAL TALISMAN MULTIPLIER"))
                .lore(
                        Component.empty(),
                        miniMessage.deserialize("<!italic><gray>Total Talisman Fortune Multiplier: <medium_yellow>" + NumberFormatUtil.format(talismanFortuneMultiplier) + "x"),
                        miniMessage.deserialize("<!italic><gray>Total Talisman Mining Speed Multiplier: <medium_yellow>" + NumberFormatUtil.format(talismanMiningSpeedMultiplier) + "x"),
                        miniMessage.deserialize("<!italic><gray>Total Talisman XP Yield Multiplier: <medium_yellow>" + NumberFormatUtil.format(talismanXPYieldMultiplier) + "x")
                )
                .build();
        inventory.setItemStack(49, finalMulti);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();

            if (slot == 48 && page > 0) {
                open(player, page - 1);
            } else if (slot == 50 && end < sortedEntries.size()) {
                open(player, page + 1);
            }
        });

        player.openInventory(inventory);
        return inventory;
    }

    /**
     * Builds the display item for a talisman, showing its stats and whether the player owns it.
     * @param player the viewing player
     * @param entry the talisman entry
     * @return the talisman item
     */
    private ItemStack createDisplayItem(Player player, TalismanEntry entry) {
        double chance = 100;
        for (ItemStat stat : entry.stats) {
            if (stat.statKey().equals(ItemStatKey.TALISMAN_DROP_CHANCE)) chance = stat.value();
        }

        double talismanLuck = PlayerData.getData(player, PlayerDataKey.TALISMAN_LUCK).toDouble();
        double effectiveChance = Math.min((chance / 100.0) * talismanLuck, 0.5);
        double denominator = Math.rint(1.0 / effectiveChance);
        String chanceString = "1/" + NumberFormatUtil.format(denominator);

        if (!entry.isLocked) {
            List<Component> lore = new ArrayList<>();
            List<Component> existingLore = entry.item.get(DataComponents.LORE);
            if (existingLore != null) lore.addAll(existingLore);
            if (chance != 0) {
                lore.add(Component.empty());
                lore.add(miniMessage.deserialize("<!italic><gray>Talisman Drop Chance: <medium_yellow>" + chanceString));
            }
            return entry.item.withLore(lore);
        } else {
            List<Component> lockedLore = new ArrayList<>();
            lockedLore.add(Component.empty());

            for (ItemStat stat : entry.stats) {
                if (stat.statKey().equals(ItemStatKey.TALISMAN_DROP_CHANCE) || stat.statKey().equals(ItemStatKey.ID)) continue;
                lockedLore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>" + formatName(stat.statKey().name()) + ": <medium_yellow>???"));
            }

            lockedLore.add(Component.empty());
            List<Component> oldLore = ItemHandler.getPhysicalItemFromString(entry.key).get(DataComponents.LORE);
            if (oldLore != null && !oldLore.isEmpty()) {
                lockedLore.add(oldLore.getLast());
            }
            if (chance != 0) {
                lockedLore.add(Component.empty());
                lockedLore.add(miniMessage.deserialize("<!italic><gray>Talisman Drop Chance: <medium_yellow>" + chanceString));
            }

            Component nameText = entry.item.get(DataComponents.CUSTOM_NAME);
            return ItemStack.builder(Material.BARRIER)
                    .customName(nameText != null ? nameText : Component.empty())
                    .lore(lockedLore)
                    .build();
        }
    }

    /**
     * Turns an UPPER_SNAKE_CASE name into a Title Case label.
     * @param input the raw name
     * @return the formatted label
     */
    private static String formatName(String input) {
        String[] words = input.toLowerCase().split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (word.equals("xp")) result.append("XP");
            else result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            result.append(" ");
        }
        return result.toString().trim();
    }

    private record TalismanEntry(String key, long id, ItemStack item, List<ItemStat> stats, boolean isLocked) {}
}