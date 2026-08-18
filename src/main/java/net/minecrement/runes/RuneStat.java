package net.minecrement.runes;

/**
 * One stat granted by a rune. The effective value is {@code base} plus the result of evaluating the
 * {@code valueScaling} formula against the owned rune count, optionally clamped to {@code cap}, and
 * applied to the target stat either additively or multiplicatively per {@code modifier}.
 *
 * @param base         the flat base value before scaling
 * @param valueScaling an exp4j formula in {@code amount} (the owned rune count) added to the base
 * @param cap          the maximum effective value, or 0 for no cap
 * @param modifier     how the value applies — {@code "multiply"} or additive otherwise
 */
public record RuneStat(
        double base,
        String valueScaling,
        double cap,
        String modifier
) {}