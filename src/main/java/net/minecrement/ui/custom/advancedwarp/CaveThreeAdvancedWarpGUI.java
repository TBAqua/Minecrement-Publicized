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
 * Opens the Cave 3 advanced warp menu for teleporting directly to a specific Cave 3 mine.
 */
public class CaveThreeAdvancedWarpGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Cave 3 Advanced Warp");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack endstone = ItemStack.builder(Material.END_STONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/end_stone> <yellow>Endstone"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack endstoneBricks = ItemStack.builder(Material.END_STONE_BRICKS)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/end_stone_bricks> <medium_yellow>Endstone Bricks"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack purpurBlock = ItemStack.builder(Material.PURPUR_BLOCK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/purpur_block> <light_purple>Purpur Blocks"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack polishedBlackstone = ItemStack.builder(Material.POLISHED_BLACKSTONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/polished_blackstone> <dark_gray>Polished Blackstone"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack gildedBlackstone = ItemStack.builder(Material.GILDED_BLACKSTONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/gilded_blackstone> <medium_gray>Gilded Blackstone"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack cryingObsidian = ItemStack.builder(Material.CRYING_OBSIDIAN)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/crying_obsidian> <dark_purple>Crying Obsidian"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        ItemStack obsidian = ItemStack.builder(Material.OBSIDIAN)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/obsidian> <heavy_gray>Obsidian"))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!"))
                .build();

        inventory.setItemStack(10, endstone);
        inventory.setItemStack(11, endstoneBricks);
        inventory.setItemStack(12, purpurBlock);
        inventory.setItemStack(13, polishedBlackstone);
        inventory.setItemStack(14, gildedBlackstone);
        inventory.setItemStack(15, cryingObsidian);
        inventory.setItemStack(16, obsidian);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();

            switch (slot) {
                case 10, 11 -> TeleportHandler.teleportPlayerToPos(player, new Pos(2991.5, 77, 3003.5, 45, 0), true);
                case 12 -> TeleportHandler.teleportPlayerToPos(player, new Pos(3102.5, 73, 2995.5, 180, 0), true);
                case 13 -> TeleportHandler.teleportPlayerToPos(player, new Pos(3005.5, 76, 2943.5, 150, 0), true);
                case 14 -> TeleportHandler.teleportPlayerToPos(player, new Pos(3070.5, 92, 2912.5, 180, 0), true);
                case 15 -> TeleportHandler.teleportPlayerToPos(player, new Pos(3036.5, 80, 3079.5, -45, 0), true);
                case 16 -> TeleportHandler.teleportPlayerToPos(player, new Pos(3105.5, 71, 3073.5, -20, 0), true);
                default -> {}
            }

            if (!event.getClickedItem().material().equals(Material.GRAY_STAINED_GLASS_PANE)) {
                player.closeInventory();
            }
        });

        return inventory;
    }
}