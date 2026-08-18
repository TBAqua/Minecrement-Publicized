package net.minecrement.holograms;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.AbstractDisplayMeta;
import net.minestom.server.entity.metadata.display.BlockDisplayMeta;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.entity.metadata.display.TextDisplayMeta;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minecrement.Main;
import net.minecrement.util.CustomMiniMessage;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;

/**
 * Loads display-entity holograms (text, item or block displays) from the {@code holograms} config
 * folder, spawning each at its configured position, scale and billboard mode, and keeps them looked up
 * by id (e.g. so the leaderboards can update their text).
 */
public class HologramHandler {

    private static final String HOLOGRAMS_PATH = "holograms";
    private static final HashMap<String, Entity> HOLOGRAMS = new HashMap<>();
    private static final MiniMessage MINI_MESSAGE = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(HologramHandler.class);

    /**
     * Loads and spawns every hologram defined in the holograms folder, creating the folder if it does
     * not exist.
     *
     * @throws IOException if a hologram file cannot be read
     */
    public static void loadHolograms() throws IOException {

        File hologramsFolder = new File(HOLOGRAMS_PATH);

        if (!hologramsFolder.exists()) {
            log.warn("Holograms folder not found, creating...");
            hologramsFolder.mkdir();
            log.info("Holograms folder created");
        }

        for (File hologramFile : hologramsFolder.listFiles()) {
            if (hologramFile.isFile()) {

                String content = Files.readString(hologramFile.toPath());

                JSONObject fullFile = new JSONObject(content);

                log.info("Loading hologram file: " + hologramFile.getName());

                for (String key : fullFile.keySet()) {
                    JSONObject hologramJson = fullFile.getJSONObject(key);

                    log.info("Loading hologram: " + key + " (" + hologramFile.getName() + ")");

                    if (hologramJson.has("type")) {
                        String type = hologramJson.getString("type");

                        Vec scale = new Vec(hologramJson.getDouble("scale"));
                        JSONArray positionJson = hologramJson.getJSONArray("position");
                        Pos pos = new Pos(
                                positionJson.getDouble(0),
                                positionJson.getDouble(1),
                                positionJson.getDouble(2),
                                positionJson.getFloat(3),
                                positionJson.getFloat(4)
                        );

                        AbstractDisplayMeta.BillboardConstraints billboard = AbstractDisplayMeta.BillboardConstraints.valueOf(hologramJson.getString("billboard").toUpperCase());

                        Entity hologram = null;

                        if (type.equals("text")) {

                            hologram = new Entity(EntityType.TEXT_DISPLAY);

                            JSONArray textJson = hologramJson.getJSONArray("text");

                            StringBuilder text = new StringBuilder();

                            for (int i = 0; i < textJson.length(); i++) {
                                text.append(textJson.getString(i)).append("\n");
                            }

                            hologram.editEntityMeta(TextDisplayMeta.class, meta -> {
                                meta.setText(MINI_MESSAGE.deserialize(text.toString()));
                                meta.setScale(scale);
                                meta.setBillboardRenderConstraints(billboard);
                                meta.setBackgroundColor(Integer.parseInt(hologramJson.getString("background_color"), 16));
                                meta.setShadow(hologramJson.getBoolean("text_shadow"));
                                meta.setLineWidth(1024);
                            });

                            hologram.setNoGravity(true);

                            Main.getInstanceContainer().loadChunk(pos.chunkX(), pos.chunkZ());
                            hologram.setInstance(Main.getInstanceContainer(), pos);
                        }

                        if (type.equals("item")) {

                            hologram = new Entity(EntityType.ITEM_DISPLAY);

                            hologram.editEntityMeta(ItemDisplayMeta.class, meta -> {
                                meta.setScale(scale);
                                meta.setBillboardRenderConstraints(billboard);
                                meta.setItemStack(ItemStack.builder(Material.fromKey(Key.key(hologramJson.getString("item")))).build());
                            });

                            hologram.setNoGravity(true);

                            Main.getInstanceContainer().loadChunk(pos.chunkX(), pos.chunkZ());
                            hologram.setInstance(Main.getInstanceContainer(), pos);
                        }

                        if (type.equals("block")) {

                            hologram = new Entity(EntityType.BLOCK_DISPLAY);

                            hologram.editEntityMeta(BlockDisplayMeta.class, meta -> {
                                meta.setScale(scale);
                                meta.setBillboardRenderConstraints(billboard);
                                meta.setBlockState(Block.fromKey(Key.key(hologramJson.getString("block"))));
                            });

                            hologram.setNoGravity(true);

                            Main.getInstanceContainer().loadChunk(pos.chunkX(), pos.chunkZ());
                            hologram.setInstance(Main.getInstanceContainer(), pos);
                        }

                        if (hologram == null) {
                            continue;
                        }

                        HOLOGRAMS.put(key, hologram);

                    }

                }

            }

        }

    }

    /**
     * @param key the hologram id
     * @return the hologram entity with that id, or {@code null} if none
     */
    public static Entity getHologram(String key) {
        return HOLOGRAMS.get(key);
    }

}
