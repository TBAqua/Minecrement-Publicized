package net.minecrement.teams;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns all team state: creating, loading, modifying, saving and deleting teams, plus a member→team
 * lookup. Teams are cached in memory and persisted one JSON file each (saved atomically via a temp
 * file), with backwards-compatible upgrade-format migration on load. Also handles team XP/levelling
 * and computes each team's dynamic member capacity from its Bonus Team Member upgrade.
 */
public class TeamHandler {

    private static final String DATA_PATH = "teams/";
    private static final String DATA_EXTENSION = ".json";
    private static final Logger log = LoggerFactory.getLogger(TeamHandler.class);

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private static final Map<String, Team> loadedTeams = new ConcurrentHashMap<>();

    private static final Map<UUID, String> playerTeamLookup = new ConcurrentHashMap<>();

    /**
     * Creates and saves a new team owned by the given player, if no team with that name exists.
     *
     * @param teamName  the team name
     * @param ownerUUID the owner's UUID
     * @param tag       the team's display tag
     * @return {@code true} if created, {@code false} if the name was already taken
     */
    public static boolean createTeam(String teamName, UUID ownerUUID, String tag) {
        String key = teamName.toLowerCase();
        if (isTeamLoaded(key)) return false;

        Team newTeam = new Team(
                0.0,
                0,
                0.0,
                ownerUUID,
                new UUID[]{ownerUUID},
                new UUID[0],
                4,
                tag,
                new HashMap<>()
        );

        saveTeam(key, newTeam);
        log.info("Created new team: {}", teamName);
        return true;
    }

    /**
     * Replaces a loaded team with an updated copy and persists it. Logs an error if the team is not
     * loaded.
     *
     * @param teamName    the team name
     * @param updatedTeam the new team state
     */
    public static void modifyTeam(String teamName, Team updatedTeam) {
        String key = teamName.toLowerCase();
        if (isTeamLoaded(key)) {
            saveTeam(key, updatedTeam);
        } else {
            log.error("Attempted to modify a team that isn't loaded: {}", teamName);
        }
    }

    /**
     * Loads one team from its JSON file into the cache, accepting both the current map upgrade format
     * and the legacy array format (and migrating the old {@code MINING_SPEED_1} upgrade name).
     *
     * @param teamName the team name (file base name)
     */
    private static void loadTeam(String teamName) {
        File file = new File(DATA_PATH + teamName + DATA_EXTENSION);
        if (!file.exists()) return;

        try {
            String content = Files.readString(file.toPath());
            JSONObject json = new JSONObject(content);

            Map<TreeUpgrade, Integer> upgrades = new HashMap<>();
            JSONObject upgradesObj = json.optJSONObject("upgrades");
            if (upgradesObj != null) {
                for (String key : upgradesObj.keySet()) {
                    String resolvedKey = key.equals("MINING_SPEED_1") ? "TEAM_MINING_SPEED_1" : key;
                    try {
                        TreeUpgrade upgrade = TreeUpgrade.valueOf(resolvedKey);
                        if (upgrade.isTeamUpgrade()) upgrades.put(upgrade, upgradesObj.getInt(key));
                        else log.warn("Non-team upgrade found in team {}: {}", teamName, key);
                    } catch (IllegalArgumentException e) {
                        log.warn("Unknown upgrade found in team {}: {}", teamName, key);
                    }
                }
            } else {
                JSONArray upgradesArr = json.optJSONArray("upgrades");
                if (upgradesArr != null) {
                    for (int i = 0; i < upgradesArr.length(); i++) {
                        String rawName = upgradesArr.getString(i);
                        String resolvedName = rawName.equals("MINING_SPEED_1") ? "TEAM_MINING_SPEED_1" : rawName;
                        try {
                            TreeUpgrade u = TreeUpgrade.valueOf(resolvedName);
                            if (u.isTeamUpgrade()) upgrades.merge(u, 1, Integer::sum);
                            else log.warn("Non-team upgrade found in team {}: {}", teamName, rawName);
                        } catch (IllegalArgumentException e) {
                            log.warn("Unknown upgrade found in team {}: {}", teamName, rawName);
                        }
                    }
                }
            }

            Team team = new Team(
                    json.optDouble("trophies", 0.0),
                    json.optInt("level", 0),
                    json.optDouble("xp", 0.0),
                    UUID.fromString(json.getString("owner")),
                    uuidArrayFromJSON(json.getJSONArray("members")),
                    uuidArrayFromJSON(json.getJSONArray("invited")),
                    json.optInt("maxMembers", 4),
                    json.optString("tag", ""),
                    upgrades
            );

            registerTeamInternal(teamName.toLowerCase(), team);
        } catch (IOException | JSONException | IllegalArgumentException e) {
            log.error("Failed to load team data for: {}", teamName);
        }
    }

    /**
     * Atomically writes a team to its JSON file (via a temp file) and refreshes its cache entry.
     *
     * @param teamName the team name
     * @param team     the team to save
     */
    private static void saveTeam(String teamName, Team team) {
        String key = teamName.toLowerCase();
        File file = new File(DATA_PATH + teamName + DATA_EXTENSION);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();

        JSONObject json = new JSONObject();
        json.put("trophies", team.trophies());
        json.put("level", team.level());
        json.put("xp", team.xp());
        json.put("owner", team.owner().toString());
        json.put("members", new JSONArray(Arrays.stream(team.members()).map(UUID::toString).toList()));
        json.put("invited", new JSONArray(Arrays.stream(team.invited()).map(UUID::toString).toList()));
        json.put("maxMembers", team.maxMembers());
        json.put("tag", team.tag());

        JSONObject upgradesJson = new JSONObject();
        team.upgrades().forEach((upgrade, level) -> upgradesJson.put(upgrade.name(), level));
        json.put("upgrades", upgradesJson);

        File tempFile = new File(file.getAbsolutePath() + ".tmp");
        try {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile))) {
                writer.write(json.toString(4));
            }
            Files.move(tempFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);


            registerTeamInternal(key, team);
        } catch (IOException e) {
            log.error("CRITICAL: Failed to save team data for {}", teamName);
            if (tempFile.exists()) tempFile.delete();
        }
    }

    /**
     * Caches a team and rebuilds its member lookup entries, recomputing its dynamic member capacity.
     *
     * @param teamKey the lower-cased team name
     * @param team    the team to register
     */
    private static void registerTeamInternal(String teamKey, Team team) {
        playerTeamLookup.values().removeIf(name -> name.equals(teamKey));

        int dynamicMax = getMaxCapacity(team);

        Team updatedTeam = new Team(
                team.trophies(),
                team.level(),
                team.xp(),
                team.owner(),
                team.members(),
                team.invited(),
                dynamicMax,
                team.tag(),
                team.upgrades()
        );

        loadedTeams.put(teamKey, updatedTeam);
        for (UUID member : team.members()) {
            playerTeamLookup.put(member, teamKey);
        }
    }

    /**
     * @param team the team
     * @return the team's maximum member count (base 4 plus its Bonus Team Member upgrades)
     */
    public static int getMaxCapacity(Team team) {
        int baseCapacity = 4;

        int bonusNodes = team.upgrades().getOrDefault(TreeUpgrade.BONUS_TEAM_MEMBER, 0);
        return baseCapacity + (int) (bonusNodes * TreeUpgrade.BONUS_TEAM_MEMBER.getValueAtLevel(1));
    }

    /**
     * @param uuid a player UUID
     * @return the lower-cased name of the player's team, or {@code null} if they have none
     */
    public static String getTeamByMember(UUID uuid) {
        return playerTeamLookup.get(uuid);
    }

    /**
     * Sets a team's trophy balance.
     *
     * @param teamName the team name
     * @param value    the new trophy balance
     */
    public static void setTrophies(String teamName, double value) {
        Team team = getTeam(teamName);
        if (team == null) return;
        modifyTeam(teamName, new Team(value, team.level(), team.xp(), team.owner(), team.members(), team.invited(), team.maxMembers(), team.tag(), team.upgrades()));
    }

    /**
     * Sets a team's level.
     *
     * @param teamName the team name
     * @param value    the new level
     */
    public static void setLevel(String teamName, int value) {
        Team team = getTeam(teamName);
        if (team == null) return;
        modifyTeam(teamName, new Team(team.trophies(), value, team.xp(), team.owner(), team.members(), team.invited(), team.maxMembers(), team.tag(), team.upgrades()));
    }

    /**
     * Sets a team's XP and checks for a resulting level-up.
     *
     * @param teamName the team name
     * @param value    the new XP
     */
    public static void setXP(String teamName, double value) {
        Team team = getTeam(teamName);
        if (team == null) return;
        modifyTeam(teamName, new Team(team.trophies(), team.level(), value, team.owner(), team.members(), team.invited(), team.maxMembers(), team.tag(), team.upgrades()));
        checkLevel(teamName);
    }

    /**
     * Sets a team's maximum member count.
     *
     * @param teamName the team name
     * @param value    the new maximum
     */
    public static void setMaxMembers(String teamName, int value) {
        Team team = getTeam(teamName);
        if (team == null) return;
        modifyTeam(teamName, new Team(team.trophies(), team.level(), team.xp(), team.owner(), team.members(), team.invited(), value, team.tag(), team.upgrades()));
    }

    /**
     * Sets a team's display tag.
     *
     * @param teamName the team name
     * @param value    the new tag
     */
    public static void setTeamTag(String teamName, String value) {
        Team team = getTeam(teamName);
        if (team == null) return;
        modifyTeam(teamName, new Team(team.trophies(), team.level(), team.xp(), team.owner(), team.members(), team.invited(), team.maxMembers(), value, team.upgrades()));
    }

    /**
     * @param teamName the team name
     * @return the team's current XP, or 0 if it doesn't exist
     */
    public static double getXP(String teamName) {
        Team team = getTeam(teamName);
        return (team != null) ? team.xp() : 0.0;
    }

    /**
     * @param teamName the team name
     * @return the XP needed for the team's next level, or -1 once it is max level
     */
    public static double getXPRequired(String teamName) {
        Team team = getTeam(teamName);
        int level = team.level();
        if (level >= 5) return -1;
        return 3000*(level+1);
    }

    /**
     * @param teamName the team name
     * @return the team's level, or 0 if it doesn't exist
     */
    public static int getLevel(String teamName) {
        Team team = getTeam(teamName);
        return (team != null) ? team.level() : 0;
    }

    /**
     * Levels a team up while it has enough XP, resetting XP to 0 each level and announcing it to
     * members (and server-wide on reaching max level).
     *
     * @param teamName the team name
     */
    private static void checkLevel(String teamName) {
        double xp = getXP(teamName);
        double xpRequired = getXPRequired(teamName);
        if (xp >= xpRequired) {
            if (xpRequired == -1) return;
            int currentLevel = getLevel(teamName);
            setLevel(teamName, currentLevel + 1);
            setXP(teamName, 0);
            UUID[] members = getTeam(teamName).members();
            Team team = getTeam(teamName);
            for (UUID member : members) {
                Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(member);
                if (player != null) {
                    player.sendMessage(miniMessage.deserialize("<light_blue><bold>TEAM LEVEL UP!<reset> <gray>Your team has reached <reset><team_level_" + getLevel(teamName) + "><gray>!"));
                    player.playSound(StaticSounds.LEVEL_UP.getSound());
                }
            }

            if (currentLevel == 4) {
                for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                    player.sendMessage(miniMessage.deserialize("<light_blue><bold>TEAM MAX LEVEL!<reset> <yellow>" + teamName + " <dark_gray>[<yellow>" + team.tag().toUpperCase() + "<dark_gray>] <gray>has reached <reset><team_level_5><gray>!"));
                }
            }
        }
    }

    /**
     * @return every loaded team
     */
    public static Collection<Team> getLoadedTeams() {
        return loadedTeams.values();
    }

    /**
     * @return the names of every loaded team
     */
    public static Collection<String> getLoadedTeamNames() {
        return loadedTeams.keySet();
    }

    /**
     * Saves every loaded team to disk.
     */
    public static void saveAllTeams() {
        loadedTeams.forEach(TeamHandler::saveTeam);
    }

    /**
     * Deletes a team from the cache, the member lookup and disk.
     *
     * @param teamName the team name
     */
    public static void removeTeam(String teamName) {
        String key = teamName.toLowerCase();

        loadedTeams.remove(key);
        playerTeamLookup.values().removeIf(name -> name.equals(key));

        File file = new File(DATA_PATH + teamName + DATA_EXTENSION);
        if (file.exists()) {
            if (!file.delete()) {
                log.error("Failed to delete team file: {}", file.getName());
            }
        }
    }

    /**
     * Loads every team file from the teams folder into the cache, creating the folder if it is missing.
     */
    public static void loadAllTeams() {
        File dir = new File(DATA_PATH);
        if (!dir.exists()) { dir.mkdirs(); return; }
        File[] files = dir.listFiles((d, name) -> name.endsWith(DATA_EXTENSION));
        if (files == null) return;
        for (File file : files) { loadTeam(file.getName().replace(DATA_EXTENSION, "")); }
    }

    /**
     * @param teamName the team name (case-insensitive)
     * @return the loaded team, or {@code null} if not loaded
     */
    public static Team getTeam(String teamName) { return loadedTeams.get(teamName.toLowerCase()); }

    /**
     * @param teamName the team name (case-insensitive)
     * @return whether a team with that name is loaded
     */
    public static boolean isTeamLoaded(String teamName) { return loadedTeams.containsKey(teamName.toLowerCase()); }

    /**
     * Parses a JSON array of UUID strings into a UUID array.
     *
     * @param array the JSON array
     * @return the parsed UUIDs
     */
    private static UUID[] uuidArrayFromJSON(JSONArray array) {
        UUID[] uuids = new UUID[array.length()];
        for (int i = 0; i < array.length(); i++) { uuids[i] = UUID.fromString(array.getString(i)); }
        return uuids;
    }
}