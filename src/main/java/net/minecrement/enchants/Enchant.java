package net.minecrement.enchants;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.playerdata.PlayerDataKey;

import java.util.UUID;

/**
 * A single enchant instance owned by a player. Level (1-5) is rolled on creation;
 * quality is baked in at creation from the player's Quality Multi (quality = 1 + QualityMulti).
 * Encoded for storage as "uuid|TYPE|level|quality".
 */
public record Enchant(String id, EnchantType type, int level, double quality) {

    private static final String DELIMITER = "\\|";

    /**
     * Creates a new enchant with a fresh random id.
     *
     * @param type    the enchant type
     * @param level   the rolled level (1-5)
     * @param quality the baked-in quality
     * @return the new enchant
     */
    public static Enchant create(EnchantType type, int level, double quality) {
        return new Enchant(UUID.randomUUID().toString(), type, level, quality);
    }

    /**
     * @return the storage string for this enchant ({@code "uuid|TYPE|level|quality"})
     */
    public String encode() {
        return id + "|" + type.name() + "|" + level + "|" + quality;
    }

    /** Decodes a stored string, or returns null if malformed (e.g. an enchant type that no longer exists). */
    public static Enchant decode(String encoded) {
        if (encoded == null) return null;
        String[] parts = encoded.split(DELIMITER);
        if (parts.length != 4) return null;
        try {
            return new Enchant(parts[0], EnchantType.valueOf(parts[1]), Integer.parseInt(parts[2]), Double.parseDouble(parts[3]));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Multiplier this enchant applies to {@code stat} (1.0 if it doesn't affect it). */
    public BigDouble multiplierFor(PlayerDataKey<?> stat) {
        return type.multiplierFor(stat, level, quality);
    }
}
