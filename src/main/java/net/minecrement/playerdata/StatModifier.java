package net.minecrement.playerdata;

/**
 * How a stat value is applied to a running total: {@code ADD} sums into the base, {@code MULTIPLY}
 * scales the multiplier.
 */
public enum StatModifier {

    ADD,
    MULTIPLY;

}
