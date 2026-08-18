package net.minecrement.ui.custom.advancedwarp;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.TeleportHandler;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.Set;

/**
 * Opens the Cave 1 advanced warp menu for teleporting directly to a specific Cave 1 mine.
 */
public class CaveOneAdvancedWarpGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    
    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_4_ROW, "Cave 1 Advanced Warp");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }
        
        ItemStack dirt = ItemStack.builder(Material.DIRT)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/dirt> <brown>Dirt"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack gravel = ItemStack.builder(Material.GRAVEL)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/gravel> <gray>Gravel"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack stone = ItemStack.builder(Material.STONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/stone> <medium_gray>Stone"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack coal = ItemStack.builder(Material.COAL_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/coal_ore> <heavy_gray>Coal"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack iron = ItemStack.builder(Material.IRON_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/iron_ore> <light_gray>Iron"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack gold = ItemStack.builder(Material.GOLD_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/gold_ore> <medium_gold>Gold"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack lapis = ItemStack.builder(Material.LAPIS_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/lapis_ore> <medium_blue>Lapis"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack redstone = ItemStack.builder(Material.REDSTONE_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/redstone_ore> <medium_red>Redstone"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack diamond = ItemStack.builder(Material.DIAMOND_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/diamond_ore> <light_blue>Diamond"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack emerald = ItemStack.builder(Material.EMERALD_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/emerald_ore> <medium_green>Emerald"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        inventory.setItemStack(10, dirt);
        inventory.setItemStack(11, gravel);
        inventory.setItemStack(12, stone);
        inventory.setItemStack(13, coal);
        inventory.setItemStack(14, iron);
        inventory.setItemStack(15, gold);
        inventory.setItemStack(16, lapis);
        inventory.setItemStack(21, redstone);
        inventory.setItemStack(22, diamond);
        inventory.setItemStack(23, emerald);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();

            switch (slot) {
                case 10 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1011.5, 91, 982.5, 135, 0), true);
                case 11 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1032.5, 88, 983.5, -45, 0), true);
                case 12 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1010.5, 83, 944.5, 45, 0), true);
                case 13 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1022.5, 74, 925.5, 180, 0), true);
                case 14 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1026.5, 62, 987.5, 90, 0), true);
                case 15 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1049.5, 57, 991.5, -45, 0), true);
                case 16 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1031.5, 52, 974.5, 135, 0), true);
                case 21 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1035.5, 45, 1006.5, 0, 0), true);
                case 22 -> TeleportHandler.teleportPlayerToPos(player, new Pos(991.5, 31, 1014.5, -135, 0), true);
                case 23 -> TeleportHandler.teleportPlayerToPos(player, new Pos(986.5, 23, 982.5, -135, 0), true);
                default -> {}
            }

            if (!event.getClickedItem().material().equals(Material.GRAY_STAINED_GLASS_PANE)) {
                player.closeInventory();
            }

        });

        return inventory;
    }

}
