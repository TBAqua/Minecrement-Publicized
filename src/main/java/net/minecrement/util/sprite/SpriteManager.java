package net.minecrement.util.sprite;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.minestom.server.entity.Player;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Renders arbitrary images as inline chat "sprites" by abusing player-head text components. A source
 * PNG/JPG in {@code custom_sprites/} is split into {@link #TILE_SIZE}×{@link #TILE_SIZE} tiles, each
 * baked into a 64×64 skin (in the head front-face slot) and uploaded to MineSkin; the resulting
 * texture values are cached to {@code cache.json} and assembled into a grid of head glyphs by the
 * {@code <image:name>} MiniMessage tag. Uploads are skipped for unchanged tiles via a per-tile pixel
 * hash.
 */
public class SpriteManager {

    /**
     * Side length of each source tile. A skin's head-face area is 8×8 px, so each tile is scaled down
     * to fit there.
     */
    public static final int TILE_SIZE = 16;

    private static final Path SPRITES_DIR = Path.of("custom_sprites");
    private static final Path CACHE_FILE = SPRITES_DIR.resolve("cache.json");

    private static final Logger log = LoggerFactory.getLogger(SpriteManager.class);

    /**
     * A loaded sprite: its tile dimensions and the MineSkin texture value for each {@code "col,row"}
     * tile.
     *
     * @param widthTiles    the sprite width in tiles
     * @param heightTiles   the sprite height in tiles
     * @param textureValues the texture value per tile key
     */
    public record SpriteData(int widthTiles, int heightTiles, Map<String, String> textureValues) {}

    private static final Map<String, SpriteData> sprites = new HashMap<>();

    /**
     * Loads any cached sprites into memory on startup, creating the sprites directory if needed.
     */
    public static void init() {
        try {
            Files.createDirectories(SPRITES_DIR);
        } catch (IOException e) {
            log.error("[Sprites] Cannot create custom_sprites/: {}", e.getMessage());
            return;
        }
        if (!Files.exists(CACHE_FILE)) return;
        try {
            applyCache(new JSONObject(Files.readString(CACHE_FILE)));
            log.info("[Sprites] Loaded {} sprite(s) from cache.", sprites.size());
        } catch (Exception e) {
            log.error("[Sprites] Cache load failed: {}", e.getMessage());
        }
    }

    /**
     * Entry point for {@code /loadcustomtextures}: scans and uploads sprites asynchronously, reporting
     * progress to the sender.
     *
     * @param sender the player who triggered the load
     */
    public static void loadSprites(Player sender) {
        CompletableFuture.runAsync(() -> {
            try {
                doLoad(sender);
            } catch (Exception e) {
                sendLog(sender, "[Sprites] Fatal error: " + e.getMessage());
                log.error("[Sprites] Fatal error during load", e);
            }
        });
    }

    /**
     * Scans every image in the sprites folder, uploads each changed tile to MineSkin (skipping tiles
     * whose pixel hash matches the cache), and persists the cache after each upload so a crash never
     * loses prior work. Refreshes the in-memory sprite map when done.
     *
     * @param sender the player to report progress to
     * @throws Exception if reading, uploading or writing fails
     */
    private static void doLoad(Player sender) throws Exception {
        File[] pngFiles = SPRITES_DIR.toFile().listFiles(f -> f.isFile() && isImageFile(f.getName()));
        if (pngFiles == null || pngFiles.length == 0) {
            sendLog(sender, "[Sprites] No PNG/JPG files in custom_sprites/. Add some and run again.");
            return;
        }

        JSONObject cache = Files.exists(CACHE_FILE)
                ? new JSONObject(Files.readString(CACHE_FILE))
                : new JSONObject();
        if (!cache.has("sprites")) cache.put("sprites", new JSONObject());

        int uploaded = 0, skipped = 0;

        for (File png : pngFiles) {
            String name = stripExtension(png.getName());
            BufferedImage img = ImageIO.read(png);
            if (img == null) {
                sendLog(sender, "[Sprites] Cannot read " + png.getName() + " — skipping.");
                continue;
            }

            int widthTiles  = (int) Math.ceil((double) img.getWidth()  / TILE_SIZE);
            int heightTiles = (int) Math.ceil((double) img.getHeight() / TILE_SIZE);

            JSONObject allSprites = cache.getJSONObject("sprites");
            if (!allSprites.has(name)) allSprites.put(name, new JSONObject());
            JSONObject imgCache = allSprites.getJSONObject(name);
            imgCache.put("widthTiles", widthTiles);
            imgCache.put("heightTiles", heightTiles);
            if (!imgCache.has("tiles")) imgCache.put("tiles", new JSONObject());
            JSONObject tilesCache = imgCache.getJSONObject("tiles");

            for (int row = 0; row < heightTiles; row++) {
                for (int col = 0; col < widthTiles; col++) {
                    String key  = col + "," + row;
                    int tileX   = col  * TILE_SIZE;
                    int tileY   = row  * TILE_SIZE;
                    int tileW   = Math.min(TILE_SIZE, img.getWidth()  - tileX);
                    int tileH   = Math.min(TILE_SIZE, img.getHeight() - tileY);

                    int[]  pixels = img.getRGB(tileX, tileY, tileW, tileH, null, 0, tileW);
                    String hash   = hashPixels(pixels, tileW, tileH);

                    if (tilesCache.has(key)) {
                        JSONObject cached = tilesCache.getJSONObject(key);
                        if (hash.equals(cached.optString("pixelHash")) && cached.has("textureValue")) {
                            skipped++;
                            continue;
                        }
                    }

                    sendLog(sender, "[Sprites] Uploading " + name + " [" + col + "," + row + "]...");
                    byte[] skinPng = buildSkinPng(img.getSubimage(tileX, tileY, tileW, tileH));
                    String textureValue = MineSkinClient.upload(skinPng, sender);

                    tilesCache.put(key, new JSONObject()
                            .put("pixelHash", hash)
                            .put("textureValue", textureValue));
                    uploaded++;

                    Files.writeString(CACHE_FILE, cache.toString(2));
                }
            }
        }

        applyCache(cache);
        Files.writeString(CACHE_FILE, cache.toString(2));
        sendLog(sender, "[Sprites] Done! " + uploaded + " uploaded, " + skipped + " unchanged.");
    }

    /**
     * Rebuilds the in-memory sprite map from a cache JSON object.
     *
     * @param cache the parsed cache
     */
    private static void applyCache(JSONObject cache) {
        sprites.clear();
        JSONObject allSprites = cache.optJSONObject("sprites");
        if (allSprites == null) return;

        for (String name : allSprites.keySet()) {
            JSONObject imgJson = allSprites.getJSONObject(name);
            int wt = imgJson.optInt("widthTiles", 1);
            int ht = imgJson.optInt("heightTiles", 1);

            JSONObject tilesJson = imgJson.optJSONObject("tiles");
            if (tilesJson == null) continue;

            Map<String, String> tileValues = new HashMap<>();
            for (String key : tilesJson.keySet()) {
                String tv = tilesJson.getJSONObject(key).optString("textureValue", null);
                if (tv != null) tileValues.put(key, tv);
            }
            sprites.put(name, new SpriteData(wt, ht, tileValues));
        }
    }

    /**
     * Builds the multi-line component for a loaded sprite, one head glyph per tile (missing tiles
     * render as {@code "?"}). Backs the {@code <image:name>} MiniMessage tag.
     *
     * @param imageName the sprite name
     * @return the assembled component, or a placeholder if the sprite is not loaded
     */
    public static Component buildImageComponent(String imageName) {
        SpriteData sprite = sprites.get(imageName);
        if (sprite == null) return Component.text("[sprite not loaded: " + imageName + "]");

        List<Component> rows = new ArrayList<>();
        for (int row = 0; row < sprite.heightTiles(); row++) {
            List<Component> rowFaces = new ArrayList<>();
            for (int col = 0; col < sprite.widthTiles(); col++) {
                String tv = sprite.textureValues().get(col + "," + row);
                rowFaces.add(tv != null ? faceComponent(tv) : Component.text("?"));
            }
            rows.add(Component.join(JoinConfiguration.noSeparators(), rowFaces));
        }

        if (rows.isEmpty()) return Component.empty();
        Component result = rows.get(0);
        for (int i = 1; i < rows.size(); i++) {
            result = result.append(Component.newline()).append(rows.get(i));
        }
        return result;
    }

    /**
     * Builds a player-head component from a skin texture value.
     *
     * @param textureValue the MineSkin texture value
     * @return the head component
     */
    private static Component faceComponent(String textureValue) {
        return GsonComponentSerializer.gson().deserialize(
                "{\"player\":{\"properties\":[{\"name\":\"textures\",\"value\":\"" + textureValue + "\"}]}}"
        );
    }

    /**
     * Bakes a tile into a valid 64×64 Minecraft skin, drawn (nearest-neighbour) into the 8×8 head
     * front-face UV slot. The body/limb UV rows are filled opaque black so the PNG is large enough that
     * MineSkin does not reject it for "invalid file size"; those rows are never shown by head-face text
     * components.
     *
     * @param tile the source tile image
     * @return the PNG bytes of the generated skin
     * @throws IOException if encoding fails
     */
    static byte[] buildSkinPng(BufferedImage tile) throws IOException {
        BufferedImage skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = skin.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setColor(new Color(0, 0, 0, 255));
        g.fillRect(0, 16, 64, 48);
        g.drawImage(tile, 8, 8, 8, 8, null);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(skin, "png", out);
        return out.toByteArray();
    }

    /**
     * Computes a SHA-256 hash of a tile's pixels (and dimensions), used to detect unchanged tiles and
     * skip re-uploading them.
     *
     * @param pixels the tile's ARGB pixels
     * @param w      the tile width
     * @param h      the tile height
     * @return the hex-encoded hash
     */
    private static String hashPixels(int[] pixels, int w, int h) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            ByteBuffer buf = ByteBuffer.allocate(pixels.length * 4 + 8);
            buf.putInt(w);
            buf.putInt(h);
            for (int p : pixels) buf.putInt(p);
            byte[] digest = md.digest(buf.array());
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * @param name a file name
     * @return whether the name has a supported image extension (png/jpg/jpeg)
     */
    private static boolean isImageFile(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
    }

    /**
     * @param name a file name
     * @return the name without its extension
     */
    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /**
     * Logs a message and, if a player is given, sends it to them too.
     *
     * @param player the player to message, or {@code null}
     * @param msg    the message
     */
    private static void sendLog(Player player, String msg) {
        log.info(msg);
        if (player != null) player.sendMessage(Component.text(msg));
    }
}
