package net.minecrement.util;

import net.minestom.server.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Central, tagged logging for notable player actions (commands, resets, rune sessions and
 * auto-mining), all written under the "Minecrement" logger.
 */
public final class LogHandler {

    private static final Logger log = LoggerFactory.getLogger("Minecrement");

    private LogHandler() {}

    /**
     * Logs that a player ran a command.
     *
     * @param player  the player
     * @param command the command name (without the leading slash)
     */
    public static void logCommand(Player player, String command) {
        log.info("[CMD] {} used /{}", player.getUsername(), command);
    }

    /**
     * Logs that a player performed a reset.
     *
     * @param player the player
     * @param type   the reset type
     * @param gained the amount gained
     */
    public static void logReset(Player player, String type, String gained) {
        log.info("[RESET] {} performed {} and gained {}", player.getUsername(), type, gained);
    }

    /**
     * Logs the start of a rune-opening session.
     *
     * @param player the player
     * @param runeId the rune being opened
     */
    public static void logRuneSessionStart(Player player, String runeId) {
        log.info("[RUNE] {} started opening {}", player.getUsername(), runeId);
    }

    /**
     * Logs the end of a rune-opening session and the runes obtained.
     *
     * @param player  the player
     * @param runeId  the rune that was opened
     * @param results the runes obtained, by id
     */
    public static void logRuneSessionEnd(Player player, String runeId, Map<String, Double> results) {
        StringBuilder sb = new StringBuilder();
        if (results != null) {
            results.forEach((id, amt) -> sb.append(id).append("x").append(NumberFormatUtil.format(amt)).append(" "));
        }
        log.info("[RUNE] {} finished opening {} | {}", player.getUsername(), runeId, sb.toString().trim());
    }

    /**
     * Logs that a player started auto-mining.
     *
     * @param player the player
     */
    public static void logAutoMineStart(Player player) {
        log.info("[AUTOMINE] {} started auto-mining", player.getUsername());
    }

    /**
     * Logs that a player stopped auto-mining.
     *
     * @param player the player
     */
    public static void logAutoMineStop(Player player) {
        log.info("[AUTOMINE] {} stopped auto-mining", player.getUsername());
    }
}
