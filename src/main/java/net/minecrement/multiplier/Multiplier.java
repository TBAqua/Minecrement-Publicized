package net.minecrement.multiplier;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.challenges.ChallengeHandler;
import net.minecrement.enchants.EnchantHandler;
import net.minecrement.mastery.MasteryHandler;
import net.minecrement.tokens.TokenHandler;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.playerdata.*;
import net.minecrement.runes.OpenableRune;
import net.minecrement.runes.Rune;
import net.minecrement.runes.RuneHandler;
import net.minecrement.runes.RuneStat;
import net.minecrement.teams.Team;
import net.minecrement.teams.TeamHandler;
import net.minecrement.util.GlobalFundHandler;
import net.minecrement.util.SingularityResetHelper;
import net.minestom.server.entity.Player;
import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Central calculator for every gameplay multiplier. For each stat (coins, the four reset layers,
 * Fortune, XP, mining speed, the rune stats, Singularity and so on) it folds together rank bonuses,
 * passes, upgrade-tree nodes, team upgrades, rune bonuses, enchants, mastery and token exponents and
 * the Purification/Singularity reward layers into a single factor. Most arithmetic is done in
 * {@link BigDouble} so that uncapped compounding upgrades cannot overflow a primitive double to
 * Infinity. It also exposes the diagnostic decomposition used by the {@code /statsbreakdown} command.
 */
public class Multiplier {

    private static final Map<PlayerDataKey<?>, List<TreeUpgrade>> UPGRADES_BY_STAT;
    static {
        Map<PlayerDataKey<?>, List<TreeUpgrade>> map = new HashMap<>();
        for (TreeUpgrade upgrade : TreeUpgrade.values()) {
            map.computeIfAbsent(upgrade.getStatKey(), k -> new ArrayList<>()).add(upgrade);
        }
        UPGRADES_BY_STAT = Collections.unmodifiableMap(map);
    }

    /**
     * @param player the player
     * @return the coin gain multiplier, including Fortune, the coin ability boost, passes, trees,
     *         teams, runes and the rank exponent
     */
    public static BigDouble getCoinMultiplier(Player player) {

        double passBonus = getOwnedPasses(player).contains(Pass.FORTUNE_PASS) ? 2.0 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.COINS);
        BigDouble fortune = PlayerData.getData(player, PlayerDataKey.FORTUNE);
        double abilityMultiplier = 1.0;
        Map<String, Long> activeAbilities = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);

        if (activeAbilities.containsKey("coin")) {
            Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
            abilityMultiplier = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_ABILITIES.name()) ? 11.0 : 10.0;
        }

        double doublePart = applyTreeUpgrades(player, PlayerDataKey.COINS, rankBonus * abilityMultiplier);
        doublePart *= passBonus;
        doublePart = applyTeamUpgrades(player, PlayerDataKey.COINS.name(), doublePart);

        BigDouble withRunes = applyRuneBonuses(player, PlayerDataKey.COINS, fortune.times(doublePart));
        return withRunes.pow(getRankExponent(player, PlayerDataKey.COINS));

    }

    /**
     * @param player the player
     * @return the Rebirth gain multiplier, including the Prestige chain bonus, singularity passive,
     *         trees, runes, passes, teams, enchants, the rank exponent and Purification
     */
    public static BigDouble getRebirthMultiplier(Player player) {

        Set<Pass> rebirthPasses = getOwnedPasses(player);
        double passBonus = rebirthPasses.contains(Pass.REBIRTH_PASS) ? 2.0 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.REBIRTH);
        BigDouble prestigeBonus = getRebirthMultiplierFromPrestige(player);
        BigDouble slSingularity = getSingularityThisPurification(player);

        BigDouble bigPart = applyTreeUpgrades(player, PlayerDataKey.REBIRTH, effectiveSl(slSingularity).add(rankBonus));
        bigPart = applyRuneBonuses(player, PlayerDataKey.REBIRTH, bigPart);
        bigPart = bigPart.times(passBonus);
        bigPart = applyTeamUpgrades(player, PlayerDataKey.REBIRTH.name(), bigPart);

        return prestigeBonus.times(bigPart).pow(getRankExponent(player, PlayerDataKey.REBIRTH))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.REBIRTH))
                .times(getPurificationMultiplier(player));

    }

    /**
     * @param player the player
     * @return the Prestige gain multiplier, including the Ascension chain bonus, singularity passive,
     *         trees, runes, passes, teams, enchants, the rank exponent and Purification
     */
    public static BigDouble getPrestigeMultiplier(Player player) {

        Set<Pass> prestigePasses = getOwnedPasses(player);
        double passBonus = prestigePasses.contains(Pass.PRESTIGE_PASS) ? 1.5 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.PRESTIGE);
        BigDouble ascensionBonus = getPrestigeMultiplierFromAscensions(player);
        BigDouble slSingularity = getSingularityThisPurification(player);

        BigDouble bigPart = applyTreeUpgrades(player, PlayerDataKey.PRESTIGE, effectiveSl(slSingularity).add(rankBonus));
        bigPart = applyRuneBonuses(player, PlayerDataKey.PRESTIGE, bigPart);
        bigPart = bigPart.times(passBonus);
        bigPart = applyTeamUpgrades(player, PlayerDataKey.PRESTIGE.name(), bigPart);

        return ascensionBonus.times(bigPart).pow(getRankExponent(player, PlayerDataKey.PRESTIGE))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.PRESTIGE))
                .times(getPurificationMultiplier(player));

    }

    /**
     * @param player the player
     * @return the Ascension gain multiplier, including the Transcension chain bonus, singularity
     *         passive, trees, runes, passes, teams, enchants, the rank exponent and Purification
     */
    public static BigDouble getAscensionMultiplier(Player player) {

        Set<Pass> ascensionPasses = getOwnedPasses(player);
        double passBonus = ascensionPasses.contains(Pass.ASCENSION_PASS) ? 1.5 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.ASCENSION);
        BigDouble transcensionBonus = getAscensionMultiplierFromTranscensions(player);
        BigDouble slSingularity = getSingularityThisPurification(player);

        BigDouble bigPart = applyTreeUpgrades(player, PlayerDataKey.ASCENSION, effectiveSl(slSingularity).add(rankBonus));
        bigPart = applyRuneBonuses(player, PlayerDataKey.ASCENSION, bigPart);
        bigPart = bigPart.times(passBonus);
        bigPart = applyTeamUpgrades(player, PlayerDataKey.ASCENSION.name(), bigPart);

        return transcensionBonus.times(bigPart).pow(getRankExponent(player, PlayerDataKey.ASCENSION))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.ASCENSION))
                .times(getPurificationMultiplier(player));

    }

    /**
     * @param player the player
     * @return the Transcension gain multiplier. Uses half the singularity passive, adds an unspent
     *         Singularity bonus when Transcending Synergism is owned, and folds in trees, runes,
     *         passes, teams, enchants, the rank exponent and Purification
     */
    public static BigDouble getTranscensionMultiplier(Player player) {
        Set<Pass> transcensionPasses = getOwnedPasses(player);
        double passBonus = transcensionPasses.contains(Pass.TRANSCENSION_PASS) ? 1.5 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.TRANSCENSION);
        BigDouble slSingularity = getSingularityThisPurification(player);

        BigDouble bigPart = applyTreeUpgrades(player, PlayerDataKey.TRANSCENSION, effectiveSl(slSingularity).times(0.5).add(rankBonus));
        bigPart = applyRuneBonuses(player, PlayerDataKey.TRANSCENSION, bigPart);
        bigPart = bigPart.times(passBonus);
        bigPart = applyTeamUpgrades(player, PlayerDataKey.TRANSCENSION.name(), bigPart);

        Map<String, Integer> transcTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        if (transcTreeUpgrades.containsKey(TreeUpgrade.TRANSCENDING_SYNERGISM.name())) {
            BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
            if (singularity.gte(1)) {
                bigPart = bigPart.add(effectiveSl(singularity).times(0.1));
            }
        }

        return bigPart.pow(getRankExponent(player, PlayerDataKey.TRANSCENSION))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.TRANSCENSION))
                .times(getPurificationMultiplier(player));

    }

    /**
     * @param player the player
     * @return the Fortune multiplier, folding in the Rebirth chain bonus, singularity passive (with
     *         Singularity Resonance), trees, runes, passes, teams, Absolute Fortune, enchants,
     *         Purification, and the challenge/mastery/token exponents
     */
    public static BigDouble getFortuneMultiplier(Player player) {

        BigDouble rebirthMultiplier = getFortuneMultiplierFromRebirths(player);
        Set<Pass> fortunePasses = getOwnedPasses(player);
        double passBonus = fortunePasses.contains(Pass.FORTUNE_PASS) ? 2.0 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.FORTUNE);
        double fundMultiplier = GlobalFundHandler.getMultiplier(PlayerDataKey.FORTUNE);

        BigDouble slSingularity = getSingularityThisPurification(player);
        Map<String, Integer> fortuneTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        BigDouble fortuneBase = effectiveSl(slSingularity).add(rankBonus * fundMultiplier);
        if (fortuneTreeUpgrades.containsKey(TreeUpgrade.SINGULARITY_RESONANCE.name())) {
            fortuneBase = fortuneBase.add(effectiveSl(PlayerData.getData(player, PlayerDataKey.SINGULARITY)).times(0.1));
        }
        BigDouble bigPart = applyTreeUpgrades(player, PlayerDataKey.FORTUNE, fortuneBase);
        bigPart = applyRuneBonuses(player, PlayerDataKey.FORTUNE, bigPart);
        bigPart = bigPart.times(passBonus);
        bigPart = applyTeamUpgrades(player, PlayerDataKey.FORTUNE.name(), bigPart);

        BigDouble result = rebirthMultiplier.times(bigPart);
        if (fortuneTreeUpgrades.containsKey(TreeUpgrade.ABSOLUTE_FORTUNE.name())) {
            result = result.pow(1.1);
        }
        return result.pow(getRankExponent(player, PlayerDataKey.FORTUNE))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.FORTUNE))
                .times(getPurificationMultiplier(player))
                .pow(ChallengeHandler.fortuneExponent(player))
                .pow(MasteryHandler.maxedBlocksExponent(player))
                .pow(TokenHandler.fortuneExponent(player));

    }

    /**
     * The XP-on-break multiplier. XP Yield is kept entirely in BigDouble space because it can exceed
     * the double range at high progression and must never overflow to Infinity.
     *
     * @param player the player
     * @return the mining XP multiplier
     */
    public static BigDouble getXPMultiplier(Player player) {

        BigDouble xpYield = PlayerData.getData(player, PlayerDataKey.XP_YIELD);
        if (xpYield.lt(1)) xpYield = BigDouble.ONE;

        BigDouble val = applyTreeUpgrades(player, PlayerDataKey.XP, xpYield);

        val = applyRuneBonuses(player, PlayerDataKey.XP, val);

        return applyTeamUpgrades(player, PlayerDataKey.XP.name(), val);

    }

    /**
     * The mining-speed multiplier. Kept in BigDouble throughout because Compounding Mining Speed has
     * no level cap; also applies the Ultrasonic Breaking pickaxe-power exponent, the rank exponent and
     * enchants.
     *
     * @param player the player
     * @return the mining-speed multiplier
     */
    public static BigDouble getMiningSpeedMultiplier(Player player) {

        BigDouble levelMultiplier = getMiningSpeedMultiplierFromLevels(player);
        double passBonus = getOwnedPasses(player).contains(Pass.MINING_SPEED_PASS) ? 2.0 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.MINING_SPEED);

        BigDouble val = applyTreeUpgrades(player, PlayerDataKey.MINING_SPEED, levelMultiplier.times(rankBonus));

        val = applyRuneBonuses(player, PlayerDataKey.MINING_SPEED, val);

        val = val.times(passBonus);

        val = applyTeamUpgrades(player, PlayerDataKey.MINING_SPEED.name(), val);

        Map<String, Integer> miningTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        if (miningTreeUpgrades.containsKey(TreeUpgrade.ULTRASONIC_BREAKING.name())) {
            long pickaxePower = PlayerData.getData(player, PlayerDataKey.PICKAXE_POWER);
            double exponent = 1.0 + (pickaxePower / 1000.0);
            val = val.pow(exponent);
        }

        return val.pow(getRankExponent(player, PlayerDataKey.MINING_SPEED))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.MINING_SPEED));

    }

    /**
     * @param player the player
     * @return the pickaxe-power multiplier from trees, runes, teams and enchants
     */
    public static double getPickaxePowerMultiplier(Player player) {

        double base = 1.0;

        double val = applyTreeUpgrades(player, PlayerDataKey.PICKAXE_POWER, base);

        val = applyRuneBonuses(player, PlayerDataKey.PICKAXE_POWER, val);

        return applyTeamUpgrades(player, PlayerDataKey.PICKAXE_POWER.name(), val)
                * EnchantHandler.getStatMultiplier(player, PlayerDataKey.PICKAXE_POWER).toDouble();

    }

    /**
     * @param player the player
     * @return the XP Yield multiplier, including the singularity passive (with Singularity Resonance),
     *         trees, runes, passes, teams, Overdrive XP, Absolute Yield, the rank exponent, enchants
     *         and the mastery/token exponents
     */
    public static BigDouble getXPYieldMultiplier(Player player) {

        Set<Pass> xpPasses = getOwnedPasses(player);
        double passBonus = xpPasses.contains(Pass.XP_PASS) ? 2.0 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.XP);
        double fundMultiplier = GlobalFundHandler.getMultiplier(PlayerDataKey.XP_YIELD);
        BigDouble slSingularityXp = getSingularityThisPurification(player);
        Map<String, Integer> xpTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        BigDouble base = effectiveSl(slSingularityXp).add(1.0);
        if (xpTreeUpgrades.containsKey(TreeUpgrade.SINGULARITY_RESONANCE.name())) {
            base = base.add(effectiveSl(PlayerData.getData(player, PlayerDataKey.SINGULARITY)).times(0.1));
        }

        BigDouble val = applyTreeUpgrades(player, PlayerDataKey.XP_YIELD, base.times(rankBonus * fundMultiplier));

        val = applyRuneBonuses(player, PlayerDataKey.XP_YIELD, val);

        val = val.times(passBonus);

        val = applyTeamUpgrades(player, PlayerDataKey.XP_YIELD.name(), val);
        if (xpTreeUpgrades.containsKey(TreeUpgrade.OVERDRIVE_XP.name())) {
            long blocksBroken = PlayerData.getData(player, PlayerDataKey.BLOCKS_BROKEN);
            int digits = blocksBroken > 0 ? Long.toString(blocksBroken).length() : 1;
            int extraDigits = Math.max(0, digits - 5);
            if (extraDigits > 0) val = val.times(Math.pow(1.1, extraDigits));
        }
        if (xpTreeUpgrades.containsKey(TreeUpgrade.ABSOLUTE_YIELD.name())) {
            val = val.pow(1.1);
        }
        return val.pow(getRankExponent(player, PlayerDataKey.XP))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.XP_YIELD))
                .pow(MasteryHandler.maxedBlocksExponent(player))
                .pow(TokenHandler.xpYieldExponent(player));

    }

    /**
     * @param player the player
     * @return the walk-speed multiplier from trees, runes, the walk-speed pass and teams
     */
    public static double getWalkSpeedMultiplier(Player player) {

        double passBonus = getOwnedPasses(player).contains(Pass.WALKSPEED_PASS) ? 1.5 : 1.0;
        double base = 1.0;

        double val = applyTreeUpgrades(player, PlayerDataKey.WALK_SPEED, base);

        val = applyRuneBonuses(player, PlayerDataKey.WALK_SPEED, val);

        val *= passBonus;

        return applyTeamUpgrades(player, PlayerDataKey.WALK_SPEED.name(), val);

    }

    /**
     * @param player the player
     * @return the Talisman Luck multiplier, including the singularity passive (with Singularity
     *         Resonance), trees, runes, passes, teams and the Treasure Hunter bonus
     */
    public static BigDouble getTalismanLuckMultiplier(Player player) {

        Set<Pass> talismanPasses = getOwnedPasses(player);
        double passBonus = talismanPasses.contains(Pass.TALISMAN_LUCK_PASS) ? 1.5 : 1.0;
        double rankBonus = getRankMultiplier(player, PlayerDataKey.TALISMAN_LUCK);
        BigDouble slSingularityTalisman = getSingularityThisPurification(player);
        Map<String, Integer> talismanTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        BigDouble base = effectiveSl(slSingularityTalisman).times(0.1).add(1.0);
        if (talismanTreeUpgrades.containsKey(TreeUpgrade.SINGULARITY_RESONANCE.name())) {
            base = base.add(effectiveSl(PlayerData.getData(player, PlayerDataKey.SINGULARITY)).times(0.1));
        }

        BigDouble val = applyTreeUpgrades(player, PlayerDataKey.TALISMAN_LUCK, base.times(rankBonus));

        val = applyRuneBonuses(player, PlayerDataKey.TALISMAN_LUCK, val);

        val = val.times(passBonus);

        val = applyTeamUpgrades(player, PlayerDataKey.TALISMAN_LUCK.name(), val);
        if (talismanTreeUpgrades.containsKey(TreeUpgrade.TREASURE_HUNTER.name())) {
            val = val.add(0.25);
        }

        return val;

    }

    /**
     * @param player the player
     * @return the level-gain multiplier, including the level ability boost, trees, runes and teams
     */
    public static double getLevelMultiplier(Player player) {

        double base = 1.0;
        double abilityMultiplier = 1.0;
        Map<String, Long> activeAbilities = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);

        if (activeAbilities.containsKey("level")) {
            Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
            abilityMultiplier = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_ABILITIES.name()) ? 11.0 : 10.0;
        }

        double val = applyTreeUpgrades(player, PlayerDataKey.LEVEL, base * abilityMultiplier);

        val = applyRuneBonuses(player, PlayerDataKey.LEVEL, val);

        return applyTeamUpgrades(player, PlayerDataKey.LEVEL.name(), val);
    }

    /**
     * @param player the player
     * @return the Rune Luck multiplier, including the singularity passive (with Singularity
     *         Resonance), trees, runes, passes, teams, the rank exponent, enchants and the maxed-rune
     *         mastery exponent
     */
    public static BigDouble getRuneLuckMultiplier(Player player) {
        BigDouble slSingularityRuneLuck = getSingularityThisPurification(player);
        double rankBonus = getRankMultiplier(player, PlayerDataKey.RUNE_LUCK);
        Set<Pass> runeLuckPasses = getOwnedPasses(player);
        BigDouble base = effectiveSl(slSingularityRuneLuck).times(0.5).add(1.0).times(rankBonus);
        Map<String, Integer> runeLuckTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        if (runeLuckTreeUpgrades.containsKey(TreeUpgrade.SINGULARITY_RESONANCE.name())) {
            base = base.add(effectiveSl(PlayerData.getData(player, PlayerDataKey.SINGULARITY)).times(0.1));
        }

        double passBonus = runeLuckPasses.contains(Pass.RUNE_LUCK_PASS) ? 2 : 1.0;

        BigDouble val = applyTreeUpgrades(player, PlayerDataKey.RUNE_LUCK, base);

        val = applyRuneBonuses(player, PlayerDataKey.RUNE_LUCK, val);

        val = val.times(passBonus);

        val = applyTeamUpgrades(player, PlayerDataKey.RUNE_LUCK.name(), val);
        return val.pow(getRankExponent(player, PlayerDataKey.RUNE_LUCK))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.RUNE_LUCK))
                .pow(MasteryHandler.maxedRunesExponent(player));
    }

    /**
     * @param player the player
     * @return the Rune Speed multiplier from trees, runes, the rune-speed pass, teams and enchants
     */
    public static double getRuneSpeedMultiplier(Player player) {
        double base = 1.0;

        double passBonus = getOwnedPasses(player).contains(Pass.RUNE_SPEED_PASS) ? 2 : 1.0;

        double val = applyTreeUpgrades(player, PlayerDataKey.RUNE_SPEED, base);

        val = applyRuneBonuses(player, PlayerDataKey.RUNE_SPEED, val);

        val *= passBonus;

        return applyTeamUpgrades(player, PlayerDataKey.RUNE_SPEED.name(), val)
                * EnchantHandler.getStatMultiplier(player, PlayerDataKey.RUNE_SPEED).toDouble();
    }

    /**
     * @param player the player
     * @return the Rune Bulk multiplier, including the singularity passive (with Singularity
     *         Resonance), trees, runes, passes, teams, the Rune Synergism rune-speed bonus, the rank
     *         exponent, enchants and the maxed-rune mastery exponent
     */
    public static BigDouble getRuneBulkMultiplier(Player player) {
        BigDouble slSingularityRuneBulk = getSingularityThisPurification(player);
        double rankBonus = getRankMultiplier(player, PlayerDataKey.RUNE_BULK);
        Set<Pass> runeBulkPasses = getOwnedPasses(player);
        Map<String, Integer> bulkTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        BigDouble base = effectiveSl(slSingularityRuneBulk).times(0.5).add(1.0).times(rankBonus);
        if (bulkTreeUpgrades.containsKey(TreeUpgrade.SINGULARITY_RESONANCE.name())) {
            base = base.add(effectiveSl(PlayerData.getData(player, PlayerDataKey.SINGULARITY)).times(0.1));
        }

        double passBonus = runeBulkPasses.contains(Pass.RUNE_BULK_PASS) ? 2 : 1.0;

        BigDouble val = applyTreeUpgrades(player, PlayerDataKey.RUNE_BULK, base);

        val = applyRuneBonuses(player, PlayerDataKey.RUNE_BULK, val);

        val = val.times(passBonus);

        val = applyTeamUpgrades(player, PlayerDataKey.RUNE_BULK.name(), val);
        if (bulkTreeUpgrades.containsKey(TreeUpgrade.RUNE_SYNERGISM.name())) {
            double runeSpeed = PlayerData.getData(player, PlayerDataKey.RUNE_SPEED);
            val = val.times(1.0 + 0.01 * runeSpeed);
        }

        return val.pow(getRankExponent(player, PlayerDataKey.RUNE_BULK))
                .times(EnchantHandler.getStatMultiplier(player, PlayerDataKey.RUNE_BULK))
                .pow(MasteryHandler.maxedRunesExponent(player));
    }

    /**
     * @param player the player
     * @return the Rune Clone multiplier from trees, runes, the rune-clone pass, teams and enchants
     */
    public static double getRuneCloneMultiplier(Player player) {
        double base = 1.0;

        double passBonus = getOwnedPasses(player).contains(Pass.RUNE_CLONE_PASS) ? 2 : 1.0;

        double val = applyTreeUpgrades(player, PlayerDataKey.RUNE_CLONE, base);

        val = applyRuneBonuses(player, PlayerDataKey.RUNE_CLONE, val);

        val *= passBonus;

        return applyTeamUpgrades(player, PlayerDataKey.RUNE_CLONE.name(), val)
                * EnchantHandler.getStatMultiplier(player, PlayerDataKey.RUNE_CLONE).toDouble();
    }

    /**
     * Rank multiplier applied to both Mastery XP Yield and Token Yield (VIP/MVP/ELITE/GODLY+).
     *
     * @param player the player
     * @return the rank-based yield multiplier
     */
    private static double yieldRankMultiplier(Player player) {
        Rank rank = getRank(player);
        if (rank == Rank.VIP) return 1.1;
        if (rank == Rank.MVP) return 1.15;
        if (rank == Rank.ELITE) return 1.25;
        if (rank.getWeight() >= Rank.GODLY.getWeight()) return 1.35;
        return 1.0;
    }

    /**
     * @param player the player
     * @return the final Mastery XP Yield (base 1 × pass × rank × Token-tree Mastery multiplier)
     */
    public static BigDouble getMasteryXpYieldMultiplier(Player player) {
        double passBonus = getOwnedPasses(player).contains(Pass.MASTERY_XP_YIELD_PASS) ? 2.0 : 1.0;
        return BigDouble.ONE.times(passBonus).times(yieldRankMultiplier(player))
                .times(TokenHandler.masteryYieldMultiplier(player));
    }

    /**
     * @param player the player
     * @return the final Token Yield (base 1 × pass × rank × Token-tree Token-Yield multiplier)
     */
    public static BigDouble getTokenYieldMultiplier(Player player) {
        double passBonus = getOwnedPasses(player).contains(Pass.TOKEN_YIELD_PASS) ? 2.0 : 1.0;
        return BigDouble.ONE.times(passBonus).times(yieldRankMultiplier(player))
                .times(TokenHandler.tokenYieldMultiplier(player));
    }

    /**
     * The Fortune bonus contributed by the player's Rebirths: {@code 2^(log10(rebirths)+1)}, with the
     * logarithm base widened to 7 when Reset Synergism is owned.
     *
     * @param player the player
     * @return the Fortune-from-Rebirths factor (1 below one rebirth)
     */
    public static BigDouble getFortuneMultiplierFromRebirths(Player player) {
        BigDouble rebirths = PlayerData.getData(player, PlayerDataKey.REBIRTH);
        if (rebirths.lt(1)) return BigDouble.ONE;
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double logBase = treeUpgrades.containsKey(TreeUpgrade.RESET_SYNERGISM.name()) ? Math.log10(7.0) : 1.0;
        return new BigDouble(2).pow(rebirths.log10() / logBase + 1);
    }

    /**
     * The Rebirth bonus contributed by the player's Prestige, with the same shape and Reset Synergism
     * handling as {@link #getFortuneMultiplierFromRebirths}.
     *
     * @param player the player
     * @return the Rebirth-from-Prestige factor (1 below one prestige)
     */
    public static BigDouble getRebirthMultiplierFromPrestige(Player player) {
        BigDouble prestige = PlayerData.getData(player, PlayerDataKey.PRESTIGE);
        if (prestige.lt(1)) return BigDouble.ONE;
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double logBase = treeUpgrades.containsKey(TreeUpgrade.RESET_SYNERGISM.name()) ? Math.log10(7.0) : 1.0;
        return new BigDouble(2).pow(prestige.log10() / logBase + 1);
    }

    /**
     * The Prestige bonus contributed by the player's Ascensions, with the same shape and Reset
     * Synergism handling as {@link #getFortuneMultiplierFromRebirths}.
     *
     * @param player the player
     * @return the Prestige-from-Ascensions factor (1 below one ascension)
     */
    public static BigDouble getPrestigeMultiplierFromAscensions(Player player) {
        BigDouble ascension = PlayerData.getData(player, PlayerDataKey.ASCENSION);
        if (ascension.lt(1)) return BigDouble.ONE;
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double logBase = treeUpgrades.containsKey(TreeUpgrade.RESET_SYNERGISM.name()) ? Math.log10(7.0) : 1.0;
        return new BigDouble(2).pow(ascension.log10() / logBase + 1);
    }

    /**
     * The Ascension bonus contributed by the player's Transcensions, with the same shape and Reset
     * Synergism handling as {@link #getFortuneMultiplierFromRebirths}.
     *
     * @param player the player
     * @return the Ascension-from-Transcensions factor (1 below one transcension)
     */
    public static BigDouble getAscensionMultiplierFromTranscensions(Player player) {
        BigDouble transcension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);
        if (transcension.lt(1)) return BigDouble.ONE;
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double logBase = treeUpgrades.containsKey(TreeUpgrade.RESET_SYNERGISM.name()) ? Math.log10(7.0) : 1.0;
        return new BigDouble(2).pow(transcension.log10() / logBase + 1);
    }

    /**
     * The Transcension bonus contributed by the player's Singularity: {@code 2^(log10(singularity)+1)}.
     *
     * @param player the player
     * @return the Transcension-from-Singularity factor (1 below one singularity)
     */
    public static BigDouble getTranscensionMultiplierFromSingularity(Player player) {
        BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
        if (singularity.lt(1)) return BigDouble.ONE;
        return new BigDouble(2).pow(singularity.log10() + 1);
    }

    /**
     * The mining-speed bonus contributed by the player's level: {@code 2^(log10(level)+1)}, computed
     * in BigDouble so astronomically high levels cannot overflow it to Infinity.
     *
     * @param player the player
     * @return the mining-speed-from-levels factor (1 below level one)
     */
    public static BigDouble getMiningSpeedMultiplierFromLevels(Player player) {

        double levels = PlayerData.getData(player, PlayerDataKey.LEVEL);
        if (levels < 1) return BigDouble.ONE;
        return new BigDouble(2).pow(Math.log10(levels) + 1);
    }

    /**
     * Applies every owned upgrade-tree node for a stat to a running double value — multiply nodes
     * compound, add nodes sum — plus the Compounding Reset Multiplier across all four reset layers.
     *
     * @param player     the player
     * @param key        the stat being calculated
     * @param currentVal the running value
     * @return the value after tree upgrades
     */
    private static double applyTreeUpgrades(Player player, PlayerDataKey<?> key, double currentVal) {
        List<TreeUpgrade> upgrades = UPGRADES_BY_STAT.get(key);
        Map<String, Integer> ownedUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        if (upgrades != null) {
            for (TreeUpgrade upgrade : upgrades) {
                int level = ownedUpgrades.getOrDefault(upgrade.name(), 0);
                if (level <= 0) continue;
                if (upgrade.getStatModifier().equals(StatModifier.MULTIPLY)) {
                    currentVal *= Math.pow(upgrade.getStatUpgradeValue(), level);
                } else {
                    currentVal += upgrade.getStatUpgradeValue() * level;
                }
            }
        }
        if (key == PlayerDataKey.REBIRTH || key == PlayerDataKey.PRESTIGE || key == PlayerDataKey.ASCENSION || key == PlayerDataKey.TRANSCENSION) {
            int level = ownedUpgrades.getOrDefault(TreeUpgrade.COMPOUNDING_RESET_MULTIPLIER.name(), 0);
            if (level > 0) currentVal *= Math.pow(1.1, level);
        }
        return currentVal;
    }

    /**
     * BigDouble variant of {@link #applyTreeUpgrades(Player, PlayerDataKey, double)} for stats whose
     * base can overflow a double. Multiply nodes use a BigDouble power because uncapped compounding
     * upgrades (e.g. Compounding Fortune) would overflow {@code value^level} to Infinity past ~1024
     * levels.
     *
     * @param player     the player
     * @param key        the stat being calculated
     * @param currentVal the running value
     * @return the value after tree upgrades
     */
    private static BigDouble applyTreeUpgrades(Player player, PlayerDataKey<?> key, BigDouble currentVal) {
        List<TreeUpgrade> upgrades = UPGRADES_BY_STAT.get(key);
        Map<String, Integer> ownedUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        if (upgrades != null) {
            for (TreeUpgrade upgrade : upgrades) {
                int level = ownedUpgrades.getOrDefault(upgrade.name(), 0);
                if (level <= 0) continue;
                if (upgrade.getStatModifier().equals(StatModifier.MULTIPLY)) {
                    currentVal = currentVal.times(new BigDouble(upgrade.getStatUpgradeValue()).pow(level));
                } else {
                    currentVal = currentVal.add(upgrade.getStatUpgradeValue() * level);
                }
            }
        }
        if (key == PlayerDataKey.REBIRTH || key == PlayerDataKey.PRESTIGE || key == PlayerDataKey.ASCENSION || key == PlayerDataKey.TRANSCENSION) {
            int level = ownedUpgrades.getOrDefault(TreeUpgrade.COMPOUNDING_RESET_MULTIPLIER.name(), 0);
            if (level > 0) currentVal = currentVal.times(new BigDouble(1.1).pow(level));
        }
        return currentVal;
    }

    /**
     * @param player the player
     * @return the abilities the player currently has active, resolved to their handlers
     */
    private static List<PickaxeAbility> getActiveAbilities(Player player) {
        Map<String, Long> abilityIds = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);

        List<PickaxeAbility> activeAbilities = new ArrayList<>();

        if (abilityIds != null) {
            for (String id : abilityIds.keySet()) {
                PickaxeAbility ability = AbilityHandler.get(id);
                if (ability != null) {
                    activeAbilities.add(ability);
                }
            }
        }

        return activeAbilities;
    }

    /**
     * @param player the player
     * @return the passes the player owns, parsed into a {@link Pass} set (unknown entries are logged and skipped)
     */
    private static Set<Pass> getOwnedPasses(Player player) {
        List<String> ownedPassesStrings = PlayerData.getData(player, PlayerDataKey.PASSES);
        Set<Pass> ownedPasses = EnumSet.noneOf(Pass.class);

        for (String s : ownedPassesStrings) {
            try {
                ownedPasses.add(Pass.valueOf(s.toUpperCase()));
            } catch (IllegalArgumentException e) {
                System.err.println("Unknown pass found in player data: " + s);
            }
        }

        return ownedPasses;
    }

    /**
     * @param player the player
     * @return the player's rank
     */
    private static Rank getRank(Player player) {
        return PlayerData.getData(player, PlayerDataKey.RANK);
    }

    /**
     * The flat rank multiplier for a stat. OG/VIP/MVP grant tiered multipliers across most stats;
     * ELITE, GODLY and staff ranks apply their bonuses as exponents via {@link #getRankExponent}
     * instead and so only keep a flat multiplier for Talisman Luck here.
     *
     * @param player the player
     * @param key    the stat
     * @return the flat rank multiplier (1.0 when the rank gives none for that stat)
     */
    public static double getRankMultiplier(Player player, PlayerDataKey<?> key) {

        Rank rank = getRank(player);

        double value = 1.0;

        if (rank.equals(Rank.OG)) {
            if (key == PlayerDataKey.COINS || key == PlayerDataKey.REBIRTH || key == PlayerDataKey.XP) value = 1.25;
            else if (key == PlayerDataKey.FORTUNE || key == PlayerDataKey.MINING_SPEED) value = 1.1;
            else if (key == PlayerDataKey.TALISMAN_LUCK || key == PlayerDataKey.TRANSCENSION || key == PlayerDataKey.RUNE_LUCK || key == PlayerDataKey.RUNE_BULK) value = 1.05;
        } else if (rank.equals(Rank.VIP)) {
            if (key == PlayerDataKey.COINS || key == PlayerDataKey.REBIRTH || key == PlayerDataKey.XP) value = 1.5;
            else if (key == PlayerDataKey.FORTUNE || key == PlayerDataKey.MINING_SPEED || key == PlayerDataKey.PRESTIGE) value = 1.25;
            else if (key == PlayerDataKey.TALISMAN_LUCK || key == PlayerDataKey.TRANSCENSION || key == PlayerDataKey.RUNE_LUCK || key == PlayerDataKey.RUNE_BULK) value = 1.1;
        } else if (rank.equals(Rank.MVP)) {
            if (key == PlayerDataKey.COINS || key == PlayerDataKey.REBIRTH || key == PlayerDataKey.XP) value = 2;
            else if (key == PlayerDataKey.FORTUNE || key == PlayerDataKey.MINING_SPEED || key == PlayerDataKey.PRESTIGE) value = 1.5;
            else if (key == PlayerDataKey.TRANSCENSION) value = 1.5;
            else if (key == PlayerDataKey.TALISMAN_LUCK || key == PlayerDataKey.RUNE_LUCK || key == PlayerDataKey.RUNE_BULK) value = 1.25;
        } else if (rank.equals(Rank.ELITE)) {
            if (key == PlayerDataKey.TALISMAN_LUCK) value = 1.5;
        } else if (rank.getWeight() >= Rank.GODLY.getWeight()) {
            if (key == PlayerDataKey.TALISMAN_LUCK) value = 2.0;
        }

        return value;
    }

    private static final Set<PlayerDataKey<?>> RANK_EXPONENT_TIER_1 = Set.of(
            PlayerDataKey.COINS, PlayerDataKey.FORTUNE, PlayerDataKey.XP,
            PlayerDataKey.REBIRTH, PlayerDataKey.PRESTIGE, PlayerDataKey.ASCENSION, PlayerDataKey.TRANSCENSION
    );

    /**
     * ELITE, GODLY and all staff ranks (weight >= GODLY) apply a power (exponent) to the final
     * stat multiplier instead of a flat multiplier. Staff ranks use the same exponents as GODLY.
     * Returns 1.0 (no-op) for every other rank and for talisman luck (which stays a multiplier
     * handled by {@link #getRankMultiplier}).
     *
     * @param player the player
     * @param key    the stat
     * @return the exponent to raise the final multiplier to
     */
    public static double getRankExponent(Player player, PlayerDataKey<?> key) {
        Rank rank = getRank(player);
        if (rank == Rank.ELITE) {
            if (RANK_EXPONENT_TIER_1.contains(key)) return 1.1;
            if (key == PlayerDataKey.MINING_SPEED || key == PlayerDataKey.SINGULARITY) return 1.075;
            if (key == PlayerDataKey.RUNE_LUCK || key == PlayerDataKey.RUNE_BULK) return 1.05;
        } else if (rank.getWeight() >= Rank.GODLY.getWeight()) {
            if (RANK_EXPONENT_TIER_1.contains(key)) return 1.15;
            if (key == PlayerDataKey.MINING_SPEED) return 1.1;
            if (key == PlayerDataKey.SINGULARITY) return 1.075;
            if (key == PlayerDataKey.RUNE_LUCK || key == PlayerDataKey.RUNE_BULK) return 1.075;
        }
        return 1.0;
    }

    /**
     * Applies the player's team's upgrades for a stat to a running double value (multiply or add per
     * upgrade). Non-team upgrades left in old team data are skipped.
     *
     * @param player     the player
     * @param statKey    the team stat key name
     * @param currentVal the running value
     * @return the value after team upgrades
     */
    private static double applyTeamUpgrades(Player player, String statKey, double currentVal) {
        String teamName = TeamHandler.getTeamByMember(player.getUuid());
        if (teamName == null) return currentVal;

        Team team = TeamHandler.getTeam(teamName);
        if (team == null) return currentVal;

        for (Map.Entry<TreeUpgrade, Integer> entry : team.upgrades().entrySet()) {
            TreeUpgrade upgrade = entry.getKey();
            if (!upgrade.isTeamUpgrade()) continue;
            if (!upgrade.getTeamStatKey().equalsIgnoreCase(statKey)) continue;
            int level = entry.getValue();
            if (level <= 0) continue;
            double bonusValue = upgrade.getValueAtLevel(level);
            if (upgrade.getStatModifier() == net.minecrement.playerdata.StatModifier.MULTIPLY) {
                currentVal *= bonusValue;
            } else {
                currentVal += bonusValue;
            }
        }

        return currentVal;
    }

    /**
     * BigDouble variant of {@link #applyTeamUpgrades(Player, String, double)} for stats whose base can
     * overflow a double.
     *
     * @param player     the player
     * @param statKey    the team stat key name
     * @param currentVal the running value
     * @return the value after team upgrades
     */
    private static BigDouble applyTeamUpgrades(Player player, String statKey, BigDouble currentVal) {
        String teamName = TeamHandler.getTeamByMember(player.getUuid());
        if (teamName == null) return currentVal;

        Team team = TeamHandler.getTeam(teamName);
        if (team == null) return currentVal;

        for (Map.Entry<TreeUpgrade, Integer> entry : team.upgrades().entrySet()) {
            TreeUpgrade upgrade = entry.getKey();
            if (!upgrade.isTeamUpgrade()) continue;
            if (!upgrade.getTeamStatKey().equalsIgnoreCase(statKey)) continue;
            int level = entry.getValue();
            if (level <= 0) continue;
            double bonusValue = upgrade.getValueAtLevel(level);
            if (upgrade.getStatModifier() == net.minecrement.playerdata.StatModifier.MULTIPLY) {
                currentVal = currentVal.times(bonusValue);
            } else {
                currentVal = currentVal.add(bonusValue);
            }
        }

        return currentVal;
    }

    /**
     * Applies the combined rune-bonus factor for a stat to a double value.
     *
     * @param player     the player
     * @param key        the stat
     * @param currentVal the running value
     * @return the value scaled by the rune-bonus factor
     */
    public static double applyRuneBonuses(Player player, PlayerDataKey<?> key, double currentVal) {
        return runeBonusFactor(player, key).times(currentVal).toDouble();
    }

    /**
     * BigDouble variant of {@link #applyRuneBonuses(Player, PlayerDataKey, double)} for stats whose
     * base can overflow a double.
     *
     * @param player     the player
     * @param key        the stat
     * @param currentVal the running value
     * @return the value scaled by the rune-bonus factor
     */
    private static BigDouble applyRuneBonuses(Player player, PlayerDataKey<?> key, BigDouble currentVal) {
        return currentVal.times(runeBonusFactor(player, key));
    }

    /**
     * Combined rune-bonus factor for a stat: {@code (1 + additive rune bonuses) * multiplicative rune
     * bonuses}. Every owned rune's per-stat formula is evaluated (capped, with Overdrive applied when
     * Overtuned Runes is owned) and accumulated as a {@link BigDouble} so the running sum/product does
     * not overflow a primitive double to Infinity; non-finite per-rune results are clamped to the
     * rune's ceiling so a single rune cannot poison the whole factor.
     *
     * @param player the player
     * @param key    the stat
     * @return the combined rune factor
     */
    private static BigDouble runeBonusFactor(Player player, PlayerDataKey<?> key) {
        Map<String, BigDouble> ownedRunes = PlayerData.getData(player, PlayerDataKey.RUNES_OWNED);
        Map<String, Integer> runeTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        boolean overtunedRunes = runeTreeUpgrades.containsKey(TreeUpgrade.OVERTUNED_RUNES.name());
        double overdriveCoeff = runeTreeUpgrades.containsKey(TreeUpgrade.HYPERDRIVE_RUNES.name()) ? 0.05 : 0.025;

        BigDouble additiveBonus = BigDouble.ZERO;
        BigDouble multiplicativeBonus = BigDouble.ONE;

        for (OpenableRune openable : RuneHandler.getOpenableRunes()) {
            for (Rune rune : openable.possibleRunes()) {
                BigDouble ownedAmount = ownedRunes.getOrDefault(rune.id(), BigDouble.ZERO);
                if (ownedAmount.lte(0)) continue;

                RuneStat stat = rune.stats().get(key);
                if (stat == null) continue;

                double calculatedValue;
                try {
                    Expression e = new ExpressionBuilder(stat.valueScaling())
                            .variable("amount")
                            .build()
                            .setVariable("amount", ownedAmount.toDouble());

                    double evaluated = e.evaluate();
                    calculatedValue = stat.base() + evaluated;

                    if (stat.cap() > 0) {
                        calculatedValue = overtunedRunes
                                ? RuneHandler.applyOverdriveCap(calculatedValue, stat.cap(), overdriveCoeff)
                                : Math.min(calculatedValue, stat.cap());
                    }
                } catch (Exception e) {
                    calculatedValue = stat.base();
                }

                if (!Double.isFinite(calculatedValue)) {
                    calculatedValue = stat.cap() > 0 ? stat.cap() : stat.base();
                }

                if (stat.modifier().equalsIgnoreCase("multiply")) {
                    multiplicativeBonus = multiplicativeBonus.times(calculatedValue);
                } else {
                    additiveBonus = additiveBonus.add(calculatedValue);
                }
            }
        }

        return additiveBonus.add(1.0).times(multiplicativeBonus);
    }

    /**
     * @param player the player
     * @return the Singularity gain multiplier, including trees, runes, the full-tree Transcension
     *         bonus (with the Improved Singularity Formula log base), the rank exponent, Purification
     *         and the Singularity Bonus pass
     */
    public static BigDouble getSingularityMultiplier(Player player) {
        double val = applyTreeUpgrades(player, PlayerDataKey.SINGULARITY, 1.0);
        val = applyRuneBonuses(player, PlayerDataKey.SINGULARITY, val);
        BigDouble result = new BigDouble(val);
        if (SingularityResetHelper.hasFullSingularityTree(player)) {
            BigDouble transcension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);
            if (transcension.gte(1)) {
                Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
                int formulaLevel = treeUpgrades.getOrDefault(TreeUpgrade.IMPROVED_SINGULARITY_FORMULA.name(), 0);
                double logBase = Math.max(2, 10 - formulaLevel);
                double logValue = transcension.log10() / Math.log10(logBase);
                result = result.times(new BigDouble(2).pow((logValue + 1) * 0.5));
            }
        }
        double passBonus = getOwnedPasses(player).contains(Pass.SINGULARITY_BONUS_PASS) ? 2.0 : 1.0;
        return result.pow(getRankExponent(player, PlayerDataKey.SINGULARITY))
                .times(getPurificationMultiplier(player))
                .times(passBonus);
    }

    /**
     * Purification reward multiplier applied to Singularity, Fortune and the four reset layers.
     * Scales with the player's seasonal lifetime Purification count P as {@code 2^(log10(P)+1)}
     * (the same shape rebirths give fortune).
     *
     * @param player the player
     * @return the Purification reward multiplier (1 below one purification)
     */
    public static BigDouble getPurificationMultiplier(Player player) {
        BigDouble purifications = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION);
        if (purifications.lt(1)) return BigDouble.ONE;
        return new BigDouble(2).pow(purifications.log10() + 1);
    }

    /**
     * Singularity gained since the player's last Purification, which drives the singularity passive
     * base multipliers. For players who have NEVER purified this should equal their full seasonal
     * lifetime Singularity, so the larger of the tracked counter and the seasonal lifetime is returned
     * — self-healing a counter that is 0 for any reason (data predating this key, a sanitised
     * NaN/Infinity, or a desync) so the passive never wrongly collapses to 1x. Once the player HAS
     * purified the tracked counter is trusted, since a Purification is meant to reset these passives.
     *
     * @param player the player
     * @return the Singularity gained since the last Purification
     */
    public static BigDouble getSingularityThisPurification(Player player) {
        BigDouble tracked = PlayerData.getData(player, PlayerDataKey.SINGULARITY_THIS_PURIFICATION);
        BigDouble purifications = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION);
        if (purifications.lt(1)) {
            BigDouble lifetimeSingularity = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY);
            return lifetimeSingularity.gt(tracked) ? lifetimeSingularity : tracked;
        }
        return tracked;
    }

    private static final BigDouble MAX_EFFECTIVE_SL =
            new BigDouble(2).pow(750 - 4).times(10000);

    /**
     * Maps a raw seasonal-lifetime value to its effective contribution: linear below 10k, and above
     * 10k a power law (exponent {@code log10(2) ≈ 0.301}) so the effective value doubles for every 10x
     * increase in the real value (i.e. per extra digit), clamped to {@link #MAX_EFFECTIVE_SL}.
     *
     * @param sl the raw seasonal-lifetime value
     * @return the effective value
     */
    public static BigDouble effectiveSl(BigDouble sl) {
        if (sl.lte(10000)) return sl;

        BigDouble result = new BigDouble(2).pow(sl.log10() - 4).times(10000);

        return result.min(MAX_EFFECTIVE_SL);
    }

    private static final Set<PlayerDataKey<?>> USES_PURIFICATION = Set.of(
            PlayerDataKey.FORTUNE, PlayerDataKey.SINGULARITY, PlayerDataKey.REBIRTH,
            PlayerDataKey.PRESTIGE, PlayerDataKey.ASCENSION, PlayerDataKey.TRANSCENSION
    );

    /**
     * The actual final multiplier the game uses for a stat, dispatching to the matching getter.
     *
     * @param player the player
     * @param key    the stat
     * @return the multiplier, or {@code null} if the stat has no multiplier
     */
    public static BigDouble getMultiplierValue(Player player, PlayerDataKey<?> key) {
        if (key == PlayerDataKey.COINS) return getCoinMultiplier(player);
        if (key == PlayerDataKey.REBIRTH) return getRebirthMultiplier(player);
        if (key == PlayerDataKey.PRESTIGE) return getPrestigeMultiplier(player);
        if (key == PlayerDataKey.ASCENSION) return getAscensionMultiplier(player);
        if (key == PlayerDataKey.TRANSCENSION) return getTranscensionMultiplier(player);
        if (key == PlayerDataKey.FORTUNE) return getFortuneMultiplier(player);
        if (key == PlayerDataKey.XP_YIELD) return getXPYieldMultiplier(player);
        if (key == PlayerDataKey.XP) return getXPMultiplier(player);
        if (key == PlayerDataKey.MINING_SPEED) return getMiningSpeedMultiplier(player);
        if (key == PlayerDataKey.PICKAXE_POWER) return new BigDouble(getPickaxePowerMultiplier(player));
        if (key == PlayerDataKey.WALK_SPEED) return new BigDouble(getWalkSpeedMultiplier(player));
        if (key == PlayerDataKey.TALISMAN_LUCK) return getTalismanLuckMultiplier(player);
        if (key == PlayerDataKey.LEVEL) return new BigDouble(getLevelMultiplier(player));
        if (key == PlayerDataKey.RUNE_LUCK) return getRuneLuckMultiplier(player);
        if (key == PlayerDataKey.RUNE_SPEED) return new BigDouble(getRuneSpeedMultiplier(player));
        if (key == PlayerDataKey.RUNE_BULK) return getRuneBulkMultiplier(player);
        if (key == PlayerDataKey.RUNE_CLONE) return new BigDouble(getRuneCloneMultiplier(player));
        if (key == PlayerDataKey.SINGULARITY) return getSingularityMultiplier(player);
        return null;
    }

    /**
     * Named, individually-isolatable multiplicative sources contributing to a stat's multiplier, used
     * by {@code /statsbreakdown}. Each entry is the factor that source contributes on its own; the
     * command reconciles the product of these against the real getter result and attributes the
     * remainder (additive bases, rank/challenge exponents, formula interactions) to a residual.
     *
     * @param player the player
     * @param key    the stat
     * @return an ordered map of source name to its isolated factor (sources equal to 1 are omitted)
     */
    public static LinkedHashMap<String, BigDouble> getMultiplierBreakdown(Player player, PlayerDataKey<?> key) {
        LinkedHashMap<String, BigDouble> f = new LinkedHashMap<>();

        double rankMult = getRankMultiplier(player, key);
        if (notOne(rankMult)) f.put("Rank multiplier", new BigDouble(rankMult));

        double tree = applyTreeUpgrades(player, key, 1.0);
        if (notOne(tree)) f.put("Upgrade trees / nodes", new BigDouble(tree));

        BigDouble runes = runeBonusFactor(player, key);
        if (!isOne(runes)) f.put("Runes", runes);

        double teams = applyTeamUpgrades(player, key.name(), 1.0);
        if (notOne(teams)) f.put("Teams", new BigDouble(teams));

        double pass = passBonusFactor(player, key);
        if (notOne(pass)) f.put("Passes", new BigDouble(pass));

        BigDouble chain = resetChainFactor(player, key);
        if (chain != null && !isOne(chain)) f.put(resetChainName(key), chain);

        BigDouble ench = EnchantHandler.getStatMultiplier(player, key);
        if (!isOne(ench)) f.put("Enchants", ench);

        if (USES_PURIFICATION.contains(key)) {
            BigDouble pur = getPurificationMultiplier(player);
            if (!isOne(pur)) f.put("Purification", pur);
        }
        return f;
    }

    /**
     * @param player the player
     * @param key    the stat
     * @return the reset-layer chain bonus folded into this stat (e.g. Fortune scales with Rebirths), or {@code null}
     */
    private static BigDouble resetChainFactor(Player player, PlayerDataKey<?> key) {
        if (key == PlayerDataKey.FORTUNE) return getFortuneMultiplierFromRebirths(player);
        if (key == PlayerDataKey.REBIRTH) return getRebirthMultiplierFromPrestige(player);
        if (key == PlayerDataKey.PRESTIGE) return getPrestigeMultiplierFromAscensions(player);
        if (key == PlayerDataKey.ASCENSION) return getAscensionMultiplierFromTranscensions(player);
        return null;
    }

    /**
     * @param key the stat
     * @return the display label for that stat's reset-chain source
     */
    private static String resetChainName(PlayerDataKey<?> key) {
        if (key == PlayerDataKey.FORTUNE) return "Reset chain (from Rebirths)";
        if (key == PlayerDataKey.REBIRTH) return "Reset chain (from Prestige)";
        if (key == PlayerDataKey.PRESTIGE) return "Reset chain (from Ascensions)";
        if (key == PlayerDataKey.ASCENSION) return "Reset chain (from Transcensions)";
        return "Reset chain";
    }

    /**
     * @param player the player
     * @param key    the stat
     * @return the pass bonus that applies to this stat's multiplier (1.0 if none owned or no pass exists for it)
     */
    private static double passBonusFactor(Player player, PlayerDataKey<?> key) {
        Set<Pass> passes = getOwnedPasses(player);
        if (key == PlayerDataKey.COINS || key == PlayerDataKey.FORTUNE) return passes.contains(Pass.FORTUNE_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.REBIRTH) return passes.contains(Pass.REBIRTH_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.PRESTIGE) return passes.contains(Pass.PRESTIGE_PASS) ? 1.5 : 1.0;
        if (key == PlayerDataKey.ASCENSION) return passes.contains(Pass.ASCENSION_PASS) ? 1.5 : 1.0;
        if (key == PlayerDataKey.TRANSCENSION) return passes.contains(Pass.TRANSCENSION_PASS) ? 1.5 : 1.0;
        if (key == PlayerDataKey.XP_YIELD) return passes.contains(Pass.XP_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.MINING_SPEED) return passes.contains(Pass.MINING_SPEED_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.WALK_SPEED) return passes.contains(Pass.WALKSPEED_PASS) ? 1.5 : 1.0;
        if (key == PlayerDataKey.TALISMAN_LUCK) return passes.contains(Pass.TALISMAN_LUCK_PASS) ? 1.5 : 1.0;
        if (key == PlayerDataKey.RUNE_LUCK) return passes.contains(Pass.RUNE_LUCK_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.RUNE_SPEED) return passes.contains(Pass.RUNE_SPEED_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.RUNE_BULK) return passes.contains(Pass.RUNE_BULK_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.RUNE_CLONE) return passes.contains(Pass.RUNE_CLONE_PASS) ? 2.0 : 1.0;
        if (key == PlayerDataKey.SINGULARITY) return passes.contains(Pass.SINGULARITY_BONUS_PASS) ? 2.0 : 1.0;
        return 1.0;
    }

    /**
     * @param d a double value
     * @return whether {@code d} differs meaningfully from 1.0
     */
    private static boolean notOne(double d) {
        return Math.abs(d - 1.0) > 1e-9;
    }

    /**
     * @param b a BigDouble value
     * @return whether {@code b} is effectively 1.0
     */
    private static boolean isOne(BigDouble b) {
        return Math.abs(b.toDouble() - 1.0) < 1e-9;
    }

}
