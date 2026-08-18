package net.minecrement.ui.custom.advancedwarp;

import net.kyori.adventure.text.minimessage.MiniMessage;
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
 * Opens the Cave 2 advanced warp menu for teleporting directly to a specific Cave 2 mine.
 */
public class CaveTwoAdvancedWarpGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_4_ROW, "Cave 2 Advanced Warp");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack netherrack = ItemStack.builder(Material.NETHERRACK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/netherrack> <medium_red>Netherrack"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack netherBrick = ItemStack.builder(Material.NETHER_BRICKS)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/nether_bricks> <dark_red>Nether Bricks"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack blackstone = ItemStack.builder(Material.BLACKSTONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/blackstone> <heavy_gray>Blackstone"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack basalt = ItemStack.builder(Material.BASALT)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/basalt_side> <gray>Basalt"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack magma = ItemStack.builder(Material.MAGMA_BLOCK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/magma> <orange>Magma"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack quartz = ItemStack.builder(Material.NETHER_QUARTZ_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/nether_quartz_ore> <light_gray>Quartz"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack netherGold = ItemStack.builder(Material.NETHER_GOLD_ORE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/nether_gold_ore> <medium_gold>Nether Gold"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack netherite = ItemStack.builder(Material.ANCIENT_DEBRIS)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/ancient_debris_side> <brown>Netherite"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        inventory.setItemStack(10, netherrack);
        inventory.setItemStack(11, netherBrick);
        inventory.setItemStack(12, blackstone);
        inventory.setItemStack(13, basalt);
        inventory.setItemStack(14, magma);
        inventory.setItemStack(15, quartz);
        inventory.setItemStack(16, netherGold);
        inventory.setItemStack(22, netherite);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();

            switch (slot) {
                case 10 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1968.5, 49, 2005.5, 135, 0), true);
                case 11 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1975.5, 29, 2054.5, 0, 0), true);
                case 12 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1994.5, 23, 2032.5, 150, 0), true);
                case 13 -> TeleportHandler.teleportPlayerToPos(player, new Pos(2011.5, 19, 2047.5, -45, 0), true);
                case 14 -> TeleportHandler.teleportPlayerToPos(player, new Pos(2031.5, 15, 2005.5, -90, 0), true);
                case 15 -> TeleportHandler.teleportPlayerToPos(player, new Pos(2025.5, 9, 1978.5, 90, 0), true);
                case 16 -> TeleportHandler.teleportPlayerToPos(player, new Pos(2044.5, -5, 1952.5, -45, 0), true);
                case 22 -> TeleportHandler.teleportPlayerToPos(player, new Pos(1982.5, -11, 1957.5, 75, 0), true);
                default -> {}
            }

            if (!event.getClickedItem().material().equals(Material.GRAY_STAINED_GLASS_PANE)) {
                player.closeInventory();
            }
        });

        return inventory;
    }
}