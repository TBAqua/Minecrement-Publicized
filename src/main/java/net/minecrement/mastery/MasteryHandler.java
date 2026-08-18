package net.minecrement.mastery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.blocks.BlockHandler;
import net.minecrement.blocks.CustomBlock;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.runes.OpenableRune;
import net.minecrement.runes.RuneHandler;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-mine and per-rune Mastery. Each block (mine) and each rune accumulates its own Mastery XP,
 * which maps to a level 1-8. Bonuses:
 * <ul>
 *   <li>Block mastery raises that mine's base Coins &amp; XP to ^(1 + 0.0125*level), capped at ^1.1
 *       (^1.11 once every mine is maxed).</li>
 *   <li>Every 5 maxed mines grants ^1.05 (i.e. +0.01/mine) to the player's Fortune &amp; XP Yield.</li>
 *   <li>Rune mastery does the same shape but for Rune Luck &amp; Bulk (per-rune local exponent plus a
 *       global per-maxed-rune exponent).</li>
 * </ul>
 */
public final class MasteryHandler {

    private MasteryHandler() {}

    private static final MiniMessage MM = CustomMiniMessage.INSTANCE;

    /** Mastery XP required to REACH each level 1..8. */
    public static final double[] LEVEL_THRESHOLDS = {50, 250, 1000, 5000, 25000, 100000, 250000, 1000000};

    /** Highest reachable mastery level (8). */
    public static final int MAX_LEVEL = LEVEL_THRESHOLDS.length;

    /** Per-level coin/xp (or rune luck/bulk) exponent added per mastery level. */
    private static final double PER_LEVEL_EXPONENT = 0.0125;

    /** Cap on the local bonus exponent (0.1, i.e. a ^1.1 cap). */
    private static final double MAX_BONUS_EXPONENT = PER_LEVEL_EXPONENT * MAX_LEVEL;

    /** Multiplier applied to the local bonus once the whole category is maxed (cap becomes ^1.11). */
    private static final double ALL_MAXED_MULTIPLIER = 1.1;

    /** Maxed mines/runes are counted toward the global bonus in groups of this size. */
    private static final int MAXED_GLOBAL_GROUP_SIZE = 5;

    /** Exponent added per full group of maxed mines/runes (+0.05 each). */
    private static final double MAXED_GLOBAL_PER_GROUP = 0.05;

    /**
     * @param xp accumulated Mastery XP
     * @return the mastery level (0..8) that amount of XP corresponds to
     */
    public static int levelForXp(double xp) {
        int level = 0;
        for (double threshold : LEVEL_THRESHOLDS) {
            if (xp >= threshold) level++;
            else break;
        }
        return level;
    }

    /**
     * @param level the current level
     * @return the Mastery XP required to reach the next level, or -1 if already at max
     */
    public static double xpForNextLevel(int level) {
        if (level >= MAX_LEVEL) return -1;
        return LEVEL_THRESHOLDS[level];
    }

    /**
     * @param player  the player
     * @param blockId the mine/block id
     * @return the player's accumulated Mastery XP for that mine
     */
    public static double getBlockMasteryXp(Player player, String blockId) {
        return PlayerData.getData(player, PlayerDataKey.BLOCK_MASTERY_XP).getOrDefault(blockId, 0.0);
    }

    /**
     * @param player  the player
     * @param blockId the mine/block id
     * @return the player's mastery level for that mine
     */
    public static int getBlockMasteryLevel(Player player, String blockId) {
        return levelForXp(getBlockMasteryXp(player, blockId));
    }

    /**
     * Adds Mastery XP to a mine and announces a level-up if one is crossed. Non-positive amounts are
     * ignored.
     *
     * @param player  the player gaining XP
     * @param blockId the mine/block id
     * @param amount  the Mastery XP to add
     */
    public static void addBlockMasteryXp(Player player, String blockId, double amount) {
        if (amount <= 0) return;
        Map<String, Double> map = new HashMap<>(PlayerData.getData(player, PlayerDataKey.BLOCK_MASTERY_XP));
        int oldLevel = levelForXp(map.getOrDefault(blockId, 0.0));
        map.merge(blockId, amount, Double::sum);
        int newLevel = levelForXp(map.get(blockId));
        PlayerData.setData(player, PlayerDataKey.BLOCK_MASTERY_XP, map);
        if (newLevel > oldLevel) {
            CustomBlock block = BlockHandler.getBlock(blockId);
            String name = block != null && block.displayName() != null && !block.displayName().isEmpty()
                    ? block.displayName() : blockId;
            notifyLevelUp(player, name, newLevel, false);
        }
    }

    /**
     * @param player the player
     * @return how many mines the player has mastered to the max level
     */
    public static int maxedBlockCount(Player player) {
        Map<String, Double> map = PlayerData.getData(player, PlayerDataKey.BLOCK_MASTERY_XP);
        int count = 0;
        for (CustomBlock block : BlockHandler.getBlocks()) {
            if (levelForXp(map.getOrDefault(block.id(), 0.0)) >= MAX_LEVEL) count++;
        }
        return count;
    }

    /**
     * @param player the player
     * @return {@code true} if every mine is mastered to the max level (false when there are no mines)
     */
    public static boolean allBlocksMaxed(Player player) {
        java.util.List<CustomBlock> blocks = BlockHandler.getBlocks();
        if (blocks.isEmpty()) return false;
        Map<String, Double> map = PlayerData.getData(player, PlayerDataKey.BLOCK_MASTERY_XP);
        for (CustomBlock block : blocks) {
            if (levelForXp(map.getOrDefault(block.id(), 0.0)) < MAX_LEVEL) return false;
        }
        return true;
    }

    /**
     * Exponent applied to a mine's base Coins &amp; XP when it is broken, as {@code ^(1 + bonus)} with
     * the bonus capped (and boosted once every mine is maxed).
     *
     * @param player  the player
     * @param blockId the mine/block id
     * @return the local coin/xp exponent for that mine
     */
    public static double blockMasteryExponent(Player player, String blockId) {
        int level = getBlockMasteryLevel(player, blockId);
        return localExponent(level, allBlocksMaxed(player));
    }

    /**
     * @param player the player
     * @return the global exponent applied to Fortune &amp; XP Yield from maxed mines (+0.05 per full group of 5)
     */
    public static double maxedBlocksExponent(Player player) {
        return 1.0 + MAXED_GLOBAL_PER_GROUP * (maxedBlockCount(player) / MAXED_GLOBAL_GROUP_SIZE);
    }

    /**
     * @param player the player
     * @param runeId the rune id
     * @return the player's accumulated Mastery XP for that rune
     */
    public static double getRuneMasteryXp(Player player, String runeId) {
        return PlayerData.getData(player, PlayerDataKey.RUNE_MASTERY_XP).getOrDefault(runeId, 0.0);
    }

    /**
     * @param player the player
     * @param runeId the rune id
     * @return the player's mastery level for that rune
     */
    public static int getRuneMasteryLevel(Player player, String runeId) {
        return levelForXp(getRuneMasteryXp(player, runeId));
    }

    /**
     * Adds Mastery XP to a rune and announces a level-up if one is crossed. Non-positive amounts are
     * ignored.
     *
     * @param player the player gaining XP
     * @param runeId the rune id
     * @param amount the Mastery XP to add
     */
    public static void addRuneMasteryXp(Player player, String runeId, double amount) {
        if (amount <= 0) return;
        Map<String, Double> map = new HashMap<>(PlayerData.getData(player, PlayerDataKey.RUNE_MASTERY_XP));
        int oldLevel = levelForXp(map.getOrDefault(runeId, 0.0));
        map.merge(runeId, amount, Double::sum);
        int newLevel = levelForXp(map.get(runeId));
        PlayerData.setData(player, PlayerDataKey.RUNE_MASTERY_XP, map);
        if (newLevel > oldLevel) {
            String name = runeId.toUpperCase().replace("_", " ");
            notifyLevelUp(player, name, newLevel, true);
        }
    }

    /**
     * @param player the player
     * @return how many runes the player has mastered to the max level
     */
    public static int maxedRuneCount(Player player) {
        Map<String, Double> map = PlayerData.getData(player, PlayerDataKey.RUNE_MASTERY_XP);
        int count = 0;
        for (OpenableRune rune : RuneHandler.getOpenableRunes()) {
            if (levelForXp(map.getOrDefault(rune.id(), 0.0)) >= MAX_LEVEL) count++;
        }
        return count;
    }

    /**
     * @param player the player
     * @return {@code true} if every rune is mastered to the max level (false when there are no runes)
     */
    public static boolean allRunesMaxed(Player player) {
        java.util.List<OpenableRune> runes = RuneHandler.getOpenableRunes();
        if (runes.isEmpty()) return false;
        Map<String, Double> map = PlayerData.getData(player, PlayerDataKey.RUNE_MASTERY_XP);
        for (OpenableRune rune : runes) {
            if (levelForXp(map.getOrDefault(rune.id(), 0.0)) < MAX_LEVEL) return false;
        }
        return true;
    }

    /**
     * Exponent applied to Rune Luck &amp; Bulk while opening this rune, as {@code ^(1 + bonus)} with
     * the bonus capped (and boosted once every rune is maxed).
     *
     * @param player the player
     * @param runeId the rune id
     * @return the local rune luck/bulk exponent for that rune
     */
    public static double runeMasteryExponent(Player player, String runeId) {
        int level = getRuneMasteryLevel(player, runeId);
        return localExponent(level, allRunesMaxed(player));
    }

    /**
     * @param player the player
     * @return the global exponent applied to Rune Luck &amp; Bulk from maxed runes (+0.05 per full group of 5)
     */
    public static double maxedRunesExponent(Player player) {
        return 1.0 + MAXED_GLOBAL_PER_GROUP * (maxedRuneCount(player) / MAXED_GLOBAL_GROUP_SIZE);
    }

    /**
     * Announces a mine/rune Mastery level gain. A normal level-up sends a personal message and plop
     * sound; reaching the max level broadcasts server-wide with a challenge-complete sound; and
     * reaching the max level that completes EVERY mastery sends a special "perfected" announcement
     * with a totem sound instead.
     *
     * @param player      the player who levelled up
     * @param displayName the mine/rune display name
     * @param newLevel    the level just reached
     * @param isRune      {@code true} if a rune mastery, {@code false} for a mine
     */
    private static void notifyLevelUp(Player player, String displayName, int newLevel, boolean isRune) {
        if (newLevel < MAX_LEVEL) {
            player.sendMessage(MM.deserialize("<!italic><check> <gray>Your <medium_green>" + displayName
                    + " <gray>Mastery is now <medium_yellow>Level " + newLevel + "<gray>!"));
            player.playSound(StaticSounds.MASTERY_LEVEL_UP.getSound());
            return;
        }

        String diamond = StaticSymbols.DIAMOND.getSymbol();
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        String coloredName = rank.getColor() + player.getUsername();
        if (allBlocksMaxed(player) && allRunesMaxed(player)) {
            Component message = MM.deserialize("<!italic><medium_green><bold>" + diamond
                    + " MASTERY PERFECTED! " + diamond + " <reset>" + coloredName
                    + " <gray>has mastered <medium_green>every mine and rune <gray>to <medium_yellow>Level "
                    + MAX_LEVEL + "<gray>!");
            for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                online.sendMessage(message);
                online.playSound(StaticSounds.MASTERY_ALL_COMPLETE.getSound());
            }
        } else {
            String type = isRune ? "Rune" : "Mine";
            Component message = MM.deserialize("<!italic><medium_yellow><bold>" + diamond
                    + " MASTERY! <reset>" + coloredName + " <gray>maxed out their <medium_green>"
                    + displayName + " <gray>" + type + " Mastery <gray>(<medium_yellow>Level " + MAX_LEVEL + "<gray>)!");
            for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                online.sendMessage(message);
                online.playSound(StaticSounds.CHALLENGE_COMPLETE.getSound());
            }
        }
    }

    /**
     * The local per-mine/per-rune exponent: {@code 1 + min(0.0125*level, 0.1)}, multiplied by 1.1 when
     * everything in that category is maxed.
     *
     * @param level    the mastery level
     * @param allMaxed whether the whole category (all mines, or all runes) is maxed
     * @return the local exponent
     */
    private static double localExponent(int level, boolean allMaxed) {
        double bonus = Math.min(PER_LEVEL_EXPONENT * level, MAX_BONUS_EXPONENT);
        if (allMaxed) bonus *= ALL_MAXED_MULTIPLIER;
        return 1.0 + bonus;
    }
}
