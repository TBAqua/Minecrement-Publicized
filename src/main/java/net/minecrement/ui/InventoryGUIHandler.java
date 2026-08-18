package net.minecrement.ui;

import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.StaffCheckHandler;
import net.minestom.server.entity.Player;

/**
 * Opens {@link InventoryGUI} menus for players, blocking menu access while a player is under a staff
 * check and playing the standard click sound on open.
 */
public class InventoryGUIHandler {

    /**
     * Opens a menu for a player, unless they are under a staff check (in which case they are told they
     * cannot).
     *
     * @param player       the viewing player
     * @param inventoryGUI the menu to open
     */
    public static void openGUI(Player player, InventoryGUI inventoryGUI) {
        if (StaffCheckHandler.isUnderCheck(player)) {
            player.sendMessage(CustomMiniMessage.INSTANCE.deserialize("<x> <red>You cannot open menus during a staff check."));
            return;
        }
        player.openInventory(inventoryGUI.open(player));
        player.playSound(StaticSounds.UI_CLICK.getSound());
    }
}
