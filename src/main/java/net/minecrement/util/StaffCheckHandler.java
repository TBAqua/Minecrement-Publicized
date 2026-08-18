package net.minecrement.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import net.minecrement.commands.AutoMineCommand;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSounds;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.timer.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs anti-cheat "staff checks": a staff member challenges a target with a random 16-character code
 * that they must type in chat within 60 seconds. While checked, the target is frozen and pinged each
 * second; passing, failing (timeout or disconnect) frees them and notifies staff. Active checks are
 * tracked per target UUID.
 */
public final class StaffCheckHandler {

    private static final Logger log = LoggerFactory.getLogger(StaffCheckHandler.class);
    private static final MiniMessage mm = CustomMiniMessage.INSTANCE;
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final Random RANDOM = new Random();
    private static final ConcurrentHashMap<UUID, ActiveCheck> CHECKS = new ConcurrentHashMap<>();

    private StaffCheckHandler() {}

    /**
     * An in-progress staff check.
     *
     * @param staffName   the staff member who started it
     * @param code        the code the target must type
     * @param startTime   when the check began, in epoch millis
     * @param soundTask   the repeating alert-sound task
     * @param timeoutTask the scheduled timeout-failure task
     */
    public record ActiveCheck(String staffName, String code, long startTime, Task soundTask, Task timeoutTask) {}

    /**
     * @param uuid the player UUID
     * @return whether that player is currently under a staff check
     */
    public static boolean isUnderCheck(UUID uuid) {
        return CHECKS.containsKey(uuid);
    }

    /**
     * @param player the player
     * @return whether that player is currently under a staff check
     */
    public static boolean isUnderCheck(Player player) {
        return CHECKS.containsKey(player.getUuid());
    }

    /**
     * Starts a staff check on a target: stops their auto-mining, freezes them, shows the code in chat
     * and on a title, starts the per-second alert sound, and schedules a 60-second timeout failure.
     *
     * @param staff  the staff member running the check
     * @param target the player being checked
     */
    public static void startCheck(Player staff, Player target) {
        if (CHECKS.containsKey(target.getUuid())) {
            staff.sendMessage(mm.deserialize("<x> <red>" + target.getUsername() + " is already under a staff check."));
            return;
        }

        String code = generateCode();
        long startTime = System.currentTimeMillis();

        AutoMineCommand.stopAutoMineTask(target, true);

        target.sendMessage(mm.deserialize(""));
        target.sendMessage(mm.deserialize("<red><bold>STAFF CHECK INITIATED"));
        target.sendMessage(mm.deserialize("<gray>Type the following code in chat:"));
        target.sendMessage(mm.deserialize("<yellow><bold>" + code));
        target.sendMessage(mm.deserialize("<gray>You have <red><bold>60 seconds</bold></red> to comply."));
        target.sendMessage(mm.deserialize(""));

        target.sendTitlePart(TitlePart.TIMES, Title.Times.times(Duration.ZERO, Duration.ofSeconds(58), Duration.ofSeconds(2)));
        target.sendTitlePart(TitlePart.TITLE, mm.deserialize("<red><bold>STAFF CHECK"));
        target.sendTitlePart(TitlePart.SUBTITLE, mm.deserialize("<yellow>" + code));

        Task soundTask = MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!isUnderCheck(target.getUuid())) return;
            target.playSound(StaticSounds.ALERT.getSound());
        }).repeat(Duration.ofSeconds(1)).schedule();

        Task timeoutTask = MinecraftServer.getSchedulerManager().buildTask(() ->
                failCheck(target.getUuid(), target.getUsername(), true)
        ).delay(Duration.ofSeconds(60)).schedule();

        CHECKS.put(target.getUuid(), new ActiveCheck(staff.getUsername(), code, startTime, soundTask, timeoutTask));

        staff.sendMessage(mm.deserialize("<check> <green>Staff check started on <white>" + target.getUsername()
                + "<green>. Code: <yellow>" + code));
        log.info("[STAFFCHECK] {} started a staff check on {} | code: {}", staff.getUsername(), target.getUsername(), code);
    }

    /**
     * Intercepts chat from a checked player: a matching code passes the check (freeing them and
     * reporting the time taken to staff), and a mismatch reports the remaining time.
     *
     * @param player  the chatting player
     * @param message the message they typed
     * @return {@code true} if the player was under a check and the message was consumed
     */
    public static boolean handleChat(Player player, String message) {
        ActiveCheck check = CHECKS.get(player.getUuid());
        if (check == null) return false;

        if (message.equals(check.code())) {
            double seconds = (System.currentTimeMillis() - check.startTime()) / 1000.0;
            String timeStr = String.format("%.1f", seconds);
            freePlayer(player.getUuid());
            player.sendMessage(mm.deserialize("<check> <green>Staff check passed! You are free to go."));
            broadcastToStaff(mm.deserialize("<gray>[<medium_green>STAFFCHECK</medium_green>] <white>"
                    + player.getUsername() + "</white> <gray>took <yellow>" + timeStr
                    + "s</yellow> to type <white>" + message + "</white>."));
            log.info("[STAFFCHECK] {} passed check by {} in {}s", player.getUsername(), check.staffName(), timeStr);
        } else {
            long remaining = 60 - (System.currentTimeMillis() - check.startTime()) / 1000;
            player.sendMessage(mm.deserialize("<x> <red>Incorrect code. <gray>" + Math.max(0, remaining) + "s remaining."));
        }
        return true;
    }

    /**
     * Fails a target's staff check, freeing them and broadcasting the failure to staff.
     *
     * @param targetUuid the target's UUID
     * @param targetName the target's name
     * @param timeout    whether the failure was a timeout (so the target is told they were freed)
     */
    public static void failCheck(UUID targetUuid, String targetName, boolean timeout) {
        ActiveCheck check = CHECKS.get(targetUuid);
        if (check == null) return;
        freePlayer(targetUuid);
        Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(targetUuid);
        if (target != null && timeout) {
            target.sendMessage(mm.deserialize("<x> <red>Staff check timed out. You have been freed."));
        }
        broadcastToStaff(mm.deserialize("<gray>[<medium_red>STAFFCHECK</medium_red>] <white>"
                + targetName + "</white> <red>failed a staff check ran by <white>" + check.staffName() + "</white>."));
        log.warn("[STAFFCHECK] {} failed a staff check ran by {}", targetName, check.staffName());
    }

    /**
     * Cleans up a staff check when the target disconnects, freeing them and notifying staff that they
     * left mid-check.
     *
     * @param uuid     the disconnecting player's UUID
     * @param username the disconnecting player's name
     */
    public static void cleanupOnDisconnect(UUID uuid, String username) {
        ActiveCheck check = CHECKS.get(uuid);
        if (check == null) return;
        freePlayer(uuid);
        broadcastToStaff(mm.deserialize("<gray>[<medium_red>STAFFCHECK</medium_red>] <white>"
                + username + "</white> <red>disconnected during a staff check ran by <white>" + check.staffName() + "</white>."));
        log.warn("[STAFFCHECK] {} disconnected during a staff check ran by {}", username, check.staffName());
    }

    /**
     * Ends a player's check: removes it, cancels its sound and timeout tasks, and clears their title.
     *
     * @param uuid the player's UUID
     */
    private static void freePlayer(UUID uuid) {
        ActiveCheck check = CHECKS.remove(uuid);
        if (check == null) return;
        check.soundTask().cancel();
        check.timeoutTask().cancel();
        Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
        if (player != null && player.isOnline()) {
            player.resetTitle();
        }
    }

    /**
     * Sends a message to every online staff member (rank weight 110+).
     *
     * @param msg the message
     */
    private static void broadcastToStaff(Component msg) {
        for (Player p : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            if (PlayerData.getData(p, PlayerDataKey.RANK).getWeight() >= 110) {
                p.sendMessage(msg);
            }
        }
    }

    /**
     * @return a random 16-character alphanumeric staff-check code
     */
    private static String generateCode() {
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        return sb.toString();
    }
}
