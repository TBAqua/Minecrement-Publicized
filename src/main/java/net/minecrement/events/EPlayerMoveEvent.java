package net.minecrement.events;

import net.minestom.server.event.player.PlayerMoveEvent;
import net.minecrement.Main;
import net.minecrement.regions.RegionEnterExitHandler;
import net.minecrement.regions.RegionHandler;
import net.minecrement.util.StaffCheckHandler;

/**
 * Handles player movement: freezes players currently under a staff check by cancelling the move, and
 * otherwise feeds the new position to the region enter/exit handler.
 */
public class EPlayerMoveEvent extends RegionHandler implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EPlayerMoveEvent() {
        register();
    }

    @Override
    public void register() {

        Main.getGlobalEventHandler().addListener(PlayerMoveEvent.class, event -> {

            if (StaffCheckHandler.isUnderCheck(event.getPlayer())) {
                event.setCancelled(true);
                return;
            }

            RegionEnterExitHandler.handle(event.getPlayer(), event.getNewPosition());

        });

    }

}
