package net.minecrement.events;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.commands.AutoMineCommand;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.GameLoop;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minecrement.Main;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.ui.ActionBar;
import net.minecrement.ui.Scoreboard;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.util.TabUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Initialises a player on spawn: repairs any overflowed stats, recomputes which abilities they own
 * for their level, applies their hide-players preference, clears expired active abilities, refreshes
 * their inventory and derived stats, restores their saved position, builds the scoreboard/action bar/
 * tab list, and resumes auto-mining if it was active.
 */
public class EPlayerSpawnEvent implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EPlayerSpawnEvent() {
        register();
    }

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(PlayerSpawnEvent.class, event -> {
            Player player = event.getPlayer();

            PlayerData.sanitizeInfiniteStats(player);

            double level = PlayerData.getData(player, PlayerDataKey.LEVEL);

            List<String> updatedAbilities = new ArrayList<>();

            for (PickaxeAbility ability : AbilityHandler.getAll()) {
                if (level >= ability.getRequiredLevel()) {
                    updatedAbilities.add(ability.getID());
                }
            }

            PlayerData.setData(player, PlayerDataKey.OWNED_ABILITIES, updatedAbilities);

            boolean hiddenPlayers = PlayerData.getData(player, PlayerDataKey.HIDDEN_PLAYERS);
            if (hiddenPlayers) {
                player.updateViewerRule(entity -> !(entity instanceof Player));
            } else {
                player.updateViewerRule(null);
            }

            cleanupExpiredAbilities(player);

            ItemHandler.updateInventoryItems(player);

            List<Double> positions = PlayerData.getData(player, PlayerDataKey.POSITION);
            Pos pos = new Pos(
                    ((Number) positions.get(0)).doubleValue(),
                    ((Number) positions.get(1)).doubleValue(),
                    ((Number) positions.get(2)).doubleValue(),
                    ((Number) positions.get(3)).floatValue(),
                    ((Number) positions.get(4)).floatValue()
            );

            player.teleport(pos);

            player.setHeldItemSlot((byte) 0);
            PlayerData.updateTemporaryData(player);

            Scoreboard.createScoreboard(player);
            Scoreboard.updatePlayer(player);
            ActionBar.sendActionBar(player);

            int playerCount = MinecraftServer.getConnectionManager().getOnlinePlayers().size();
            Component header = miniMessage.deserialize("                                                                                                                                \n<image:header>\n                                                                                                                                ");

            Component footer = miniMessage.deserialize("                                                                                                                                \n<image:footer>\n                                                                                                                                ");

            for (Player player1 : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                player1.sendPlayerListHeaderAndFooter(header, footer);
            }

            Scoreboard.updateAllTitles(playerCount);

            TabUtils.updateDisplayName(player);
            TabUtils.updateTeam(player);

            ItemHandler.updateInventoryItems(player);
            PlayerData.updateTemporaryData(player);

            boolean wasAutoMining = PlayerData.getData(player, PlayerDataKey.AUTO_MINE);

            if (wasAutoMining) {
                MinecraftServer.getSchedulerManager().buildTask(() -> {
                    AutoMineCommand.startAutoMineTask(player);
                }).delay(Duration.ofMillis(500)).schedule();
            }

            if (PlayerData.getData(player, PlayerDataKey.HIDDEN_PLAYERS)) {
                player.updateViewerRule(entity -> !(entity instanceof Player));
            }

        });
    }

    /**
     * Clears the player's active abilities (they do not persist across sessions) and recomputes their
     * stats.
     *
     * @param player the player to reset
     */
    private static void cleanupExpiredAbilities(Player player) {
        PlayerData.setData(player, PlayerDataKey.ACTIVE_ABILITIES, new HashMap<String, Long>());
        PlayerData.updateTemporaryData(player);
    }

}
