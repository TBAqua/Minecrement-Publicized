package net.minecrement.ui.custom;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import java.util.Map;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.advancedwarp.CaveFourAdvancedWarpGUI;
import net.minecrement.ui.custom.advancedwarp.CaveOneAdvancedWarpGUI;
import net.minecrement.ui.custom.advancedwarp.CaveThreeAdvancedWarpGUI;
import net.minecrement.ui.custom.advancedwarp.CaveTwoAdvancedWarpGUI;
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
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.statics.StaticPositions;
import net.minecrement.util.TeleportHandler;

import java.util.Set;

/**
 * Opens the cave teleport menu for warping between the main mining caves.
 */
public class TeleportGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {

        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Teleport to a Cave!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack cave1 = ItemStack.builder(Material.STONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green><bold>CAVE 1"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_red><bold>REQUIREMENTS"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <green>None!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_aqua><bold>ORES"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/dirt> <brown>Dirt"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/gravel> <gray>Gravel"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/cobblestone> <medium_gray>Cobblestone"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/coal_ore> <heavy_gray>Coal"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/iron_ore> <light_gray>Iron"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/gold_ore> <medium_gold>Gold"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/lapis_ore> <medium_blue>Lapis"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/redstone_ore> <medium_red>Redstone"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/diamond_ore> <light_blue>Diamond"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/emerald_ore> <medium_green>Emerald"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Left Click to teleport!"),
                        miniMessage.deserialize("<!italic><medium_yellow>Right Click to open Advanced Warp Menu!")
                )
                .build();

        ItemStack cave2 = ItemStack.builder(Material.NETHERRACK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green><bold>CAVE 2"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_red><bold>REQUIREMENTS"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <prestige:10000:none:false:true>"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_aqua><bold>ORES"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/netherrack> <medium_red>Netherrack"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/nether_bricks> <dark_red>Nether Bricks"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/blackstone> <heavy_gray>Blackstone"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/basalt_top> <gray>Basalt"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/magma> <orange>Magma"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/nether_quartz_ore> <light_gray>Quartz"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/nether_gold_ore> <medium_gold>Nether Gold"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/ancient_debris_side> <brown>Netherite"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Left Click to teleport!"),
                        miniMessage.deserialize("<!italic><medium_yellow>Right Click to open Advanced Warp Menu!")
                )
                .build();

        ItemStack cave3 = ItemStack.builder(Material.END_STONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green><bold>CAVE 3"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_red><bold>REQUIREMENTS"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <ascension:1E6:none:false:true>"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_aqua><bold>ORES"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/end_stone> <yellow>Endstone"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/end_stone_bricks> <medium_yellow>Endstone Bricks"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/purpur_block> <light_purple>Purpur Blocks"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/polished_blackstone> <dark_gray>Polished Blackstone"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/gilded_blackstone> <medium_gray>Gilded Blackstone"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/crying_obsidian> <dark_purple>Crying Obsidian"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/obsidian> <heavy_gray>Obsidian"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Left Click to teleport!"),
                        miniMessage.deserialize("<!italic><medium_yellow>Right Click to open Advanced Warp Menu!")
                )
                .build();

        ItemStack upcoming = ItemStack.builder(Material.BARRIER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><red><bold>?????"))
                .build();

        BigDouble slTranscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);
        Map<String, Integer> warpTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        boolean hasDeduction = warpTreeUpgrades.containsKey(net.minecrement.playerdata.TreeUpgrade.ULTIMATE_DEDUCTION.name());
        double singularityWarpThreshold = hasDeduction ? 1E20 : 1E21;
        ItemStack singularityWarp = ItemStack.builder(Material.SLIME_BLOCK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green><bold>CAVE 4"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_red><bold>REQUIREMENTS"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <transcension:" + singularityWarpThreshold + ":none:false:true>"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><full_aqua><bold>ORES"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/cobbled_deepslate> <dark_gray>Fractured Stone"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/amethyst_block> <medium_purple>Void Crystal"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/oxidized_cut_copper> <dark_aqua>Chronosteel"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/lodestone_side> <gray>Astralite"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/slime_block> <medium_green>Quantum"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/chiseled_tuff> <medium_gray>Entropy"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/blue_ice> <light_blue>Frost"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white><sprite:blocks:block/sculk> <heavy_blue>Dark Matter"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Left Click to teleport!"),
                        miniMessage.deserialize("<!italic><medium_yellow>Right Click to open Advanced Warp Menu!")
                )
                .build();

        inventory.setItemStack(10, cave1);
        inventory.setItemStack(11, cave2);
        inventory.setItemStack(12, cave3);
        inventory.setItemStack(13, singularityWarp);

        for (int i = 14; i < 17; i++) {
            inventory.setItemStack(i, upcoming);
        }

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            ItemStack clickedItem = event.getClickedItem();

            if (clickedItem.equals(cave1)) {
                Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
                if (event.getClick() instanceof Click.Right && rank.getWeight() >= 20) {
                    InventoryGUIHandler.openGUI(player, new CaveOneAdvancedWarpGUI());
                    return;
                } else if (event.getClick() instanceof Click.Right && rank.getWeight() < 20) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You need <medium_green><bold>VIP RANK <red>to Advanced Warp!"));
                    return;
                }
                TeleportHandler.teleportPlayerToPos(player, StaticPositions.CAVE_ONE.getPos(), true);
                player.closeInventory();
            } else if (clickedItem.equals(cave2)) {
                BigDouble prestige = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
                if (prestige.lt(10000)) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You don't meet the requirements to go here yet!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
                if (event.getClick() instanceof Click.Right && rank.getWeight() >= 20) {
                    InventoryGUIHandler.openGUI(player, new CaveTwoAdvancedWarpGUI());
                    return;
                } else if (event.getClick() instanceof Click.Right && rank.getWeight() < 20) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You need <medium_green><bold>VIP RANK <red>to Advanced Warp!"));
                    return;
                }
                TeleportHandler.teleportPlayerToPos(player, StaticPositions.CAVE_TWO.getPos(), true);
                player.closeInventory();
            } else if (clickedItem.equals(cave3)) {
                BigDouble ascension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
                if (ascension.lt(1E6)) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You don't meet the requirements to go here yet!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
                if (event.getClick() instanceof Click.Right && rank.getWeight() >= 20) {
                    InventoryGUIHandler.openGUI(player, new CaveThreeAdvancedWarpGUI());
                    return;
                } else if (event.getClick() instanceof Click.Right && rank.getWeight() < 20) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You need <medium_green><bold>VIP RANK <red>to Advanced Warp!"));
                    return;
                }
                TeleportHandler.teleportPlayerToPos(player, StaticPositions.CAVE_THREE.getPos(), true);
                player.closeInventory();
            } else if (clickedItem.equals(singularityWarp)) {
                if (slTranscension.lt(singularityWarpThreshold)) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You need at least <transcension:" + singularityWarpThreshold + ":none:false:true> <red>to go here!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
                if (event.getClick() instanceof Click.Right && rank.getWeight() >= 20) {
                    InventoryGUIHandler.openGUI(player, new CaveFourAdvancedWarpGUI());
                    return;
                } else if (event.getClick() instanceof Click.Right && rank.getWeight() < 20) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You need <medium_green><bold>VIP RANK <red>to Advanced Warp!"));
                    return;
                }
                TeleportHandler.teleportPlayerToPos(player, StaticPositions.SINGULARITY_CAVE.getPos(), true);
                player.closeInventory();
            }
        });

        return inventory;
    }

}
