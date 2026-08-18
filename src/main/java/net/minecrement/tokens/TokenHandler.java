package net.minecrement.tokens;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minestom.server.entity.Player;

/**
 * The Token upgrade tree (/tokens). Tokens are earned passively (1/min × Token Yield) and spent on
 * repeatable node upgrades. Effects are read by {@link net.minecrement.multiplier.Multiplier}.
 */
public final class TokenHandler {

    private TokenHandler() {}

    /**
     * A repeatable Token upgrade. Each node carries the level key it stores, a cap (-1 meaning
     * unlimited), a base cost and a per-upgrade cost scaling factor.
     */
    public enum Node {
        TOKEN_YIELD_MULT(PlayerDataKey.TOKEN_YIELD_MULT_LEVEL, -1, 1, 5),
        XP_YIELD_MULT(PlayerDataKey.TOKEN_XP_YIELD_LEVEL, 10, 1, 7),
        FORTUNE_MULT(PlayerDataKey.TOKEN_FORTUNE_LEVEL, 10, 1, 7),
        MASTERY_YIELD_MULT(PlayerDataKey.TOKEN_MASTERY_YIELD_LEVEL, 10, 5, 5);

        private final PlayerDataKey<Long> levelKey;
        private final int cap;
        private final double baseCost;
        private final double scaling;

        Node(PlayerDataKey<Long> levelKey, int cap, double baseCost, double scaling) {
            this.levelKey = levelKey;
            this.cap = cap;
            this.baseCost = baseCost;
            this.scaling = scaling;
        }

        public PlayerDataKey<Long> levelKey() { return levelKey; }
        public int cap() { return cap; }

        /** @return whether this node has no level cap */
        public boolean uncapped() { return cap < 0; }

        /** @return the player's current level in this node */
        public long level(Player player) { return PlayerData.getData(player, levelKey); }

        /** @return whether the player has reached this node's level cap */
        public boolean atCap(Player player) { return !uncapped() && level(player) >= cap; }

        /** Cost to buy the NEXT level: baseCost × scaling^currentLevel. */
        public BigDouble cost(Player player) {
            return new BigDouble(baseCost).times(new BigDouble(scaling).pow(level(player)));
        }
    }

    /** +^0.01 Fortune per Fortune-node level (base ^1). */
    public static double fortuneExponent(Player player) {
        return 1.0 + 0.01 * (long) PlayerData.getData(player, PlayerDataKey.TOKEN_FORTUNE_LEVEL);
    }

    /** +^0.01 XP Yield per XP-node level (base ^1). */
    public static double xpYieldExponent(Player player) {
        return 1.0 + 0.01 * (long) PlayerData.getData(player, PlayerDataKey.TOKEN_XP_YIELD_LEVEL);
    }

    /** ×2.125 Token Yield per Token-Yield-node level. */
    public static BigDouble tokenYieldMultiplier(Player player) {
        return new BigDouble(2.125).pow(PlayerData.getData(player, PlayerDataKey.TOKEN_YIELD_MULT_LEVEL));
    }

    /** ×1.1 Mastery XP Yield per Mastery-node level. */
    public static BigDouble masteryYieldMultiplier(Player player) {
        return new BigDouble(1.1).pow(PlayerData.getData(player, PlayerDataKey.TOKEN_MASTERY_YIELD_LEVEL));
    }
}
