package net.minecrement.util;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Server-wide "global funds": players deposit Shards into a per-stat fund that levels up every
 * {@link #SHARDS_PER_LEVEL} Shards, and each fund's level grants everyone a multiplier on that stat.
 * Totals are persisted to {@code global_funds.json}, and crossing a level broadcasts to all players.
 */
public class GlobalFundHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalFundHandler.class);
    private static final File FUND_FILE = new File("global_funds.json");
    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private static final Map<PlayerDataKey<?>, Double> FUND_DATA = new HashMap<>();
    public static final double SHARDS_PER_LEVEL = 1000.0;

    /**
     * Loads the persisted fund totals from disk, if the file exists.
     */
    public static void load() {
        if (!FUND_FILE.exists()) return;
        try {
            String content = Files.readString(FUND_FILE.toPath());
            JSONObject json = new JSONObject(content);
            for (String key : json.keySet()) {
                FUND_DATA.put(PlayerDataKey.valueOf(key.toUpperCase()), json.getDouble(key));
            }
        } catch (Exception e) {
            log.error("Failed to load global funds!", e);
        }
    }

    /**
     * Writes the current fund totals to disk.
     */
    public static void save() {
        JSONObject json = new JSONObject();
        FUND_DATA.forEach((key, value) -> json.put(key.name().toLowerCase(), value));
        try {
            Files.writeString(FUND_FILE.toPath(), json.toString(2));
        } catch (IOException e) {
            log.error("Failed to save global funds!", e);
        }
    }

    /**
     * Deposits Shards into a stat's fund, persisting the new total and broadcasting if the deposit
     * pushes the fund to a new level.
     *
     * @param stat   the stat whose fund receives the deposit
     * @param amount the Shards deposited
     */
    public static void deposit(PlayerDataKey<?> stat, double amount) {
        int oldLevel = getLevel(stat);

        double current = FUND_DATA.getOrDefault(stat, 0.0);
        FUND_DATA.put(stat, current + amount);
        save();

        int newLevel = getLevel(stat);

        if (newLevel > oldLevel) {
            broadcastLevelUp(stat, newLevel);
        }
    }

    /**
     * Announces a fund level-up to all online players, refreshing their stats so the new multiplier
     * takes effect.
     *
     * @param stat  the stat whose fund levelled up
     * @param level the new fund level
     */
    private static void broadcastLevelUp(PlayerDataKey<?> stat, int level) {
        String statName = stat.name().toLowerCase();

        String message = "<medium_gold><bold>GLOBAL FUND!<reset> <gray>The <" + statName + "> <gray>fund has reached <medium_green>Level " + level + "!";

        for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            player.sendMessage("");
            player.sendMessage(miniMessage.deserialize(message));
            player.sendMessage("");
            player.playSound(StaticSounds.SUCCESS.getSound());
            PlayerData.updateTemporaryData(player);
        }
    }

    /**
     * @param stat the stat
     * @return the total Shards deposited into that stat's fund
     */
    public static double getTotalDeposited(PlayerDataKey<?> stat) {
        return FUND_DATA.getOrDefault(stat, 0.0);
    }

    /**
     * @param stat the stat
     * @return the fund's current level
     */
    public static int getLevel(PlayerDataKey<?> stat) {
        return (int) (getTotalDeposited(stat) / SHARDS_PER_LEVEL);
    }

    /**
     * Returns the global multiplier a stat's fund currently grants: XP Yield gains +0.5 per level past
     * the first, Fortune is multiplied by the level, and other stats are unaffected.
     *
     * @param stat the stat
     * @return the multiplier (1.0 when the fund has no effect)
     */
    public static double getMultiplier(PlayerDataKey<?> stat) {
        int level = getLevel(stat);
        if (level < 1) return 1.0;

        if (stat.equals(PlayerDataKey.XP_YIELD)) {
            return 1.0 + ((level - 1) * 0.5);
        }

        if (stat.equals(PlayerDataKey.FORTUNE)) {
            return (double) level;
        }

        return 1.0;
    }

    /**
     * @param stat the stat
     * @return the Shards deposited toward the next level (the remainder past the current level)
     */
    public static double getProgressToNextLevel(PlayerDataKey<?> stat) {
        return getTotalDeposited(stat) % SHARDS_PER_LEVEL;
    }
}