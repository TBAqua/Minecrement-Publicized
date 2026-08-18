package net.minecrement.stats;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.ActionBar;
import net.minecrement.ui.Scoreboard;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.TabUtils;

import net.minecrement.playerdata.TreeUpgrade;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Owns player levelling: the XP-per-level curve, applying level-ups (which can consume an astronomical
 * XP balance in one update via closed-form math, in BigDouble when the balance exceeds the double
 * range), unlocking abilities at their level thresholds, and rendering the level prefix whose colour is
 * interpolated across a palette by order of magnitude.
 */
public class LevelHandler {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /** Per-order-of-magnitude colour palette (index = floor(log10(level))) the level prefix interpolates across. */
    private static final int[] LEVEL_COLORS = {
        0xDDDDDD,
        0x22DD22,
        0x2222DD,
        0xAA11DD,
        0xFFDD22,
        0xFF00FF,
        0x00FFFF,
        0xFF0000,
        0xFFEE44,
        0x55AAFF,
        0x333333,
        0xFF7700,
        0x00FF88,
        0xFF0077,
        0x77FF00,
        0x0088FF,
        0xFFFF44,
        0xFF88FF,
        0x44FFFF,
        0x9900FF,
        0xFF44CC,
        0xFF4466,
        0xFF7744,
        0xFFAA33,
        0xFFDD33,
        0xCCFF33,
        0x66FF44,
        0x33FFAA,
        0x33FFEE,
        0x33CCFF,
        0x3388FF,
        0x5566FF,
        0x8844FF,
        0xBB33FF,
        0xEE44FF,
        0xFFD700,
    };

    /** Below this many level-ups the exact per-level loop is used; above it the closed-form is used. */
    private static final long MAX_EXACT_N = 10_000L;

    /**
     * @param player the player
     * @return the XP required for the player to reach their next level
     */
    public static double getXPRequired(Player player) {
        return getXPRequired((double) PlayerData.getData(player, PlayerDataKey.LEVEL));
    }

    /**
     * @param level a level
     * @return the XP required to advance from that level to the next
     */
    public static double getXPRequired(double level) {
        return Math.floor(level * 10 * (Math.floor(level / 2) + 1)) + 10;
    }

    /**
     * Applies all affordable level-ups for a player in one pass: spends the XP, raises their level (and
     * lifetime level), doubling the gain with Duplicity, then announces it, unlocks any newly-available
     * abilities, refreshes their stats and plays the level-up cues. No-ops if they can't level.
     *
     * @param player the player to level
     */
    public static void updateLevel(Player player) {
        double level = PlayerData.getData(player, PlayerDataKey.LEVEL);
        BigDouble xp = PlayerData.getData(player, PlayerDataKey.XP);
        double multiplier = Multiplier.getLevelMultiplier(player);

        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double levelGain = treeUpgrades.containsKey(TreeUpgrade.DUPLICITY.name()) ? multiplier * 2 : multiplier;

        if (xp.lt(getXPRequired(level))) return;

        double n;
        BigDouble xpSpent;
        double xpDouble = xp.toDouble();
        if (Double.isFinite(xpDouble)) {

            n = computeMaxLevelUps(level, levelGain, xpDouble);
            if (n < 1) return;
            double spent = n <= MAX_EXACT_N ? exactTotalXP(level, levelGain, (long) n) : approxTotalXP(level, levelGain, n);
            xpSpent = new BigDouble(spent);
        } else {

            n = computeMaxLevelUpsBig(level, levelGain, xp);
            if (n < 1) return;
            xpSpent = totalXPBig(level, levelGain, n);
        }

        double newLevel = level + n * levelGain;
        BigDouble newXp = xp.sub(xpSpent);
        if (newXp.lt(BigDouble.ZERO)) newXp = BigDouble.ZERO;

        PlayerData.setData(player, PlayerDataKey.LEVEL, newLevel);
        PlayerData.setData(player, PlayerDataKey.XP, newXp);

        double lifetime = (double) PlayerData.getData(player, PlayerDataKey.LIFETIME_LEVEL) + n * levelGain;
        PlayerData.setData(player, PlayerDataKey.LIFETIME_LEVEL, lifetime);

        player.sendTitlePart(TitlePart.TIMES, Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3000), Duration.ofMillis(1000)));
        player.sendTitlePart(TitlePart.TITLE, miniMessage.deserialize("<reset><sprite:\"minecraft:items\":item/experience_bottle> <full_aqua><bold>LEVEL UP <reset><sprite:\"minecraft:items\":item/experience_bottle>"));
        player.sendTitlePart(TitlePart.SUBTITLE, miniMessage.deserialize("<light_gray>You are now <light_blue><level:" + newLevel + ":none:true:false>"));

        List<String> ownedAbilities = PlayerData.getData(player, PlayerDataKey.OWNED_ABILITIES);
        for (PickaxeAbility ability : AbilityHandler.getAll()) {
            if (newLevel >= ability.getRequiredLevel() && !ownedAbilities.contains(ability.getID())) {
                ownedAbilities.add(ability.getID());
                player.sendMessage(miniMessage.deserialize("<check> <green>You have unlocked the ")
                        .append(Objects.requireNonNull(ability.getIcon().get(DataComponents.CUSTOM_NAME)))
                        .append(miniMessage.deserialize("<green>!")));
                player.playSound(StaticSounds.ABILITY_OBTAIN.getSound());
            }
        }

        PlayerData.updateTemporaryData(player);
        player.playSound(StaticSounds.LEVEL_UP.getSound());
    }

    /**
     * Returns the maximum number of level-ups affordable with the given XP, returned as a double so it
     * can represent counts larger than a long (a huge balance buys more level-ups than a long holds, so
     * the whole balance can drain in one update). Small counts iterate exactly; large counts binary-search
     * the O(1) closed-form approximation, keeping the spent XP at or below the balance.
     *
     * @param L0 the starting level
     * @param g  the per-level-up level gain
     * @param xp the available XP
     * @return the number of level-ups affordable
     */
    private static double computeMaxLevelUps(double L0, double g, double xp) {
        if (g <= 0 || !Double.isFinite(g) || !Double.isFinite(xp) || xp <= 0) return 0;

        double estimatedFinalLevel = Math.cbrt(L0 * L0 * L0 + 3.0 * g * xp / 5.0);
        double estimatedN = (estimatedFinalLevel - L0) / g;
        if (!Double.isFinite(estimatedN) || estimatedN <= 0) return 0;

        if (estimatedN < MAX_EXACT_N) {

            long n = 0;
            double total = 0, L = L0;
            while (total + getXPRequired(L) <= xp && n < MAX_EXACT_N * 2) {
                total += getXPRequired(L);
                L += g;
                n++;
            }
            return n;
        }

        double hi = estimatedN * 2.0 + 1000.0;
        while (Double.isFinite(hi) && approxTotalXP(L0, g, hi) < xp) hi *= 2.0;

        double lo = 0;

        for (int i = 0; i < 200 && hi - lo > 1.0; i++) {
            double mid = lo + (hi - lo) / 2.0;
            if (approxTotalXP(L0, g, mid) <= xp) lo = mid;
            else hi = mid;
        }
        return Math.floor(lo);
    }

    /**
     * BigDouble variant of {@link #computeMaxLevelUps} for when the XP balance exceeds the double range.
     * Uses the same integral ({@code xp ≈ 5·(Lf³ − L0³)/(3g)}, so {@code Lf = cbrt(L0³ + 3·g·xp/5)}) with
     * the inner term kept in BigDouble; the cube root brings the final level back within double range.
     *
     * @param L0 the starting level
     * @param g  the per-level-up level gain
     * @param xp the available XP (beyond the double range)
     * @return the number of level-ups affordable
     */
    private static double computeMaxLevelUpsBig(double L0, double g, BigDouble xp) {
        if (g <= 0 || !Double.isFinite(g) || xp.lte(BigDouble.ZERO)) return 0;
        BigDouble inner = new BigDouble(L0).pow(3).add(xp.times(3.0 * g / 5.0));
        double finalLevel = inner.pow(1.0 / 3.0).toDouble();
        double estimatedN = (finalLevel - L0) / g;
        if (!Double.isFinite(estimatedN) || estimatedN < 1) return 0;
        return Math.floor(estimatedN);
    }

    /**
     * BigDouble cost of climbing {@code n} level-ups from {@code L0}, matching the integral used by
     * {@link #computeMaxLevelUpsBig}: {@code 5·(Lf³ − L0³)/(3g)}.
     *
     * @param L0 the starting level
     * @param g  the per-level-up level gain
     * @param n  the number of level-ups
     * @return the total XP cost
     */
    private static BigDouble totalXPBig(double L0, double g, double n) {
        double Lf = L0 + n * g;
        BigDouble lf3 = new BigDouble(Lf).pow(3);
        BigDouble l03 = new BigDouble(L0).pow(3);
        return lf3.sub(l03).times(5.0 / (3.0 * g));
    }

    /**
     * Exact total XP to climb {@code N} level-ups from {@code L0}, summed term by term. O(N), for small N.
     *
     * @param L0 the starting level
     * @param g  the per-level-up level gain
     * @param N  the number of level-ups
     * @return the total XP cost
     */
    private static double exactTotalXP(double L0, double g, long N) {
        double total = 0, L = L0;
        for (long k = 0; k < N; k++) {
            total += getXPRequired(L);
            L += g;
        }
        return total;
    }

    /**
     * Closed-form approximation of the total XP to climb {@code n} level-ups from {@code L0}, summing
     * the quadratic cost-per-level. O(1), with {@code n} as a double for very large counts.
     *
     * @param L0 the starting level
     * @param g  the per-level-up level gain
     * @param n  the number of level-ups
     * @return the approximate total XP cost
     */
    private static double approxTotalXP(double L0, double g, double n) {
        double sumK  = n * (n - 1.0) / 2.0;
        double sumK2 = n * (n - 1.0) * (2.0 * n - 1.0) / 6.0;
        double sumSq  = n * L0 * L0 + 2.0 * L0 * g * sumK + g * g * sumK2;
        double sumLin = n * L0 + g * sumK;
        return 5.0 * sumSq + 7.5 * sumLin + 10.0 * n;
    }

    /**
     * @param player the player
     * @return the player's bracketed, colour-coded level prefix
     */
    public static String getLevelPrefix(Player player) {
        return getLevelPrefix((double) PlayerData.getData(player, PlayerDataKey.LEVEL));
    }

    /**
     * @param level a level
     * @return the bracketed, colour-coded prefix for that level
     */
    public static String getLevelPrefix(double level) {
        return "<heavy_gray>[" + getLevelColor(level) + NumberFormatUtil.format(level) + "<reset><!italic>" + "<heavy_gray>]";
    }

    /**
     * Picks the level's colour by interpolating the {@link #LEVEL_COLORS} palette between the colours
     * for its order of magnitude, clamping to the top colour past the table.
     *
     * @param level the level
     * @return the colour as a MiniMessage hex tag
     */
    private static String getLevelColor(double level) {

        double input = Math.max(1, level);

        double logPos = Math.log10(input);

        int index1 = (int) Math.floor(logPos);
        int index2 = index1 + 1;

        if (index1 >= LEVEL_COLORS.length - 1) {
            return String.format("<#%06X>", LEVEL_COLORS[LEVEL_COLORS.length - 1]);
        }

        double ratio = logPos - index1;

        int color1 = LEVEL_COLORS[index1];
        int color2 = LEVEL_COLORS[index2];

        int finalColor = interpolateColor(color1, color2, ratio);

        return String.format("<#%06X>", finalColor);
    }

    /**
     * Linearly interpolates two packed RGB colours.
     *
     * @param c1    the first colour
     * @param c2    the second colour
     * @param ratio the blend ratio (0 = c1, 1 = c2)
     * @return the blended packed RGB colour
     */
    private static int interpolateColor(int c1, int c2, double ratio) {
        int r = (int) Math.abs(((c1 >> 16) & 0xFF) * (1 - ratio) + ((c2 >> 16) & 0xFF) * ratio);
        int g = (int) Math.abs(((c1 >> 8) & 0xFF) * (1 - ratio) + ((c2 >> 8) & 0xFF) * ratio);
        int b = (int) Math.abs((c1 & 0xFF) * (1 - ratio) + (c2 & 0xFF) * ratio);

        return (r << 16) | (g << 8) | b;
    }
}
