package net.minecrement.ui.custom.storegui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.custom.storegui.fundsgui.GlobalFundGUI;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;

import java.util.Set;

/**
 * Opens the main store menu and its category navigation.
 */
public class StoreGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {

        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Store!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack buyShards = ItemStack.builder(Material.AMETHYST_SHARD)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>BUY SHARDS"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><shard> <gray>stay after each seasonal reset!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to buy shards!")
                )
                .build();

        ItemStack buyRanks = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green><bold>BUY RANKS"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Ranks give HUGE <medium_green><bold>PERMANENT</bold><gray> buffs!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to buy ranks!")
                )
                .build();

        ItemStack buyFund = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green><bold>BUY GLOBAL FUND"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Global funds give <red><bold>SEASONAL</bold><gray> global buffs!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to buy global funds!")
                )
                .build();

        ItemStack buyPasses = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green><bold>BUY PASSES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Passes give cool <medium_green><bold>PERMANENT</bold><gray> boosts!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to buy passes!")
                )
                .build();

        ItemStack traits = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green><bold>TRAITS"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Roll for a trait that gives <red><bold>SEASONAL</bold><gray> boosts!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to view traits!")
                )
                .build();

        inventory.setItemStack(13, buyShards);
        inventory.setItemStack(29, buyRanks);
        inventory.setItemStack(30, buyFund);
        inventory.setItemStack(32, buyPasses);
        inventory.setItemStack(33, traits);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            ItemStack clickedItem = event.getClickedItem();

            if (clickedItem.equals(buyShards)) {
                player.sendMessage("");
                player.sendMessage(miniMessage.deserialize(
                        "<dark_gray>" + StaticSymbols.DIAMOND.getSymbol()
                        + " <gray>Click <medium_yellow><bold><click:open_url:'https://minecrement.tebex.io'>HERE</click><reset> <gray>to buy <shard><medium_purple>s<gray>!"
                ));
                player.sendMessage("");
                player.closeInventory();
            }

            if (clickedItem.equals(buyRanks)) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new RanksGUI());
            }

            if (clickedItem.equals(buyFund)) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new GlobalFundGUI());
            }

            if (clickedItem.equals(buyPasses)) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new PassesGUI());
            }

            if (clickedItem.equals(traits)) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new TraitGUI());
            }
        });

        return inventory;
    }

}
