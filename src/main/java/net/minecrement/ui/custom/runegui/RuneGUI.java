package net.minecrement.ui.custom.runegui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.runes.OpenableRune;
import net.minecrement.runes.Rune;
import net.minecrement.runes.RuneHandler;
import net.minecrement.runes.RuneStat;
import net.minecrement.statics.StaticPositions;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minecrement.util.TeleportHandler;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.*;

/**
 * The {@code /runes} overview menu. Lists every openable rune with the player's owned counts per
 * rarity, computes and shows the combined active rune bonuses across all stats, and offers a
 * teleport to the rune area. Clicking a rune opens its {@link SubRuneGUI}.
 */
public class RuneGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens the rune overview: a bordered 6-row menu with one item per openable rune
     * (listing owned rarities), a total-statistics star summarising every active rune bonus, and a
     * rune-area teleport. Clicks open the relevant rune or trigger the teleport.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, "Runes!");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                        .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                        .build());
            }
        }

        Map<String, io.github.ad417.BreakInfinity.BigDouble> ownedRunes = PlayerData.getData(player, PlayerDataKey.RUNES_OWNED);
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        boolean overtunedRunes = treeUpgrades.getOrDefault(net.minecrement.playerdata.TreeUpgrade.OVERTUNED_RUNES.name(), 0) >= 1;

        Map<PlayerDataKey<?>, Double> totalAdds = new HashMap<>();
        Map<PlayerDataKey<?>, Double> totalMultis = new HashMap<>();

        List<OpenableRune> openableRunes = RuneHandler.getOpenableRunes();
        openableRunes.sort(Comparator.comparingLong(OpenableRune::order));

        for (OpenableRune openableRune : openableRunes) {
            boolean overdrive = overtunedRunes;
            ItemStack item = ItemStack.builder(openableRune.material()).build();
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(""));

            List<Rune> sortedPossible = new ArrayList<>(openableRune.possibleRunes());
            sortedPossible.sort((r1, r2) -> Double.compare(r2.weight(), r1.weight()));

            for (Rune possibleRune : sortedPossible) {
                String rawId = possibleRune.id();
                io.github.ad417.BreakInfinity.BigDouble ownedAmount = ownedRunes.getOrDefault(rawId, io.github.ad417.BreakInfinity.BigDouble.ZERO);

                if (ownedAmount.gt(0)) {
                    for (Map.Entry<PlayerDataKey<?>, RuneStat> entry : possibleRune.stats().entrySet()) {
                        PlayerDataKey<?> statKey = entry.getKey();
                        RuneStat stat = entry.getValue();

                        double calculatedValue;
                        try {
                            Expression e = new ExpressionBuilder(stat.valueScaling())
                                    .variable("amount")
                                    .build()
                                    .setVariable("amount", ownedAmount.toDouble());
                            calculatedValue = stat.base() + e.evaluate();
                            if (stat.cap() > 0) {
                                calculatedValue = overdrive
                                        ? RuneHandler.applyOverdriveCap(calculatedValue, stat.cap())
                                        : Math.min(calculatedValue, stat.cap());
                            }
                        } catch (Exception ignored) {
                            calculatedValue = stat.base();
                        }

                        if (stat.modifier().equalsIgnoreCase("MULTIPLY")) {
                            totalMultis.put(statKey, totalMultis.getOrDefault(statKey, 1.0) * calculatedValue);
                        } else {
                            totalAdds.put(statKey, totalAdds.getOrDefault(statKey, 0.0) + calculatedValue);
                        }
                    }
                }

                if (possibleRune.isSecret() && ownedAmount.lte(0)) continue;

                lore.add(miniMessage.deserialize("<!italic> <heavy_gray>" + StaticSymbols.DIAMOND.getSymbol()
                        + " <light_gray>x<gray>" + NumberFormatUtil.format(ownedAmount) + " " + possibleRune.displayName())
                );
            }

            lore.add(Component.text(""));
            lore.add(miniMessage.deserialize("<!italic><medium_yellow>Click to open!"));

            String displayName = openableRune.id().toUpperCase().replace("_", " ");
            item = item.withLore(lore)
                    .withTag(Tag.String("openable_rune"), openableRune.id())
                    .withCustomName(miniMessage.deserialize("<!italic><medium_green><bold>" + displayName));

            inventory.addItemStack(item);
        }

        List<Component> totalLore = new ArrayList<>();
        totalLore.add(Component.empty());

        Set<PlayerDataKey<?>> allKeys = new HashSet<>(totalAdds.keySet());
        allKeys.addAll(totalMultis.keySet());

        if (allKeys.isEmpty()) {
            totalLore.add(miniMessage.deserialize("<!italic><gray>No active rune bonuses."));
        } else {
            for (PlayerDataKey<?> key : allKeys) {
                double adds = totalAdds.getOrDefault(key, 0.0);
                double multis = totalMultis.getOrDefault(key, 1.0);
                double combined = (1.0 + adds) * multis;

                String statName = key.name().toLowerCase();
                totalLore.add(miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol()
                        + " <" + statName + "><gray>: <light_gray>x<gray>" + NumberFormatUtil.format(combined)));
            }
        }

        ItemStack totalStatsItem = ItemStack.builder(Material.NETHER_STAR)
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>TOTAL RUNE STATISTICS"))
                .lore(totalLore)
                .build();

        ItemStack runeAreaTeleport = ItemStack.builder(Material.ENDER_PEARL)
                .customName(miniMessage.deserialize("<!italic><medium_green><bold>RUNE AREA"))
                .set(Tag.String("rune_buttons"), "rune_area")
                .build().withLore(List.of(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <!italic><medium_yellow>Click to teleport!")));

        inventory.setItemStack(49, totalStatsItem);
        inventory.setItemStack(45, runeAreaTeleport);

        inventory.setTag(Tag.Boolean("custom"), true);
        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            if (event.getClickedItem().isAir()) return;
            if ("rune_area".equals(event.getClickedItem().getTag(Tag.String("rune_buttons")))) {
                TeleportHandler.teleportPlayerToPos(player, StaticPositions.RUNE_AREA.getPos(), true);
                return;
            }
            String id = event.getClickedItem().getTag(Tag.String("openable_rune"));
            if (id != null) InventoryGUIHandler.openGUI(player, new SubRuneGUI(RuneHandler.getOpenableRune(id)));
        });

        return inventory;
    }
}