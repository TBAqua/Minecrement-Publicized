package net.minecrement.enchants;

import io.github.ad417.BreakInfinity.BigDouble;

/**
 * How an enchant's per-stat multiplier scales with its level and quality.
 * {@code stated} is the Level-1 / Quality-1 multiplier (e.g. 2.0 for "2x").
 * Quality multiplies the level term (Quality = 1 + QualityMulti). Returned as a BigDouble so the
 * exponential model can't overflow a double (which previously made boosted stats show Infinity).
 */
public enum ScalingModel {

    /** A: 1 + (stated - 1) * level * quality. Gentle linear ramp. */
    LINEAR {
        @Override
        public BigDouble multiplier(double stated, int level, double quality) {
            return new BigDouble(1.0 + (stated - 1.0) * level * quality);
        }
    },

    /** B: stated * level * quality. Steeper linear ramp. */
    STATED_TIMES_LEVEL {
        @Override
        public BigDouble multiplier(double stated, int level, double quality) {
            return new BigDouble(stated * level * quality);
        }
    },

    /** C: stated ^ (level * quality). Exponential snowball. */
    EXPONENTIAL {
        @Override
        public BigDouble multiplier(double stated, int level, double quality) {
            return new BigDouble(stated).pow(level * quality);
        }
    };

    /**
     * Computes the enchant multiplier under this scaling model.
     *
     * @param stated  the level-1 / quality-1 multiplier
     * @param level   the enchant level
     * @param quality the enchant quality
     * @return the resulting multiplier
     */
    public abstract BigDouble multiplier(double stated, int level, double quality);
}
