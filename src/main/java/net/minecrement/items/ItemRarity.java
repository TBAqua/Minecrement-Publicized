package net.minecrement.items;

/**
 * Item rarity tiers, from Common up to Secret, each carrying the MiniMessage colour used to display it.
 */
public enum ItemRarity {

    COMMON("<light_gray>"),
    UNCOMMON("<medium_green>"),
    RARE("<medium_blue>"),
    EPIC("<magenta_purple>"),
    LEGENDARY("<medium_gold>"),
    MYTHIC("<magenta>"),
    DIVINE("<full_aqua>"),
    SPECIAL("<full_red>"),
    GODLY("<medium_yellow>"),
    ASCENDED("<heavy_gray>"),
    SECRET("<medium_purple>");

    private final String color;

    ItemRarity(String displayName) {
        this.color = displayName;
    }

    /**
     * @return the MiniMessage colour tag for this rarity
     */
    public String getColor() {
        return color;
    }
}
