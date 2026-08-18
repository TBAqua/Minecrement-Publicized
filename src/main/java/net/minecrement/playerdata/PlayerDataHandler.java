package net.minecrement.playerdata;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.npcs.NPCHandler;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persists player data to and from disk as JSON, with one file per player per non-temporary duration
 * (seasonal and persistent live in separate folders; temporary data is never saved). It also reads
 * and writes data for offline players directly against their files, and wipes a player's data while
 * preserving rank and passes. Loads and saves clamp any Infinity/NaN {@link BigDouble} stats to keep
 * a single overflow from poisoning everything that reads them, and saves are written atomically via a
 * temp file so a crash mid-write cannot corrupt or wipe a save.
 */
public class PlayerDataHandler {

    private static final String DATA_PATH = "data/playerdata/";
    private static final String DATA_EXTENSION = ".json";
    private static final String PERSISTENT_DATA_PATH = DATA_PATH + "persistent/";
    private static final String SEASONAL_DATA_PATH = DATA_PATH + "seasonal/";
    private static final Logger log = LoggerFactory.getLogger(PlayerDataHandler.class);

    private static final BigDouble MAX_FINITE_STAT = new BigDouble(1e308);

    /**
     * Clamps a stat to a finite value: NaN becomes 0 and ±Infinity becomes {@link #MAX_FINITE_STAT}
     * (a positive finite double, so double-based code that reads the stat via {@code toDouble()} stays
     * finite). Finite values pass through unchanged.
     *
     * @param value the value to sanitize, may be {@code null}
     * @return the sanitized value, or {@code null} if the input was {@code null}
     */
    private static BigDouble sanitizeBigDouble(BigDouble value) {
        if (value == null) return null;
        if (BigDouble.isNaN(value)) return BigDouble.ZERO;
        if (!BigDouble.isFinite(value)) return MAX_FINITE_STAT;
        return value;
    }

    /**
     * Writes a player's seasonal and persistent data to their JSON files. Each value is encoded by
     * type — BigDoubles and BigDouble-valued maps are sanitized and stored as strings (org.json cannot
     * represent a BigDouble or a non-finite number), collections become JSON arrays, and non-finite
     * primitives fall back to the key's base. Buckets that have been wiped or unloaded are skipped.
     *
     * @param player the player whose data is saved
     */
    public static void savePlayerData(Player player) {
        UUID uuid = player.getUuid();
        for (PlayerDataDuration duration : PlayerDataDuration.values()) {
            if (duration == PlayerDataDuration.TEMPORARY) continue;

            String path = (duration == PlayerDataDuration.SEASONAL ? SEASONAL_DATA_PATH : PERSISTENT_DATA_PATH) + uuid + DATA_EXTENSION;
            File file = new File(path);

            ConcurrentHashMap<PlayerDataKey<?>, Object> dataMap = PlayerData.getMap(player, duration);
            if (dataMap == null) continue;
            Map<PlayerDataKey<?>, Object> snapshot = new HashMap<>(dataMap);
            JSONObject json = new JSONObject();

            for (Map.Entry<PlayerDataKey<?>, Object> entry : snapshot.entrySet()) {
                PlayerDataKey<?> key = entry.getKey();
                Object value = entry.getValue();

                if (value == null) {
                    json.put(key.name(), JSONObject.NULL);
                } else if (value instanceof BigDouble bd) {
                    json.put(key.name(), sanitizeBigDouble(bd).toString());
                } else if (value instanceof Double d && !Double.isFinite(d)) {
                    log.warn("Non-finite double detected for key {} (UUID: {}). Defaulting to base.", key.name(), uuid);
                    json.put(key.name(), key.getBase());
                } else if (value instanceof Float f && !Float.isFinite(f)) {
                    log.warn("Non-finite float detected for key {} (UUID: {}). Defaulting to base.", key.name(), uuid);
                    json.put(key.name(), key.getBase());
                } else if (key.getClazz() != null && Collection.class.isAssignableFrom(key.getClazz())) {
                    json.put(key.name(), new org.json.JSONArray((Collection<?>) value));
                } else if (value instanceof Map<?, ?> map && key.getElementClass() == BigDouble.class) {
                    JSONObject mapJson = new JSONObject();
                    for (Map.Entry<?, ?> e : map.entrySet()) {
                        BigDouble bd = e.getValue() instanceof BigDouble b ? b : new BigDouble(String.valueOf(e.getValue()));
                        mapJson.put(String.valueOf(e.getKey()), sanitizeBigDouble(bd).toString());
                    }
                    json.put(key.name(), mapJson);
                } else {
                    json.put(key.name(), value);
                }
            }

            saveJsonObject(file, json);
        }
    }

    /**
     * Loads a player's seasonal and persistent data into memory. Missing, empty or corrupt files fall
     * back to every key's base default for that duration; otherwise each key is read, converted to its
     * declared type and applied. Stray directories at a data path are removed first.
     *
     * @param player the player whose data is loaded
     */
    public static void loadPlayerData(Player player) {
        UUID uuid = player.getUuid();

        for (PlayerDataDuration duration : PlayerDataDuration.values()) {

            if (duration == PlayerDataDuration.TEMPORARY) continue;

            String path = (duration == PlayerDataDuration.SEASONAL ? SEASONAL_DATA_PATH : PERSISTENT_DATA_PATH) + uuid + DATA_EXTENSION;
            File file = new File(path);

            if (file.exists() && file.isDirectory()) file.delete();

            if (!file.exists()) {
                log.warn("Player data not found! Creating new data for type: {} for player: {}", duration, uuid);
                for (PlayerDataKey<?> key : PlayerDataKey.values()) {
                    if (key.getDuration() == duration) {
                        applyBase(player, key);
                    }
                }
                continue;
            }

            if (file.length() == 0) {
                log.warn("Player data file is empty! Creating new data for type: {} for player: {}", duration, uuid);

                for (PlayerDataKey<?> key : PlayerDataKey.values()) {
                    if (key.getDuration() == duration) {
                        applyBase(player, key);
                    }
                }

                continue;
            }

            String content;

            try {
                content = Files.readString(file.toPath());
            } catch (IOException e) {
                log.error("Failed to read player data file for {} ({}). Skipping duration {}.", uuid, file.getName(), duration, e);
                continue;
            }

            JSONObject json;
            try {
                json = new JSONObject(content);
            } catch (JSONException e) {
                log.error("Corrupt player data file for {} ({}). Applying defaults for duration {}.", uuid, file.getName(), duration, e);
                for (PlayerDataKey<?> key : PlayerDataKey.values()) {
                    if (key.getDuration() == duration) applyBase(player, key);
                }
                continue;
            }

            for (PlayerDataKey<?> key : PlayerDataKey.values()) {
                if (key.getDuration() == duration) {
                    Object raw;

                    try {
                        raw = json.get(key.name());
                    } catch (JSONException e) {
                        raw = key.getBase();
                    }

                    Object value = convert(raw, key.getClazz(), key.getBase());

                    applyCast(player, key, value);
                }
            }
        }
    }

    /**
     * Converts a raw JSON value into the type a key expects, falling back to the supplied default for
     * nulls or unconvertible values. Handles BigDoubles (sanitized), boxed numbers, booleans, strings,
     * enums, collections and maps — including a backwards-compatibility migration of the old
     * {@code List<String>} TREE_UPGRADES format into a {@code Map<String, Integer>} at level 1.
     *
     * @param raw      the raw JSON value
     * @param type     the target type
     * @param fallback the default to return when conversion is not possible
     * @return the converted value
     */
    private static Object convert(Object raw, Class<?> type, Object fallback) {

        if (raw == null || raw == JSONObject.NULL) {
            return fallback;
        }

        if (type == BigDouble.class) {
            try {
                BigDouble parsed = (raw instanceof Number n) ? new BigDouble(n.doubleValue()) : new BigDouble(raw.toString());
                return sanitizeBigDouble(parsed);
            } catch (RuntimeException e) {
                return raw.toString().trim().equalsIgnoreCase("NaN") ? BigDouble.ZERO : MAX_FINITE_STAT;
            }
        }

        if (raw instanceof Number number) {

            if (type == Double.class) return number.doubleValue();
            if (type == Integer.class) return number.intValue();
            if (type == Long.class) return number.longValue();
            if (type == Float.class) return number.floatValue();

            return number;
        }

        if (type == Boolean.class) {
            if (raw instanceof Boolean b) return b;
            return Boolean.parseBoolean(raw.toString());
        }

        if (type == String.class) {
            return raw.toString();
        }

        if (type.isEnum()) {
            @SuppressWarnings("unchecked")
            Class<Enum> enumType = (Class<Enum>) type;
            return Enum.valueOf(enumType, raw.toString());
        }

        if (Collection.class.isAssignableFrom(type)) {
            if (raw instanceof org.json.JSONArray array) {
                return array.toList();
            }
            return fallback;
        }

        if (Map.class.isAssignableFrom(type)) {
            if (raw instanceof JSONObject jsonObject) {
                return jsonObject.toMap();
            }
            if (raw instanceof org.json.JSONArray array) {
                java.util.HashMap<String, Integer> migrated = new java.util.HashMap<>();
                for (int i = 0; i < array.length(); i++) {
                    Object elem = array.get(i);
                    if (elem instanceof String s) migrated.put(s, 1);
                }
                return migrated;
            }
            return fallback;
        }

        return raw;
    }

    /**
     * Writes a single key directly into an offline player's data file, leaving the rest untouched.
     * Temporary keys are ignored.
     *
     * @param uuid  the offline player's UUID
     * @param key   the key to set
     * @param value the value to store
     * @param <T>   the value type
     * @throws IllegalArgumentException if the value does not match the key's declared type
     */
    public static <T> void setOfflineData(UUID uuid, PlayerDataKey<T> key, T value) {
        if (value != null && key.getClazz() != null && !key.getClazz().isInstance(value)) {
            throw new IllegalArgumentException("Invalid type for key " + key);
        }

        PlayerDataDuration duration = key.getDuration();
        if (duration == PlayerDataDuration.TEMPORARY) return;

        String path = (duration == PlayerDataDuration.SEASONAL ? SEASONAL_DATA_PATH : PERSISTENT_DATA_PATH)
                + uuid + DATA_EXTENSION;
        File file = new File(path);
        JSONObject json = loadJsonObject(file);

        if (value == null) {
            json.put(key.name(), JSONObject.NULL);
        } else if (Collection.class.isAssignableFrom(key.getClazz())) {
            json.put(key.name(), new org.json.JSONArray((Collection<?>) value));
        } else {
            json.put(key.name(), value);
        }

        saveJsonObject(file, json);
    }

    /**
     * Reads a single key from an offline player's data file, returning the key's base default when the
     * key is temporary, the file is missing/empty, the key is absent or reading fails.
     *
     * @param uuid the offline player's UUID
     * @param key  the key to read
     * @param <T>  the value type
     * @return the stored value, or the key's base default
     */
    public static <T> T getOfflineData(UUID uuid, PlayerDataKey<T> key) {
        PlayerDataDuration duration = key.getDuration();
        if (duration == PlayerDataDuration.TEMPORARY) return key.getBase();

        String path = (duration == PlayerDataDuration.SEASONAL ? SEASONAL_DATA_PATH : PERSISTENT_DATA_PATH)
                + uuid + DATA_EXTENSION;
        File file = new File(path);

        if (!file.exists() || file.length() == 0) {
            return key.getBase();
        }

        try {
            String content = Files.readString(file.toPath());
            JSONObject json = new JSONObject(content);

            if (!json.has(key.name())) {
                return key.getBase();
            }

            Object raw = json.get(key.name());
            return key.cast(convert(raw, key.getClazz(), key.getBase()));
        } catch (IOException | JSONException e) {
            return key.getBase();
        }
    }

    /**
     * Sets a key to its base default in memory.
     *
     * @param player the player to apply to
     * @param key    the key to reset
     */
    private static <T> void applyBase(Player player, PlayerDataKey<T> key) {
        PlayerData.setData(player, key, key.getBase());
    }

    /**
     * Casts a raw loaded value to the key's type and stores it in memory.
     *
     * @param player the player to apply to
     * @param key    the key being set
     * @param raw    the raw value to cast and store
     */
    private static <T> void applyCast(Player player, PlayerDataKey<T> key, Object raw) {
        PlayerData.setData(player, key, key.cast(raw));
    }

    /**
     * Reads a file as a JSON object, returning an empty object if it is missing, empty or unreadable.
     *
     * @param file the file to read
     * @return the parsed JSON object, never {@code null}
     */
    private static JSONObject loadJsonObject(File file) {
        if (file.exists() && file.length() > 0) {
            try {
                return new JSONObject(Files.readString(file.toPath()));
            } catch (IOException | JSONException e) {
                return new JSONObject();
            }
        }
        return new JSONObject();
    }

    /**
     * Wipes a player's seasonal and persistent data while preserving their rank and passes. For an
     * online player every non-temporary key is reset in memory (the disconnect save then persists it);
     * for an offline player the seasonal file is deleted and the persistent file is rewritten to keep
     * only rank and passes.
     *
     * @param uuid the player to wipe
     */
    public static void wipePlayerData(UUID uuid) {
        Player onlinePlayer = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);

        if (onlinePlayer != null) {
            Rank savedRank = PlayerData.getData(onlinePlayer, PlayerDataKey.RANK);
            List<String> savedPasses = new ArrayList<>(PlayerData.getData(onlinePlayer, PlayerDataKey.PASSES));

            for (PlayerDataKey<?> key : PlayerDataKey.values()) {
                if (key.getDuration() == PlayerDataDuration.TEMPORARY) continue;
                resetKeyToBase(onlinePlayer, key);
            }

            PlayerData.setData(onlinePlayer, PlayerDataKey.RANK, savedRank);
            PlayerData.setData(onlinePlayer, PlayerDataKey.PASSES, savedPasses);
        } else {
            File seasonalFile = new File(SEASONAL_DATA_PATH + uuid + DATA_EXTENSION);
            if (seasonalFile.exists()) seasonalFile.delete();

            File persistentFile = new File(PERSISTENT_DATA_PATH + uuid + DATA_EXTENSION);
            JSONObject existing = loadJsonObject(persistentFile);

            JSONObject fresh = new JSONObject();
            if (existing.has(PlayerDataKey.RANK.name())) {
                fresh.put(PlayerDataKey.RANK.name(), existing.get(PlayerDataKey.RANK.name()));
            }
            if (existing.has(PlayerDataKey.PASSES.name())) {
                fresh.put(PlayerDataKey.PASSES.name(), existing.get(PlayerDataKey.PASSES.name()));
            }

            saveJsonObject(persistentFile, fresh);
            log.info("Wiped data for offline player {}", uuid);
        }
    }

    /**
     * Resets a key to its base default in memory.
     *
     * @param player the player to apply to
     * @param key    the key to reset
     */
    @SuppressWarnings("unchecked")
    private static <T> void resetKeyToBase(Player player, PlayerDataKey<T> key) {
        PlayerData.setData(player, key, key.getBase());
    }

    /**
     * Saves a JSON object to a file atomically: it is written to a sibling {@code .tmp} file first and
     * then moved into place with an atomic move, so an interrupted write can never leave a corrupt or
     * empty data file. Parent directories are created as needed and the temp file is cleaned up on
     * failure.
     *
     * @param file the destination file
     * @param json the data to write
     */
    private static void saveJsonObject(File file, JSONObject json) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();

        File tempFile = new File(file.getAbsolutePath() + ".tmp");

        try {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile))) {
                writer.write(json.toString(4));
            }

            Files.move(tempFile.toPath(), file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);

        } catch (IOException e) {
            log.error("CRITICAL: Failed to save player data safely for {}", file.getName());
            e.printStackTrace();
            if (tempFile.exists()) tempFile.delete();
        }
    }
}
