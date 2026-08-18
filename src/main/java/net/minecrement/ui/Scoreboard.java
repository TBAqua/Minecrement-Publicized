package net.minecrement.ui;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.entity.Player;
import net.minestom.server.scoreboard.Sidebar;
import net.minestom.server.scoreboard.Sidebar.ScoreboardLine;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.stats.LevelHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;

import java.util.HashMap;
import java.util.UUID;

/**
 * Manages each player's sidebar scoreboard: the title showing the online player count, the per-player
 * stat lines (coins, level with XP%, the reset layers, Singularity, Purification, tokens and shards),
 * and creating/updating/removing them. One {@link Sidebar} is kept per player UUID.
 */
public class Scoreboard {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final HashMap<UUID, Sidebar> scoreboards = new HashMap<>();

    /**
     * @param playerCount the number of online players
     * @return the scoreboard title showing that count
     */
    private static Component buildTitle(int playerCount) {
        return miniMessage.deserialize("<bold><gradient:gray:gold:gray>MINECREMENT</gradient><reset> <heavy_gray>(<medium_green>"
                + playerCount + StaticSymbols.SMILEY.getSymbol() + "<heavy_gray>)");
    }

    /**
     * Updates every player's scoreboard title with the current player count.
     *
     * @param playerCount the number of online players
     */
    public static void updateAllTitles(int playerCount) {
        Component title = buildTitle(playerCount);
        for (Sidebar sidebar : scoreboards.values()) {
            sidebar.setTitle(title);
        }
    }

    /**
     * Creates and shows a player's sidebar scoreboard with all stat lines, registering it for the
     * player.
     *
     * @param player the player to build the scoreboard for
     */
    public static void createScoreboard(Player player) {
        int playerCount = net.minestom.server.MinecraftServer.getConnectionManager().getOnlinePlayers().size();
        Sidebar sidebar = new Sidebar(buildTitle(playerCount));

        sidebar.createLine(new ScoreboardLine("blank-1", miniMessage.deserialize(" "), 12));
        sidebar.createLine(new ScoreboardLine("coins", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Coins: <coins:-1>"), 11));
        sidebar.createLine(new ScoreboardLine("level", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Level: <level:-1> <medium_gray>(<light_gray>0%<medium_gray>)"), 10));
        sidebar.createLine(new ScoreboardLine("rebirth", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Rebirth: <rebirth:-1>"), 9));
        sidebar.createLine(new ScoreboardLine("prestige", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Prestige: <prestige:-1>"), 8));
        sidebar.createLine(new ScoreboardLine("ascension", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Ascension: <ascension:-1>"), 7));
        sidebar.createLine(new ScoreboardLine("transcension", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Transcension: <transcension:-1>"), 6));
        sidebar.createLine(new ScoreboardLine("singularity", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Singularity: <singularity:-1>"), 5));
        sidebar.createLine(new ScoreboardLine("purification", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Purification: <purification:-1>"), 4));
        sidebar.createLine(new ScoreboardLine("token", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Tokens: <token:-1>"), 3));
        sidebar.createLine(new ScoreboardLine("shard", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Shards: <shard:-1>"), 2));
        sidebar.createLine(new ScoreboardLine("blank-2", miniMessage.deserialize(" "), 1));
        sidebar.createLine(new ScoreboardLine("store", miniMessage.deserialize("<gray>   <tiny:minecrement.tebex.io>"), 0));

        scoreboards.put(player.getUuid(), sidebar);
        sidebar.addViewer(player);
    }

    /**
     * Removes and discards a player's scoreboard, e.g. on disconnect.
     *
     * @param player the player whose scoreboard is removed
     */
    public static void removePlayer(Player player) {
        Sidebar sidebar = scoreboards.get(player.getUuid());
        if (sidebar != null) {
            sidebar.removeViewer(player);
        }
        scoreboards.remove(player.getUuid());
    }

    /**
     * Refreshes a player's scoreboard lines with their current stat values, capping the displayed XP
     * progress at 100%.
     *
     * @param player the player whose scoreboard is updated
     */
    public static void updatePlayer(Player player) {
        Sidebar sidebar = scoreboards.get(player.getUuid());
        if (sidebar != null) {
            BigDouble coins = PlayerData.getData(player, PlayerDataKey.COINS);
            BigDouble rebirth = PlayerData.getData(player, PlayerDataKey.REBIRTH);
            double level = PlayerData.getData(player, PlayerDataKey.LEVEL);
            double xp = PlayerData.getData(player, PlayerDataKey.XP).toDouble();
            double xpReq = LevelHandler.getXPRequired(level);
            double xpPercentage = Math.min(100.0, (xp / xpReq) * 100.0);
            double shard = PlayerData.getData(player, PlayerDataKey.SHARD);
            BigDouble prestige = PlayerData.getData(player, PlayerDataKey.PRESTIGE);
            BigDouble ascension = PlayerData.getData(player, PlayerDataKey.ASCENSION);
            BigDouble transcension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);
            BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
            BigDouble purification = PlayerData.getData(player, PlayerDataKey.PURIFICATION);
            BigDouble token = PlayerData.getData(player, PlayerDataKey.TOKEN);

            sidebar.updateLineContent("coins", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Coins: <coins:" + coins + ">"));
            sidebar.updateLineContent("level", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Level: <level:" + level + "> <medium_gray>(<light_gray>" + NumberFormatUtil.format(xpPercentage) + "%<medium_gray>)"));
            sidebar.updateLineContent("rebirth", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Rebirths: <rebirth:" + rebirth + ">"));
            sidebar.updateLineContent("prestige", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Prestige: <prestige:" + prestige + ">"));
            sidebar.updateLineContent("ascension", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Ascension: <ascension:" + ascension + ">"));
            sidebar.updateLineContent("transcension", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Transcension: <transcension:" + transcension + ">"));
            sidebar.updateLineContent("singularity", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Singularity: <singularity:" + singularity + ">"));
            sidebar.updateLineContent("purification", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Purification: <purification:" + purification + ">"));
            sidebar.updateLineContent("token", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Tokens: <token:" + token + ">"));
            sidebar.updateLineContent("shard", miniMessage.deserialize("<dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>Shards: <shard:" + shard + ">"));
        }
    }

}
