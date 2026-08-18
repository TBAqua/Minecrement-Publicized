package net.minecrement.util;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;

/**
 * Small helper for teleporting players, optionally with the standard enderman teleport sound.
 */
public class TeleportHandler {

    private static final Sound sound = Sound.sound(Key.key("entity.enderman.teleport"), Sound.Source.VOICE, 100000000f, 2f);

    /**
     * Teleports a player to a position.
     *
     * @param player    the player to teleport
     * @param pos       the destination
     * @param playSound whether to play the teleport sound
     */
    public static void teleportPlayerToPos(Player player, Pos pos, boolean playSound) {
        player.teleport(pos);
        if (playSound) {
            playSound(player);
        }
    }

    /**
     * Teleports one player to another player's position.
     *
     * @param player1   the player to teleport
     * @param player2   the player to teleport to
     * @param playSound whether to play the teleport sound
     */
    public static void teleportPlayerToPlayer(Player player1, Player player2, boolean playSound) {
        player1.teleport(player2.getPosition());
        if (playSound) {
            playSound(player1);
        }
    }

    /**
     * Plays the teleport sound to a player.
     *
     * @param player the player to play the sound to
     */
    private static void playSound(Player player) {
        player.playSound(sound);
    }

}
