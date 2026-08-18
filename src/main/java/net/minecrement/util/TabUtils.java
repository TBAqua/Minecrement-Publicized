package net.minecrement.util;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.entity.Player;
import net.minestom.server.network.packet.server.play.TeamsPacket;
import net.minestom.server.scoreboard.Team;
import net.minestom.server.scoreboard.TeamBuilder;
import net.minecrement.Main;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.stats.LevelHandler;
import net.minestom.server.scoreboard.TeamManager;
import net.minestom.server.tag.Tag;

/**
 * Maintains each player's tab-list presentation: their formatted display name (level prefix, rank,
 * name and optional team tag, cached to avoid redundant updates) and their scoreboard team, whose
 * name encodes rank and level so the tab list sorts by rank then by level (largest first).
 */
public class TabUtils {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /** {@code log10(10^310) * 1e9} — a ceiling above any representable double level. */
    private static final long MAX_SORT_KEY = 310_000_000_000L;
    private static final Tag<String> DISPLAY_NAME_CACHE = Tag.String("display_name_cache");

    /**
     * Recomputes and applies a player's tab-list display name, skipping the update when it is unchanged.
     *
     * @param player the player to update
     */
    public static void updateDisplayName(Player player) {
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        String teamTag = PlayerData.getData(player, PlayerDataKey.TEAM_TAG);

        String displayStr;
        if (!teamTag.isEmpty()) {
            displayStr = LevelHandler.getLevelPrefix(player) + " " + rank.getDisplayName() + " " + player.getUsername() + " <dark_gray>[<yellow>" + teamTag + "<dark_gray>]";
        } else {
            displayStr = LevelHandler.getLevelPrefix(player) + " " + rank.getDisplayName() + " " + player.getUsername();
        }

        String cached = player.getTag(DISPLAY_NAME_CACHE);
        if (displayStr.equals(cached)) return;

        player.setTag(DISPLAY_NAME_CACHE, displayStr);
        player.setDisplayName(miniMessage.deserialize(displayStr));
    }

    /**
     * Assigns the player to a scoreboard team whose name encodes their rank and (log-scaled, inverted)
     * level, so the tab list orders players by rank then by descending level. Creates the team if
     * needed and cleans up the player's previous team when it becomes empty.
     *
     * @param player the player to update
     */
    public static void updateTeam(Player player) {
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        double level = PlayerData.getData(player, PlayerDataKey.LEVEL);

        double logLevel = level > 1 ? Math.log10(level) : 0;
        long sortingKey = (long) (logLevel * 1_000_000_000L);
        long invertedLevel = Math.max(0, MAX_SORT_KEY - sortingKey);

        String teamName = rank.getSortChar() + padLeft(invertedLevel);

        Team currentTeam = player.getTeam();
        if (currentTeam != null && currentTeam.getTeamName().equals(teamName)) return;

        TeamManager teamManager = Main.getTeamManager();
        Team targetTeam = teamManager.getTeam(teamName);

        if (targetTeam == null) {
            targetTeam = teamManager.createBuilder(teamName)
                    .collisionRule(TeamsPacket.CollisionRule.NEVER)
                    .nameTagVisibility(TeamsPacket.NameTagVisibility.ALWAYS)
                    .build();
        }
        player.setTeam(targetTeam);

        if (currentTeam != null && currentTeam.getMembers().isEmpty()) {
            teamManager.deleteTeam(currentTeam);
        }
    }

    /**
     * Left-pads a value with zeros to 15 digits so the encoded team names sort lexicographically.
     *
     * @param value the value to pad
     * @return the zero-padded string
     */
    private static String padLeft(long value) {
        String s = Long.toString(value);
        return "0".repeat(Math.max(0, 15 - s.length())) + s;
    }

    /**
     * Removes a player from their tab-list team, deleting the team if it becomes empty.
     *
     * @param player the player to clear
     */
    public static void clearPlayerTeam(Player player) {
        Team team = player.getTeam();
        if (team == null) return;

        TeamManager teamManager = Main.getTeamManager();

        player.setTeam(null);

        if (team.getMembers().isEmpty()) {
            teamManager.deleteTeam(team);
        }
    }

}
