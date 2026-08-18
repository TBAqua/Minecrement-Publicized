package net.minecrement.events;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.util.StaffCheckHandler;
import net.minecrement.util.TabUtils;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.scoreboard.Team;
import net.minecrement.Main;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataHandler;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.Scoreboard;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.timer.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Cleans up on disconnect: ends any staff check, cancels the player's mining and auto-mine tasks,
 * removes their scoreboard and tab-list team, saves their data and unloads it from memory, and
 * broadcasts a leave message while refreshing the player count.
 */
public class EPlayerDisconnectEvent implements EventInterface {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(EPlayerDisconnectEvent.class);

    /**
     * Registers the listener on construction.
     */
    public EPlayerDisconnectEvent() {
        register();
    }

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(PlayerDisconnectEvent.class, event -> {
            Player player = event.getPlayer();

            StaffCheckHandler.cleanupOnDisconnect(player.getUuid(), player.getUsername());

            Task task = EPlayerStartStopDiggingEvent.playerTasks.remove(player.getUuid());
            if (task != null) {
                task.cancel();
            }


            Task automineTask = net.minecrement.commands.AutoMineCommand.autoMineTasks.remove(player.getUuid());
            if (automineTask != null) {
                automineTask.cancel();
            }

            Scoreboard.removePlayer(player);
            PlayerDataHandler.savePlayerData(player);

            TabUtils.clearPlayerTeam(player);

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);

            for (Player player1 : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                player1.sendMessage(miniMessage.deserialize(
                                "<heavy_gray>[<medium_red>-<heavy_gray>] " + rank.getDisplayName() + " " + player.getUsername()
                ));
                player1.sendPlayerListHeaderAndFooter(
                        miniMessage.deserialize("                                                                                                                                \n<image:header>\n                                                                                                                                "),
                        miniMessage.deserialize("                                                                                                                                \n<image:footer>\n                                                                                                                                ")
                );
            }

            Scoreboard.updateAllTitles(MinecraftServer.getConnectionManager().getOnlinePlayers().size());

            Team team = player.getTeam();

            if (team != null) {
                Main.getTeamManager().deleteTeam(team);
            }

            log.info("[-] {}", player.getUsername());

            PlayerData.unloadData(player);

        });
    }

}
