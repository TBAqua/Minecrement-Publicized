package net.minecrement.ui.custom;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.component.DataComponents;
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
 * /mastery hub — pick which Mastery category to view. Each opens its own populated menu
 * ({@link MasteryGUI}), built from the runtime-loaded mines / runes respectively.
 */
public class MasterySelectGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private static final int SLOT_BLOCKS = 11;
    private static final int SLOT_RUNES = 15;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Mastery!");

        ItemStack filler = ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                .build();
        for (int i = 0; i < inventory.getInnerSize(); i++) inventory.setItemStack(i, filler);

        ItemStack blockMastery = ItemStack.builder(Material.NETHERITE_PICKAXE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_yellow><bold>Block Mastery"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Master each <medium_yellow>mine<gray> to boost its"),
                        miniMessage.deserialize("<!italic><gray>base <coins> <gray>& <xp><gray>, plus global <fortune> <gray>& <xp_yield><gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to view Block Mastery!")
                )
                .build();

        ItemStack runeMastery = ItemStack.builder(Material.HEART_OF_THE_SEA)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green><bold>Rune Mastery"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Master each <medium_green>rune<gray> to boost its"),
                        miniMessage.deserialize("<!italic><gray><rune_luck> <gray>& <rune_bulk><gray>, plus global <rune_luck> <gray>& <rune_bulk><gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to view Rune Mastery!")
                )
                .build();

        inventory.setItemStack(SLOT_BLOCKS, blockMastery);
        inventory.setItemStack(SLOT_RUNES, runeMastery);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();
            if (slot == SLOT_BLOCKS) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new MasteryGUI(false));
            } else if (slot == SLOT_RUNES) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new MasteryGUI(true));
            }
        });

        return inventory;
    }
}
