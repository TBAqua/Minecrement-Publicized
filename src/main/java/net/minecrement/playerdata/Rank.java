package net.minecrement.playerdata;

/**
 * Player ranks, from the default rank up through donor tiers and staff. Each rank carries a
 * MiniMessage display name and colour, a weight used for permission/priority comparisons, and a sort
 * character that orders ranks in the tab list (lower letters sort higher).
 */
public enum Rank {

    DEFAULT("<medium_gray><bold>DEFAULT<reset><medium_gray>", "<medium_gray>", 10, "AAAL"),
    OG("<light_gray><bold>OG<reset><light_gray>", "<light_gray>", 11, "AAAK"),
    VIP("<medium_green><bold>VIP<reset><medium_green>", "<medium_green>", 20, "AAAJ"),
    MVP("<medium_blue><bold>MVP<reset><medium_blue>", "<medium_blue>", 30, "AAAI"),
    ELITE("<medium_purple><bold>ELITE<reset><medium_purple>", "<medium_purple>", 40, "AAAH"),
    GODLY("<medium_gold><bold>GODLY<reset><medium_gold>", "<medium_gold>", 50, "AAAG"),
    BOOKHOLDER("<light_blue><bold>BOOKHOLDER<reset><light_blue>", "<light_blue>", 51, "AAAF"),
    HELPER("<blue><bold>HELPER<reset><blue>", "<blue>", 100, "AAAE"),
    MOD("<dark_green><bold>MOD<reset><dark_green>", "<dark_green>", 110, "AAAD"),
    JR_ADMIN("<red><bold>ADMIN<reset><red>", "<red>", 119, "AAAC"),
    ADMIN("<red><bold>ADMIN<reset><red>", "<red>", 120, "AAAB"),
    CO_OWNER("<full_red><bold>CO-OWNER<reset><full_red>", "<full_red>", 130, "AAAA");

    final String displayName;
    final String color;
    final int weight;
    final String sortChar;

    Rank(String displayName, String color, int weight, String sortChar) {
        this.displayName = displayName;
        this.color = color;
        this.weight = weight;
        this.sortChar = sortChar;
    }

    /**
     * @return the MiniMessage display name shown for this rank
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return the rank weight used for priority/permission comparisons
     */
    public int getWeight() {
        return weight;
    }

    /**
     * @return the MiniMessage colour tag for this rank
     */
    public String getColor() {
        return color;
    }

    /**
     * @return the tab-list sort character for this rank
     */
    public String getSortChar() {
        return sortChar;
    }

}
