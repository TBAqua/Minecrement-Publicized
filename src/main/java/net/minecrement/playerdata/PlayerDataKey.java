package net.minecrement.playerdata;

import io.github.ad417.BreakInfinity.BigDouble;

import java.util.*;

/**
 * Type-safe registry of every value that can be stored against a player. Each key bundles a unique
 * name, a base default, the {@link PlayerDataDuration} bucket it lives in (seasonal, persistent or
 * temporary) and the runtime type used to validate and coerce stored values. Keys are created as the
 * static constants below and register themselves on construction, so {@link #values()} and
 * {@link #valueOf(String)} see them all.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class PlayerDataKey<T> {

    private static final List<PlayerDataKey<?>> ALL = new ArrayList<>();
    private static final Map<String, PlayerDataKey<?>> BY_NAME = new LinkedHashMap<>();

    public static final PlayerDataKey<BigDouble> COINS = new PlayerDataKey<>("COINS", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_COINS = new PlayerDataKey<>("SEASONAL_LIFETIME_COINS", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<Double> LEVEL = new PlayerDataKey<>("LEVEL", 0D, PlayerDataDuration.SEASONAL, Double.class);
    public static final PlayerDataKey<BigDouble> XP = new PlayerDataKey<>("XP", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_XP = new PlayerDataKey<>("SEASONAL_LIFETIME_XP", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> REBIRTH = new PlayerDataKey<>("REBIRTH", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_REBIRTH = new PlayerDataKey<>("SEASONAL_LIFETIME_REBIRTH", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> HIGHEST_REBIRTH = new PlayerDataKey<>("HIGHEST_REBIRTH", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SINGULARITY_HIGHEST_REBIRTH = new PlayerDataKey<>("SINGULARITY_HIGHEST_REBIRTH", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> PRESTIGE = new PlayerDataKey<>("PRESTIGE", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_PRESTIGE = new PlayerDataKey<>("SEASONAL_LIFETIME_PRESTIGE", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> HIGHEST_PRESTIGE = new PlayerDataKey<>("HIGHEST_PRESTIGE", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SINGULARITY_HIGHEST_PRESTIGE = new PlayerDataKey<>("SINGULARITY_HIGHEST_PRESTIGE", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> ASCENSION = new PlayerDataKey<>("ASCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_ASCENSION = new PlayerDataKey<>("SEASONAL_LIFETIME_ASCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> HIGHEST_ASCENSION = new PlayerDataKey<>("HIGHEST_ASCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SINGULARITY_HIGHEST_ASCENSION = new PlayerDataKey<>("SINGULARITY_HIGHEST_ASCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> TRANSCENSION = new PlayerDataKey<>("TRANSCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_TRANSCENSION = new PlayerDataKey<>("SEASONAL_LIFETIME_TRANSCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> HIGHEST_TRANSCENSION = new PlayerDataKey<>("HIGHEST_TRANSCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SINGULARITY_HIGHEST_TRANSCENSION = new PlayerDataKey<>("SINGULARITY_HIGHEST_TRANSCENSION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<Long> SUPERNATURAL_BIRTH_ACTIVE_UNTIL = new PlayerDataKey<>("SUPERNATURAL_BIRTH_ACTIVE_UNTIL", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> SUPERNATURAL_BIRTH_COOLDOWN_UNTIL = new PlayerDataKey<>("SUPERNATURAL_BIRTH_COOLDOWN_UNTIL", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> LAST_SINGULARITY_GENERATION_TIME = new PlayerDataKey<>("LAST_SINGULARITY_GENERATION_TIME", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<BigDouble> SINGULARITY = new PlayerDataKey<>("SINGULARITY", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_SINGULARITY = new PlayerDataKey<>("SEASONAL_LIFETIME_SINGULARITY", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SINGULARITY_THIS_PURIFICATION = new PlayerDataKey<>("SINGULARITY_THIS_PURIFICATION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> PURIFICATION = new PlayerDataKey<>("PURIFICATION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<BigDouble> SEASONAL_LIFETIME_PURIFICATION = new PlayerDataKey<>("SEASONAL_LIFETIME_PURIFICATION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<Long> TIER = new PlayerDataKey<>("TIER", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> PICKAXE_TIER = new PlayerDataKey<>("PICKAXE_TIER", 1L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> HELMET_TIER = new PlayerDataKey<>("HELMET_TIER", 1L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> CHESTPLATE_TIER = new PlayerDataKey<>("CHESTPLATE_TIER", 1L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> LEGGINGS_TIER = new PlayerDataKey<>("LEGGINGS_TIER", 1L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> BOOTS_TIER = new PlayerDataKey<>("BOOTS_TIER", 1L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> BLOCKS_BROKEN = new PlayerDataKey<>("BLOCKS_BROKEN", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> SECONDS_PLAYED = new PlayerDataKey<>("SECONDS_PLAYED", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<List<String>> TALISMANS = new PlayerDataKey<>("TALISMANS", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<Boolean> AUTO_MINE = new PlayerDataKey<>("AUTO_MINE", false, PlayerDataDuration.SEASONAL, Boolean.class);
    public static final PlayerDataKey<List<Double>> POSITION = new PlayerDataKey<>("POSITION", new ArrayList<>(List.of(0.5, 1.0, 0.5, 59.5, 0.0)), PlayerDataDuration.SEASONAL, List.class, Double.class);
    public static final PlayerDataKey<Map<String, Integer>> TREE_UPGRADES = new PlayerDataKey<>("TREE_UPGRADES", new HashMap<>(), PlayerDataDuration.SEASONAL, Map.class, Integer.class);
    public static final PlayerDataKey<Map<String, Long>> COOLDOWNS = new PlayerDataKey<>("COOLDOWNS", new HashMap<>(), PlayerDataDuration.SEASONAL, Map.class, Long.class);
    public static final PlayerDataKey<List<String>> OWNED_ABILITIES = new PlayerDataKey<>("OWNED_ABILITIES", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<List<String>> EQUIPED_ABILITIES = new PlayerDataKey<>("EQUIPED_ABILITIES", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<Map<String, Long>> ACTIVE_ABILITIES = new PlayerDataKey<>("ACTIVE_ABILITIES", new HashMap<>(), PlayerDataDuration.SEASONAL, Map.class, Long.class);
    public static final PlayerDataKey<List<Integer>> CHALLENGE_COMPLETIONS = new PlayerDataKey<>("CHALLENGE_COMPLETIONS", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class, Integer.class);
    public static final PlayerDataKey<List<Integer>> ACTIVE_CHALLENGES = new PlayerDataKey<>("ACTIVE_CHALLENGES", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class, Integer.class);
    public static final PlayerDataKey<Double> XP_YIELD_FUND_CONTRIBUTION_SEASONAL = new PlayerDataKey<>("XP_YIELD_FUND_CONTRIBUTION_SEASONAL", 0D, PlayerDataDuration.SEASONAL, Double.class);
    public static final PlayerDataKey<Double> FORTUNE_FUND_CONTRIBUTION_SEASONAL = new PlayerDataKey<>("FORTUNE_FUND_CONTRIBUTION_SEASONAL", 0D, PlayerDataDuration.SEASONAL, Double.class);
    public static final PlayerDataKey<Double> TOTAL_FUND_CONTRIBUTION_SEASONAL = new PlayerDataKey<>("TOTAL_FUND_CONTRIBUTION_SEASONAL", 0D, PlayerDataDuration.SEASONAL, Double.class);
    public static final PlayerDataKey<String> TEAM = new PlayerDataKey<>("TEAM", "", PlayerDataDuration.SEASONAL, String.class);
    public static final PlayerDataKey<String> TEAM_TAG = new PlayerDataKey<>("TEAM_TAG", "", PlayerDataDuration.SEASONAL, String.class);
    public static final PlayerDataKey<Map<String, BigDouble>> RUNES_OWNED = new PlayerDataKey<>("RUNES_OWNED", new HashMap<>(), PlayerDataDuration.SEASONAL, Map.class, BigDouble.class);
    public static final PlayerDataKey<String> HUNT_PROGRESS = new PlayerDataKey<>("HUNT_PROGRESS", "NONE", PlayerDataDuration.SEASONAL, String.class);
    public static final PlayerDataKey<List<String>> ENCHANTS = new PlayerDataKey<>("ENCHANTS", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<List<String>> EQUIPPED_ENCHANTS = new PlayerDataKey<>("EQUIPPED_ENCHANTS", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<Long> PERMANENCE_POINTS = new PlayerDataKey<>("PERMANENCE_POINTS", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<List<String>> PERMANENTED_UPGRADES = new PlayerDataKey<>("PERMANENTED_UPGRADES", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<List<String>> PERMANENCE_GRANTED_UPGRADES = new PlayerDataKey<>("PERMANENCE_GRANTED_UPGRADES", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<List<String>> PENDING_PURIFY_ENCHANTS = new PlayerDataKey<>("PENDING_PURIFY_ENCHANTS", new ArrayList<>(), PlayerDataDuration.SEASONAL, List.class);
    public static final PlayerDataKey<Long> PURIFY_REROLL_COST = new PlayerDataKey<>("PURIFY_REROLL_COST", 25L, PlayerDataDuration.SEASONAL, Long.class);

    public static final PlayerDataKey<Double> SHARD = new PlayerDataKey<>("SHARD", 0D, PlayerDataDuration.PERSISTENT, Double.class);
    public static final PlayerDataKey<Rank> RANK = new PlayerDataKey<>("RANK", Rank.DEFAULT, PlayerDataDuration.PERSISTENT, Rank.class);
    public static final PlayerDataKey<List<String>> PASSES = new PlayerDataKey<>("PASSES", new ArrayList<>(), PlayerDataDuration.PERSISTENT, List.class);
    public static final PlayerDataKey<BigDouble> LIFETIME_COINS = new PlayerDataKey<>("LIFETIME_COINS", BigDouble.ZERO, PlayerDataDuration.PERSISTENT, BigDouble.class);
    public static final PlayerDataKey<Double> LIFETIME_LEVEL = new PlayerDataKey<>("LIFETIME_LEVEL", 0D, PlayerDataDuration.PERSISTENT, Double.class);
    public static final PlayerDataKey<BigDouble> LIFETIME_XP = new PlayerDataKey<>("LIFETIME_XP", BigDouble.ZERO, PlayerDataDuration.PERSISTENT, BigDouble.class);
    public static final PlayerDataKey<BigDouble> LIFETIME_REBIRTH = new PlayerDataKey<>("LIFETIME_REBIRTH", BigDouble.ZERO, PlayerDataDuration.PERSISTENT, BigDouble.class);
    public static final PlayerDataKey<BigDouble> LIFETIME_PRESTIGE = new PlayerDataKey<>("LIFETIME_PRESTIGE", BigDouble.ZERO, PlayerDataDuration.PERSISTENT, BigDouble.class);
    public static final PlayerDataKey<BigDouble> LIFETIME_ASCENSION = new PlayerDataKey<>("LIFETIME_ASCENSION", BigDouble.ZERO, PlayerDataDuration.PERSISTENT, BigDouble.class);
    public static final PlayerDataKey<BigDouble> LIFETIME_TRANSCENSION = new PlayerDataKey<>("LIFETIME_TRANSCENSION", BigDouble.ZERO, PlayerDataDuration.PERSISTENT, BigDouble.class);
    public static final PlayerDataKey<Double> LIFETIME_SINGULARITY = new PlayerDataKey<>("LIFETIME_SINGULARITY", 0D, PlayerDataDuration.PERSISTENT, Double.class);
    public static final PlayerDataKey<Long> LIFETIME_SECONDS_PLAYED = new PlayerDataKey<>("LIFETIME_SECONDS_PLAYED", 0L, PlayerDataDuration.PERSISTENT, Long.class);
    public static final PlayerDataKey<Long> LIFETIME_BLOCKS_BROKEN = new PlayerDataKey<>("LIFETIME_BLOCKS_BROKEN", 0L, PlayerDataDuration.PERSISTENT, Long.class);
    public static final PlayerDataKey<Long> DAILY_COOLDOWN = new PlayerDataKey<>("DAILY_COOLDOWN", 0L, PlayerDataDuration.PERSISTENT, Long.class);
    public static final PlayerDataKey<Long> DAILY_CLAIMS = new PlayerDataKey<>("DAILY_CLAIMS", 0L, PlayerDataDuration.PERSISTENT, Long.class);
    public static final PlayerDataKey<Double> FORTUNE_FUND_CONTRIBUTION_LIFETIME = new PlayerDataKey<>("FORTUNE_FUND_CONTRIBUTION_LIFETIME", 0D, PlayerDataDuration.PERSISTENT, Double.class);
    public static final PlayerDataKey<Double> XP_YIELD_FUND_CONTRIBUTION_LIFETIME = new PlayerDataKey<>("XP_YIELD_FUND_CONTRIBUTION_LIFETIME", 0D, PlayerDataDuration.PERSISTENT, Double.class);
    public static final PlayerDataKey<Double> TOTAL_FUND_CONTRIBUTION_LIFETIME = new PlayerDataKey<>("TOTAL_FUND_CONTRIBUTION_LIFETIME", 0D, PlayerDataDuration.PERSISTENT, Double.class);
    public static final PlayerDataKey<Boolean> HIDDEN_PLAYERS = new PlayerDataKey<>("HIDDEN_PLAYERS", false, PlayerDataDuration.PERSISTENT, Boolean.class);
    public static final PlayerDataKey<Boolean> RESTART_AT_TIER_1_GEAR = new PlayerDataKey<>("RESTART_AT_TIER_1_GEAR", false, PlayerDataDuration.PERSISTENT, Boolean.class);
    public static final PlayerDataKey<Boolean> RUNE_LUCK_ENABLED = new PlayerDataKey<>("RUNE_LUCK_ENABLED", true, PlayerDataDuration.PERSISTENT, Boolean.class);
    public static final PlayerDataKey<Boolean> AUTO_ABILITIES = new PlayerDataKey<>("AUTO_ABILITIES", true, PlayerDataDuration.PERSISTENT, Boolean.class);
    public static final PlayerDataKey<Boolean> HAS_BROKEN_SINGULARITY = new PlayerDataKey<>("HAS_BROKEN_SINGULARITY", false, PlayerDataDuration.SEASONAL, Boolean.class);
    public static final PlayerDataKey<Boolean> HAS_COMPLETED_PERMANENCE_TREE = new PlayerDataKey<>("HAS_COMPLETED_PERMANENCE_TREE", false, PlayerDataDuration.SEASONAL, Boolean.class);
    public static final PlayerDataKey<Trait> TRAIT = new PlayerDataKey<>("TRAIT", Trait.NONE, PlayerDataDuration.SEASONAL, Trait.class);
    public static final PlayerDataKey<Long> TRAIT_ROLLS = new PlayerDataKey<>("TRAIT_ROLLS", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<BigDouble> LIFETIME_PURIFICATION = new PlayerDataKey<>("LIFETIME_PURIFICATION", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<Long> QUALITY_UPGRADE_LEVEL = new PlayerDataKey<>("QUALITY_UPGRADE_LEVEL", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> RARITY_UPGRADE_LEVEL = new PlayerDataKey<>("RARITY_UPGRADE_LEVEL", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Map<String, Double>> BLOCK_MASTERY_XP = new PlayerDataKey<>("BLOCK_MASTERY_XP", new HashMap<>(), PlayerDataDuration.SEASONAL, Map.class, Double.class);
    public static final PlayerDataKey<Map<String, Double>> RUNE_MASTERY_XP = new PlayerDataKey<>("RUNE_MASTERY_XP", new HashMap<>(), PlayerDataDuration.SEASONAL, Map.class, Double.class);
    public static final PlayerDataKey<BigDouble> TOKEN = new PlayerDataKey<>("TOKEN", BigDouble.ZERO, PlayerDataDuration.SEASONAL, BigDouble.class);
    public static final PlayerDataKey<Long> TOKEN_YIELD_MULT_LEVEL = new PlayerDataKey<>("TOKEN_YIELD_MULT_LEVEL", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> TOKEN_XP_YIELD_LEVEL = new PlayerDataKey<>("TOKEN_XP_YIELD_LEVEL", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> TOKEN_FORTUNE_LEVEL = new PlayerDataKey<>("TOKEN_FORTUNE_LEVEL", 0L, PlayerDataDuration.SEASONAL, Long.class);
    public static final PlayerDataKey<Long> TOKEN_MASTERY_YIELD_LEVEL = new PlayerDataKey<>("TOKEN_MASTERY_YIELD_LEVEL", 0L, PlayerDataDuration.SEASONAL, Long.class);

    public static final PlayerDataKey<BigDouble> FORTUNE = new PlayerDataKey<>("FORTUNE", BigDouble.ONE, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<Long> PICKAXE_POWER = new PlayerDataKey<>("PICKAXE_POWER", 0L, PlayerDataDuration.TEMPORARY, Long.class);
    public static final PlayerDataKey<BigDouble> XP_YIELD = new PlayerDataKey<>("XP_YIELD", BigDouble.ONE, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<BigDouble> MINING_SPEED = new PlayerDataKey<>("MINING_SPEED", BigDouble.ZERO, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<Long> WALK_SPEED = new PlayerDataKey<>("WALK_SPEED", 100L, PlayerDataDuration.TEMPORARY, Long.class);
    public static final PlayerDataKey<BigDouble> TALISMAN_LUCK = new PlayerDataKey<>("TALISMAN_LUCK", BigDouble.ONE, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<Long> FORTUNE_ABILITY_STACKS = new PlayerDataKey<>("FORTUNE_ABILITY_STACKS", 0L, PlayerDataDuration.TEMPORARY, Long.class);
    public static final PlayerDataKey<Integer> ABILITY_SLOTS = new PlayerDataKey<>("ABILITY_SLOTS", 0, PlayerDataDuration.TEMPORARY, Integer.class);
    public static final PlayerDataKey<Long> XP_ABILITY_STACKS = new PlayerDataKey<>("XP_ABILITY_STACKS", 0L, PlayerDataDuration.TEMPORARY, Long.class);
    public static final PlayerDataKey<Double> RUNE_CLONE = new PlayerDataKey<>("RUNE_CLONE", 1D, PlayerDataDuration.TEMPORARY, Double.class);
    public static final PlayerDataKey<Double> RUNE_SPEED = new PlayerDataKey<>("RUNE_SPEED", 1D, PlayerDataDuration.TEMPORARY, Double.class);
    public static final PlayerDataKey<BigDouble> RUNE_LUCK = new PlayerDataKey<>("RUNE_LUCK", BigDouble.ONE, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<BigDouble> RUNE_BULK = new PlayerDataKey<>("RUNE_BULK", BigDouble.ONE, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<Double> QUALITY_MULTI = new PlayerDataKey<>("QUALITY_MULTI", 0D, PlayerDataDuration.TEMPORARY, Double.class);
    public static final PlayerDataKey<Double> MINIMUM_RARITY = new PlayerDataKey<>("MINIMUM_RARITY", 0D, PlayerDataDuration.TEMPORARY, Double.class);
    public static final PlayerDataKey<BigDouble> MASTERY_XP_YIELD = new PlayerDataKey<>("MASTERY_XP_YIELD", BigDouble.ONE, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<BigDouble> TOKEN_YIELD = new PlayerDataKey<>("TOKEN_YIELD", BigDouble.ONE, PlayerDataDuration.TEMPORARY, BigDouble.class);
    public static final PlayerDataKey<Object> NONE = new PlayerDataKey<>("NONE", null, PlayerDataDuration.TEMPORARY, null);

    private final String _name;
    private final T base;
    private final PlayerDataDuration duration;
    private final Class<?> rawClazz;
    private final Class<?> elementClass;

    private PlayerDataKey(String name, T base, PlayerDataDuration duration, Class<?> rawClazz) {
        this(name, base, duration, rawClazz, null);
    }

    private PlayerDataKey(String name, T base, PlayerDataDuration duration, Class<?> rawClazz, Class<?> elementClass) {
        this._name = name;
        this.base = base;
        this.duration = duration;
        this.rawClazz = rawClazz;
        this.elementClass = elementClass;
        ALL.add(this);
        BY_NAME.put(name, this);
    }

    /**
     * @return the unique name this key is stored under
     */
    public String name() {
        return _name;
    }

    /**
     * @return the default value returned when nothing is stored for this key
     */
    public T getBase() {
        return base;
    }

    /**
     * @return the duration bucket this key lives in
     */
    public PlayerDataDuration getDuration() {
        return duration;
    }

    /**
     * @return the raw runtime type of stored values, or {@code null} for untyped keys
     */
    public Class<?> getClazz() {
        return rawClazz;
    }

    /**
     * @return the element type for collection/map keys (e.g. a map's value type), or {@code null} for scalars
     */
    public Class<?> getElementClass() {
        return elementClass;
    }

    /**
     * Coerces a loaded/raw value into this key's declared type, recursively coercing collection and
     * map elements where an element type is set. {@link BigDouble} values accept numbers and strings;
     * everything else is cast to the raw class.
     *
     * @param value the raw value to coerce
     * @return the value as this key's type
     */
    @SuppressWarnings("unchecked")
    public T cast(Object value) {
        if (rawClazz == null) return (T) value;
        if (elementClass != null) {
            if (value instanceof Map<?, ?> rawMap) {
                HashMap<String, Object> coerced = new HashMap<>();
                rawMap.forEach((k, v) -> coerced.put(k.toString(), coerceElement(v)));
                return (T) coerced;
            }
            if (value instanceof List<?> rawList) {
                List<Object> coerced = new ArrayList<>(rawList.size());
                for (Object elem : rawList) coerced.add(coerceElement(elem));
                return (T) coerced;
            }
        }
        if (rawClazz == BigDouble.class) {
            if (value instanceof BigDouble) return (T) value;
            if (value instanceof Number n) return (T) new BigDouble(n.doubleValue());
            if (value instanceof String s) return (T) new BigDouble(s);
        }
        return (T) rawClazz.cast(value);
    }

    /**
     * Coerces a single collection/map element to {@link #elementClass}. Non-finite or unparseable
     * {@link BigDouble} elements are clamped to a finite value (NaN to zero, Infinity to 1e308) so a
     * legacy overflow cannot re-poison every value derived from it.
     *
     * @param v the raw element value
     * @return the coerced element
     */
    private Object coerceElement(Object v) {
        if (elementClass == BigDouble.class) {
            BigDouble parsed;
            if (v instanceof BigDouble bd) parsed = bd;
            else if (v instanceof Number n) parsed = new BigDouble(n.doubleValue());
            else {
                try { parsed = new BigDouble(v.toString()); }
                catch (RuntimeException e) { return BigDouble.ZERO; }
            }
            if (BigDouble.isNaN(parsed)) return BigDouble.ZERO;
            if (!BigDouble.isFinite(parsed)) return new BigDouble(1e308);
            return parsed;
        }
        if (!(v instanceof Number n)) return v;
        if (elementClass == Double.class) return n.doubleValue();
        if (elementClass == Long.class) return n.longValue();
        if (elementClass == Integer.class) return n.intValue();
        return v;
    }

    /**
     * @return every registered key, in registration order
     */
    public static PlayerDataKey<?>[] values() {
        return ALL.toArray(new PlayerDataKey<?>[0]);
    }

    /**
     * Looks up a key by its stored name.
     *
     * @param name the key name
     * @return the matching key
     * @throws IllegalArgumentException if no key has that name
     */
    public static PlayerDataKey<?> valueOf(String name) {
        PlayerDataKey<?> key = BY_NAME.get(name);
        if (key == null) throw new IllegalArgumentException("Unknown PlayerDataKey: " + name);
        return key;
    }

    @Override
    public String toString() {
        return _name;
    }
}
