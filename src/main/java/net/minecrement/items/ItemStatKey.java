package net.minecrement.items;

import net.minecrement.playerdata.PlayerDataKey;

/**
 * The stats an item can carry. Most map directly to a {@link PlayerDataKey}; {@code ID} and
 * {@code TALISMAN_DROP_CHANCE} are metadata keys with no backing player stat ({@code getKey()} is
 * {@code null} for those).
 */
public enum ItemStatKey {

    FORTUNE,
    WALK_SPEED,
    MINING_SPEED,
    PICKAXE_POWER,
    XP_YIELD,
    TALISMAN_LUCK,
    ID,
    TALISMAN_DROP_CHANCE;

    final PlayerDataKey<?> key;

    ItemStatKey() {
        if (this.name().equals("TALISMAN_DROP_CHANCE") || this.name().equals("ID")) {
            this.key = null;
        } else {
            this.key = PlayerDataKey.valueOf(this.name());
        }
    }

    /**
     * @return the player stat this key maps to, or {@code null} for the metadata keys
     */
    public PlayerDataKey<?> getKey() {
        return key;
    }

}
