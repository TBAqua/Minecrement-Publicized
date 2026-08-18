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
 * Opens the Cave 4 advanced warp menu for teleporting to the Singularity-unlocked Cave 4 mines.
 */
public class CaveFourAdvancedWarpGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_4_ROW, "Cave 4 Advanced Warp");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack fracturedStone = ItemStack.builder(Material.COBBLED_DEEPSLATE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/cobbled_deepslate> <dark_gray>Fractured Stone"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack voidCrystal = ItemStack.builder(Material.AMETHYST_BLOCK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/amethyst_block> <medium_purple>Void Crystal"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack chronosteel = ItemStack.builder(Material.OXIDIZED_CUT_COPPER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/oxidized_cut_copper> <dark_aqua>Chronosteel"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack astralite = ItemStack.builder(Material.LODESTONE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/lodestone_side> <gray>Astralite"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack quantum = ItemStack.builder(Material.SLIME_BLOCK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/slime_block> <medium_green>Quantum"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack entropy = ItemStack.builder(Material.CHISELED_TUFF)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/chiseled_tuff> <medium_gray>Entropy"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack frost = ItemStack.builder(Material.BLUE_ICE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/blue_ice> <light_blue>Frost"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        ItemStack darkMatter = ItemStack.builder(Material.SCULK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white><sprite:blocks:block/sculk> <heavy_blue>Dark Matter"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to teleport!")
                )
                .build();

        inventory.setItemStack(10, fracturedStone);
        inventory.setItemStack(11, voidCrystal);
        inventory.setItemStack(12, chronosteel);
        inventory.setItemStack(13, astralite);
        inventory.setItemStack(14, quantum);
        inventory.setItemStack(15, entropy);
        inventory.setItemStack(16, frost);
        inventory.setItemStack(22, darkMatter);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();

            switch (slot) {
                case 10 -> TeleportHandler.teleportPlayerToPos(player, new Pos(10054.5, 29, 10003.5, 180, 0), true);
                case 11 -> TeleportHandler.teleportPlayerToPos(player, new Pos(10037.5, 31, 9965.5, 135, 0), true);
                case 12 -> TeleportHandler.teleportPlayerToPos(player, new Pos(10007.5, 33, 9945.5, 90, 0), true);
                case 13 -> TeleportHandler.teleportPlayerToPos(player, new Pos(9968.5, 26, 9954.5, 45, 0), true);
                case 14 -> TeleportHandler.teleportPlayerToPos(player, new Pos(9955.5, 31, 9977.5, 45, 0), true);
                case 15 -> TeleportHandler.teleportPlayerToPos(player, new Pos(9953.5, 33, 10020.5, 0, 0), true);
                case 16 -> TeleportHandler.teleportPlayerToPos(player, new Pos(9971.5, 29, 10049.5, -45, 0), true);
                case 22 -> TeleportHandler.teleportPlayerToPos(player, new Pos(10005.5, 31, 10057.5, -90, 0), true);
                default -> {}
            }

            if (!event.getClickedItem().material().equals(Material.GRAY_STAINED_GLASS_PANE)) {
                player.closeInventory();
            }
        });

        return inventory;
    }
}
