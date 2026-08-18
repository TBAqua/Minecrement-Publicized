package net.minecrement.events;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.player.PlayerSwapItemEvent;

/**
 * Cancels the off-hand swap event, disabling the swap-item interaction.
 */
public class EPlayerSwapItemEvent implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EPlayerSwapItemEvent() {
        register();
    }

    @Override
    public void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerSwapItemEvent.class, event -> {
            event.setCancelled(true);
        });
    }

}
