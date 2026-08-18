package net.minecrement.playerdata;

import net.minestom.server.item.Material;

import java.util.concurrent.ThreadLocalRandom;

/**
 * A rollable player trait, from {@link #NONE} up through D, C, B, A, S and S+. Each trait bundles its
 * display name and colour, an icon material, a weight for flat rolls, and the bonuses it grants:
 * Fortune (as a multiplier or, for the top tiers, an exponent), XP yield, rune luck/bulk multipliers
 * and flat additions to rune clone and talisman luck. Traits can be rolled flat (by weight) or rolled
 * up one tier at a time with diminishing odds.
 */
public enum Trait {

    NONE  ("None", "<gray>",          Material.GRAY_DYE,        46,  1.0,  1.0,  1.0,  1.0,  1.0,  0, 0),
    D     ("D",    "<white>",         Material.WHITE_DYE,       240, 1.1,  1.0,  1.0,  1.0,  1.0,  0, 0),
    C     ("C",    "<medium_green>",  Material.LIME_DYE,        120, 1.25, 1.0,  1.1,  1.0,  1.0,  0, 0),
    B     ("B",    "<light_blue>",    Material.LIGHT_BLUE_DYE,  60,  1.5,  1.0,  1.25, 1.1,  1.0,  0, 0),
    A     ("A",    "<medium_purple>", Material.PURPLE_DYE,      30,  2.0,  1.0,  1.5,  1.25, 1.1,  0, 0),
    S     ("S",    "<medium_gold>",   Material.GOLD_INGOT,      3,   1.0,  1.05, 2.0,  1.5,  1.25, 1, 0),
    S_PLUS("S+",   "<full_red>",      Material.NETHER_STAR,     1,   1.0,  1.1,  3.0,  2.0,  1.5,  2, 1);

    public static final int TOTAL_WEIGHT = 500;

    private final String displayName;
    private final String colorTag;
    private final Material material;
    private final int weight;
    private final double fortuneMultiplier;
    private final double fortuneExponent;
    private final double xpYieldMultiplier;
    private final double runeLuckMultiplier;
    private final double runeBulkMultiplier;
    private final int runeCloneAdd;
    private final int talismanLuckAdd;

    Trait(String displayName, String colorTag, Material material, int weight,
          double fortuneMultiplier, double fortuneExponent,
          double xpYieldMultiplier, double runeLuckMultiplier, double runeBulkMultiplier,
          int runeCloneAdd, int talismanLuckAdd) {
        this.displayName = displayName;
        this.colorTag = colorTag;
        this.material = material;
        this.weight = weight;
        this.fortuneMultiplier = fortuneMultiplier;
        this.fortuneExponent = fortuneExponent;
        this.xpYieldMultiplier = xpYieldMultiplier;
        this.runeLuckMultiplier = runeLuckMultiplier;
        this.runeBulkMultiplier = runeBulkMultiplier;
        this.runeCloneAdd = runeCloneAdd;
        this.talismanLuckAdd = talismanLuckAdd;
    }

    /**
     * Rolls a trait flat, picking one at random weighted by {@link #weight} out of {@link #TOTAL_WEIGHT}.
     *
     * @return the rolled trait, falling back to {@link #NONE}
     */
    public static Trait roll() {
        int roll = ThreadLocalRandom.current().nextInt(TOTAL_WEIGHT);
        int cumulative = 0;
        for (Trait t : values()) {
            cumulative += t.weight;
            if (roll < cumulative) return t;
        }
        return NONE;
    }

    /**
     * @return the next tier up, or {@code null} if this is already the highest ({@link #S_PLUS})
     */
    public Trait getNext() {
        Trait[] vals = values();
        int i = ordinal();
        return i < vals.length - 1 ? vals[i + 1] : null;
    }

    /**
     * Per-step chance of advancing to the next tier in {@link #rollFrom}, independent of the flat
     * weights. The expected number of rolls per step rises sharply with tier
     * (NONE→D 1, D→C 3, C→B 6, B→A 15, A→S 50, S→S+ 175, totalling 250).
     *
     * @param current the trait being rolled up from
     * @return the probability in [0, 1] of advancing one tier
     */
    private static double advanceChance(Trait current) {
        return switch (current) {
            case NONE   -> 1.0;
            case D      -> 1.0 / 3;
            case C      -> 1.0 / 6;
            case B      -> 1.0 / 15;
            case A      -> 1.0 / 50;
            case S      -> 1.0 / 175;
            case S_PLUS -> 0.0;
        };
    }

    /**
     * Rolls a single upgrade step from the current trait: NONE always becomes D, the top tier stays
     * put, and every other tier advances with {@link #advanceChance} odds or otherwise stays the same.
     *
     * @param current the player's current trait
     * @return the trait after one roll step
     */
    public static Trait rollFrom(Trait current) {
        if (current == NONE) return D;
        Trait next = current.getNext();
        if (next == null) return current;
        return ThreadLocalRandom.current().nextDouble() < advanceChance(current) ? next : current;
    }

    /**
     * @return a human-readable percentage chance of advancing from this trait to the next tier
     */
    public String getAdvanceChanceDisplay() {
        return switch (this) {
            case NONE   -> "100%";
            case D      -> "33.3%";
            case C      -> "16.7%";
            case B      -> "6.7%";
            case A      -> "2%";
            case S      -> "0.57%";
            case S_PLUS -> "—";
        };
    }

    public String getDisplayName()        { return displayName; }
    public String getColorTag()           { return colorTag; }
    public Material getMaterial()         { return material; }
    public int getWeight()                { return weight; }
    public double getFortuneMultiplier()  { return fortuneMultiplier; }
    public double getFortuneExponent()    { return fortuneExponent; }
    public double getXpYieldMultiplier()  { return xpYieldMultiplier; }
    public double getRuneLuckMultiplier() { return runeLuckMultiplier; }
    public double getRuneBulkMultiplier() { return runeBulkMultiplier; }
    public int getRuneCloneAdd()          { return runeCloneAdd; }
    public int getTalismanLuckAdd()       { return talismanLuckAdd; }

    /**
     * @return the chance of reaching this trait as a roll-up display string (NONE shows {@code "Start"})
     */
    public String getChanceDisplay() {
        return switch (this) {
            case NONE   -> "Start";
            case D      -> "100%";
            case C      -> "33.3%";
            case B      -> "16.7%";
            case A      -> "6.7%";
            case S      -> "2%";
            case S_PLUS -> "0.57%";
        };
    }

    /**
     * @return the odds of reaching this trait as a "1/N" display string
     */
    public String getOddsDisplay() {
        return switch (this) {
            case NONE   -> "—";
            case D      -> "1/1";
            case C      -> "1/3";
            case B      -> "1/6";
            case A      -> "1/15";
            case S      -> "1/50";
            case S_PLUS -> "1/175";
        };
    }
}
