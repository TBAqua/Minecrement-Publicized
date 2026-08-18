package net.minecrement.leaderboards;

import net.kyori.adventure.text.minimessage.MiniMessage;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.holograms.HologramHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.teams.Team;
import net.minecrement.teams.TeamHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Metadata;
import net.minestom.server.entity.MetadataDef;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.TextDisplayMeta;
import net.minestom.server.network.packet.server.play.EntityMetaDataPacket;
import net.minestom.server.timer.Task;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Builds, persists and displays the server's top-10 leaderboards. Each tracked player stat (and the
 * team trophy/XP boards) is recomputed from online players and loaded teams, sorted, trimmed to ten,
 * saved to {@code leaderboard.json}, and rendered onto its hologram with a spinning "card flip"
 * animation. Helpers map each stat to its colour, icon and display name.
 */
public class LeaderboardHandler {
    private static final Logger log = LoggerFactory.getLogger(LeaderboardHandler.class);
    private static final File LEADERBOARD_FILE = new File("leaderboard.json");
    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private static final Map<String, List<LeaderboardPlacement>> LEADERBOARD = new HashMap<>();
    private static final Map<Integer, Task> ACTIVE_ANIMATIONS = new ConcurrentHashMap<>();

    private static final List<PlayerDataKey<?>> TRACKED_PLAYER_STATS = List.of(
            PlayerDataKey.COINS,
            PlayerDataKey.LEVEL,
            PlayerDataKey.REBIRTH,
            PlayerDataKey.BLOCKS_BROKEN,
            PlayerDataKey.SECONDS_PLAYED,
            PlayerDataKey.SHARD,
            PlayerDataKey.PRESTIGE,
            PlayerDataKey.ASCENSION,
            PlayerDataKey.TRANSCENSION,
            PlayerDataKey.SINGULARITY
    );

    /**
     * Loads the saved leaderboards from disk into memory, replacing any current data.
     */
    public static void loadLeaderboard() {
        LEADERBOARD.clear();
        if (!LEADERBOARD_FILE.exists()) return;

        try {
            String content = Files.readString(LEADERBOARD_FILE.toPath());
            JSONObject root = new JSONObject(content);

            for (String statKey : root.keySet()) {
                List<LeaderboardPlacement> placements = new ArrayList<>();
                JSONObject statJson = root.getJSONObject(statKey);

                for (String posStr : statJson.keySet()) {
                    JSONObject entry = statJson.getJSONObject(posStr);
                    if (entry.getString("uuid").equals("none")) continue;

                    BigDouble loadedVal = new BigDouble(entry.get("value").toString());
                    String loadedFormatted = entry.has("formatted") ? entry.getString("formatted") : NumberFormatUtil.format(loadedVal);
                    placements.add(new LeaderboardPlacement(
                            Integer.parseInt(posStr),
                            loadedVal,
                            UUID.fromString(entry.getString("uuid")),
                            entry.getString("username"),
                            Rank.valueOf(entry.getString("rank")),
                            loadedFormatted
                    ));
                }
                LEADERBOARD.put(statKey.toUpperCase(), placements);
            }
        } catch (Exception e) {
            log.error("Failed to load leaderboard!", e);
        }
    }

    /**
     * Plays a 3-second spin-and-bob animation on a hologram, swapping its text to the new content at
     * the halfway point (while it faces away) so the change reads as a card flip. Cancels any animation
     * already running on that entity.
     *
     * @param entity  the hologram entity to animate
     * @param textStr the new MiniMessage text to show
     */
    private static void animateAndUpdate(Entity entity, String textStr) {
        Task existing = ACTIVE_ANIMATIONS.remove(entity.getEntityId());
        if (existing != null) existing.cancel();

        Pos origin = entity.getPosition();
        final float originYaw = origin.yaw();
        final int STEPS = 60;
        final int WINDUP_STEPS = 8;
        final double BOB = 0.3;

        EntityMetaDataPacket interpPacket = new EntityMetaDataPacket(entity.getEntityId(),
                Map.of(MetadataDef.TextDisplay.POSITION_ROTATION_INTERPOLATION_DURATION.index(), Metadata.VarInt(2)));
        entity.getViewers().forEach(p -> p.sendPacket(interpPacket));

        AtomicInteger step = new AtomicInteger(0);
        AtomicBoolean textUpdated = new AtomicBoolean(false);
        AtomicReference<Task> taskRef = new AtomicReference<>();

        Task task = MinecraftServer.getSchedulerManager().buildTask(() -> {
            int s = step.getAndIncrement();

            if (s > STEPS) {
                entity.teleport(origin);
                Task t = taskRef.get();
                if (t != null) t.cancel();
                ACTIVE_ANIMATIONS.remove(entity.getEntityId());
                return;
            }

            float relYaw;
            if (s <= WINDUP_STEPS) {
                float p = s / (float) WINDUP_STEPS;
                float eased = 1f - (1f - p) * (1f - p);
                relYaw = -30f * eased;
            } else {
                float p = (s - WINDUP_STEPS) / (float) (STEPS - WINDUP_STEPS);
                float eased = p < 0.5f
                        ? 4f * p * p * p
                        : 1f - (float) Math.pow(-2f * p + 2f, 3) / 2f;
                relYaw = -30f + 1110f * eased;
            }

            double bob = Math.sin((s / (float) STEPS) * Math.PI) * BOB;

            entity.teleport(origin.add(0, bob, 0).withYaw(originYaw + relYaw));

            if (!textUpdated.get() && relYaw >= 180f) {
                textUpdated.set(true);
                String captured = textStr;
                entity.editEntityMeta(TextDisplayMeta.class,
                        meta -> meta.setText(miniMessage.deserialize(captured)));
            }
        }).repeat(Duration.ofMillis(50)).schedule();

        taskRef.set(task);
        ACTIVE_ANIMATIONS.put(entity.getEntityId(), task);
    }

    /**
     * Writes the current leaderboards to {@code leaderboard.json}.
     */
    public static void saveLeaderboard() {
        JSONObject root = new JSONObject();
        LEADERBOARD.forEach((stat, placements) -> {
            JSONObject statJson = new JSONObject();
            for (LeaderboardPlacement p : placements) {
                JSONObject entry = new JSONObject();
                entry.put("uuid", p.uuid().toString());
                entry.put("value", p.sortValue().toString());
                entry.put("formatted", p.formattedValue());
                entry.put("username", p.username());
                entry.put("rank", p.rank().name());
                statJson.put(String.valueOf(p.position()), entry);
            }
            root.put(stat.toLowerCase(), statJson);
        });

        try {
            Files.writeString(LEADERBOARD_FILE.toPath(), root.toString(2));
        } catch (IOException e) {
            log.error("Could not save leaderboard!", e);
        }
    }

    /**
     * Recomputes every tracked player and team leaderboard, renders each onto its hologram (with the
     * flip animation) and saves the results.
     */
    public static void updateLeaderboards() {
        for (PlayerDataKey<?> stat : TRACKED_PLAYER_STATS) {
            updatePlayerInternals(stat);
        }

        updateTeamInternals();

        Map<String, String> hologramToStat = new HashMap<>(Map.of(
                "coins_leaderboard", "COINS",
                "level_leaderboard", "LEVEL",
                "rebirth_leaderboard", "REBIRTH",
                "blocks_broken_leaderboard", "BLOCKS_BROKEN",
                "play_time_leaderboard", "SECONDS_PLAYED",
                "shard_leaderboard", "SHARD",
                "prestige_leaderboard", "PRESTIGE",
                "ascension_leaderboard", "ASCENSION",
                "team_trophies_leaderboard", "TEAM_TROPHIES",
                "team_xp_leaderboard", "TEAM_XP"
        ));
        hologramToStat.put("transcension_leaderboard", "TRANSCENSION");
        hologramToStat.put("singularity_leaderboard", "SINGULARITY");

        hologramToStat.forEach((hologramId, statKey) -> {
            Entity entity = HologramHandler.getHologram(hologramId);
            if (entity == null) return;

            List<LeaderboardPlacement> placements = LEADERBOARD.getOrDefault(statKey, new ArrayList<>());
            StringBuilder builder = new StringBuilder();

            String color = getStatColor(statKey);
            String icon = getStatIcon(statKey);
            String statName = getStatName(statKey);

            builder.append("\n").append(statName).append(" ").append(color).append("Leaderboard\n\n");

            for (int i = 1; i <= 10; i++) {
                if (i <= placements.size()) {
                    LeaderboardPlacement p = placements.get(i - 1);
                    String name = p.username();
                    String rankDisplay = statKey.startsWith("TEAM") ? "" : p.rank().getDisplayName() + " ";
                    String suffix = statKey.equals("SECONDS_PLAYED") ? "h" : "";

                    builder.append(color).append("#").append(i).append(" ").append("<light_gray>")
                            .append(rankDisplay).append(name).append(" ").append(color)
                            .append(p.formattedValue()).append(suffix).append(" <reset> ").append(icon).append("\n");
                } else {
                    builder.append(color).append("#").append(i).append(" ").append("<light_gray>--- --- ").append(icon).append("\n");
                }
            }

            builder.append("\n<light_gray><tiny:refreshes every minute!>");
            animateAndUpdate(entity, builder.toString());
        });

        saveLeaderboard();
    }

    /**
     * Refreshes one player-stat leaderboard from the online players' current values (playtime is shown
     * in hours), then re-sorts and trims it.
     *
     * @param stat the stat to update
     */
    private static void updatePlayerInternals(PlayerDataKey<?> stat) {
        List<LeaderboardPlacement> placements = LEADERBOARD.computeIfAbsent(stat.name(), k -> new ArrayList<>());
        Collection<Player> onlinePlayers = MinecraftServer.getConnectionManager().getOnlinePlayers();

        for (Player player : onlinePlayers) {
            Object rawValue = PlayerData.getData(player, stat);
            BigDouble sortValue;
            String formattedValue;
            if (rawValue instanceof BigDouble bd) {
                sortValue = bd;
                formattedValue = stat.equals(PlayerDataKey.SECONDS_PLAYED)
                        ? NumberFormatUtil.format(bd.toDouble() / 3600)
                        : NumberFormatUtil.format(bd);
            } else {
                double dv = ((Number) rawValue).doubleValue();
                sortValue = new BigDouble(dv);
                formattedValue = stat.equals(PlayerDataKey.SECONDS_PLAYED)
                        ? NumberFormatUtil.format(dv / 3600)
                        : NumberFormatUtil.format(dv);
            }
            UUID uuid = player.getUuid();
            placements.removeIf(p -> p.uuid().equals(uuid));
            placements.add(new LeaderboardPlacement(-1, sortValue, uuid, player.getUsername(), PlayerData.getData(player, PlayerDataKey.RANK), formattedValue));
        }

        finalizePlacements(stat.name(), placements);
    }

    /**
     * Rebuilds the team trophy and XP leaderboards from the loaded teams, then sorts and trims them.
     */
    private static void updateTeamInternals() {
        List<LeaderboardPlacement> trophyPlacements = LEADERBOARD.computeIfAbsent("TEAM_TROPHIES", k -> new ArrayList<>());
        List<LeaderboardPlacement> xpPlacements = LEADERBOARD.computeIfAbsent("TEAM_XP", k -> new ArrayList<>());

        trophyPlacements.clear();
        xpPlacements.clear();

        for (String teamName : TeamHandler.getLoadedTeamNames()) {
            Team team = TeamHandler.getTeam(teamName);
            if (team == null) continue;

            String displayName = teamName.substring(0, 1).toUpperCase() + teamName.substring(1).toLowerCase();

            trophyPlacements.add(new LeaderboardPlacement(-1, new BigDouble(team.trophies()), team.owner(), displayName, Rank.DEFAULT, NumberFormatUtil.format(team.trophies())));
            xpPlacements.add(new LeaderboardPlacement(-1, new BigDouble(team.xp()), team.owner(), displayName, Rank.DEFAULT, NumberFormatUtil.format(team.xp())));
        }

        finalizePlacements("TEAM_TROPHIES", trophyPlacements);
        finalizePlacements("TEAM_XP", xpPlacements);
    }

    /**
     * Sorts placements descending by value, keeps the top ten, assigns their 1-based positions and
     * stores the result.
     *
     * @param key        the leaderboard key
     * @param placements the placements to finalize
     */
    private static void finalizePlacements(String key, List<LeaderboardPlacement> placements) {
        placements.sort(Comparator.comparing(LeaderboardPlacement::sortValue).reversed());
        List<LeaderboardPlacement> top10 = new ArrayList<>();
        int limit = Math.min(placements.size(), 10);

        for (int i = 0; i < limit; i++) {
            LeaderboardPlacement old = placements.get(i);
            top10.add(new LeaderboardPlacement(i + 1, old.sortValue(), old.uuid(), old.username(), old.rank(), old.formattedValue()));
        }
        LEADERBOARD.put(key, top10);
    }

    /**
     * @param statKey the leaderboard stat key
     * @return the MiniMessage colour used for that stat's board
     */
    private static String getStatColor(String statKey) {
        return switch (statKey) {
            case "COINS" -> "<medium_gold>";
            case "LEVEL", "TEAM_XP" -> "<light_blue>";
            case "REBIRTH" -> "<medium_red>";
            case "BLOCKS_BROKEN" -> "<heavy_gray>";
            case "SECONDS_PLAYED", "ASCENSION" -> "<magenta>";
            case "TRANSCENSION" -> "<full_aqua>";
            case "SINGULARITY" -> "<full_green>";
            case "SHARD" -> "<medium_purple>";
            case "PRESTIGE" -> "<dark_purple>";
            case "TEAM_TROPHIES" -> "<medium_yellow>";
            default -> "<white>";
        };
    }

    /**
     * @param statKey the leaderboard stat key
     * @return the sprite tag for that stat's icon
     */
    private static String getStatIcon(String statKey) {
        return switch (statKey) {
            case "COINS" -> "<sprite:\"minecraft:items\":item/gold_ingot>";
            case "LEVEL", "TEAM_XP" -> "<sprite:\"minecraft:items\":item/experience_bottle>";
            case "REBIRTH" -> "<sprite:\"minecraft:items\":item/nether_wart>";
            case "BLOCKS_BROKEN" -> "<sprite:\"minecraft:items\":item/netherite_pickaxe>";
            case "SECONDS_PLAYED" -> "<sprite:\"minecraft:items\":item/clock_00>";
            case "SHARD" -> "<sprite:\"minecraft:items\":item/amethyst_shard>";
            case "PRESTIGE" -> "<sprite:\"minecraft:items\":item/purple_candle>";
            case "ASCENSION" -> "<sprite:\"minecraft:items\":item/end_crystal>";
            case "TEAM_TROPHIES" -> "<sprite:\"minecraft:items\":item/bell>";
            case "TRANSCENSION" -> "<sprite:\"minecraft:items\":item/breeze_spawn_egg>";
            case "SINGULARITY" -> "<sprite:\"minecraft:items\":item/slime_ball>";
            default -> "";
        };
    }

    /**
     * @param statKey the leaderboard stat key
     * @return the MiniMessage stat tag used as the board's title
     */
    private static String getStatName(String statKey) {
        return switch (statKey) {
            case "COINS" -> "<coins>";
            case "LEVEL" -> "<level>";
            case "REBIRTH" -> "<rebirth>";
            case "BLOCKS_BROKEN" -> "<blocks_broken>";
            case "SECONDS_PLAYED" -> "<playtime>";
            case "SHARD" -> "<shard>";
            case "PRESTIGE" -> "<prestige>";
            case "ASCENSION" -> "<ascension>";
            case "TEAM_TROPHIES" -> "<trophies>";
            case "TEAM_XP" -> "<team_xp>";
            case "TRANSCENSION" -> "<transcension>";
            case "SINGULARITY" -> "<singularity>";
            default -> "<" + statKey.toLowerCase() + ">";
        };
    }
}