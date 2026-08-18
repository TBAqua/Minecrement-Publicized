package net.minecrement.runes;

import net.kyori.adventure.text.format.NamedTextColor;
import net.minecrement.playerdata.PlayerDataKey;
import net.minestom.server.item.Material;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads every {@link OpenableRune} (and its rarity {@link Rune}s) from the {@code runes} config
 * folder, spawns their world stations, and provides lookups for openable runes and their possible
 * rolls. Also owns the rune Overdrive helpers: detecting when a rune is in Overdrive (the player owns
 * at least one of every rarity it can roll) and softening a rune stat past its cap.
 */
public class RuneHandler {

    private static final String RUNES_PATH = "runes";
    private static final Map<String, OpenableRune> OPENABLE_RUNES = new HashMap<>();
    private static final Logger log = LoggerFactory.getLogger(RuneHandler.class);

    /**
     * Loads every rune definition from the runes folder into memory and spawns each one's world
     * station. The folder is created (and loading skipped) if it does not yet exist.
     *
     * @throws IOException if the runes folder cannot be created or walked
     */
    public static void loadRunes() throws IOException {
        Path root = Paths.get(RUNES_PATH);
        if (!Files.exists(root)) {
            Files.createDirectories(root);
            log.warn("Runes folder created at {}", root.toAbsolutePath());
            return;
        }

        try (Stream<Path> paths = Files.walk(root)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".json"))
                    .forEach(RuneHandler::parseRuneFile);
        }

        for (OpenableRune rune : OPENABLE_RUNES.values()) {
            RuneSpawner.spawn(rune);
        }
    }

    /**
     * Parses a single rune JSON file and registers every openable rune it defines, including each
     * rarity's stats, the station material/position/glow and the open cost. Unknown stat names,
     * materials and glow colours fall back to sensible defaults and are logged; a file that fails
     * entirely is logged and skipped.
     *
     * @param path the rune file to parse
     */
    private static void parseRuneFile(Path path) {
        try {
            String content = Files.readString(path);
            JSONObject json = new JSONObject(content);

            for (String key : json.keySet()) {
                JSONObject runeData = json.getJSONObject(key);
                JSONObject raritiesJson = runeData.getJSONObject("runes");

                List<Rune> rarities = new ArrayList<>();

                for (String rarityKey : raritiesJson.keySet()) {
                    JSONObject r = raritiesJson.getJSONObject(rarityKey);
                    JSONObject statsJson = r.getJSONObject("stats");

                    Map<PlayerDataKey<?>, RuneStat> statsMap = new HashMap<>();
                    for (String statName : statsJson.keySet()) {
                        JSONObject s = statsJson.getJSONObject(statName);
                        PlayerDataKey<?> playerDataKey;
                        try {
                            playerDataKey = PlayerDataKey.valueOf(statName.toUpperCase());
                        } catch (IllegalArgumentException e) {
                            playerDataKey = PlayerDataKey.NONE;
                            log.error("Failed to parse stat name for rune: {}", key, e);
                        }
                        statsMap.put(playerDataKey, new RuneStat(
                                s.getDouble("base"),
                                s.getString("value_scaling"),
                                s.getDouble("cap"),
                                s.getString("modifier")
                        ));
                    }

                    rarities.add(new Rune(
                            rarityKey + ":" + key,
                            r.getString("name"),
                            r.getString("color_tag"),
                            r.getDouble("weight"),
                            statsMap,
                            r.optBoolean("secret", false)
                    ));
                }
                Material material;
                try {
                    material = Material.fromKey(runeData.optString("material", "minecraft:stone"));
                } catch (IllegalArgumentException e) {
                    material = null;
                    log.error("Failed to parse material for rune: {}", key, e);
                }
                if (material == null) material = Material.STONE;

                JSONArray posArray = runeData.getJSONArray("pos");
                float[] position = new float[5];
                for (int i = 0; i < Math.min(posArray.length(), 5); i++) {
                    position[i] = posArray.getFloat(i);
                }

                String costCurrency = runeData.optString("cost_currency", "coins");
                double costAmount = runeData.optDouble("cost_amount", Double.MAX_VALUE);

                NamedTextColor glowColor;
                try {
                    glowColor = NamedTextColor.NAMES.value(runeData.optString("glow_color", "WHITE").toUpperCase());
                } catch (IllegalArgumentException e) {
                    glowColor = null;
                    log.error("Failed to parse glow color for rune: {}", key, e);
                }

                if (glowColor == null) glowColor = NamedTextColor.WHITE;

                boolean isGlowing = runeData.optBoolean("glowing", false);

                long order = runeData.optLong("order", 0);
                
                OpenableRune openable = new OpenableRune(
                        key,
                        rarities,
                        costCurrency,
                        costAmount,
                        material,
                        position,
                        glowColor,
                        isGlowing,
                        order
                );

                OPENABLE_RUNES.put(key, openable);
                log.info("Loaded Openable Rune: {} with {} rarities", key, rarities.size());
            }
        } catch (Exception e) {
            log.error("Failed to parse rune file: {}", path, e);
        }
    }

    /**
     * @param id the openable-rune id
     * @return the matching openable rune, or {@code null} if none is registered
     */
    public static OpenableRune getOpenableRune(String id) {
        return OPENABLE_RUNES.get(id);
    }

    /**
     * @return a snapshot list of every registered openable rune
     */
    public static List<OpenableRune> getOpenableRunes() {
        return new ArrayList<>(OPENABLE_RUNES.values());
    }

    /**
     * @param openableRune the openable rune
     * @return a copy of the runes it can roll into
     */
    public static List<Rune> getRunesFromOpenableRune(OpenableRune openableRune) {
        return new ArrayList<>(openableRune.possibleRunes());
    }

    /**
     * @param id the openable-rune id
     * @return the runes that openable can roll into, or an empty list if the id is unknown
     */
    public static List<Rune> getRunesFromOpenableRune(String id) {
        OpenableRune openableRune = getOpenableRune(id);
        if (openableRune == null) return new ArrayList<>();
        return getRunesFromOpenableRune(openableRune);
    }

    /**
     * @param ownedRunes the player's owned rune counts by rune id
     * @param openable   the openable rune to check
     * @return {@code true} if the player owns at least one of every rarity this rune can roll (Overdrive)
     */
    public static boolean isOverdriveActive(Map<String, io.github.ad417.BreakInfinity.BigDouble> ownedRunes, OpenableRune openable) {
        if (openable.possibleRunes().isEmpty()) return false;
        for (Rune rune : openable.possibleRunes()) {
            if (ownedRunes.getOrDefault(rune.id(), io.github.ad417.BreakInfinity.BigDouble.ZERO).lt(1)) return false;
        }
        return true;
    }

    /**
     * Softens a rune value past its cap using the default Overdrive coefficient.
     *
     * @param uncappedValue the raw value
     * @param cap           the cap to soften past
     * @return the softened value
     */
    public static double applyOverdriveCap(double uncappedValue, double cap) {
        return applyOverdriveCap(uncappedValue, cap, 0.025);
    }

    /**
     * Softens a rune value above its cap: at or below the cap the value passes through, and above it
     * the excess is compressed logarithmically as {@code cap * (1 + coefficient * log10(value/cap))}.
     * A non-finite input (an overflowed formula) cannot be softened sensibly — {@code log10(Infinity)}
     * is Infinity — so it is clamped to the cap instead.
     *
     * @param uncappedValue the raw value
     * @param cap           the cap to soften past
     * @param coefficient   the Overdrive softening coefficient
     * @return the softened value
     */
    public static double applyOverdriveCap(double uncappedValue, double cap, double coefficient) {
        if (!Double.isFinite(uncappedValue)) return cap;
        if (uncappedValue <= cap) return uncappedValue;
        double bonus = coefficient * Math.log10(uncappedValue / cap);
        return cap * (1 + bonus);
    }
}