package net.minecrement.ui.custom.storegui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.storegui.passesgui.ResetPassesGUI;
import net.minecrement.ui.custom.storegui.passesgui.StatPassesGUI;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;

import java.util.Set;

/**
 * Opens the Passes store category, listing the buyable account passes.
 */
public class PassesGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Passes!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack statPasses = ItemStack.builder(Material.GOLD_INGOT)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_gold><bold>STAT PASSES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Buy passes that boost your <medium_gold>stats<gray>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open stat passes!")
                )
                .build();

        ItemStack resetPasses = ItemStack.builder(Material.NETHER_WART)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>RESET PASSES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Buy passes that boost your <medium_red>resets<gray>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open reset passes!")
                )
                .build();

        inventory.setItemStack(11, statPasses);
        inventory.setItemStack(15, resetPasses);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            ItemStack clickedItem = event.getClickedItem();

            if (clickedItem.equals(statPasses)) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new StatPassesGUI());
            }

            if (clickedItem.equals(resetPasses)) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new ResetPassesGUI());
            }
        });

        return inventory;
    }
}