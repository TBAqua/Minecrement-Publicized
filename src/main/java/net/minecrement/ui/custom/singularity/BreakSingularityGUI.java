package net.minecrement.ui.custom.singularity;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Opens the Break-Singularity menu of repeatable, uncapped end-game upgrades bought with Singularity.
 */
public class BreakSingularityGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Break Singularity!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);

        ItemStack improvedFormula = buildItem(player, TreeUpgrade.IMPROVED_SINGULARITY_FORMULA,
                Material.EXPERIENCE_BOTTLE, treeUpgrades, singularity);
        ItemStack compFortune = buildItem(player, TreeUpgrade.COMPOUNDING_FORTUNE,
                Material.EMERALD, treeUpgrades, singularity);
        ItemStack compMining = buildItem(player, TreeUpgrade.COMPOUNDING_MINING_SPEED,
                Material.GOLDEN_PICKAXE, treeUpgrades, singularity);
        ItemStack compReset = buildItem(player, TreeUpgrade.COMPOUNDING_RESET_MULTIPLIER,
                Material.BEACON, treeUpgrades, singularity);
        ItemStack unlockMines = buildItem(player, TreeUpgrade.UNLOCK_CAVE_4_MINES,
                Material.IRON_DOOR, treeUpgrades, singularity);

        inventory.setItemStack(10, improvedFormula);
        inventory.setItemStack(12, compFortune);
        inventory.setItemStack(14, compMining);
        inventory.setItemStack(16, compReset);
        inventory.setItemStack(22, unlockMines);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            int slot = event.getSlot();
            TreeUpgrade upgrade = switch (slot) {
                case 10 -> TreeUpgrade.IMPROVED_SINGULARITY_FORMULA;
                case 12 -> TreeUpgrade.COMPOUNDING_FORTUNE;
                case 14 -> TreeUpgrade.COMPOUNDING_MINING_SPEED;
                case 16 -> TreeUpgrade.COMPOUNDING_RESET_MULTIPLIER;
                case 22 -> TreeUpgrade.UNLOCK_CAVE_4_MINES;
                default -> null;
            };

            if (upgrade == null) return;

            Map<String, Integer> upgrades = new HashMap<>(PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES));
            int currentLevel = upgrades.getOrDefault(upgrade.name(), 0);

            if (currentLevel >= upgrade.getMaxLevel()) {
                player.sendMessage(miniMessage.deserialize("<x> <red>This upgrade is already maxed!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            if (!upgrade.arePrerequisitesMet(u -> upgrades.getOrDefault(u.name(), 0))) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You must purchase the prerequisite upgrade first!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            BigDouble bal = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
            BigDouble cost = upgrade.getCostAtLevel(currentLevel);

            if (bal.lt(cost)) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You need <singularity:"
                        + cost + ":none:false:true> <red>to buy this!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            boolean buyMax = event.getClick() instanceof Click.Right;
            int level = currentLevel;
            int bought = 0;
            while (level < upgrade.getMaxLevel()) {
                BigDouble nextCost = upgrade.getCostAtLevel(level);
                if (bal.lt(nextCost)) break;
                bal = bal.sub(nextCost);
                level++;
                bought++;
                if (!buyMax) break;
            }

            PlayerData.setData(player, PlayerDataKey.SINGULARITY, bal);
            upgrades.put(upgrade.name(), level);
            PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, upgrades);
            PlayerData.updateTemporaryData(player);

            if (bought == 1) {
                player.sendMessage(miniMessage.deserialize("<check> <green>Purchased <medium_green>"
                        + formatName(upgrade.name()) + " <green>level <white>" + level + "<green>!"));
            } else {
                player.sendMessage(miniMessage.deserialize("<check> <green>Purchased <white>" + bought
                        + " <green>levels of <medium_green>" + formatName(upgrade.name())
                        + " <green>(now level <white>" + level + "<green>)!"));
            }
            player.playSound(StaticSounds.SUCCESS.getSound());

            InventoryGUIHandler.openGUI(player, new BreakSingularityGUI());
        });

        return inventory;
    }

    private static ItemStack buildItem(Player player, TreeUpgrade upgrade, Material material,
                                       Map<String, Integer> treeUpgrades, BigDouble singularity) {
        int level = treeUpgrades.getOrDefault(upgrade.name(), 0);
        boolean maxed = level >= upgrade.getMaxLevel();
        boolean prereqMet = upgrade.arePrerequisitesMet(u -> treeUpgrades.getOrDefault(u.name(), 0));

        BigDouble cost = upgrade.getCostAtLevel(level);
        boolean canAfford = singularity.gte(cost);

        Material mat = maxed ? Material.LIME_STAINED_GLASS_PANE : !prereqMet ? Material.RED_STAINED_GLASS_PANE : material;

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol()
                + " <gray>Level: <white>" + (maxed ? "MAX (" + level + ")" : level)));
        lore.add(Component.empty());
        lore.add(miniMessage.deserialize("<!italic>" + upgrade.getDescription()));
        lore.add(Component.empty());
        lore.add(miniMessage.deserialize("<!italic><medium_green><bold>EFFECT"));
        if (level > 0) {
            String effectLine = buildEffectLine(upgrade, level);
            lore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " " + effectLine));
        } else {
            lore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Not yet active"));
        }
        lore.add(Component.empty());

        if (maxed) {
            lore.add(miniMessage.deserialize("<!italic><medium_green><bold>MAXED OUT"));
        } else if (!prereqMet) {
            lore.add(miniMessage.deserialize("<!italic><medium_red>Requires a prerequisite upgrade."));
        } else {
            lore.add(miniMessage.deserialize("<!italic><medium_red><bold>COST"));
            lore.add(miniMessage.deserialize("<!italic><singularity:" + cost + ":none:false:true>"));
            lore.add(Component.empty());
            lore.add(miniMessage.deserialize("<!italic>" + (canAfford
                    ? "<medium_yellow>Left-click to purchase!"
                    : "<red>You cannot afford this.")));
            lore.add(miniMessage.deserialize("<!italic><dark_gray>Right-click to buy max."));
        }

        return ItemStack.builder(mat)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green>" + formatName(upgrade.name())))
                .lore(lore)
                .build();
    }

    /**
     * Builds the lore line describing a Break-Singularity upgrade's current effect at the given level.
     * @param upgrade the upgrade
     * @param level the current level
     * @return the effect line
     */
    private static String buildEffectLine(TreeUpgrade upgrade, int level) {
        if (upgrade == TreeUpgrade.IMPROVED_SINGULARITY_FORMULA) {
            int base = 10 - level;
            return "<gray>Using <white>log" + base + "<gray>(transcension) <dark_gray>(was log10)";
        } else if (upgrade == TreeUpgrade.COMPOUNDING_FORTUNE) {
            return "<gray>Current: <fortune:" + new BigDouble(2).pow(level) + ":multiply:false:true>";
        } else if (upgrade == TreeUpgrade.COMPOUNDING_MINING_SPEED) {
            return "<gray>Current: <mining_speed:" + new BigDouble(2).pow(level) + ":multiply:false:true>";
        } else if (upgrade == TreeUpgrade.COMPOUNDING_RESET_MULTIPLIER) {
            String mult = NumberFormatUtil.format(new BigDouble(1.1).pow(level));
            return "<gray>Current: <white>x" + mult + "<gray> to <rebirth><gray>, <prestige><gray>, <ascension><gray>, <transcension>";
        } else if (upgrade == TreeUpgrade.UNLOCK_CAVE_4_MINES) {
            String[] mines = {"Fractured Stone", "Void Crystal", "Chronosteel", "Astralite", "Quantum", "Entropy", "Frost", "Dark Matter"};
            return "<gray>Unlocked up to: <medium_purple>" + mines[Math.min(level, mines.length) - 1];
        }
        return "<gray>Active";
    }

    /**
     * Turns an UPPER_SNAKE_CASE name into a Title Case label.
     * @param name the enum constant name
     * @return the human-readable label
     */
    private static String formatName(String name) {
        String[] parts = name.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
        return sb.toString().trim();
    }
}
