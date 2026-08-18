package net.minecrement.ui.custom.runegui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.runes.OpenableRune;
import net.minecrement.runes.Rune;
import net.minecrement.runes.RuneHandler;
import net.minecrement.runes.RuneStat;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.*;

/**
 * Per-rune detail menu opened from {@link RuneGUI}. Shows every rarity of a single openable rune with
 * the player's owned count, the drop chance and each rarity's per-stat bonuses (flagging maxed and
 * Overdrive stats), plus a summary of this rune's combined bonuses. It can refresh in place while a
 * rune-opening session updates the counts.
 */
public class SubRuneGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private final OpenableRune openableRune;

    static final Tag<String> SUBRUNE_ID_TAG = Tag.String("subrune_rune_id");

    /** Inner (non-border) slots of a {@code CHEST_6_ROW}, in row-major order. */
    private static final int[] INNER_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34,
        37, 38, 39, 40, 41, 42, 43
    };

    /**
     * @param openableRune the rune whose rarities this menu details
     */
    public SubRuneGUI(OpenableRune openableRune) {
        this.openableRune = openableRune;
    }

    /**
     * Builds and opens the rune detail menu for this rune, tagging the inventory so it can be refreshed
     * in place and cancelling all clicks.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    public Inventory open(Player player) {
        String titleId = openableRune.id();
        String title = titleId.substring(0, 1).toUpperCase() + titleId.substring(1).replace("_", " ").replace("rune", "Rune") + "!";
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, title);

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                        .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                        .build());
            }
        }

        inventory.setTag(SUBRUNE_ID_TAG, openableRune.id());
        inventory.setTag(Tag.Boolean("custom"), true);
        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> event.setCancelled(true));

        populate(inventory, player, openableRune);
        return inventory;
    }

    /**
     * Repopulates the player's currently-open SubRuneGUI in place (without closing it), if they have
     * one open. Used to live-update owned counts while a rune-opening session runs.
     *
     * @param player the player whose menu is refreshed
     */
    public static void tryRefresh(Player player) {
        AbstractInventory open = player.getOpenInventory();
        if (!(open instanceof Inventory inv)) return;
        String runeId = inv.getTag(SUBRUNE_ID_TAG);
        if (runeId == null) return;
        OpenableRune openableRune = RuneHandler.getOpenableRune(runeId);
        if (openableRune == null) return;
        populate(inv, player, openableRune);
    }

    /**
     * Fills the inner slots with one item per (non-hidden) rarity — owned count, drop chance and each
     * stat's current value (capped, with maxed/Overdrive flags) — and places a summary star with this
     * rune's combined bonuses.
     *
     * @param inventory    the inventory to populate
     * @param player       the viewing player
     * @param openableRune the rune being detailed
     */
    private static void populate(Inventory inventory, Player player, OpenableRune openableRune) {
        String titleId = openableRune.id();
        String title = titleId.substring(0, 1).toUpperCase() + titleId.substring(1).replace("_", " ").replace("rune", "Rune") + "!";

        Map<PlayerDataKey<?>, Double> categoryAdds = new HashMap<>();
        Map<PlayerDataKey<?>, Double> categoryMultis = new HashMap<>();

        double totalWeight = openableRune.possibleRunes().stream()
                .mapToDouble(Rune::weight)
                .sum();

        List<Rune> sortedRunes = new ArrayList<>(openableRune.possibleRunes());
        sortedRunes.sort((r1, r2) -> Double.compare(r2.weight(), r1.weight()));

        Map<String, io.github.ad417.BreakInfinity.BigDouble> playerRunes = PlayerData.getData(player, PlayerDataKey.RUNES_OWNED);
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        boolean overdrive = treeUpgrades.getOrDefault(net.minecrement.playerdata.TreeUpgrade.OVERTUNED_RUNES.name(), 0) >= 1;

        for (int slot : INNER_SLOTS) {
            inventory.setItemStack(slot, ItemStack.AIR);
        }

        int slotIndex = 0;
        for (Rune possibleRune : sortedRunes) {
            if (slotIndex >= INNER_SLOTS.length) break;

            io.github.ad417.BreakInfinity.BigDouble ownedBig = playerRunes.getOrDefault(possibleRune.id(), io.github.ad417.BreakInfinity.BigDouble.ZERO);
            double ownedAmount = ownedBig.toDouble();

            if (possibleRune.isSecret() && ownedBig.lte(0)) continue;

            String name = possibleRune.displayName();
            double oneInX = totalWeight / possibleRune.weight();
            String fractionStr = (oneInX < 1.05) ? "1/1" : "1/" + NumberFormatUtil.format(oneInX);

            ItemStack item = ItemStack.builder(Material.PAPER).build();
            List<Component> lore = new ArrayList<>();
            item = item.withCustomName(miniMessage.deserialize("<!italic>" + name));

            lore.add(Component.text(""));
            lore.add(miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <gray>Owned: <white>" + NumberFormatUtil.format(ownedBig)));
            lore.add(miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <gray>Chance: <white>" + fractionStr));
            lore.add(Component.text(""));
            lore.add(miniMessage.deserialize("<!italic><gray>Stat Bonuses:"));

            for (Map.Entry<PlayerDataKey<?>, RuneStat> entry : possibleRune.stats().entrySet()) {
                PlayerDataKey<?> key = entry.getKey();
                RuneStat stat = entry.getValue();

                double calculatedValue = 0;
                boolean isMaxed = false;
                boolean isOverdrive = false;

                try {
                    if (ownedAmount > 0) {
                        Expression e = new ExpressionBuilder(stat.valueScaling())
                                .variable("amount")
                                .build()
                                .setVariable("amount", ownedAmount);

                        calculatedValue = stat.base() + e.evaluate();

                        if (stat.cap() > 0) {
                            if (overdrive) {
                                double capped = RuneHandler.applyOverdriveCap(calculatedValue, stat.cap());
                                isOverdrive = calculatedValue > stat.cap();
                                calculatedValue = capped;
                            } else if (calculatedValue >= stat.cap()) {
                                calculatedValue = stat.cap();
                                isMaxed = true;
                            }
                        }

                        if (stat.modifier().equalsIgnoreCase("MULTIPLY")) {
                            categoryMultis.put(key, categoryMultis.getOrDefault(key, 1.0) * calculatedValue);
                        } else {
                            categoryAdds.put(key, categoryAdds.getOrDefault(key, 0.0) + calculatedValue);
                        }
                    } else {
                        calculatedValue = stat.base();
                    }
                } catch (Exception e) {
                    calculatedValue = stat.base();
                }

                String statTag = String.format("<%s:%f:%s:false:true>",
                        key.name().toLowerCase(),
                        calculatedValue,
                        stat.modifier().toLowerCase());

                String loreLine = "<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " " + statTag;
                if (isOverdrive) loreLine += " <magenta><bold>[OVERDRIVE]</bold> <dark_gray>(<gray>x" + NumberFormatUtil.format(calculatedValue / stat.cap()) + "<dark_gray>)";
                else if (isMaxed) loreLine += " <medium_red><bold>[MAX]";

                lore.add(miniMessage.deserialize(loreLine));
            }

            inventory.setItemStack(INNER_SLOTS[slotIndex++], item.withLore(lore));
        }

        List<Component> summaryLore = new ArrayList<>();
        summaryLore.add(Component.empty());

        Set<PlayerDataKey<?>> allKeys = new HashSet<>(categoryAdds.keySet());
        allKeys.addAll(categoryMultis.keySet());

        if (allKeys.isEmpty()) {
            summaryLore.add(miniMessage.deserialize("<!italic><gray>No active bonuses from this category."));
        } else {
            for (PlayerDataKey<?> key : allKeys) {
                double adds = categoryAdds.getOrDefault(key, 0.0);
                double multis = categoryMultis.getOrDefault(key, 1.0);
                double combined = (1.0 + adds) * multis;
                String statName = key.name().toLowerCase();
                summaryLore.add(miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol()
                        + " <" + statName + "><gray>: <light_gray>x<gray>" + NumberFormatUtil.format(combined)));
            }
        }

        ItemStack categorySummary = ItemStack.builder(Material.NETHER_STAR)
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>TOTAL " + title.toUpperCase().replace("!", "") + " STATS"))
                .lore(summaryLore)
                .build();

        inventory.setItemStack(49, categorySummary);
    }
}
