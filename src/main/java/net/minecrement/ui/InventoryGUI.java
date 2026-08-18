package net.minecrement.ui;

import net.minestom.server.entity.Player;
import net.minestom.server.inventory.Inventory;

/**
 * Common interface for the game's custom menu screens. Implementations build and return their
 * inventory in {@link #open(Player)}; opening is normally routed through {@link InventoryGUIHandler}.
 */
public interface InventoryGUI {

    /**
     * Builds the inventory to show to a player.
     *
     * @param player the viewing player
     * @return the inventory to open, or {@code null} for none
     */
    default Inventory open(Player player) {
        return null;
    }

}
