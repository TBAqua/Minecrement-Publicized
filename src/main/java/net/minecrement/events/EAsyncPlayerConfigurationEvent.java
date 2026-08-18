package net.minecrement.events;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minecrement.Main;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.*;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.statics.StaticPositions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Configures a joining player: sets their spawn instance and respawn point, loads their saved data,
 * zeroes the vanilla block-break speed (mining is driven by custom stats), and broadcasts a join
 * message.
 */
public class EAsyncPlayerConfigurationEvent implements EventInterface {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(EAsyncPlayerConfigurationEvent.class);

    /**
     * Registers the listener on construction.
     */
    public EAsyncPlayerConfigurationEvent() {
        register();
    }

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(AsyncPlayerConfigurationEvent.class, event -> {
            Player player = event.getPlayer();

            event.setSpawningInstance(Main.getInstanceContainer());
            player.setRespawnPoint(StaticPositions.SPAWN.getPos());
            PlayerDataHandler.loadPlayerData(player);

            player.getAttribute(Attribute.BLOCK_BREAK_SPEED).setBaseValue(0D);

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);

            Component text = miniMessage.deserialize(
                    "<heavy_gray>[<medium_green>+<heavy_gray>] " + rank.getDisplayName() + " " + player.getUsername()
            );

            for (Player player1 : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                player1.sendMessage(text);
            }

            log.info("[+] {}", player.getUsername());
        });
    }

}
