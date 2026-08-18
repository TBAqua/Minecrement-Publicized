package net.minecrement.playerdata;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.challenges.ChallengeHandler;
import net.minecrement.items.ItemStatKey;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.item.ItemStack;
import net.minecrement.items.ItemHandler;
import net.minecrement.items.ItemStat;
import net.minecrement.multiplier.Multiplier;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store for every player's live data, keyed by UUID then by {@link PlayerDataDuration} and
 * {@link PlayerDataKey}. Besides plain get/set access it owns the derivation of "temporary" stats —
 * the per-tick recompute that folds gear, talismans, multipliers, abilities and traits into the
 * final Fortune, Mining Speed, rune stats and so on that the rest of the game reads.
 */
public final class PlayerData {

    private static final Map<UUID, ConcurrentHashMap<PlayerDataDuration, ConcurrentHashMap<PlayerDataKey<?>, Object>>> playerData
            = new ConcurrentHashMap<>();

    /** Pickaxe levels at which the player unlocks an additional ability slot. */
    public static final double[] ABILITY_SLOT_LEVEL_THRESHOLDS = {1e3, 1e6, 1e12, 1e21, 1e33};

    /** Upper bound for the WALK_SPEED stat (base 100); caps the movement-speed attribute at 0.4. */
    public static final long MAX_WALK_SPEED = 400L;

    private PlayerData() {
    }

    /**
     * Drops all cached data for a player, typically on disconnect.
     *
     * @param player the player to evict
     */
    public static void unloadData(Player player) {
        playerData.remove(player.getUuid());
    }

    /**
     * Stores a value under a key for a player. The value's type is validated against the key's
     * declared class when both are known.
     *
     * @param player the owning player
     * @param key    the data key
     * @param value  the value to store
     * @param <T>    the value type
     * @throws IllegalArgumentException if the value does not match the key's declared type
     */
    public static <T> void setData(Player player, PlayerDataKey<T> key, T value) {

        if (value != null && key.getClazz() != null && !key.getClazz().isInstance(value)) {
            throw new IllegalArgumentException(
                    "Invalid type for key " + key + ": expected " + key.getClazz().getSimpleName()
            );
        }

        playerData
                .computeIfAbsent(player.getUuid(), t -> new ConcurrentHashMap<>())
                .computeIfAbsent(key.getDuration(), u -> new ConcurrentHashMap<>())
                .put(key, value);
    }

    /**
     * Reads a value for a player, returning the key's base default when nothing is stored.
     *
     * @param player the owning player
     * @param key    the data key
     * @param <T>    the value type
     * @return the stored value, or the key's base default if absent
     */
    @SuppressWarnings("unchecked")
    public static <T> T getData(Player player, PlayerDataKey<T> key) {

        ConcurrentHashMap<PlayerDataDuration, ConcurrentHashMap<PlayerDataKey<?>, Object>> dataDurationMap =
                playerData.get(player.getUuid());

        if (dataDurationMap == null) {
            return key.cast(key.getBase());
        }

        ConcurrentHashMap<PlayerDataKey<?>, Object> userMap = dataDurationMap.get(key.getDuration());
        if (userMap == null) {
            return key.cast(key.getBase());
        }

        Object value = userMap.get(key);
        if (value == null) {
            return key.cast(key.getBase());
        }

        return key.cast(value);
    }

    private static final BigDouble SANITIZE_CAP = new BigDouble(1.89, 308);

    /**
     * Repairs any stat that has become Infinity or NaN (e.g. from a past overflow), clamping it to a
     * large finite value so it stops poisoning every calculation that reads it. BigDouble stats are set
     * to 1.89e308; primitive double/float stats (which cannot hold 1.89e308) are set to their MAX_VALUE.
     * Called on join.
     *
     * @param player the player whose stats are checked
     * @return the number of stats that were repaired
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int sanitizeInfiniteStats(Player player) {
        int fixed = 0;
        for (PlayerDataKey key : PlayerDataKey.values()) {
            if (key.getClazz() == null) continue;
            Object value = getData(player, key);
            if (value instanceof BigDouble bd) {
                if (BigDouble.isInfinite(bd) || BigDouble.isNaN(bd)) {
                    setData(player, key, SANITIZE_CAP);
                    fixed++;
                }
            } else if (value instanceof Double d) {
                if (Double.isInfinite(d) || Double.isNaN(d)) {
                    setData(player, key, Double.MAX_VALUE);
                    fixed++;
                }
            } else if (value instanceof Float f) {
                if (Float.isInfinite(f) || Float.isNaN(f)) {
                    setData(player, key, Float.MAX_VALUE);
                    fixed++;
                }
            }
        }
        if (fixed > 0) {
            System.out.println("[StatSanitizer] Repaired " + fixed + " infinite/NaN stat(s) for " + player.getUsername());
        }
        return fixed;
    }

    /**
     * Recomputes every derived ("temporary") stat for a player and writes the results back. Starting
     * from base defaults it accumulates gear and talisman stats (honouring the relevant Singularity
     * Challenge reward strengths and skips), combines additive, multiplicative and global multipliers,
     * applies ability and trait bonuses, clamps walk speed to {@link #MAX_WALK_SPEED}, caps Talisman
     * Luck at 100 while a challenge is active, derives ability slots and enchant-roll bonuses, and
     * finally pushes the movement-speed attribute onto the player.
     *
     * @param player the player whose stats are recalculated
     */
    public static void updateTemporaryData(Player player) {
        ConcurrentHashMap<PlayerDataKey<?>, Object> resultMap = new ConcurrentHashMap<>();
        ConcurrentHashMap<PlayerDataKey<?>, Double> multipliersMap = new ConcurrentHashMap<>();

        resultMap.put(PlayerDataKey.FORTUNE, BigDouble.ONE);
        resultMap.put(PlayerDataKey.PICKAXE_POWER, 0L);
        resultMap.put(PlayerDataKey.XP_YIELD, BigDouble.ONE);
        resultMap.put(PlayerDataKey.MINING_SPEED, BigDouble.ZERO);
        resultMap.put(PlayerDataKey.WALK_SPEED, 100L);
        resultMap.put(PlayerDataKey.TALISMAN_LUCK, BigDouble.ONE);
        resultMap.put(PlayerDataKey.RUNE_LUCK, BigDouble.ONE);
        resultMap.put(PlayerDataKey.RUNE_SPEED, 1D);
        resultMap.put(PlayerDataKey.RUNE_BULK, BigDouble.ONE);
        resultMap.put(PlayerDataKey.RUNE_CLONE, 1D);

        for (PlayerDataKey<?> key : resultMap.keySet()) {
            multipliersMap.put(key, 1D);
        }

        List<ItemStack> equipment = List.of(
                player.getItemInMainHand(), player.getHelmet(),
                player.getChestplate(), player.getLeggings(), player.getBoots()
        );
        long[] gearTiers = {
                getData(player, PlayerDataKey.PICKAXE_TIER),
                getData(player, PlayerDataKey.HELMET_TIER),
                getData(player, PlayerDataKey.CHESTPLATE_TIER),
                getData(player, PlayerDataKey.LEGGINGS_TIER),
                getData(player, PlayerDataKey.BOOTS_TIER)
        };
        double gearRate = ChallengeHandler.gearTierRate(player);
        for (int i = 0; i < equipment.size(); i++) {
            double gearFactor = gearRate == 1.0 ? 1.0 : Math.pow(gearRate, gearTiers[i]);
            accumulateStats(ItemHandler.getItemDataFromItemStack(equipment.get(i)), gearFactor, resultMap, multipliersMap);
        }

        if (!ChallengeHandler.modifierActive(player, 2)) {
            double talismanFactor = ChallengeHandler.talismanStrength(player);
            List<String> talismanIds = getData(player, PlayerDataKey.TALISMANS);
            if (talismanIds != null) {
                for (String id : talismanIds) {
                    accumulateStats(ItemHandler.getItemDataFromString(id), talismanFactor, resultMap, multipliersMap);
                }
            }
        }

        BigDouble fortune = ((BigDouble) resultMap.get(PlayerDataKey.FORTUNE)).times(multipliersMap.get(PlayerDataKey.FORTUNE)).times(Multiplier.getFortuneMultiplier(player));
        BigDouble miningSpeed = ((BigDouble) resultMap.get(PlayerDataKey.MINING_SPEED)).times(multipliersMap.get(PlayerDataKey.MINING_SPEED)).times(Multiplier.getMiningSpeedMultiplier(player));
        long pickaxePower = (long) (((Long) resultMap.get(PlayerDataKey.PICKAXE_POWER)) * multipliersMap.get(PlayerDataKey.PICKAXE_POWER) * Multiplier.getPickaxePowerMultiplier(player));
        BigDouble xpYield = ((BigDouble) resultMap.get(PlayerDataKey.XP_YIELD)).times(multipliersMap.get(PlayerDataKey.XP_YIELD)).times(Multiplier.getXPYieldMultiplier(player));
        long walkSpeed = (long) (((Long) resultMap.get(PlayerDataKey.WALK_SPEED)) * multipliersMap.get(PlayerDataKey.WALK_SPEED) * Multiplier.getWalkSpeedMultiplier(player));
        walkSpeed = Math.min(walkSpeed, MAX_WALK_SPEED);
        BigDouble talismanLuck = ((BigDouble) resultMap.get(PlayerDataKey.TALISMAN_LUCK)).times(multipliersMap.get(PlayerDataKey.TALISMAN_LUCK)).times(Multiplier.getTalismanLuckMultiplier(player));
        BigDouble runeLuck = ((BigDouble) resultMap.get(PlayerDataKey.RUNE_LUCK)).times(multipliersMap.get(PlayerDataKey.RUNE_LUCK)).times(Multiplier.getRuneLuckMultiplier(player));
        double runeSpeed = ((Double) resultMap.get(PlayerDataKey.RUNE_SPEED)) * multipliersMap.get(PlayerDataKey.RUNE_SPEED) * Multiplier.getRuneSpeedMultiplier(player);
        BigDouble runeBulk = ((BigDouble) resultMap.get(PlayerDataKey.RUNE_BULK)).times(multipliersMap.get(PlayerDataKey.RUNE_BULK)).times(Multiplier.getRuneBulkMultiplier(player));
        double runeClone = ((Double) resultMap.get(PlayerDataKey.RUNE_CLONE)) * multipliersMap.get(PlayerDataKey.RUNE_CLONE) * Multiplier.getRuneCloneMultiplier(player);

        int abilitySlots = 0;

        double abilitySlotLevel = getData(player, PlayerDataKey.LEVEL);
        for (double threshold : ABILITY_SLOT_LEVEL_THRESHOLDS) {
            if (abilitySlotLevel >= threshold) abilitySlots += 1;
        }

        if (getOwnedPasses(player).contains(Pass.PICKAXE_POWER_PASS)) {
            pickaxePower += 1;
        }

        if (getOwnedPasses(player).contains(Pass.ABILITY_SLOT_PASS)) {
            abilitySlots += 1;
        }

        Map<String, Long> activeAbilities = getData(player, PlayerDataKey.ACTIVE_ABILITIES);
        if (activeAbilities.containsKey("fortune")) {
            long stacks = getData(player, PlayerDataKey.FORTUNE_ABILITY_STACKS);

            if (stacks > 0) {
                fortune = fortune.times(new BigDouble(1.05).pow(stacks));
            }
        }

        if (activeAbilities.containsKey("xp")) {
            long stacks = getData(player, PlayerDataKey.XP_ABILITY_STACKS);

            if (stacks > 0) {
                xpYield = xpYield.times(new BigDouble(1.05).pow(stacks));
            }
        }

        if (activeAbilities.containsKey("rune_bulk")) {
            runeBulk = runeBulk.times(5);
        }

        if (activeAbilities.containsKey("rune_luck")) {
            runeLuck = runeLuck.times(5);
        }

        if (activeAbilities.containsKey("mining_speed")) {
            miningSpeed = miningSpeed.times(5);
        }

        if (activeAbilities.containsKey("ultra_speed")) {
            miningSpeed = miningSpeed.pow(1.1);
        }

        Trait trait = getData(player, PlayerDataKey.TRAIT);
        if (trait != Trait.NONE) {
            if (trait.getFortuneExponent() != 1.0) {
                fortune = fortune.pow(trait.getFortuneExponent());
            } else if (trait.getFortuneMultiplier() != 1.0) {
                fortune = fortune.times(trait.getFortuneMultiplier());
            }
            xpYield = xpYield.times(trait.getXpYieldMultiplier());
            runeLuck = runeLuck.times(trait.getRuneLuckMultiplier());
            runeBulk = runeBulk.times(trait.getRuneBulkMultiplier());
            runeClone += trait.getRuneCloneAdd();
            talismanLuck = talismanLuck.add(trait.getTalismanLuckAdd());
        }

        setData(player, PlayerDataKey.FORTUNE, fortune);
        setData(player, PlayerDataKey.MINING_SPEED, miningSpeed);
        setData(player, PlayerDataKey.PICKAXE_POWER, pickaxePower);
        setData(player, PlayerDataKey.XP_YIELD, xpYield);
        setData(player, PlayerDataKey.WALK_SPEED, walkSpeed);
        if (ChallengeHandler.anyActive(player) && talismanLuck.gt(100)) talismanLuck = new BigDouble(100);
        setData(player, PlayerDataKey.TALISMAN_LUCK, talismanLuck);
        setData(player, PlayerDataKey.RUNE_LUCK, runeLuck);
        setData(player, PlayerDataKey.RUNE_SPEED, runeSpeed);
        setData(player, PlayerDataKey.RUNE_BULK, runeBulk);
        setData(player, PlayerDataKey.RUNE_CLONE, runeClone);

        setData(player, PlayerDataKey.ABILITY_SLOTS, abilitySlots);

        long qualityLevel = getData(player, PlayerDataKey.QUALITY_UPGRADE_LEVEL);
        long rarityLevel = getData(player, PlayerDataKey.RARITY_UPGRADE_LEVEL);
        setData(player, PlayerDataKey.QUALITY_MULTI, (double) qualityLevel);
        setData(player, PlayerDataKey.MINIMUM_RARITY, rarityLevel * 0.1);

        setData(player, PlayerDataKey.MASTERY_XP_YIELD, Multiplier.getMasteryXpYieldMultiplier(player));
        setData(player, PlayerDataKey.TOKEN_YIELD, Multiplier.getTokenYieldMultiplier(player));

        player.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(walkSpeed / 1000.0);
    }

    /**
     * Folds one stat source (a piece of gear or a talisman) into the running result and multiplier
     * maps. Additive stats are summed, "multiply" stats compound the multiplier and "power" stats
     * raise it to an exponent. Each value is first scaled by the given challenge-reward strength,
     * except for Walk Speed and Pickaxe Power which never take the gear-tier strength.
     *
     * @param stats          the stats provided by the source, or {@code null} for none
     * @param strengthFactor the challenge-reward strength to scale values by
     * @param resultMap      the additive/base accumulator
     * @param multipliersMap the multiplicative accumulator
     */
    private static void accumulateStats(List<ItemStat> stats, double strengthFactor,
                                        Map<PlayerDataKey<?>, Object> resultMap,
                                        Map<PlayerDataKey<?>, Double> multipliersMap) {
        if (stats == null) return;
        for (ItemStat stat : stats) {
            if (stat.statKey().equals(ItemStatKey.TALISMAN_DROP_CHANCE) || stat.statKey().equals(ItemStatKey.ID)) continue;
            PlayerDataKey<?> key = stat.statKey().getKey();
            Object value = stat.value();
            String modifier = stat.modifier().name();

            double effectiveStrength = (key == PlayerDataKey.WALK_SPEED || key == PlayerDataKey.PICKAXE_POWER) ? 1.0 : strengthFactor;

            if ("multiply".equalsIgnoreCase(modifier)) {
                double v = ChallengeHandler.applyStrength(((Number) value).doubleValue(), modifier, effectiveStrength);
                multipliersMap.put(key, multipliersMap.getOrDefault(key, 1D) * v);
            } else if ("power".equalsIgnoreCase(modifier)) {
                double current = multipliersMap.getOrDefault(key, 1D);
                multipliersMap.put(key, Math.pow(current, ((Number) value).doubleValue()));
            } else {
                Object merged = value;
                if (effectiveStrength != 1.0 && value instanceof Number n) {
                    merged = ChallengeHandler.applyStrength(n.doubleValue(), modifier, effectiveStrength);
                }
                resultMap.put(key, merge(resultMap.get(key), merged));
            }
        }
    }

    /**
     * Diagnostic helper for /statsbreakdown: how Gear and Talismans contribute to one stat's base
     * (before any {@link Multiplier} factors). Mirrors {@link #accumulateStats} — including the SC2
     * "no talismans" skip, the SC2/SC3 reward strengths and the walk-speed/pickaxe-power gear-rate
     * exclusion.
     *
     * @param player the player to inspect
     * @param key    the stat to break down
     * @return {@code {gearAdditive, gearMultiplicative, talismanAdditive, talismanMultiplicative}}
     */
    public static double[] getBaseBreakdown(Player player, PlayerDataKey<?> key) {
        double gearAdd = 0, gearMult = 1.0, talisAdd = 0, talisMult = 1.0;

        List<ItemStack> equipment = List.of(
                player.getItemInMainHand(), player.getHelmet(),
                player.getChestplate(), player.getLeggings(), player.getBoots()
        );
        long[] gearTiers = {
                getData(player, PlayerDataKey.PICKAXE_TIER),
                getData(player, PlayerDataKey.HELMET_TIER),
                getData(player, PlayerDataKey.CHESTPLATE_TIER),
                getData(player, PlayerDataKey.LEGGINGS_TIER),
                getData(player, PlayerDataKey.BOOTS_TIER)
        };
        double gearRate = ChallengeHandler.gearTierRate(player);
        for (int i = 0; i < equipment.size(); i++) {
            double gearFactor = gearRate == 1.0 ? 1.0 : Math.pow(gearRate, gearTiers[i]);
            double[] r = accumulateForKey(ItemHandler.getItemDataFromItemStack(equipment.get(i)), gearFactor, key);
            gearAdd += r[0];
            gearMult *= r[1];
        }

        if (!ChallengeHandler.modifierActive(player, 2)) {
            double talismanFactor = ChallengeHandler.talismanStrength(player);
            List<String> talismanIds = getData(player, PlayerDataKey.TALISMANS);
            if (talismanIds != null) {
                for (String id : talismanIds) {
                    double[] r = accumulateForKey(ItemHandler.getItemDataFromString(id), talismanFactor, key);
                    talisAdd += r[0];
                    talisMult *= r[1];
                }
            }
        }

        return new double[]{gearAdd, gearMult, talisAdd, talisMult};
    }

    /**
     * Sums one source's contribution to a single stat key.
     *
     * @param stats          the source's stats, or {@code null} for none
     * @param strengthFactor the challenge-reward strength to scale values by
     * @param key            the stat key to isolate
     * @return {@code {additive, multiplicative}} for that key
     */
    private static double[] accumulateForKey(List<ItemStat> stats, double strengthFactor, PlayerDataKey<?> key) {
        double add = 0, mult = 1.0;
        if (stats == null) return new double[]{0, 1.0};
        double eff = (key == PlayerDataKey.WALK_SPEED || key == PlayerDataKey.PICKAXE_POWER) ? 1.0 : strengthFactor;
        for (ItemStat stat : stats) {
            if (stat.statKey().equals(ItemStatKey.TALISMAN_DROP_CHANCE) || stat.statKey().equals(ItemStatKey.ID)) continue;
            if (stat.statKey().getKey() != key) continue;
            Object value = stat.value();
            if (!(value instanceof Number n)) continue;
            String modifier = stat.modifier().name();
            if ("multiply".equalsIgnoreCase(modifier)) {
                mult *= ChallengeHandler.applyStrength(n.doubleValue(), modifier, eff);
            } else if ("power".equalsIgnoreCase(modifier)) {
                mult = Math.pow(mult, n.doubleValue());
            } else {
                add += ChallengeHandler.applyStrength(n.doubleValue(), modifier, eff);
            }
        }
        return new double[]{add, mult};
    }

    /**
     * Combines an existing accumulated value with a new one according to the existing value's type:
     * numbers are added, booleans are toggled on a positive value and lists are appended to. Returns
     * the new value when there is nothing to merge into.
     *
     * @param base  the current accumulated value, or {@code null}
     * @param value the value to merge in
     * @return the merged result
     */
    private static Object merge(Object base, Object value) {
        if (base == null) return value;

        if (base instanceof BigDouble b && value instanceof Number v) {
            return b.add(v.doubleValue());
        }

        if (base instanceof Double b && value instanceof Number v) {
            return b + v.doubleValue();
        }

        if (base instanceof Integer b && value instanceof Number v) {
            return b + v.intValue();
        }

        if (base instanceof Long b && value instanceof Number v) {
            return b + v.longValue();
        }

        if (base instanceof Float b && value instanceof Number v) {
            return b + v.floatValue();
        }

        if (base instanceof Boolean b && value instanceof Number v) {
            return (v.doubleValue() > 0) != b;
        }

        if (base instanceof List<?> list) {
            List<Object> newList = new ArrayList<>(list);
            newList.add(value);
            return newList;
        }

        return base;
    }

    /**
     * Returns the raw key/value map backing a player for a given duration bucket.
     *
     * @param player   the owning player
     * @param duration the duration bucket
     * @return the map, or {@code null} if nothing has been stored for that player/duration
     */
    public static ConcurrentHashMap<PlayerDataKey<?>, Object> getMap(Player player, PlayerDataDuration duration) {
        ConcurrentHashMap<PlayerDataDuration, ConcurrentHashMap<PlayerDataKey<?>, Object>> durationMap = playerData.get(player.getUuid());
        if (durationMap == null) return null;
        return durationMap.get(duration);
    }

    /**
     * Resets all gear tiers on rebirth/reset. SC3 (Tier 1 Only) and the "restart at tier 1" setting
     * force every piece back to tier 1; otherwise the kept tier is decided by the player's Soul
     * Transfer tree upgrades (Ultra keeps everything, Super/Advanced/Moderate keep 100/90/80, and the
     * Keep Tier upgrades keep 75/50), defaulting to tier 1.
     *
     * @param player the player whose gear is reset
     */
    public static void resetGear(Player player) {

        if (ChallengeHandler.modifierActive(player, 3)) {
            PlayerData.setData(player, PlayerDataKey.PICKAXE_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.HELMET_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.CHESTPLATE_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.LEGGINGS_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.BOOTS_TIER, 1L);
            return;
        }

        boolean tier1Setting = getData(player, PlayerDataKey.RESTART_AT_TIER_1_GEAR);

        if (tier1Setting) {
            PlayerData.setData(player, PlayerDataKey.PICKAXE_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.HELMET_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.CHESTPLATE_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.LEGGINGS_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.BOOTS_TIER, 1L);
            return;
        }

        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        if (treeUpgrades.containsKey(TreeUpgrade.ULTRA_SOUL_TRANSFER.name())) {
            return;
        }
        long tier;
        if (treeUpgrades.containsKey(TreeUpgrade.SUPER_SOUL_TRANSFER.name())) {
            tier = 100L;
        } else if (treeUpgrades.containsKey(TreeUpgrade.ADVANCED_SOUL_TRANSFER.name())) {
            tier = 90L;
        } else if (treeUpgrades.containsKey(TreeUpgrade.MODERATE_SOUL_TRANSFER.name())) {
            tier = 80L;
        } else if (treeUpgrades.containsKey(TreeUpgrade.KEEP_TIER_75.name())) {
            tier = 75L;
        } else if (treeUpgrades.containsKey(TreeUpgrade.KEEP_TIER_50.name())) {
            tier = 50L;
        } else {
            tier = 1L;
        }
        PlayerData.setData(player, PlayerDataKey.PICKAXE_TIER, tier);
        PlayerData.setData(player, PlayerDataKey.HELMET_TIER, tier);
        PlayerData.setData(player, PlayerDataKey.CHESTPLATE_TIER, tier);
        PlayerData.setData(player, PlayerDataKey.LEGGINGS_TIER, tier);
        PlayerData.setData(player, PlayerDataKey.BOOTS_TIER, tier);
    }

    /**
     * Clears the player's seasonal data bucket, used when a season resets.
     *
     * @param player the player whose seasonal data is wiped
     */
    public static void resetSeasonalData(Player player) {
        ConcurrentHashMap<PlayerDataDuration, ConcurrentHashMap<PlayerDataKey<?>, Object>> dataDurationMap =
                playerData.get(player.getUuid());
        if (dataDurationMap != null) {
            dataDurationMap.remove(PlayerDataDuration.SEASONAL);
        }
    }

    /**
     * Reads the player's owned passes and parses them into {@link Pass} values.
     *
     * @param player the player whose passes are read
     * @return the owned passes
     */
    private static List<Pass> getOwnedPasses(Player player) {
        List<String> ownedPassesStrings = PlayerData.getData(player, PlayerDataKey.PASSES);
        List<Pass> ownedPasses = new ArrayList<>();

        for (String ownedPassesstring : ownedPassesStrings) {
            ownedPasses.add(Pass.valueOf(ownedPassesstring));
        }

        return ownedPasses;
    }
}
