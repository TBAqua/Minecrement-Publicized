package net.minecrement.regions;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.TeleportGUI;
import net.minecrement.statics.StaticPositions;
import net.minecrement.util.TeleportHandler;
import net.minestom.server.network.packet.server.play.EntityVelocityPacket;

import java.util.List;

/**
 * Reacts to a player crossing into a region as they move. Currently it teleports players who enter the
 * {@code spawn_to_cave_1} region back to spawn and opens the teleport menu, acting as an invisible
 * boundary that routes them through the warp GUI.
 */
public class RegionEnterExitHandler {

    /**
     * Handles a player's move to a new position, firing region-entry effects when their block position
     * changes.
     *
     * @param player      the moving player
     * @param newPosition the player's new position
     */
    public static void handle(Player player, Pos newPosition) {

        Pos oldPosition = player.getPosition();

        if (oldPosition.blockX() == newPosition.blockX() && oldPosition.blockY() == newPosition.blockY() && oldPosition.blockZ() == newPosition.blockZ()) return;

        List<Region> regions = RegionHandler.getRegionsAtPos(newPosition);

        for (Region region : regions) {

            String regionName = RegionHandler.getRegionNameFromRegion(region);

            if (regionName == null) continue;

            if (regionName.equalsIgnoreCase("spawn_to_cave_1")) {
                TeleportHandler.teleportPlayerToPos(player, StaticPositions.SPAWN.getPos(), true);
                InventoryGUIHandler.openGUI(player, new TeleportGUI());
            }

        }

    }

}
