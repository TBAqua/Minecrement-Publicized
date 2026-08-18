package net.minecrement.util;

import net.minecrement.leaderboards.LeaderboardHandler;
import net.minecrement.teams.TeamHandler;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minecrement.playerdata.PlayerDataHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Periodically saves all online players' data, the leaderboards and all teams to disk on a background
 * thread, every 30 seconds.
 */
public class AutoSaveHandler {

    private static final Logger log = LoggerFactory.getLogger(AutoSaveHandler.class);

    /**
     * Starts the repeating auto-save task.
     */
    public static void start() {
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            List<Player> players = new ArrayList<>(MinecraftServer.getConnectionManager().getOnlinePlayers());

            CompletableFuture.runAsync(() -> {
                for (Player player : players) {
                    PlayerDataHandler.savePlayerData(player);
                    LeaderboardHandler.saveLeaderboard();
                    TeamHandler.saveAllTeams();
                }
            }).exceptionally(ex -> {
                log.error("Error during async auto-save!");
                ex.printStackTrace();
                return null;
            });

        }).repeat(Duration.ofSeconds(30)).schedule();
    }
}