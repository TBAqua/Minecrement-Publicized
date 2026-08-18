package net.minecrement.punish;

import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

/**
 * Stores and persists player punishments, keeping both the active set and the full history per player
 * in memory and on disk (one JSON file per player). Active punishments are expired lazily when read,
 * and records can be added or permanently removed.
 */
public class PunishHandler {
    private static final Logger log = LoggerFactory.getLogger(PunishHandler.class);
    private static final File DATA_FOLDER = new File("data/playerdata/punishments");

    private static final Map<UUID, List<Punishment>> ACTIVE_PUNISHMENTS = new HashMap<>();
    private static final Map<UUID, List<Punishment>> HISTORY_PUNISHMENTS = new HashMap<>();

    static {
        if (!DATA_FOLDER.exists()) {
            DATA_FOLDER.mkdirs();
        }
    }

    /**
     * Loads a player's punishment data from disk (replacing any cached data) and expires lapsed active
     * punishments. No-ops if the player has no file.
     *
     * @param uuid the player's UUID
     */
    public static void loadPlayerData(UUID uuid) {
        File playerFile = new File(DATA_FOLDER, uuid.toString() + ".json");

        ACTIVE_PUNISHMENTS.remove(uuid);
        HISTORY_PUNISHMENTS.remove(uuid);

        if (!playerFile.exists()) return;

        try {
            String content = Files.readString(playerFile.toPath());
            JSONObject root = new JSONObject(content);

            if (root.has("active")) {
                ACTIVE_PUNISHMENTS.put(uuid, parseArray(uuid, root.getJSONArray("active")));
            }

            if (root.has("history")) {
                HISTORY_PUNISHMENTS.put(uuid, parseArray(uuid, root.getJSONArray("history")));
            }


            expirePunishments(uuid);

        } catch (Exception e) {
            log.error("Failed to load punishment data for " + uuid, e);
        }
    }


    /**
     * Removes any active punishments that have passed their expiry (permanent ones, marked -1, never
     * expire), saving if anything changed.
     *
     * @param uuid the player's UUID
     * @return whether any punishments were expired
     */
    public static boolean expirePunishments(UUID uuid) {
        List<Punishment> active = ACTIVE_PUNISHMENTS.get(uuid);
        if (active == null || active.isEmpty()) return false;

        long currentTime = System.currentTimeMillis();

        boolean changed = active.removeIf(p -> {
            if (p.unix() == -1) return false;
            return p.unix() < currentTime;
        });

        if (changed) {
            log.info("Expired punishments for player: " + uuid);
            savePlayerData(uuid);
        }

        return changed;
    }

    /**
     * Writes a player's active and history punishments to their JSON file.
     *
     * @param uuid the player's UUID
     */
    public static void savePlayerData(UUID uuid) {
        File playerFile = new File(DATA_FOLDER, uuid.toString() + ".json");
        JSONObject root = new JSONObject();

        root.put("active", serializeList(ACTIVE_PUNISHMENTS.getOrDefault(uuid, new ArrayList<>())));
        root.put("history", serializeList(HISTORY_PUNISHMENTS.getOrDefault(uuid, new ArrayList<>())));

        try {
            Files.writeString(playerFile.toPath(), root.toString(2));
        } catch (IOException e) {
            log.error("Could not save punishment data for " + uuid, e);
        }
    }

    /**
     * Adds a punishment to its target's active set and history, and persists it.
     *
     * @param punishment the punishment to record
     */
    public static void addPunishment(Punishment punishment) {
        UUID uuid = punishment.targetUUID();
        ACTIVE_PUNISHMENTS.computeIfAbsent(uuid, k -> new ArrayList<>()).add(punishment);
        HISTORY_PUNISHMENTS.computeIfAbsent(uuid, k -> new ArrayList<>()).add(punishment);
        savePlayerData(uuid);
    }

    /**
     * Permanently removes a punishment record from a player's active set and history by id, and saves.
     *
     * @param targetUUID   the player's UUID
     * @param punishmentId the punishment record id
     */
    public static void removePunishment(UUID targetUUID, UUID punishmentId) {
        List<Punishment> active = ACTIVE_PUNISHMENTS.get(targetUUID);
        List<Punishment> history = HISTORY_PUNISHMENTS.get(targetUUID);

        if (active != null) {
            active.removeIf(p -> p.id().equals(punishmentId));
        }
        if (history != null) {
            history.removeIf(p -> p.id().equals(punishmentId));
        }

        savePlayerData(targetUUID);
    }

    /**
     * Returns a player's current active punishments, loading from disk and expiring lapsed ones first.
     *
     * @param uuid the player's UUID
     * @return the active punishments
     */
    public static List<Punishment> getActivePunishments(UUID uuid) {
        if (!ACTIVE_PUNISHMENTS.containsKey(uuid)) loadPlayerData(uuid);

        expirePunishments(uuid);
        return ACTIVE_PUNISHMENTS.getOrDefault(uuid, new ArrayList<>());
    }

    /**
     * Returns a player's full punishment history, loading from disk if needed.
     *
     * @param uuid the player's UUID
     * @return the punishment history
     */
    public static List<Punishment> getFullHistory(UUID uuid) {
        if (!HISTORY_PUNISHMENTS.containsKey(uuid)) loadPlayerData(uuid);
        return HISTORY_PUNISHMENTS.getOrDefault(uuid, new ArrayList<>());
    }

    /**
     * Drops a player's cached punishment data from memory.
     *
     * @param uuid the player's UUID
     */
    public static void unloadPlayerData(UUID uuid) {
        ACTIVE_PUNISHMENTS.remove(uuid);
        HISTORY_PUNISHMENTS.remove(uuid);
    }

    /**
     * Parses a JSON array of punishments for a player.
     *
     * @param uuid  the player's UUID
     * @param array the JSON array
     * @return the parsed punishments
     */
    private static List<Punishment> parseArray(UUID uuid, JSONArray array) {
        List<Punishment> list = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            list.add(new Punishment(
                    uuid,
                    obj.getString("targetUsername"),
                    obj.getLong("unix"),
                    PunishReason.valueOf(obj.getString("reason")),
                    UUID.fromString(obj.getString("issuerUUID")),
                    obj.getString("issuerUsername"),
                    PunishmentType.valueOf(obj.getString("type")),
                    UUID.fromString(obj.getString("id"))
            ));
        }
        return list;
    }

    /**
     * Serialises a list of punishments to a JSON array.
     *
     * @param list the punishments
     * @return the JSON array
     */
    private static JSONArray serializeList(List<Punishment> list) {
        JSONArray array = new JSONArray();
        for (Punishment p : list) {
            JSONObject entry = new JSONObject();
            entry.put("targetUsername", p.targetUsername());
            entry.put("unix", p.unix());
            entry.put("reason", p.reason().name());
            entry.put("issuerUUID", p.issuerUUID().toString());
            entry.put("issuerUsername", p.issuerUsername());
            entry.put("type", p.type().name());
            entry.put("id", p.id().toString());
            array.put(entry);
        }
        return array;
    }
}