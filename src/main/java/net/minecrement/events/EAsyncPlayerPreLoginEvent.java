package net.minecrement.events;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.Main;
import net.minecrement.punish.PunishHandler;
import net.minecrement.punish.Punishment;
import net.minecrement.punish.PunishmentType;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.event.player.AsyncPlayerPreLoginEvent;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Gatekeeps logins before the player fully connects: kicks players who are not on the whitelist (when
 * whitelisting is enabled) and players with an active ban, the latter with the reason and remaining
 * time.
 */
public class EAsyncPlayerPreLoginEvent implements EventInterface {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the listener on construction.
     */
    public EAsyncPlayerPreLoginEvent() {
        register();
    }

    private static final boolean whitelisted = Main.getConfig().getBoolean("whitelist");

    private static final List<String> whitelistedPlayers = Main.getConfig()
            .getJSONArray("whitelisted_players")
            .toList()
            .stream()
            .map(Object::toString)
            .toList();

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(AsyncPlayerPreLoginEvent.class, event -> {
            String username = event.getUsername();
            UUID uuid = event.getPlayerUuid();


            if (whitelisted && !whitelistedPlayers.contains(username)) {
                event.getConnection().kick(miniMessage.deserialize("<red>You are not whitelisted on this server!"));
                return;
            }



            List<Punishment> activePunishments = PunishHandler.getActivePunishments(uuid);

            for (Punishment p : activePunishments) {
                if (p.type() == PunishmentType.BAN) {
                    String reason = p.reason().name();
                    long time = p.unix();

                    event.getConnection().kick(miniMessage.deserialize(
                            "<red>You are banned from this server!\nReason: " + reason + "\nTime: " + formatTime(time)
                    ));
                    return;
                }
            }
        });
    }

    /**
     * Formats a ban's expiry timestamp as a human-readable remaining-time string.
     *
     * @param unix the expiry epoch millis, or -1 for permanent/warn
     * @return a display string such as "Permanent/Warn", "Expired" or "1d 2h 3m left"
     */
    private static String formatTime(long unix) {
        if (unix == -1) return "Permanent/Warn";
        long millis = unix - System.currentTimeMillis();
        if (millis <= 0) return "Expired";

        long days = TimeUnit.MILLISECONDS.toDays(millis);
        long hours = TimeUnit.MILLISECONDS.toHours(millis) % 24;
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        sb.append(minutes).append("m left");
        return sb.toString();
    }
}