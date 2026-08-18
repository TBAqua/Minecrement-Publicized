package net.minecrement.regions;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads named box {@link Region}s from the {@code regions} config folder and answers spatial queries
 * against them. Regions are indexed per chunk so position lookups only test the few regions overlapping
 * the relevant chunk rather than every region.
 */
public class RegionHandler {

    private static final String REGIONS_PATH = "regions";
    private static final HashMap<String, Region> REGIONS = new HashMap<>();
    private static final Map<Long, List<Region>> REGIONS_BY_CHUNK = new HashMap<>();
    private static final Logger log = LoggerFactory.getLogger(RegionHandler.class);

    /**
     * Loads every region definition from the regions folder into memory and indexes it by chunk,
     * creating the folder if it does not exist.
     *
     * @throws IOException if a region file cannot be read
     */
    public static void loadRegions() throws IOException {

        File regionsFolder = new File(REGIONS_PATH);

        if (!regionsFolder.exists()) {
            log.warn("Regions folder not found, creating...");
            regionsFolder.mkdir();
            log.info("Regions folder created");
        }

        for (File regionFile : regionsFolder.listFiles()) {
            if (regionFile.isFile()) {

                String content = Files.readString(regionFile.toPath());

                JSONObject fullFile = new JSONObject(content);

                log.info("Loading region file: " + regionFile.getName());

                for (String key : fullFile.keySet()) {
                    JSONObject region = fullFile.getJSONObject(key);

                    log.info("Loading region: " + key + " (" + regionFile.getName() + ")");

                    int x1 = region.getJSONArray("point1").getInt(0);
                    int y1 = region.getJSONArray("point1").getInt(1);
                    int z1 = region.getJSONArray("point1").getInt(2);

                    int x2 = region.getJSONArray("point2").getInt(0);
                    int y2 = region.getJSONArray("point2").getInt(1);
                    int z2 = region.getJSONArray("point2").getInt(2);

                    Point minPoint = new Pos(
                            Math.min(x1, x2),
                            Math.min(y1, y2),
                            Math.min(z1, z2)
                    );

                    Point maxPoint = new Pos(
                            Math.max(x1, x2),
                            Math.max(y1, y2),
                            Math.max(z1, z2)
                    );

                    Region r = new Region(minPoint, maxPoint);
                    REGIONS.put(key, r);
                    indexRegion(key, r);

                }
            }
        }
    }

    /**
     * @param regionName the region name
     * @return the region with that name, or {@code null} if none
     */
    public static Region getRegion(String regionName) {
        return REGIONS.get(regionName);
    }

    /**
     * @return a snapshot list of every loaded region
     */
    public static List<Region> getRegions() {
        return new ArrayList<>(REGIONS.values());
    }

    /**
     * Returns every region containing a position, using the per-chunk index to narrow the candidates.
     *
     * @param pos the position to test
     * @return the regions containing that position
     */
    public static List<Region> getRegionsAtPos(Pos pos) {

        int chunkX = toChunk(pos.blockX());
        int chunkZ = toChunk(pos.blockZ());

        long key = getChunkKey(chunkX, chunkZ);

        List<Region> possible = REGIONS_BY_CHUNK.getOrDefault(key, List.of());
        List<Region> result = new ArrayList<>();

        for (Region region : possible) {
            int minX = Math.min(region.point1().blockX(), region.point2().blockX());
            int maxX = Math.max(region.point1().blockX(), region.point2().blockX());

            int minY = Math.min(region.point1().blockY(), region.point2().blockY());
            int maxY = Math.max(region.point1().blockY(), region.point2().blockY());

            int minZ = Math.min(region.point1().blockZ(), region.point2().blockZ());
            int maxZ = Math.max(region.point1().blockZ(), region.point2().blockZ());

            if (pos.blockX() >= minX && pos.blockX() <= maxX &&
                    pos.blockY() >= minY && pos.blockY() <= maxY &&
                    pos.blockZ() >= minZ && pos.blockZ() <= maxZ) {
                result.add(region);
            }
        }

        return result;
    }

    /**
     * Tests whether a point lies within a named region.
     *
     * @param point      the point to test
     * @param regionName the region name
     * @return {@code true} if the point is inside the region (false if the region is unknown)
     */
    public static boolean isWithinRegion(Point point, String regionName) {

        Region region = REGIONS.get(regionName);

        if (region == null) return false;

        int minX = Math.min(region.point1().blockX(), region.point2().blockX());
        int maxX = Math.max(region.point1().blockX(), region.point2().blockX());

        int minY = Math.min(region.point1().blockY(), region.point2().blockY());
        int maxY = Math.max(region.point1().blockY(), region.point2().blockY());

        int minZ = Math.min(region.point1().blockZ(), region.point2().blockZ());
        int maxZ = Math.max(region.point1().blockZ(), region.point2().blockZ());

        return point.blockX() >= minX && point.blockX() <= maxX &&
                point.blockY() >= minY && point.blockY() <= maxY &&
                point.blockZ() >= minZ && point.blockZ() <= maxZ;
    }

    /**
     * Reverse-looks-up a region's name.
     *
     * @param region the region
     * @return its registered name, or {@code null} if it is not registered
     */
    public static String getRegionNameFromRegion(Region region) {

        for (Map.Entry<String, Region> entry : REGIONS.entrySet()) {
            if (entry.getValue().equals(region)) {
                return entry.getKey();
            }
        }

        return null;

    }

    /**
     * Packs chunk coordinates into a single long key for the chunk index.
     *
     * @param chunkX the chunk X
     * @param chunkZ the chunk Z
     * @return the packed key
     */
    private static long getChunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xffffffffL);
    }

    /**
     * @param block a block coordinate
     * @return the chunk coordinate containing it
     */
    private static int toChunk(int block) {
        return block >> 4;
    }

    /**
     * Adds a region to the per-chunk index for every chunk its footprint overlaps.
     *
     * @param name   the region name
     * @param region the region
     */
    private static void indexRegion(String name, Region region) {

        int minX = Math.min(region.point1().blockX(), region.point2().blockX());
        int maxX = Math.max(region.point1().blockX(), region.point2().blockX());

        int minZ = Math.min(region.point1().blockZ(), region.point2().blockZ());
        int maxZ = Math.max(region.point1().blockZ(), region.point2().blockZ());

        int minChunkX = toChunk(minX);
        int maxChunkX = toChunk(maxX);

        int minChunkZ = toChunk(minZ);
        int maxChunkZ = toChunk(maxZ);

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {

                long key = getChunkKey(cx, cz);

                REGIONS_BY_CHUNK.computeIfAbsent(key, k -> new ArrayList<>()).add(region);
            }
        }
    }

}
