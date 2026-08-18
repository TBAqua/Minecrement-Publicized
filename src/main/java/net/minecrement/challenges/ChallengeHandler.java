package net.minecrement.challenges;

import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minestom.server.entity.Player;

import java.util.List;

/**
 * Central logic for Singularity Challenges (SC1-SC5).
 *
 * Modifiers apply while a challenge is active; SC5 ("all at once") activates SC1-4's modifiers
 * simultaneously. Rewards are permanent once completed; completing SC5 upgrades the SC1-4 reward
 * values. Challenges are completed by performing a Singularity while active.
 */
public final class ChallengeHandler {

    private ChallengeHandler() {}

    /**
     * @param player the player
     * @return the challenge numbers currently active for the player
     */
    public static List<Integer> active(Player player) {
        return PlayerData.getData(player, PlayerDataKey.ACTIVE_CHALLENGES);
    }

    /**
     * @param player the player
     * @return the challenge numbers the player has completed
     */
    public static List<Integer> completed(Player player) {
        return PlayerData.getData(player, PlayerDataKey.CHALLENGE_COMPLETIONS);
    }

    /**
     * @param player the player
     * @return whether the player has any challenge active
     */
    public static boolean anyActive(Player player) {
        return !active(player).isEmpty();
    }

    /** Whether challenge {@code sc}'s modifier is currently in effect (directly, or via an active SC5). */
    public static boolean modifierActive(Player player, int sc) {
        List<Integer> a = active(player);
        return a.contains(sc) || (sc >= 1 && sc <= 4 && a.contains(5));
    }

    /**
     * @param player the player
     * @param sc     the challenge number
     * @return whether the player has completed that challenge
     */
    public static boolean isCompleted(Player player, int sc) {
        return completed(player).contains(sc);
    }

    /**
     * @param player the player
     * @return whether the player has completed SC5 (which upgrades the SC1-4 reward values)
     */
    private static boolean sc5(Player player) {
        return isCompleted(player, 5);
    }

    /** SC1: ability cooldowns are multiplied by this (0.90, or 0.85 after SC5). */
    public static double abilityCooldownFactor(Player player) {
        if (!isCompleted(player, 1)) return 1.0;
        return sc5(player) ? 0.85 : 0.90;
    }

    /** SC2: talisman stat contributions are this much stronger (1.1x, or 1.1125x after SC5). */
    public static double talismanStrength(Player player) {
        if (!isCompleted(player, 2)) return 1.0;
        return sc5(player) ? 1.1125 : 1.1;
    }

    /** SC3: each gear piece's stats are multiplied by (rate ^ tier), compounding (1.01 base, 1.1 after SC5). */
    public static double gearTierRate(Player player) {
        if (!isCompleted(player, 3)) return 1.0;
        return sc5(player) ? 1.1 : 1.01;
    }

    /** SC4: permanent Fortune exponent reward (^1.01, or ^1.015 after SC5). */
    private static double fortuneRewardExponent(Player player) {
        if (!isCompleted(player, 4)) return 1.0;
        return sc5(player) ? 1.015 : 1.01;
    }

    /**
     * Combined Fortune exponent from challenges: the SC4 modifier (^0.5 while active) times the
     * permanent SC4 reward exponent. 1.0 when neither applies.
     */
    public static double fortuneExponent(Player player) {
        double exp = fortuneRewardExponent(player);
        if (modifierActive(player, 4)) exp *= 0.5;
        return exp;
    }

    /**
     * Applies a challenge "stronger" factor to an item stat value: multiply-type stats scale only their
     * bonus over 1, while other stats scale directly.
     *
     * @param value    the base stat value
     * @param modifier the stat's modifier type
     * @param factor   the strength factor
     * @return the strengthened value
     */
    public static double applyStrength(double value, String modifier, double factor) {
        if (factor == 1.0) return value;
        if ("multiply".equalsIgnoreCase(modifier)) return 1.0 + (value - 1.0) * factor;
        return value * factor;
    }
}
