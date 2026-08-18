package net.minecrement.util;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.enchants.EnchantHandler;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.runes.OpenableRune;
import net.minecrement.runes.Rune;
import net.minecrement.runes.RuneHandler;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Drives the two deep endgame resets — Singularity and Purification — and the queries around them.
 * Both methods snapshot the data that must survive the reset (which varies with the player's
 * Singularity-tree / Permanence upgrades), wipe all seasonal data, then restore the snapshot, award
 * the reset's currency and re-equip starter gear. Purification sits above Singularity and preserves
 * strictly more (the Singularity currency, enchants, permanence, Mastery/Tokens). Also exposes the
 * thresholds, the Cave 4 unlock map and the "has the player broken the Singularity / completed the
 * Permanence tree" checks.
 */
public class SingularityResetHelper {

    private SingularityResetHelper() {}

    /**
     * @param player the player
     * @return the Transcension threshold needed to perform a Singularity (lowered by Ultimate Deduction)
     */
    public static BigDouble getSingularityThreshold(Player player) {
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        return treeUpgrades.containsKey(TreeUpgrade.ULTIMATE_DEDUCTION.name())
                ? new BigDouble(1e20)
                : new BigDouble(1e21);
    }

    /**
     * Performs a Singularity reset, granting the player exactly {@code singularityGained} Singularity.
     * Wipes all seasonal data except the accumulating Singularity total, blocks broken, seconds
     * played, level, XP and every seasonal-lifetime counter. Tree upgrades conditionally preserve
     * runes and node upgrades, challenges are always preserved (and any active Singularity Challenge
     * is completed), and talismans survive in full with Eternal Talismans or otherwise only when
     * secret. Permanence, enchants, Mastery and Tokens (all Purification-tier or seasonal) carry over.
     *
     * @param player            the player resetting
     * @param singularityGained the Singularity to award
     */
    public static void performSingularityReset(Player player, BigDouble singularityGained) {
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);

        Map<String, io.github.ad417.BreakInfinity.BigDouble> savedRunes = null;
        Map<String, Integer> savedTreeUpgrades;

        if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_PACT.name())
                || treeUpgrades.containsKey(TreeUpgrade.CHAINS_OF_INFINITY.name())) {
            Map<String, io.github.ad417.BreakInfinity.BigDouble> currentRunes = PlayerData.getData(player, PlayerDataKey.RUNES_OWNED);
            savedRunes = new HashMap<>(currentRunes);
            if (!treeUpgrades.containsKey(TreeUpgrade.CHAINS_OF_INFINITY.name())) {
                savedRunes.entrySet().removeIf(entry -> isSecretRune(entry.getKey()));
            }
        }

        savedTreeUpgrades = new HashMap<>();
        for (Map.Entry<String, Integer> entry : treeUpgrades.entrySet()) {
            try {
                TreeUpgrade upgrade = TreeUpgrade.valueOf(entry.getKey());
                if (upgrade.getCostCurrency() == PlayerDataKey.SINGULARITY) {
                    savedTreeUpgrades.put(entry.getKey(), entry.getValue());
                }
            } catch (IllegalArgumentException ignored) {}
        }
        if (treeUpgrades.containsKey(TreeUpgrade.SUPERB_NODE_BINDING.name())) {
            savedTreeUpgrades = new HashMap<>(treeUpgrades);
        }

        List<Integer> savedChallengeCompletions = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.CHALLENGE_COMPLETIONS));
        List<Integer> activeChallengesAtReset = PlayerData.getData(player, PlayerDataKey.ACTIVE_CHALLENGES);
        for (Integer sc : activeChallengesAtReset) {
            if (!savedChallengeCompletions.contains(sc)) {
                savedChallengeCompletions.add(sc);
                player.sendMessage(net.minecrement.util.CustomMiniMessage.INSTANCE.deserialize(
                        "<check> <medium_green><bold>Singularity Challenge " + sc + " completed!"));
            }
        }

        String savedTeam = PlayerData.getData(player, PlayerDataKey.TEAM);
        String savedTeamTag = PlayerData.getData(player, PlayerDataKey.TEAM_TAG);
        List<String> savedOwnedAbilities = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.OWNED_ABILITIES));
        List<String> savedEquippedAbilities = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.EQUIPED_ABILITIES));
        net.minecrement.playerdata.Trait savedTrait = PlayerData.getData(player, PlayerDataKey.TRAIT);
        long savedTraitRolls = PlayerData.getData(player, PlayerDataKey.TRAIT_ROLLS);
        String savedHuntProgress = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS);
        Map<String, Long> savedActiveAbilities = new HashMap<>(PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES));
        Map<String, Long> savedCooldowns = new HashMap<>(PlayerData.getData(player, PlayerDataKey.COOLDOWNS));

        List<String> allTalismans = PlayerData.getData(player, PlayerDataKey.TALISMANS);
        List<String> savedTalismans;
        if (treeUpgrades.containsKey(TreeUpgrade.ETERNAL_TALISMANS.name())) {
            savedTalismans = new ArrayList<>(allTalismans);
        } else {
            savedTalismans = new ArrayList<>();
            for (String talisman : allTalismans) {
                if (ItemHandler.isSecretTalisman(talisman)) savedTalismans.add(talisman);
            }
        }

        long savedPickaxeTier    = 0;
        long savedHelmetTier     = 0;
        long savedChestplateTier = 0;
        long savedLeggingsTier   = 0;
        long savedBootsTier      = 0;
        boolean savedUltraSoulTransfer = savedTreeUpgrades.containsKey(TreeUpgrade.ULTRA_SOUL_TRANSFER.name());
        if (savedUltraSoulTransfer) {
            savedPickaxeTier    = PlayerData.getData(player, PlayerDataKey.PICKAXE_TIER);
            savedHelmetTier     = PlayerData.getData(player, PlayerDataKey.HELMET_TIER);
            savedChestplateTier = PlayerData.getData(player, PlayerDataKey.CHESTPLATE_TIER);
            savedLeggingsTier   = PlayerData.getData(player, PlayerDataKey.LEGGINGS_TIER);
            savedBootsTier      = PlayerData.getData(player, PlayerDataKey.BOOTS_TIER);
        }

        boolean savedAutoMine = PlayerData.getData(player, PlayerDataKey.AUTO_MINE);

        boolean savedScorePersistance = treeUpgrades.containsKey(TreeUpgrade.SCORE_PERSISTANCE.name());
        BigDouble savedSingularityHighestRebirth      = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_REBIRTH);
        BigDouble savedSingularityHighestPrestige     = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_PRESTIGE);
        BigDouble savedSingularityHighestAscension    = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_ASCENSION);
        BigDouble savedSingularityHighestTranscension = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_TRANSCENSION);

        long savedPermanencePoints = PlayerData.getData(player, PlayerDataKey.PERMANENCE_POINTS);
        List<String> savedPermanented = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.PERMANENTED_UPGRADES));
        List<String> savedPermanenceGranted = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES));
        boolean savedHasBrokenSingularity = PlayerData.getData(player, PlayerDataKey.HAS_BROKEN_SINGULARITY);
        boolean savedHasCompletedPermanenceTree = PlayerData.getData(player, PlayerDataKey.HAS_COMPLETED_PERMANENCE_TREE);
        BigDouble savedSingularityThisPurification = PlayerData.getData(player, PlayerDataKey.SINGULARITY_THIS_PURIFICATION);
        BigDouble savedPurification = PlayerData.getData(player, PlayerDataKey.PURIFICATION);
        BigDouble savedSlPurification = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION);
        BigDouble savedLifetimePurification = PlayerData.getData(player, PlayerDataKey.LIFETIME_PURIFICATION);
        long savedQualityUpgradeLevel = PlayerData.getData(player, PlayerDataKey.QUALITY_UPGRADE_LEVEL);
        long savedRarityUpgradeLevel = PlayerData.getData(player, PlayerDataKey.RARITY_UPGRADE_LEVEL);
        Map<String, Double> savedBlockMastery = new HashMap<>(PlayerData.getData(player, PlayerDataKey.BLOCK_MASTERY_XP));
        Map<String, Double> savedRuneMastery = new HashMap<>(PlayerData.getData(player, PlayerDataKey.RUNE_MASTERY_XP));
        BigDouble savedTokens = PlayerData.getData(player, PlayerDataKey.TOKEN);
        long savedTokenYieldLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_YIELD_MULT_LEVEL);
        long savedTokenXpLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_XP_YIELD_LEVEL);
        long savedTokenFortuneLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_FORTUNE_LEVEL);
        long savedTokenMasteryLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_MASTERY_YIELD_LEVEL);
        List<String> savedEnchants = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.ENCHANTS));
        List<String> savedEquippedEnchants = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.EQUIPPED_ENCHANTS));

        BigDouble highestRebirth       = PlayerData.getData(player, PlayerDataKey.HIGHEST_REBIRTH);
        BigDouble highestPrestige      = PlayerData.getData(player, PlayerDataKey.HIGHEST_PRESTIGE);
        BigDouble highestAscension     = PlayerData.getData(player, PlayerDataKey.HIGHEST_ASCENSION);
        BigDouble highestTranscension  = PlayerData.getData(player, PlayerDataKey.HIGHEST_TRANSCENSION);
        BigDouble currentSingularity   = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
        long blocksBroken              = PlayerData.getData(player, PlayerDataKey.BLOCKS_BROKEN);
        long secondsPlayed             = PlayerData.getData(player, PlayerDataKey.SECONDS_PLAYED);
        double level                   = PlayerData.getData(player, PlayerDataKey.LEVEL);
        BigDouble xp                   = PlayerData.getData(player, PlayerDataKey.XP);
        BigDouble slCoins              = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_COINS);
        BigDouble slXp                 = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_XP);
        BigDouble slRebirth            = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH);
        BigDouble slPrestige           = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
        BigDouble slAscension          = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
        BigDouble slTranscension       = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);
        BigDouble slSingularity        = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY);

        PlayerData.resetSeasonalData(player);

        PlayerData.setData(player, PlayerDataKey.ACTIVE_ABILITIES, savedActiveAbilities);
        PlayerData.setData(player, PlayerDataKey.COOLDOWNS, savedCooldowns);

        PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, savedTreeUpgrades);

        PlayerData.setData(player, PlayerDataKey.PERMANENCE_POINTS, savedPermanencePoints);
        PlayerData.setData(player, PlayerDataKey.PERMANENTED_UPGRADES, savedPermanented);
        PlayerData.setData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES, savedPermanenceGranted);
        PlayerData.setData(player, PlayerDataKey.HAS_BROKEN_SINGULARITY, savedHasBrokenSingularity);
        PlayerData.setData(player, PlayerDataKey.HAS_COMPLETED_PERMANENCE_TREE, savedHasCompletedPermanenceTree);
        PlayerData.setData(player, PlayerDataKey.SINGULARITY_THIS_PURIFICATION, savedSingularityThisPurification.add(singularityGained));
        PlayerData.setData(player, PlayerDataKey.PURIFICATION, savedPurification);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION, savedSlPurification);
        PlayerData.setData(player, PlayerDataKey.LIFETIME_PURIFICATION, savedLifetimePurification);
        PlayerData.setData(player, PlayerDataKey.QUALITY_UPGRADE_LEVEL, savedQualityUpgradeLevel);
        PlayerData.setData(player, PlayerDataKey.RARITY_UPGRADE_LEVEL, savedRarityUpgradeLevel);
        PlayerData.setData(player, PlayerDataKey.BLOCK_MASTERY_XP, savedBlockMastery);
        PlayerData.setData(player, PlayerDataKey.RUNE_MASTERY_XP, savedRuneMastery);
        PlayerData.setData(player, PlayerDataKey.TOKEN, savedTokens);
        PlayerData.setData(player, PlayerDataKey.TOKEN_YIELD_MULT_LEVEL, savedTokenYieldLevel);
        PlayerData.setData(player, PlayerDataKey.TOKEN_XP_YIELD_LEVEL, savedTokenXpLevel);
        PlayerData.setData(player, PlayerDataKey.TOKEN_FORTUNE_LEVEL, savedTokenFortuneLevel);
        PlayerData.setData(player, PlayerDataKey.TOKEN_MASTERY_YIELD_LEVEL, savedTokenMasteryLevel);
        PlayerData.setData(player, PlayerDataKey.ENCHANTS, savedEnchants);
        PlayerData.setData(player, PlayerDataKey.EQUIPPED_ENCHANTS, savedEquippedEnchants);

        if (savedRunes != null) {
            PlayerData.setData(player, PlayerDataKey.RUNES_OWNED, savedRunes);
        }

        PlayerData.setData(player, PlayerDataKey.CHALLENGE_COMPLETIONS, savedChallengeCompletions);

        if (!savedTeam.isEmpty()) PlayerData.setData(player, PlayerDataKey.TEAM, savedTeam);
        if (!savedTeamTag.isEmpty()) PlayerData.setData(player, PlayerDataKey.TEAM_TAG, savedTeamTag);
        if (!savedOwnedAbilities.isEmpty()) PlayerData.setData(player, PlayerDataKey.OWNED_ABILITIES, savedOwnedAbilities);
        if (!savedEquippedAbilities.isEmpty()) PlayerData.setData(player, PlayerDataKey.EQUIPED_ABILITIES, savedEquippedAbilities);
        if (savedTrait != net.minecrement.playerdata.Trait.NONE) PlayerData.setData(player, PlayerDataKey.TRAIT, savedTrait);
        if (savedTraitRolls > 0) PlayerData.setData(player, PlayerDataKey.TRAIT_ROLLS, savedTraitRolls);
        if (!savedHuntProgress.equals("NONE")) PlayerData.setData(player, PlayerDataKey.HUNT_PROGRESS, savedHuntProgress);

        if (!savedTalismans.isEmpty()) {
            PlayerData.setData(player, PlayerDataKey.TALISMANS, savedTalismans);
        }

        PlayerData.setData(player, PlayerDataKey.HIGHEST_REBIRTH, highestRebirth);
        PlayerData.setData(player, PlayerDataKey.HIGHEST_PRESTIGE, highestPrestige);
        PlayerData.setData(player, PlayerDataKey.HIGHEST_ASCENSION, highestAscension);
        PlayerData.setData(player, PlayerDataKey.HIGHEST_TRANSCENSION, highestTranscension);
        PlayerData.setData(player, PlayerDataKey.BLOCKS_BROKEN, blocksBroken);
        PlayerData.setData(player, PlayerDataKey.SECONDS_PLAYED, secondsPlayed);
        PlayerData.setData(player, PlayerDataKey.LEVEL, level);
        PlayerData.setData(player, PlayerDataKey.XP, xp);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_COINS, slCoins);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_XP, slXp);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH, slRebirth);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE, slPrestige);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION, slAscension);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION, slTranscension);

        BigDouble newSingularity = currentSingularity.add(singularityGained);
        PlayerData.setData(player, PlayerDataKey.SINGULARITY, newSingularity);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY, slSingularity.add(singularityGained));

        if (savedScorePersistance) {
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_REBIRTH, savedSingularityHighestRebirth);
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_PRESTIGE, savedSingularityHighestPrestige);
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_ASCENSION, savedSingularityHighestAscension);
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_TRANSCENSION, savedSingularityHighestTranscension);
        }

        if (savedAutoMine) {
            PlayerData.setData(player, PlayerDataKey.AUTO_MINE, true);
        }

        double lifetimeSingularity = PlayerData.getData(player, PlayerDataKey.LIFETIME_SINGULARITY);
        PlayerData.setData(player, PlayerDataKey.LIFETIME_SINGULARITY, lifetimeSingularity + singularityGained.toDouble());

        PlayerData.resetGear(player);

        if (savedUltraSoulTransfer) {
            PlayerData.setData(player, PlayerDataKey.PICKAXE_TIER, savedPickaxeTier);
            PlayerData.setData(player, PlayerDataKey.HELMET_TIER, savedHelmetTier);
            PlayerData.setData(player, PlayerDataKey.CHESTPLATE_TIER, savedChestplateTier);
            PlayerData.setData(player, PlayerDataKey.LEGGINGS_TIER, savedLeggingsTier);
            PlayerData.setData(player, PlayerDataKey.BOOTS_TIER, savedBootsTier);
        }

        ItemStack singPickaxe = ItemHandler.getPhysicalItemFromString("pickaxe_1");
        player.getInventory().setItemStack(0, singPickaxe);
        player.setItemInMainHand(singPickaxe);
        player.setHelmet(ItemHandler.getPhysicalItemFromString("helmet_1"));
        player.setChestplate(ItemHandler.getPhysicalItemFromString("chestplate_1"));
        player.setLeggings(ItemHandler.getPhysicalItemFromString("leggings_1"));
        player.setBoots(ItemHandler.getPhysicalItemFromString("boots_1"));

        ItemHandler.updateInventoryItems(player);
        PlayerData.updateTemporaryData(player);
    }

    /** Base number of enchants offered (choose 1) by a Purification. */
    public static final int PENDING_ENCHANT_COUNT = 3;

    /**
     * @param player the player
     * @return the number of enchants a Purification offers, including +1 from the Enchant Option Pass
     */
    public static int pendingEnchantCount(Player player) {
        boolean ownsOptionPass = PlayerData.getData(player, PlayerDataKey.PASSES)
                .contains(net.minecrement.playerdata.Pass.ENCHANT_OPTION_PASS.name());
        return PENDING_ENCHANT_COUNT + (ownsOptionPass ? 1 : 0);
    }

    /** Threshold to actually perform a Purification: the player's current (spendable) SINGULARITY must reach this. */
    public static final BigDouble PURIFICATION_THRESHOLD = new BigDouble(1e85);

    /**
     * @param player the player
     * @return whether the player has enough spendable Singularity to Purify
     */
    public static boolean canPurify(Player player) {
        return PlayerData.getData(player, PlayerDataKey.SINGULARITY).gte(PURIFICATION_THRESHOLD);
    }

    /**
     * Performs a Purification: a deep reset above Singularity. Wipes everything a Singularity wipes
     * PLUS the Singularity currency and all non-permanented singularity tree upgrades, and also clears
     * challenges. Keeps level/xp/blocks/seconds, all seasonal-lifetime and lifetime counters,
     * team/abilities/traits, enchants, permanence points/upgrades and the Purification currency. Does
     * NOT keep the highest records. Permanented nodes keep only their effect (re-shown as un-bought)
     * unless the full Permanence tree is owned, in which case the Singularity is permanently broken and
     * nothing resets. Rewards: +1 Purification (×2 with the Purification Pass), +1 Permanence Point,
     * the global multiplier from the higher Purification count, and a pending enchant claim to choose
     * one from.
     *
     * @param player the player Purifying
     */
    public static void performPurification(Player player) {
        List<String> permanentedList = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.PERMANENTED_UPGRADES));
        java.util.Set<String> permanented = new java.util.HashSet<>(permanentedList);

        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);

        Map<String, Integer> savedTreeUpgrades = new HashMap<>();
        for (Map.Entry<String, Integer> entry : treeUpgrades.entrySet()) {
            if (permanented.contains(entry.getKey())) savedTreeUpgrades.put(entry.getKey(), entry.getValue());
        }

        List<String> savedGranted;
        if (hasFullPermanenceTree(player)) {
            savedGranted = new ArrayList<>();
            for (String name : PlayerData.getData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES)) {
                if (savedTreeUpgrades.containsKey(name)) savedGranted.add(name);
            }
        } else {
            savedGranted = new ArrayList<>(savedTreeUpgrades.keySet());
        }

        if (permanented.contains(TreeUpgrade.SUPERB_NODE_BINDING.name())) {
            for (Map.Entry<String, Integer> entry : treeUpgrades.entrySet()) {
                if (savedTreeUpgrades.containsKey(entry.getKey())) continue;
                try {
                    PlayerDataKey<?> currency = TreeUpgrade.valueOf(entry.getKey()).getCostCurrency();
                    if (currency == PlayerDataKey.REBIRTH || currency == PlayerDataKey.PRESTIGE
                            || currency == PlayerDataKey.ASCENSION || currency == PlayerDataKey.TRANSCENSION) {
                        savedTreeUpgrades.put(entry.getKey(), entry.getValue());
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        }

        Map<String, io.github.ad417.BreakInfinity.BigDouble> savedRunes = null;
        if (permanented.contains(TreeUpgrade.SOUL_BOUND_PACT.name()) || permanented.contains(TreeUpgrade.CHAINS_OF_INFINITY.name())) {
            savedRunes = new HashMap<>(PlayerData.getData(player, PlayerDataKey.RUNES_OWNED));
            if (!permanented.contains(TreeUpgrade.CHAINS_OF_INFINITY.name())) {
                savedRunes.entrySet().removeIf(entry -> isSecretRune(entry.getKey()));
            }
        }

        List<String> allTalismans = PlayerData.getData(player, PlayerDataKey.TALISMANS);
        List<String> savedTalismans = new ArrayList<>();
        if (permanented.contains(TreeUpgrade.ETERNAL_TALISMANS.name())) {
            savedTalismans = new ArrayList<>(allTalismans);
        } else {
            for (String talisman : allTalismans) if (ItemHandler.isSecretTalisman(talisman)) savedTalismans.add(talisman);
        }

        boolean savedUltra = permanented.contains(TreeUpgrade.ULTRA_SOUL_TRANSFER.name());
        long savedPickaxeTier = 0, savedHelmetTier = 0, savedChestplateTier = 0, savedLeggingsTier = 0, savedBootsTier = 0;
        if (savedUltra) {
            savedPickaxeTier    = PlayerData.getData(player, PlayerDataKey.PICKAXE_TIER);
            savedHelmetTier     = PlayerData.getData(player, PlayerDataKey.HELMET_TIER);
            savedChestplateTier = PlayerData.getData(player, PlayerDataKey.CHESTPLATE_TIER);
            savedLeggingsTier   = PlayerData.getData(player, PlayerDataKey.LEGGINGS_TIER);
            savedBootsTier      = PlayerData.getData(player, PlayerDataKey.BOOTS_TIER);
        }

        boolean savedAutoMine = PlayerData.getData(player, PlayerDataKey.AUTO_MINE);

        double level         = PlayerData.getData(player, PlayerDataKey.LEVEL);
        BigDouble xp         = PlayerData.getData(player, PlayerDataKey.XP);
        long blocksBroken    = PlayerData.getData(player, PlayerDataKey.BLOCKS_BROKEN);
        long secondsPlayed   = PlayerData.getData(player, PlayerDataKey.SECONDS_PLAYED);
        BigDouble slCoins        = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_COINS);
        BigDouble slXp           = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_XP);
        BigDouble slRebirth      = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH);
        BigDouble slPrestige     = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
        BigDouble slAscension    = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
        BigDouble slTranscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);
        BigDouble slSingularity  = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY);
        BigDouble slPurification = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION);
        BigDouble lifetimePurification = PlayerData.getData(player, PlayerDataKey.LIFETIME_PURIFICATION);

        String savedTeam = PlayerData.getData(player, PlayerDataKey.TEAM);
        String savedTeamTag = PlayerData.getData(player, PlayerDataKey.TEAM_TAG);
        List<String> savedOwnedAbilities = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.OWNED_ABILITIES));
        List<String> savedEquippedAbilities = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.EQUIPED_ABILITIES));
        net.minecrement.playerdata.Trait savedTrait = PlayerData.getData(player, PlayerDataKey.TRAIT);
        long savedTraitRolls = PlayerData.getData(player, PlayerDataKey.TRAIT_ROLLS);
        String savedHuntProgress = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS);
        Map<String, Long> savedActiveAbilities = new HashMap<>(PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES));
        Map<String, Long> savedCooldowns = new HashMap<>(PlayerData.getData(player, PlayerDataKey.COOLDOWNS));

        List<String> savedEnchants = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.ENCHANTS));
        List<String> savedEquippedEnchants = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.EQUIPPED_ENCHANTS));
        long permanencePoints = PlayerData.getData(player, PlayerDataKey.PERMANENCE_POINTS);
        BigDouble purificationCurrency = PlayerData.getData(player, PlayerDataKey.PURIFICATION);

        List<Integer> savedChallengeCompletions = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.CHALLENGE_COMPLETIONS));
        long savedQualityUpgradeLevel = PlayerData.getData(player, PlayerDataKey.QUALITY_UPGRADE_LEVEL);
        long savedRarityUpgradeLevel = PlayerData.getData(player, PlayerDataKey.RARITY_UPGRADE_LEVEL);
        Map<String, Double> savedBlockMastery = new HashMap<>(PlayerData.getData(player, PlayerDataKey.BLOCK_MASTERY_XP));
        Map<String, Double> savedRuneMastery = new HashMap<>(PlayerData.getData(player, PlayerDataKey.RUNE_MASTERY_XP));
        BigDouble savedTokens = PlayerData.getData(player, PlayerDataKey.TOKEN);
        long savedTokenYieldLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_YIELD_MULT_LEVEL);
        long savedTokenXpLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_XP_YIELD_LEVEL);
        long savedTokenFortuneLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_FORTUNE_LEVEL);
        long savedTokenMasteryLevel = PlayerData.getData(player, PlayerDataKey.TOKEN_MASTERY_YIELD_LEVEL);
        boolean savedHasBrokenSingularity = PlayerData.getData(player, PlayerDataKey.HAS_BROKEN_SINGULARITY);
        boolean savedHasCompletedPermanenceTree = PlayerData.getData(player, PlayerDataKey.HAS_COMPLETED_PERMANENCE_TREE);

        PlayerData.resetSeasonalData(player);

        PlayerData.setData(player, PlayerDataKey.ACTIVE_ABILITIES, savedActiveAbilities);
        PlayerData.setData(player, PlayerDataKey.COOLDOWNS, savedCooldowns);
        PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, savedTreeUpgrades);
        if (savedRunes != null) PlayerData.setData(player, PlayerDataKey.RUNES_OWNED, savedRunes);

        if (!savedTeam.isEmpty()) PlayerData.setData(player, PlayerDataKey.TEAM, savedTeam);
        if (!savedTeamTag.isEmpty()) PlayerData.setData(player, PlayerDataKey.TEAM_TAG, savedTeamTag);
        if (!savedOwnedAbilities.isEmpty()) PlayerData.setData(player, PlayerDataKey.OWNED_ABILITIES, savedOwnedAbilities);
        if (!savedEquippedAbilities.isEmpty()) PlayerData.setData(player, PlayerDataKey.EQUIPED_ABILITIES, savedEquippedAbilities);
        if (savedTrait != net.minecrement.playerdata.Trait.NONE) PlayerData.setData(player, PlayerDataKey.TRAIT, savedTrait);
        if (savedTraitRolls > 0) PlayerData.setData(player, PlayerDataKey.TRAIT_ROLLS, savedTraitRolls);
        if (!savedHuntProgress.equals("NONE")) PlayerData.setData(player, PlayerDataKey.HUNT_PROGRESS, savedHuntProgress);
        if (!savedTalismans.isEmpty()) PlayerData.setData(player, PlayerDataKey.TALISMANS, savedTalismans);

        PlayerData.setData(player, PlayerDataKey.LEVEL, level);
        PlayerData.setData(player, PlayerDataKey.XP, xp);
        PlayerData.setData(player, PlayerDataKey.BLOCKS_BROKEN, blocksBroken);
        PlayerData.setData(player, PlayerDataKey.SECONDS_PLAYED, secondsPlayed);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_COINS, slCoins);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_XP, slXp);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH, slRebirth);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE, slPrestige);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION, slAscension);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION, slTranscension);
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY, slSingularity);
        PlayerData.setData(player, PlayerDataKey.SINGULARITY_THIS_PURIFICATION, BigDouble.ZERO);

        PlayerData.setData(player, PlayerDataKey.ENCHANTS, savedEnchants);
        PlayerData.setData(player, PlayerDataKey.EQUIPPED_ENCHANTS, savedEquippedEnchants);
        PlayerData.setData(player, PlayerDataKey.PERMANENTED_UPGRADES, permanentedList);
        PlayerData.setData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES, savedGranted);
        PlayerData.setData(player, PlayerDataKey.CHALLENGE_COMPLETIONS, savedChallengeCompletions);
        PlayerData.setData(player, PlayerDataKey.HAS_BROKEN_SINGULARITY, savedHasBrokenSingularity);
        PlayerData.setData(player, PlayerDataKey.HAS_COMPLETED_PERMANENCE_TREE, savedHasCompletedPermanenceTree);

        PlayerData.setData(player, PlayerDataKey.QUALITY_UPGRADE_LEVEL, savedQualityUpgradeLevel);
        PlayerData.setData(player, PlayerDataKey.RARITY_UPGRADE_LEVEL, savedRarityUpgradeLevel);

        PlayerData.setData(player, PlayerDataKey.BLOCK_MASTERY_XP, savedBlockMastery);
        PlayerData.setData(player, PlayerDataKey.RUNE_MASTERY_XP, savedRuneMastery);
        PlayerData.setData(player, PlayerDataKey.TOKEN, savedTokens);
        PlayerData.setData(player, PlayerDataKey.TOKEN_YIELD_MULT_LEVEL, savedTokenYieldLevel);
        PlayerData.setData(player, PlayerDataKey.TOKEN_XP_YIELD_LEVEL, savedTokenXpLevel);
        PlayerData.setData(player, PlayerDataKey.TOKEN_FORTUNE_LEVEL, savedTokenFortuneLevel);
        PlayerData.setData(player, PlayerDataKey.TOKEN_MASTERY_YIELD_LEVEL, savedTokenMasteryLevel);

        int purificationGain = PlayerData.getData(player, PlayerDataKey.PASSES)
                .contains(net.minecrement.playerdata.Pass.PURIFICATION_PASS.name()) ? 2 : 1;
        PlayerData.setData(player, PlayerDataKey.PURIFICATION, purificationCurrency.add(purificationGain));
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION, slPurification.add(purificationGain));
        PlayerData.setData(player, PlayerDataKey.LIFETIME_PURIFICATION, lifetimePurification.add(purificationGain));
        PlayerData.setData(player, PlayerDataKey.PERMANENCE_POINTS, permanencePoints + 1);

        List<String> rolledEnchants = new ArrayList<>();
        for (int i = 0; i < pendingEnchantCount(player); i++) rolledEnchants.add(EnchantHandler.roll(player).encode());
        PlayerData.setData(player, PlayerDataKey.PENDING_PURIFY_ENCHANTS, rolledEnchants);
        PlayerData.setData(player, PlayerDataKey.PURIFY_REROLL_COST, 25L);

        if (savedAutoMine) PlayerData.setData(player, PlayerDataKey.AUTO_MINE, true);

        PlayerData.resetGear(player);
        if (savedUltra) {
            PlayerData.setData(player, PlayerDataKey.PICKAXE_TIER, savedPickaxeTier);
            PlayerData.setData(player, PlayerDataKey.HELMET_TIER, savedHelmetTier);
            PlayerData.setData(player, PlayerDataKey.CHESTPLATE_TIER, savedChestplateTier);
            PlayerData.setData(player, PlayerDataKey.LEGGINGS_TIER, savedLeggingsTier);
            PlayerData.setData(player, PlayerDataKey.BOOTS_TIER, savedBootsTier);
        }

        ItemStack purifyPickaxe = ItemHandler.getPhysicalItemFromString("pickaxe_1");
        player.getInventory().setItemStack(0, purifyPickaxe);
        player.setItemInMainHand(purifyPickaxe);
        player.setHelmet(ItemHandler.getPhysicalItemFromString("helmet_1"));
        player.setChestplate(ItemHandler.getPhysicalItemFromString("chestplate_1"));
        player.setLeggings(ItemHandler.getPhysicalItemFromString("leggings_1"));
        player.setBoots(ItemHandler.getPhysicalItemFromString("boots_1"));

        ItemHandler.updateInventoryItems(player);
        PlayerData.updateTemporaryData(player);
    }

    /** Cave 4 region id to the {@code UNLOCK_CAVE_4_MINES} level that unlocks it, in unlock order. */
    public static final Map<String, Integer> CAVE4_REGION_UNLOCK_LEVEL = Map.of(
            "fractured_stone", 1,
            "void_crystal",    2,
            "chronosteel",     3,
            "astralite",       4,
            "quantum",         5,
            "entropy",         6,
            "frost",           7,
            "dark_matter",     8
    );

    private static final java.util.Set<TreeUpgrade> BREAK_SINGULARITY_UPGRADES = java.util.Set.of(
            TreeUpgrade.IMPROVED_SINGULARITY_FORMULA,
            TreeUpgrade.COMPOUNDING_FORTUNE,
            TreeUpgrade.COMPOUNDING_MINING_SPEED,
            TreeUpgrade.COMPOUNDING_RESET_MULTIPLIER,
            TreeUpgrade.UNLOCK_CAVE_4_MINES
    );

    /**
     * Whether the player has "broken the Singularity" — owns (not merely permanence-granted) every
     * non-Break-Singularity node in the Singularity tree. A full Permanence tree counts as broken
     * automatically, since every node is then permanented and survives Purification.
     *
     * @param player the player
     * @return {@code true} if the Singularity tree is fully owned (or the Permanence tree is complete)
     */
    public static boolean hasFullSingularityTree(Player player) {
        if (hasFullPermanenceTree(player)) return true;
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        java.util.Set<String> granted = new java.util.HashSet<>(PlayerData.getData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES));
        for (TreeUpgrade upgrade : TreeUpgrade.values()) {
            if (upgrade.isTeamUpgrade()) continue;
            if (BREAK_SINGULARITY_UPGRADES.contains(upgrade)) continue;
            if (upgrade.getCostCurrency() != PlayerDataKey.SINGULARITY) continue;
            if (!treeUpgrades.containsKey(upgrade.name()) || granted.contains(upgrade.name())) return false;
        }
        return true;
    }

    /**
     * Whether the player has permanented every permanence-able Singularity node (the same set the
     * Singularity tree is built from — team upgrades and the Break-Singularity nodes are excluded).
     * Completing this auto-breaks the Singularity via {@link #hasFullSingularityTree}.
     *
     * @param player the player
     * @return {@code true} if every permanence-able Singularity node is permanented
     */
    public static boolean hasFullPermanenceTree(Player player) {
        java.util.Set<String> permanented = new java.util.HashSet<>(PlayerData.getData(player, PlayerDataKey.PERMANENTED_UPGRADES));
        for (TreeUpgrade upgrade : TreeUpgrade.values()) {
            if (upgrade.isTeamUpgrade()) continue;
            if (BREAK_SINGULARITY_UPGRADES.contains(upgrade)) continue;
            if (upgrade.getCostCurrency() != PlayerDataKey.SINGULARITY) continue;
            if (!permanented.contains(upgrade.name())) return false;
        }
        return true;
    }

    /**
     * @param runeId the owned-rune id (possibly prefixed with its rarity)
     * @return whether that rune is a secret rune
     */
    private static boolean isSecretRune(String runeId) {
        String openableId = runeId.contains(":") ? runeId.substring(runeId.indexOf(':') + 1) : runeId;
        OpenableRune openable = RuneHandler.getOpenableRune(openableId);
        if (openable == null) return false;
        for (Rune rune : openable.possibleRunes()) {
            if (rune.id().equals(runeId)) return rune.isSecret();
        }
        return false;
    }
}
