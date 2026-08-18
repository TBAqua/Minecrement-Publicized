package net.minecrement.playerdata;

/**
 * Lifetime bucket a {@link PlayerDataKey} belongs to. {@code TEMPORARY} values are recomputed each
 * tick and never saved, {@code SEASONAL} values reset when a season ends, and {@code PERSISTENT}
 * values follow the player forever.
 */
public enum PlayerDataDuration {
    TEMPORARY,
    SEASONAL,
    PERSISTENT;
}
