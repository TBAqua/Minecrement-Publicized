package net.minecrement.enchants;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.playerdata.Pass;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minestom.server.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Owns all enchant logic: rolling new enchants, owned/equipped storage, equip/unequip/delete,
 * and aggregating the stat multipliers from a player's equipped enchants.
 */
public final class EnchantHandler {

    public static final int BASE_SLOTS = 3;

    private EnchantHandler() {}


    /** Rolls a fresh random enchant for the player (uniform type, rarity-rolled level, quality from Quality Multi). */
    public static Enchant roll(Player player) {
        EnchantType type = EnchantType.values()[ThreadLocalRandom.current().nextInt(EnchantType.values().length)];
        int level = rollLevel(player);
        double quality = 1.0 + PlayerData.getData(player, PlayerDataKey.QUALITY_MULTI);
        return Enchant.create(type, level, quality);
    }

    /**
     * Exclusive upper bounds of the level bands on the 0-100 roll.
     * Base odds: [0,75) L1 (75%), [75,95) L2 (20%), [95,99) L3 (4%), [99,99.9) L4 (0.9%), [99.9,100] L5 (0.1%).
     */
    public static final double[] LEVEL_UPPER_BOUNDS = {75.0, 95.0, 99.0, 99.9, 100.0};

    /**
     * Rolls a level 1-5 from a 0-100 roll, with Minimum Rarity added to the roll first (capped at 100).
     */
    public static int rollLevel(Player player) {
        double minimumRarity = PlayerData.getData(player, PlayerDataKey.MINIMUM_RARITY);
        double roll = ThreadLocalRandom.current().nextDouble(100.0) + minimumRarity;
        if (roll > 100.0) roll = 100.0;
        for (int i = 0; i < LEVEL_UPPER_BOUNDS.length - 1; i++) {
            if (roll < LEVEL_UPPER_BOUNDS[i]) return i + 1;
        }
        return 5;
    }

    /** Probability (0-1) of rolling each level for {@code player}, factoring in their Minimum Rarity bonus. */
    public static double[] levelChances(Player player) {
        return levelChances(PlayerData.getData(player, PlayerDataKey.MINIMUM_RARITY));
    }

    /**
     * Probability (0-1) of rolling each level 1-5 given a Minimum Rarity bonus. The roll is uniform on [0,100)
     * shifted up by {@code minimumRarity} and capped at 100, so the bonus shaves the bottom off the lowest band
     * and piles the overflow (everything that would exceed 100) onto the top level.
     */
    public static double[] levelChances(double minimumRarity) {
        double m = Math.max(0.0, Math.min(100.0, minimumRarity));
        double[] chances = new double[LEVEL_UPPER_BOUNDS.length];
        double bandLow = 0.0;
        for (int i = 0; i < LEVEL_UPPER_BOUNDS.length; i++) {
            double bandHigh = LEVEL_UPPER_BOUNDS[i];
            double overlap = Math.max(0.0, Math.min(bandHigh, 100.0) - Math.max(bandLow, m));
            chances[i] = overlap / 100.0;
            bandLow = bandHigh;
        }
        chances[chances.length - 1] += m / 100.0;
        return chances;
    }


    /**
     * @param player the player
     * @return the player's owned enchants (skipping any that fail to decode)
     */
    public static List<Enchant> getOwned(Player player) {
        List<String> encoded = PlayerData.getData(player, PlayerDataKey.ENCHANTS);
        List<Enchant> owned = new ArrayList<>(encoded.size());
        for (String s : encoded) {
            Enchant enchant = Enchant.decode(s);
            if (enchant != null) owned.add(enchant);
        }
        return owned;
    }

    /**
     * @param player the player
     * @return the ids of the player's equipped enchants
     */
    public static List<String> getEquippedIds(Player player) {
        return new ArrayList<>(PlayerData.getData(player, PlayerDataKey.EQUIPPED_ENCHANTS));
    }

    /**
     * @param player the player
     * @return the player's equipped enchants
     */
    public static List<Enchant> getEquipped(Player player) {
        List<String> equippedIds = getEquippedIds(player);
        List<Enchant> result = new ArrayList<>();
        for (Enchant enchant : getOwned(player)) {
            if (equippedIds.contains(enchant.id())) result.add(enchant);
        }
        return result;
    }

    /**
     * @param player    the player
     * @param enchantId the enchant id
     * @return whether that enchant is equipped
     */
    public static boolean isEquipped(Player player, String enchantId) {
        return getEquippedIds(player).contains(enchantId);
    }

    /**
     * @param player the player
     * @return the number of enchant slots (base plus the Enchant Slot Pass bonus)
     */
    public static int getMaxSlots(Player player) {
        List<String> passes = PlayerData.getData(player, PlayerDataKey.PASSES);
        return BASE_SLOTS + (passes.contains(Pass.ENCHANT_SLOT_PASS.name()) ? 1 : 0);
    }

    /**
     * Adds an enchant to a player's owned list.
     *
     * @param player  the player
     * @param enchant the enchant to add
     */
    public static void add(Player player, Enchant enchant) {
        List<String> owned = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.ENCHANTS));
        owned.add(enchant.encode());
        PlayerData.setData(player, PlayerDataKey.ENCHANTS, owned);
    }

    /** Removes an owned enchant (also unequipping it). */
    public static void delete(Player player, String enchantId) {
        List<String> owned = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.ENCHANTS));
        owned.removeIf(s -> {
            Enchant e = Enchant.decode(s);
            return e != null && e.id().equals(enchantId);
        });
        PlayerData.setData(player, PlayerDataKey.ENCHANTS, owned);

        List<String> equipped = getEquippedIds(player);
        if (equipped.remove(enchantId)) {
            PlayerData.setData(player, PlayerDataKey.EQUIPPED_ENCHANTS, equipped);
        }
    }

    /** @return true if equipped, false if it couldn't be (no free slot or already equipped). */
    public static boolean equip(Player player, String enchantId) {
        List<String> equipped = getEquippedIds(player);
        if (equipped.contains(enchantId)) return false;
        if (equipped.size() >= getMaxSlots(player)) return false;
        equipped.add(enchantId);
        PlayerData.setData(player, PlayerDataKey.EQUIPPED_ENCHANTS, equipped);
        return true;
    }

    /**
     * Unequips an enchant if it is equipped.
     *
     * @param player    the player
     * @param enchantId the enchant id
     */
    public static void unequip(Player player, String enchantId) {
        List<String> equipped = getEquippedIds(player);
        if (equipped.remove(enchantId)) {
            PlayerData.setData(player, PlayerDataKey.EQUIPPED_ENCHANTS, equipped);
        }
    }


    /** Combined multiplier that the player's equipped enchants apply to {@code stat} (compounding). */
    public static BigDouble getStatMultiplier(Player player, PlayerDataKey<?> stat) {
        BigDouble multiplier = BigDouble.ONE;
        for (Enchant enchant : getEquipped(player)) {
            multiplier = multiplier.times(enchant.multiplierFor(stat));
        }
        return multiplier;
    }
}
