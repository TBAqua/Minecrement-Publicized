package net.minecrement.enchants;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.playerdata.PlayerDataKey;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * The six enchant types. Each affects one or more stats, and each affected stat has a
 * Level-1 multiplier ("stated") plus a {@link ScalingModel} describing how it grows with level/quality.
 */
public enum EnchantType {

    EFFICIENCY("Efficiency", "<orange>", Material.GOLDEN_PICKAXE, "Mining Speed",
            List.of(new Effect(PlayerDataKey.MINING_SPEED, 2.0, ScalingModel.EXPONENTIAL))),

    FORTUNE("Fortune", "<medium_green>", Material.LIME_DYE, "Fortune",
            List.of(new Effect(PlayerDataKey.FORTUNE, 2.0, ScalingModel.EXPONENTIAL))),

    POWER("Power", "<heavy_orange>", Material.FIRE_CHARGE, "Pickaxe Power",
            List.of(new Effect(PlayerDataKey.PICKAXE_POWER, 1.2, ScalingModel.LINEAR))),

    KNOWLEDGE("Knowledge", "<light_blue>", Material.EXPERIENCE_BOTTLE, "XP Yield",
            List.of(new Effect(PlayerDataKey.XP_YIELD, 2.0, ScalingModel.EXPONENTIAL))),

    RESTART("Restart", "<medium_red>", Material.NETHER_WART, "all Reset Layers",
            List.of(
                    new Effect(PlayerDataKey.REBIRTH, 2.0, ScalingModel.EXPONENTIAL),
                    new Effect(PlayerDataKey.PRESTIGE, 2.0, ScalingModel.EXPONENTIAL),
                    new Effect(PlayerDataKey.ASCENSION, 2.0, ScalingModel.EXPONENTIAL),
                    new Effect(PlayerDataKey.TRANSCENSION, 2.0, ScalingModel.EXPONENTIAL))),

    RUNIC("Runic", "<medium_green>", Material.HEART_OF_THE_SEA, "Rune stats",
            List.of(
                    new Effect(PlayerDataKey.RUNE_LUCK, 2.0, ScalingModel.STATED_TIMES_LEVEL),
                    new Effect(PlayerDataKey.RUNE_BULK, 2.0, ScalingModel.STATED_TIMES_LEVEL),
                    new Effect(PlayerDataKey.RUNE_SPEED, 1.1, ScalingModel.LINEAR),
                    new Effect(PlayerDataKey.RUNE_CLONE, 1.1, ScalingModel.LINEAR)));

    /**
     * One stat boosted by an enchant type.
     *
     * @param stat   the stat affected
     * @param stated the level-1 / quality-1 multiplier
     * @param model  how the multiplier scales with level and quality
     */
    public record Effect(PlayerDataKey<?> stat, double stated, ScalingModel model) {
        /**
         * @param level   the enchant level
         * @param quality the enchant quality
         * @return this effect's multiplier at the given level and quality
         */
        public BigDouble multiplier(int level, double quality) {
            return model.multiplier(stated, level, quality);
        }
    }

    private final String displayName;
    private final String color;
    private final Material material;
    private final String boostsDescription;
    private final List<Effect> effects;

    EnchantType(String displayName, String color, Material material, String boostsDescription, List<Effect> effects) {
        this.displayName = displayName;
        this.color = color;
        this.material = material;
        this.boostsDescription = boostsDescription;
        this.effects = effects;
    }

    public String getDisplayName() { return displayName; }
    public String getColor() { return color; }
    public Material getMaterial() { return material; }
    public String getBoostsDescription() { return boostsDescription; }
    public List<Effect> getEffects() { return effects; }

    /** Multiplier this enchant (at the given level/quality) applies to {@code stat}, or 1.0 if it doesn't affect it. */
    public BigDouble multiplierFor(PlayerDataKey<?> stat, int level, double quality) {
        BigDouble result = BigDouble.ONE;
        for (Effect effect : effects) {
            if (effect.stat() == stat) result = result.times(effect.multiplier(level, quality));
        }
        return result;
    }
}
