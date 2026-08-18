package net.minecrement.playerdata;

import io.github.ad417.BreakInfinity.BigDouble;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Every purchasable upgrade node across the game's progression trees — the Prestige/Ascension and
 * rune branches, the Transcension tree, Team upgrades, the Singularity tree and the repeatable
 * Break-Singularity upgrades. Each node declares the stat it boosts (and by how much, as an add or
 * multiply), the currency and amount it costs, its prerequisite node(s), its level cap and an
 * optional description. Team and repeatable upgrades additionally carry cost/value formulas evaluated
 * per level. Several delegating constructors keep the simple single-level nodes terse while the
 * master constructor backs the formula-driven ones.
 */
public enum TreeUpgrade {

    FORTUNE_MULTIPLIER_1(PlayerDataKey.FORTUNE, 2, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 10, null, 1),
    WALK_SPEED_1(PlayerDataKey.WALK_SPEED, 0.5, StatModifier.ADD, PlayerDataKey.PRESTIGE, 25, FORTUNE_MULTIPLIER_1, 1),
    MINING_SPEED_1(PlayerDataKey.MINING_SPEED, 1.25, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 50, WALK_SPEED_1, 1),
    COIN_MULTIPLIER_1(PlayerDataKey.COINS, 1.5, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 100, MINING_SPEED_1, 1),
    REBIRTH_MULTIPLIER_1(PlayerDataKey.REBIRTH, 2, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 250, COIN_MULTIPLIER_1, 1),
    FORTUNE_MULTIPLIER_2(PlayerDataKey.FORTUNE, 2, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 500, REBIRTH_MULTIPLIER_1, 1),
    PRESTIGE_MULTIPLIER_1(PlayerDataKey.PRESTIGE, 1.5, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E3D, FORTUNE_MULTIPLIER_2, 1),
    FORTUNE_MULTIPLIER_3(PlayerDataKey.FORTUNE, 1.5, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 5E4D, PRESTIGE_MULTIPLIER_1, 1),
    MINING_SPEED_2(PlayerDataKey.MINING_SPEED, 1.25, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E5D, FORTUNE_MULTIPLIER_3, 1),
    REBIRTH_MULTIPLIER_2(PlayerDataKey.REBIRTH, 1.5, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E6D, MINING_SPEED_2, 1),
    XP_UPGRADE_1(PlayerDataKey.XP_YIELD, 1.5, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E7D, REBIRTH_MULTIPLIER_2, 1),
    REBIRTH_MULTIPLIER_3(PlayerDataKey.REBIRTH, 2, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E8D, XP_UPGRADE_1, 1),
    PRESTIGE_MULTIPLIER_2(PlayerDataKey.PRESTIGE, 1.5, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E9D, REBIRTH_MULTIPLIER_3, 1),
    PRESTIGE_MULTIPLIER_3(PlayerDataKey.PRESTIGE, 2, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E10D, PRESTIGE_MULTIPLIER_2, 1),

    PRESTIGE_MULTIPLIER_4(PlayerDataKey.PRESTIGE, 2, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 1, null, 1),
    ASCENSION_MULTIPLIER_1(PlayerDataKey.ASCENSION, 1.5, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 5, PRESTIGE_MULTIPLIER_4, 1),
    ASCENSION_MULTIPLIER_2(PlayerDataKey.ASCENSION, 1.5, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 10, ASCENSION_MULTIPLIER_1, 1),
    REBIRTH_MULTIPLIER_4(PlayerDataKey.REBIRTH, 4, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 25, ASCENSION_MULTIPLIER_2, 1),
    FORTUNE_MULTIPLIER_4(PlayerDataKey.FORTUNE, 5, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 75, REBIRTH_MULTIPLIER_4, 1),
    KEEP_TIER_50(PlayerDataKey.NONE, 1.5, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 500, FORTUNE_MULTIPLIER_4, 1),
    XP_UPGRADE_2(PlayerDataKey.XP_YIELD, 1.3, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 1E3, KEEP_TIER_50, 1),
    XP_UPGRADE_3(PlayerDataKey.XP_YIELD, 1.3, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 1E4, XP_UPGRADE_2, 1),
    MINING_SPEED_3(PlayerDataKey.MINING_SPEED, 1.5, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 3E4, XP_UPGRADE_3, 1),
    FORTUNE_MULTIPLIER_5(PlayerDataKey.FORTUNE, 4, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 1E5, MINING_SPEED_3, 1),
    ASCENSION_MULTIPLIER_3(PlayerDataKey.ASCENSION, 1.5, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 3E5, FORTUNE_MULTIPLIER_5, 1),
    PRESTIGE_MULTIPLIER_5(PlayerDataKey.PRESTIGE, 2, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 1E6, ASCENSION_MULTIPLIER_3, 1),
    XP_UPGRADE_4(PlayerDataKey.XP_YIELD, 2, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 3E6, PRESTIGE_MULTIPLIER_5, 1),
    ASCENSION_MULTIPLIER_4(PlayerDataKey.ASCENSION, 1.5, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 1E7, XP_UPGRADE_4, 1),

    RUNE_LUCK_REBIRTH(PlayerDataKey.RUNE_LUCK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.REBIRTH, 1E9, null, 1),
    RUNE_BULK_REBIRTH(PlayerDataKey.RUNE_BULK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.REBIRTH, 5E9, RUNE_LUCK_REBIRTH, 1),
    RUNE_SPEED_REBIRTH(PlayerDataKey.RUNE_SPEED, 2.0, StatModifier.ADD, PlayerDataKey.REBIRTH, 1E10, RUNE_BULK_REBIRTH, 1),
    RUNE_CLONE_REBIRTH(PlayerDataKey.RUNE_CLONE, 1.0, StatModifier.ADD, PlayerDataKey.REBIRTH, 5E10, RUNE_SPEED_REBIRTH, 1),

    RUNE_LUCK_PRESTIGE(PlayerDataKey.RUNE_LUCK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 5E10, PRESTIGE_MULTIPLIER_3, 1),
    RUNE_BULK_PRESTIGE(PlayerDataKey.RUNE_BULK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.PRESTIGE, 1E11, RUNE_LUCK_PRESTIGE, 1),
    RUNE_SPEED_PRESTIGE(PlayerDataKey.RUNE_SPEED, 2.0, StatModifier.ADD, PlayerDataKey.PRESTIGE, 5E11, RUNE_BULK_PRESTIGE, 1),
    RUNE_CLONE_PRESTIGE(PlayerDataKey.RUNE_CLONE, 1.0, StatModifier.ADD, PlayerDataKey.PRESTIGE, 1E12, RUNE_SPEED_PRESTIGE, 1),
    REBIRTH_AUTO_GAIN(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.PRESTIGE, 1E14, RUNE_CLONE_PRESTIGE, 1,
            "<!italic><gray>Automatically gain <white>1% <gray>of your highest <rebirth> <gray>each second!"),

    RUNE_LUCK_ASCENSION(PlayerDataKey.RUNE_LUCK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 5E7, ASCENSION_MULTIPLIER_4, 1),
    RUNE_BULK_ASCENSION(PlayerDataKey.RUNE_BULK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.ASCENSION, 2E8, RUNE_LUCK_ASCENSION, 1),
    RUNE_SPEED_ASCENSION(PlayerDataKey.RUNE_SPEED, 2.0, StatModifier.ADD, PlayerDataKey.ASCENSION, 5E8, RUNE_BULK_ASCENSION, 1),
    RUNE_CLONE_ASCENSION(PlayerDataKey.RUNE_CLONE, 1.0, StatModifier.ADD, PlayerDataKey.ASCENSION, 1E9, RUNE_SPEED_ASCENSION, 1),
    PRESTIGE_AUTO_GAIN(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.ASCENSION, 1E11, RUNE_CLONE_ASCENSION, 1,
            "<!italic><gray>Automatically gain <white>1% <gray>of your highest <prestige> <gray>each second!"),

    PRESTIGE_MULTIPLIER_6(PlayerDataKey.PRESTIGE, 2.5, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 1, null, 1),
    TRANSCENSION_MULTIPLIER_1(PlayerDataKey.TRANSCENSION, 2.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 5, PRESTIGE_MULTIPLIER_6, 1),
    TRANSCENSION_MULTIPLIER_2(PlayerDataKey.TRANSCENSION, 2.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 10, TRANSCENSION_MULTIPLIER_1, 1),
    REBIRTH_MULTIPLIER_5(PlayerDataKey.REBIRTH, 5.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 25, TRANSCENSION_MULTIPLIER_2, 1),
    FORTUNE_MULTIPLIER_6(PlayerDataKey.FORTUNE, 6.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 75, REBIRTH_MULTIPLIER_5, 1),
    KEEP_TIER_75(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 500, FORTUNE_MULTIPLIER_6, 1),
    XP_UPGRADE_5(PlayerDataKey.XP_YIELD, 1.5, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 1E3, KEEP_TIER_75, 1),

    XP_UPGRADE_6(PlayerDataKey.XP_YIELD, 1.5, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 1E4, XP_UPGRADE_5, 1),
    MINING_SPEED_4(PlayerDataKey.MINING_SPEED, 1.75, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 3E4, XP_UPGRADE_6, 1),
    FORTUNE_MULTIPLIER_7(PlayerDataKey.FORTUNE, 5.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 1E5, MINING_SPEED_4, 1),
    TRANSCENSION_MULTIPLIER_3(PlayerDataKey.TRANSCENSION, 2.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 3E5, FORTUNE_MULTIPLIER_7, 1),
    PRESTIGE_MULTIPLIER_7(PlayerDataKey.PRESTIGE, 2.5, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 1E6, TRANSCENSION_MULTIPLIER_3, 1),
    XP_UPGRADE_7(PlayerDataKey.XP_YIELD, 2.5, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 3E6, PRESTIGE_MULTIPLIER_7, 1),
    TRANSCENSION_MULTIPLIER_4(PlayerDataKey.TRANSCENSION, 2.0, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 1E7, XP_UPGRADE_7, 1),

    RUNE_LUCK_TRANSCENSION(PlayerDataKey.RUNE_LUCK, 2.5, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 5E7, TRANSCENSION_MULTIPLIER_4, 1),
    RUNE_BULK_TRANSCENSION(PlayerDataKey.RUNE_BULK, 2.5, StatModifier.MULTIPLY, PlayerDataKey.TRANSCENSION, 2E8, RUNE_LUCK_TRANSCENSION, 1),
    RUNE_SPEED_TRANSCENSION(PlayerDataKey.RUNE_SPEED, 2.5, StatModifier.ADD, PlayerDataKey.TRANSCENSION, 5E8, RUNE_BULK_TRANSCENSION, 1),
    RUNE_CLONE_TRANSCENSION(PlayerDataKey.RUNE_CLONE, 2.0, StatModifier.ADD, PlayerDataKey.TRANSCENSION, 1E9, RUNE_SPEED_TRANSCENSION, 1),
    ASCENSION_AUTO_GAIN(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.TRANSCENSION, 1E11, RUNE_CLONE_TRANSCENSION, 1,
            "<!italic><gray>Automatically gain <white>1% <gray>of your highest <ascension> <gray>each second!"),

    TROPHY_MULTIPLIER("NONE", StatModifier.MULTIPLY, 1, 175, null, 0, 100.0, 1.1,
            (base, level) -> base * (1.1 + Math.pow(level, 1 + (0.1225 * level / 5))),
            (base, level) -> base + Math.pow(level, 1 + (0.1 * level / 5))),

    BONUS_TEAM_MEMBER("NONE", StatModifier.ADD, 1, 1, TROPHY_MULTIPLIER, 1, 50000, 1,
            (base, level) -> base,
            (base, level) -> 1.0),

    FORTUNE_1("FORTUNE", StatModifier.MULTIPLY, 1, 10, BONUS_TEAM_MEMBER, 1, 25000, 1.0,
            (base, level) -> base * Math.pow(1.1, level),
            (base, level) -> 1.0 + (base * level)),

    TEAM_MINING_SPEED_1("MINING_SPEED", StatModifier.MULTIPLY, 2, 15, BONUS_TEAM_MEMBER, 1, 250000, 0.05,
            (base, level) -> base * Math.pow(1.9, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_2("FORTUNE", StatModifier.MULTIPLY, 1, 10, TEAM_MINING_SPEED_1, 1, 100000, 1.0,
            (base, level) -> base * Math.pow(1.2, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_3("FORTUNE", StatModifier.MULTIPLY, 2, 10, FORTUNE_2, 1, 500000, 1.0,
            (base, level) -> base * Math.pow(1.3, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_4("FORTUNE", StatModifier.MULTIPLY, 2, 10, FORTUNE_2, 1, 2500000, 1.0,
            (base, level) -> base * Math.pow(1.4, level),
            (base, level) -> 1.0 + (base * level)),

    TALISMAN_LUCK("TALISMAN_LUCK", StatModifier.MULTIPLY, 3, 100, FORTUNE_2, 1, 60000000, 0.01,
            (base, level) -> base * (level + 1),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_5("FORTUNE", StatModifier.MULTIPLY, 3, 10, FORTUNE_4, 1, 10000000, 1.0,
            (base, level) -> base * Math.pow(1.5, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_6("FORTUNE", StatModifier.MULTIPLY, 3, 10, FORTUNE_4, 1, 50000000, 1.0,
            (base, level) -> base * Math.pow(1.6, level),
            (base, level) -> 1.0 + (base * level)),

    XP_YIELD("XP_YIELD", StatModifier.MULTIPLY, 4, 10, FORTUNE_4, 1, 50000000, 0.1,
            (base, level) -> base * Math.pow(2.3, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_7("FORTUNE", StatModifier.MULTIPLY, 4, 10, FORTUNE_6, 1, 250000000D, 1.0,
            (base, level) -> base * Math.pow(1.7, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_8("FORTUNE", StatModifier.MULTIPLY, 4, 10, FORTUNE_6, 1, 1000000000D, 1.0,
            (base, level) -> base * Math.pow(1.8, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_9("FORTUNE", StatModifier.MULTIPLY, 4, 10, FORTUNE_6, 1, 5000000000D, 1.0,
            (base, level) -> base * Math.pow(1.9, level),
            (base, level) -> 1.0 + (base * level)),

    FORTUNE_10("FORTUNE", StatModifier.MULTIPLY, 5, 10, FORTUNE_9, 1, 25000000000D, 1.0,
            (base, level) -> base * Math.pow(2.0, level),
            (base, level) -> 1.0 + (base * level)),

    UNLOCK_SINGULARITY_TREE(PlayerDataKey.TALISMAN_LUCK, 1.5, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 1, null, 1,
            "<!italic><gray>Unlock the rest of the <singularity> <gray>Tree Upgrades! Grants <white>1.5x <talisman_luck><gray>."),

    MODERATE_SOUL_TRANSFER(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.SINGULARITY, 1, UNLOCK_SINGULARITY_TREE, 1,
            "<!italic><gray><medium_green>Gear <gray>resets to <white>Tier 80 <gray>on reset!"),

    LUCKY_MINING(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.SINGULARITY, 1, UNLOCK_SINGULARITY_TREE, 1,
            "<!italic><gray>5% Chance to double <coins><gray>, <xp><gray>, <trophies> <gray>and <blocks_broken><gray>!"),

    ECHOES_OF_SECRETS(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.SINGULARITY, 1, UNLOCK_SINGULARITY_TREE, 1,
            "<!italic><gray>Secret Runes are <white>15% more common<gray>!"),

    LUCKY_RESETTING(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.SINGULARITY, 2, UNLOCK_SINGULARITY_TREE, 1,
            "<!italic><gray>10% chance to double <rebirth><gray>, <prestige><gray>, <ascension><gray>, <transcension> <gray>and <singularity> <red>ONLY WHEN MANUALLY RESETTING<gray>!"),

    OVERTUNED_RUNES(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.SINGULARITY, 2, ECHOES_OF_SECRETS, 1,
            "<!italic><gray>Unlocks the ability for <white>Runes to go <magenta>Overdrive<gray>!"),

    EMPOWERED_ABILITIES(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.SINGULARITY, 3, OVERTUNED_RUNES, 1,
            "<!italic><gray>Rune abilities are <white>10% stronger<gray>!"),

    RUNE_SYNERGISM(PlayerDataKey.NONE, 0.0, StatModifier.ADD, PlayerDataKey.SINGULARITY, 4, OVERTUNED_RUNES, 1,
            "<!italic><gray>Each <rune_speed> <gray>gives <white>1% <gray>extra <rune_bulk><gray>!"),

    ETERNAL_RUNE_BULK(PlayerDataKey.RUNE_BULK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 4, OVERTUNED_RUNES, 1,
            "<!italic><gray>Grants <white>2x <rune_bulk><gray>!"),

    ETERNAL_RUNE_LUCK(PlayerDataKey.RUNE_LUCK, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 4, ETERNAL_RUNE_BULK, 1,
            "<!italic><gray>Grants <white>2x <rune_luck><gray>!"),

    ETERNAL_RUNE_CLONE(PlayerDataKey.RUNE_CLONE, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 7, ETERNAL_RUNE_LUCK, 1,
            "<!italic><gray>Grants <white>2x <rune_clone><gray>!"),

    ETERNAL_RUNE_SPEED(PlayerDataKey.RUNE_SPEED, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 8, OVERTUNED_RUNES, 1,
            "<!italic><gray>Grants <white>2x <rune_speed><gray>!"),

    HYPERDRIVE_RUNES(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 14, ETERNAL_RUNE_SPEED, 1,
            "<!italic><gray>Changes the <white>Rune Overdrive Coefficient <gray>from <white>+0.025 <gray>to <white>+0.05<gray>!"),

    SOUL_BOUND_PACT(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 20, ETERNAL_RUNE_SPEED, 1,
            "<!italic><gray><white>Normal Runes <gray>no longer reset on <singularity><gray>!"),

    CHAINS_OF_INFINITY(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 30, ETERNAL_RUNE_SPEED, 1,
            "<!italic><gray><white>Secret Runes <gray>no longer reset on <singularity><gray>!"),

    HEART_OF_FLESH(PlayerDataKey.REBIRTH, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 2, LUCKY_RESETTING, 1,
            "<!italic><gray>Grants <white>2x <rebirth>!"),

    HEART_OF_GOLD(PlayerDataKey.PRESTIGE, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 3, HEART_OF_FLESH, 1,
            "<!italic><gray>Grants <white>2x <prestige>!"),

    HEART_OF_STARS(PlayerDataKey.ASCENSION, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 5, HEART_OF_GOLD, 1,
            "<!italic><gray>Grants <white>2x <ascension>!"),

    HEART_OF_UNIVERSES(PlayerDataKey.TRANSCENSION, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 8, HEART_OF_STARS, 1,
            "<!italic><gray>Grants <white>2x <transcension>!"),

    HEART_OF_EXISTENCE(PlayerDataKey.SINGULARITY, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 12, HEART_OF_UNIVERSES, 1,
            "<!italic><gray>Grants <white>2x <singularity>!"),

    EMPOWERED_RESETS(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 20, HEART_OF_EXISTENCE, 1,
            "<!italic><gray>Adds <white>+^0.01 <gray>to <rebirth><gray>, <prestige><gray>, <ascension> <gray>and <transcension> <gray>scaling exponent!"),

    RESET_SYNERGISM(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 30, EMPOWERED_RESETS, 1,
            "<!italic><gray><rebirth><gray>, <prestige><gray>, <ascension> <gray>and <transcension> <gray>have their effects boosted to use <white>log7 instead of <white>log10<gray>!"),

    ULTIMATE_DEDUCTION(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 8, HEART_OF_FLESH, 1,
            "<!italic><gray>Reduce <singularity> <gray>requirement from <transcension:1e21:none:false:true> <gray>to <transcension:1e20:none:false:true><gray>!"),

    AUTO_TRANSCENDANCE(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 3, HEART_OF_FLESH, 1,
            "<!italic><gray>Automatically gain <white>1% <gray>of your highest <transcension> <gray>each second!"),

    TRANSCENDING_SYNERGISM(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 5, AUTO_TRANSCENDANCE, 1,
            "<!italic><gray>Each unspent <singularity> <gray>gives and additive +0.1 multiplier to <transcension><gray>!"),

    SINGULARITY_RESONANCE(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 10, TRANSCENDING_SYNERGISM, 1,
            "<!italic><gray>Each unspent <singularity> <gray>gives <white>+0.1 additive <gray>to <fortune><gray>, <xp_yield><gray>, <rune_luck><gray>, <rune_bulk> <gray>and <talisman_luck><gray>!"),

    SOUL_BOUND_PRESTIGE(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 7, TRANSCENDING_SYNERGISM, 1,
            "<!italic><gray><prestige> <gray>no longer resets <coins><gray>!"),

    SOUL_BOUND_ASCENSION(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 12, TRANSCENDING_SYNERGISM, 1,
            "<!italic><gray><ascension> <gray>no longer resets <rebirth> <gray>or <coins><gray>!"),

    SOUL_BOUND_TRANSCENSION(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 12, TRANSCENDING_SYNERGISM, 1,
            "<!italic><gray><transcension> <gray>no longer resets <ascension><gray>, <rebirth> <gray>or <coins><gray>!"),

    ADVANCED_SOUL_TRANSFER(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 1, MODERATE_SOUL_TRANSFER, 1,
            "<!italic><gray><medium_green>Gear <gray>resets to <white>Tier 90 <gray>on reset!"),

    TROPHY_FACTORY(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 2, ADVANCED_SOUL_TRANSFER, 1,
            "<!italic><gray>Automatically tries buy <white>Team Trophy Upgrades <gray>every minute!"),

    SOUL_BOUND_AUTO_MINE(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 3, TROPHY_FACTORY, 1,
            "<!italic><gray>Automatically tries to restart <white>Auto Mine <gray>when you reset!"),

    YOU_ALL_WANTED_THIS(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 4, SOUL_BOUND_AUTO_MINE, 1,
            "<!italic><gray>Automatically activates abilities when their cooldown runs out!"),

    SUPER_SOUL_TRANSFER(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 5, SOUL_BOUND_AUTO_MINE, 1,
            "<!italic><gray><medium_green>Gear <gray>resets to <white>Tier 100 <gray>on reset!"),

    SUPERB_NODE_BINDING(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 6, SUPER_SOUL_TRANSFER, 1,
            "<!italic><gray>Keep <white>Upgrade Nodes <gray>on <singularity><gray>!"),

    ETERNAL_TALISMANS(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 6, SUPERB_NODE_BINDING, 1,
            "<!italic><gray>Keep <white>all Talismans <gray>on <singularity><gray>!"),

    ULTRA_SOUL_TRANSFER(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 8, SUPERB_NODE_BINDING, 1,
            "<!italic><gray>Keep <medium_green>Gear <gray>on reset!"),

    ULTIMATE_AUTOMATIC_RESETS(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 6, SUPER_SOUL_TRANSFER, 1,
            "<!italic><gray>Boosts automatic <rebirth><gray>, <prestige><gray>, <ascension> <gray>and <transcension> <gray>to be <white>2% instead of <white>1%!"),

    SCORE_PERSISTANCE(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 10, SUPER_SOUL_TRANSFER, 1,
            "<!italic><gray>Your highest <rebirth><gray>, <prestige><gray>, <ascension> <gray>and <transcension> <gray>scores <white>no longer reset <gray>on a <singularity><gray>!"),

    EMPOWERED_RICHES(PlayerDataKey.FORTUNE, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 2, LUCKY_MINING, 1,
            "<!italic><gray>Grants <white>2x <fortune>!"),

    OVERKILL_SWINGS(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 2, EMPOWERED_RICHES, 1,
            "<!italic><gray>Grants <white>+0.1 <talisman_luck> <gray>for each <pickaxe_power> <gray>you have over the <resistance> <gray>of the block you are mining!"),

    TREASURE_HUNTER(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 3, OVERKILL_SWINGS, 1,
            "<!italic><gray>Grants <white>+0.25 <talisman_luck><gray>!"),

    OVERDRIVE_XP(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 4, TREASURE_HUNTER, 1,
            "<!italic><gray><xp_yield> <gray>is multiplied by <white>1.1x <gray>for each digit in your <blocks_broken> <gray>above 5 digits<gray>!"),

    DUPLICITY(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 6, OVERDRIVE_XP, 1,
            "<!italic><gray>Upon leveling up, get <white>2 <levels> <gray>instead of 1!"),

    ULTRASONIC_BREAKING(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 8, DUPLICITY, 1,
            "<!italic><gray><mining_speed> <gray>is powered to <white>^1 + (<pickaxe_power> <white>/ 1000)<gray>!"),

    ABSOLUTE_FORTUNE(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 11, ULTRASONIC_BREAKING, 1,
            "<!italic><gray><fortune> <gray>is powered to <white>^1.1<gray>!"),

    ABSOLUTE_YIELD(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 11, ULTRASONIC_BREAKING, 1,
            "<!italic><gray><xp_yield> <gray>is powered to <white>^1.1<gray>!"),

    OVERSEER(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 15, ULTRASONIC_BREAKING, 1,
            "<!italic><gray><pickaxe_power> <gray>is no longer required to break in mines!"),

    IMPROVED_SINGULARITY_FORMULA(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 1, null, 0,
            7, "<!italic><gray>Reduces <singularity> <gray>logarithm by 1 each level.",
            1E7, 1, (base, level) -> base * Math.pow(250, level), (base, level) -> (double) level),

    COMPOUNDING_FORTUNE(PlayerDataKey.FORTUNE, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 1, null, 0,
            Integer.MAX_VALUE, "<!italic><gray>Grants a compounding <white>2x <fortune><gray>!",
            1E6, 2.0, (base, level) -> base * Math.pow(10, level), (base, level) -> 2.0),

    COMPOUNDING_MINING_SPEED(PlayerDataKey.MINING_SPEED, 2.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 1, null, 0,
            Integer.MAX_VALUE, "<!italic><gray>Grants a compounding <white>2x <mining_speed><gray>!",
            1E6, 2.0, (base, level) -> base * Math.pow(10, level), (base, level) -> 2.0),

    COMPOUNDING_RESET_MULTIPLIER(PlayerDataKey.NONE, 1, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 1, null, 0,
            Integer.MAX_VALUE, "<!italic><gray>Grants a compounding <white>1.1x <gray>to <rebirth><gray>, <prestige><gray>, <ascension> <gray>and <transcension><gray>!",
            1E6, 1.1, (base, level) -> base * Math.pow(10, level), (base, level) -> 1.1),

    UNLOCK_CAVE_4_MINES(PlayerDataKey.NONE, 0.0, StatModifier.MULTIPLY, PlayerDataKey.SINGULARITY, 1, null, 0,
            8, "<!italic><gray>Unlocks the next <medium_purple>Cave 4 <gray>mine each level!",
            1E8, 0, (base, level) -> base * Math.pow(100, level), (base, level) -> (double) level);


    private final PlayerDataKey<?> upgradingStat;
    private final double upgradeValue;
    private final PlayerDataKey<?> requiredStat;
    private final double requiredValue;
    private final String description;

    private final StatModifier statModifier;
    private final List<Map<TreeUpgrade, Integer>> prerequisites;
    private final RequirementOperation requirementOperation;
    private final int maxLevel;

    private final String teamStatKey;
    private final int requiredTeamLevel;
    private final double baseCost;
    private final double baseUpgradeValue;
    private final BiFunction<Double, Integer, Double> costFormula;
    private final BiFunction<Double, Integer, Double> valueFormula;

    TreeUpgrade(PlayerDataKey<?> upgradingStat, double upgradeValue, StatModifier statModifier,
                PlayerDataKey<?> requiredStat, double requiredValue, TreeUpgrade requiredUpgrade, int maxLevel) {
        this(upgradingStat, upgradeValue, statModifier, requiredStat, requiredValue, requiredUpgrade, 1, maxLevel, null, 0, 0, null, null);
    }

    TreeUpgrade(PlayerDataKey<?> upgradingStat, double upgradeValue, StatModifier statModifier,
                PlayerDataKey<?> requiredStat, double requiredValue, TreeUpgrade requiredUpgrade, int maxLevel,
                String description) {
        this(upgradingStat, upgradeValue, statModifier, requiredStat, requiredValue, requiredUpgrade, 1, maxLevel, description, 0, 0, null, null);
    }

    TreeUpgrade(String teamStatKey, StatModifier statModifier, int requiredTeamLevel, int maxLevel,
                TreeUpgrade requiredUpgrade, int requiredUpgradeLevel, double baseCost, double baseUpgradeValue,
                BiFunction<Double, Integer, Double> costFormula, BiFunction<Double, Integer, Double> valueFormula) {
        this.upgradingStat = null;
        this.upgradeValue = 0;
        this.statModifier = statModifier;
        this.requiredStat = null;
        this.requiredValue = 0;
        this.prerequisites = requiredUpgrade != null ? List.of(Map.of(requiredUpgrade, requiredUpgradeLevel)) : List.of();
        this.requirementOperation = RequirementOperation.AND;
        this.maxLevel = maxLevel;
        this.description = null;
        this.teamStatKey = teamStatKey;
        this.requiredTeamLevel = requiredTeamLevel;
        this.baseCost = baseCost;
        this.baseUpgradeValue = baseUpgradeValue;
        this.costFormula = costFormula;
        this.valueFormula = valueFormula;
    }

    TreeUpgrade(PlayerDataKey<?> upgradingStat, double upgradeValue, StatModifier statModifier,
                PlayerDataKey<?> requiredStat, double requiredValue, TreeUpgrade requiredUpgrade, int requiredUpgradeLevel,
                int maxLevel, String description,
                double baseCost, double baseValue,
                BiFunction<Double, Integer, Double> costFormula, BiFunction<Double, Integer, Double> valueFormula) {
        this.upgradingStat = upgradingStat;
        this.upgradeValue = upgradeValue;
        this.statModifier = statModifier;
        this.requiredStat = requiredStat;
        this.requiredValue = requiredValue;
        this.prerequisites = requiredUpgrade != null ? List.of(Map.of(requiredUpgrade, requiredUpgradeLevel)) : List.of();
        this.requirementOperation = RequirementOperation.AND;
        this.maxLevel = maxLevel;
        this.description = description;
        this.teamStatKey = null;
        this.requiredTeamLevel = 0;
        this.baseCost = baseCost;
        this.baseUpgradeValue = baseValue;
        this.costFormula = costFormula;
        this.valueFormula = valueFormula;
    }

    public PlayerDataKey<?> getStatKey() { return upgradingStat; }
    public double getStatUpgradeValue() { return upgradeValue; }
    public PlayerDataKey<?> getCostCurrency() { return requiredStat; }
    public double getCost() { return requiredValue; }
    public String getDescription() { return description; }

    public StatModifier getStatModifier() { return statModifier; }
    public List<Map<TreeUpgrade, Integer>> getPrerequisites() { return prerequisites; }
    public RequirementOperation getRequirementOperation() { return requirementOperation; }
    public int getMaxLevel() { return maxLevel; }

    /**
     * Checks whether this upgrade's prerequisites are satisfied for the given owned levels. With no
     * prerequisites it is always met; otherwise each prerequisite group must have every node at or
     * above its required level, and the groups are combined with AND or OR per
     * {@link #getRequirementOperation()}.
     *
     * @param levelGetter resolves the owned level of any upgrade
     * @return {@code true} if the prerequisites are met
     */
    public boolean arePrerequisitesMet(Function<TreeUpgrade, Integer> levelGetter) {
        if (prerequisites.isEmpty()) return true;
        if (requirementOperation == RequirementOperation.OR) {
            return prerequisites.stream().anyMatch(group ->
                group.entrySet().stream().allMatch(e -> levelGetter.apply(e.getKey()) >= e.getValue()));
        }
        return prerequisites.stream().allMatch(group ->
            group.entrySet().stream().allMatch(e -> levelGetter.apply(e.getKey()) >= e.getValue()));
    }

    public boolean isTeamUpgrade() { return teamStatKey != null; }
    public String getTeamStatKey() { return teamStatKey; }
    public int getRequiredTeamLevel() { return requiredTeamLevel; }
    public int getMaxUpgradeLevel() { return maxLevel; }

    /**
     * Cost to buy the next level, as a BigDouble. The repeatable Break-Singularity upgrades grow as
     * {@code baseCost * growth^level} and can far exceed a double (their maxLevel is effectively unbounded),
     * so those are computed directly in BigDouble; everything else wraps its (bounded) double formula.
     *
     * @param level the current level
     * @return the cost of the next level
     */
    public BigDouble getCostAtLevel(int level) {
        BigDouble growth = switch (this) {
            case IMPROVED_SINGULARITY_FORMULA -> new BigDouble(250);
            case COMPOUNDING_FORTUNE, COMPOUNDING_MINING_SPEED, COMPOUNDING_RESET_MULTIPLIER -> new BigDouble(10);
            case UNLOCK_CAVE_4_MINES -> new BigDouble(100);
            default -> null;
        };
        if (growth != null) return new BigDouble(baseCost).times(growth.pow(level));
        return new BigDouble(costFormula.apply(baseCost, level));
    }

    /**
     * @param level the level to evaluate
     * @return the upgrade's effect value at that level
     */
    public double getValueAtLevel(int level) { return valueFormula.apply(baseUpgradeValue, level); }

}
