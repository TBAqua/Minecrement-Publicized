package net.minecrement.runes;

import net.minecrement.playerdata.PlayerDataKey;

import java.util.Map;

/**
 * A single rune of a given rarity that an {@link OpenableRune} can produce. Carries its id, display
 * name and colour, the roll weight that sets how often it appears, the per-stat bonuses it grants,
 * and whether it is a secret (rare) rune.
 *
 * @param id          the unique rune id
 * @param displayName the human-readable name
 * @param colorTag    the MiniMessage colour tag for the name
 * @param weight      the roll weight relative to the other runes it can roll against
 * @param stats       the stat bonuses this rune grants, keyed by the stat they affect
 * @param isSecret    whether this is a secret rune
 */
public record Rune(
        String id,
        String displayName,
        String colorTag,
        double weight,
        Map<PlayerDataKey<?>, RuneStat> stats,
        boolean isSecret
) {}