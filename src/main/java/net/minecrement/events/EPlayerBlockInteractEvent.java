package net.minecrement.events;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.Main;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.regions.RegionHandler;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.singularity.SingularityGUI;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.BlockFace;

/**
 * Handles right-click interactions with world blocks: opens the Singularity menu inside the
 * Singularity region, and drives the hunt's locked door — teleporting players through it when they may
 * pass, or blocking and messaging them according to their hunt progress when they may not.
 */
public class EPlayerBlockInteractEvent implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EPlayerBlockInteractEvent() {
        register();
    }

    @Override
    public void register() {
        GlobalEventHandler globalEventHandler = Main.getGlobalEventHandler();

        globalEventHandler.addListener(PlayerBlockInteractEvent.class, event -> {
            Player player = event.getPlayer();
            MiniMessage miniMessage = MiniMessage.miniMessage();
            if (!event.getHand().equals(PlayerHand.MAIN)) return;

            if (RegionHandler.isWithinRegion(event.getBlockPosition(), "the_singularity")) {
                event.setCancelled(true);
                InventoryGUIHandler.openGUI(player, new SingularityGUI());
                return;
            }

            if (isDoor(event.getBlockPosition()) && canOpenDoor(player)) {

                BlockFace blockFace = event.getBlockFace();
                InstanceContainer instanceContainer = Main.getInstanceContainer();

                if (blockFace.equals(BlockFace.EAST)) {
                    player.teleport(new Pos(1033.5, 35, 1000.5, 90, 0));
                } else if (blockFace.equals(BlockFace.WEST)) {
                    player.teleport(new Pos(1036.5, 35, 1000.5, -90, 0));
                }

                event.getPlayer().sendMessage(miniMessage.deserialize("<gray><italic>The door opens..."));
            } else if (!canOpenDoor(player)) {
                if (!isDoor(event.getBlockPosition())) {
                    return;
                }
                event.setCancelled(true);
                player.teleport(new Pos(1036.5, 35, 1000.5, -90, 0));
                String huntState = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS);

                if (huntState.equals("NONE")) {
                    player.sendMessage(miniMessage.deserialize("<gray>You are not welcome here."));
                } else if (huntState.equals("QUEST_DONE")) {
                    player.sendMessage(miniMessage.deserialize("<!italic><red>[Server thread/ERROR]: Entity 'Ritualist' not found"));
                }
            }
        });


    }

    /**
     * @param pos a block position
     * @return whether the position is one of the hunt door's two blocks
     */
    private static boolean isDoor(BlockVec pos) {
        if (pos.equals(new BlockVec(1034, 35, 1000))) {
            return true;
        } else if (pos.equals(new BlockVec(1034, 36, 1000))) {
            return true;
        }
        return false;
    }

    /**
     * @param player the player
     * @return whether the player's hunt progress allows them through the door (not started or already
     *         completed players cannot pass)
     */
    private static boolean canOpenDoor(Player player) {
        String huntState = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS);
        if (huntState.equals("QUEST_DONE")) {
            return false;
        }
        return !huntState.equals("NONE");
    }
}
