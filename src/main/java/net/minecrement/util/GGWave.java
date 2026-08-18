package net.minecrement.util;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.utils.time.TimeUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Runs the timed "GG Wave" event: for ten seconds, players who say "GG" are rewarded (handled in the
 * chat listener). Tracks whether a wave is active and which players are still eligible for the reward.
 */
public class GGWave {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static boolean ggWave = false;
    private static final List<UUID> ggPlayers = new ArrayList<>();

    /**
     * Starts a GG Wave (if one isn't already running): announces it, marks every online player
     * eligible, and schedules the wave to end after ten seconds.
     */
    public static void startGGWave() {

        if (ggWave) return;

        ggPlayers.clear();
        ggWave = true;

        for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            ggPlayers.add(player.getUuid());
            player.sendMessage(miniMessage.deserialize("<rainbow><bold>GG Wave has started!"));
            player.playSound(Sound.sound(Key.key("block.beacon.activate"), Sound.Source.VOICE, 1f, 1f));
        }

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            ggWave = false;
            ggPlayers.clear();
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                player.sendMessage(miniMessage.deserialize("<rainbow><bold>GG Wave has ended!"));
                player.playSound(Sound.sound(Key.key("block.beacon.deactivate"), Sound.Source.VOICE, 1f, 1f));
            }
        }).delay(10, TimeUnit.SECOND).schedule();

    }

    /**
     * @return whether a GG Wave is currently active
     */
    public static boolean isGGWave() {
        return ggWave;
    }

    /**
     * @return the players still eligible for the GG Wave reward
     */
    public static List<UUID> getGGPlayers() {
        return ggPlayers;
    }

    /**
     * Removes a player from the eligible list (e.g. once they have claimed the reward).
     *
     * @param player the player to remove
     */
    public static void removeGGPlayer(Player player) {
        ggPlayers.remove(player.getUuid());
    }

}
