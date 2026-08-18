package net.minecrement.events;

import net.minestom.server.event.item.ItemDropEvent;
import net.minecrement.Main;

/**
 * Cancels all item-drop events, preventing players from dropping items.
 */
public class EItemDropEvent implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EItemDropEvent() {
        register();
    }

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(ItemDropEvent.class, event -> {
            event.setCancelled(true);
        });
    }

}
