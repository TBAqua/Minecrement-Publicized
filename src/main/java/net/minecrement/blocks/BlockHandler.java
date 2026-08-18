package net.minecrement.blocks;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.minecrement.Main;
import net.minecrement.items.ItemHandler;
import net.minecrement.items.ItemStat;
import net.minecrement.items.ItemStatKey;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Loads and stores every {@link CustomBlock} defined in the {@code blocks} configuration folder, and
 * provides lookups by id and by material. Blocks are indexed by id, and also grouped by their
 * Minestom material (with "ANY" blocks kept in a separate list that matches every material).
 */
public class BlockHandler {

    private static final String BLOCKS_PATH = "blocks";
    private static final HashMap<String, CustomBlock> BLOCKS = new HashMap<>();
    private static final HashMap<Material, List<CustomBlock>> CUSTOM_BLOCK_MATERIALS = new HashMap<>();
    private static final List<CustomBlock> ANY_BLOCKS = new ArrayList<>();
    private static final Logger log = LoggerFactory.getLogger(BlockHandler.class);

    /**
     * Reads every block definition from the blocks folder into memory, creating the folder if it does
     * not exist. Each entry is parsed into a {@link CustomBlock} (including its optional talisman drop
     * table and icon), registered by id, and indexed either as an "ANY" block or under its material.
     * Blocks whose type key cannot be resolved are logged and skipped.
     *
     * @throws IOException if a block file cannot be read
     */
    public static void loadBlocks() throws IOException {

        File blocksFolder = new File(BLOCKS_PATH);

        if (!blocksFolder.exists()) {
            log.warn("Blocks folder not found, creating...");
            blocksFolder.mkdir();
            log.info("Blocks folder created");
        }

        for (File blockFile : blocksFolder.listFiles()) {
            if (blockFile.isFile()) {

                String content = Files.readString(blockFile.toPath());

                JSONObject fullFile = new JSONObject(content);

                log.info("Loading block file: {}", blockFile.getName());

                for (String key : fullFile.keySet()) {
                    JSONObject block = fullFile.getJSONObject(key);

                    log.info("Loading block: {} ({})", key, blockFile.getName());

                    String typeStr = block.getString("type");
                    boolean isAny = typeStr.equalsIgnoreCase("ANY");
                    Block type = null;

                    if (!isAny) {
                        try {
                            type = Block.fromKey(Key.key(typeStr)).defaultState();
                        } catch (NullPointerException e) {
                            log.warn("Block key not found: {}", key);
                            continue;
                        }
                    }

                    Sound sound = Sound.sound(
                            Key.key(block.getString("sound_id")),
                            Sound.Source.VOICE,
                            100,
                            block.getFloat("sound_pitch")
                    );

                    String icon = block.has("icon") ? block.getString("icon") : null;

                    CustomBlock customBlock;

                    if (block.has("talismans")) {
                        JSONArray blockTalismans = block.getJSONArray("talismans");

                        HashMap<String, Double> talismans = new HashMap<>();

                        for (int i = 0; i < blockTalismans.length(); i++) {
                            String talisman = blockTalismans.getString(i);
                            List<ItemStat> itemStats = ItemHandler.getItemDataFromString(talisman);
                            double chance = 100;
                            for (ItemStat itemStat : itemStats != null ? itemStats : List.<ItemStat>of()) {
                                if (itemStat.statKey().equals(ItemStatKey.TALISMAN_DROP_CHANCE)) {
                                    chance = itemStat.value();
                                    break;
                                }
                            }
                            talismans.put(talisman, chance);
                        }

                        customBlock = new CustomBlock(key,
                                type,
                                block.getDouble("hardness"),
                                block.getDouble("resistance"),
                                block.getString("region"),
                                sound,
                                block.getDouble("coins"),
                                block.getDouble("xp"),
                                talismans,
                                block.getString("display_name"),
                                icon
                        );
                    } else {
                        customBlock = new CustomBlock(key,
                                type,
                                block.getDouble("hardness"),
                                block.getDouble("resistance"),
                                block.getString("region"),
                                sound,
                                block.getDouble("coins"),
                                block.getDouble("xp"),
                                new HashMap<>(),
                                block.getString("display_name"),
                                icon
                        );
                    }

                    BLOCKS.put(key, customBlock);

                    if (isAny) {
                        ANY_BLOCKS.add(customBlock);
                    } else {
                        CUSTOM_BLOCK_MATERIALS.computeIfAbsent(type.registry().material(), k -> new ArrayList<>()).add(customBlock);
                    }

                }
            }
        }
    }

    /**
     * @param blockName the block id
     * @return the registered block with that id, or {@code null} if none exists
     */
    public static CustomBlock getBlock(String blockName) {
        return BLOCKS.get(blockName);
    }

    /**
     * @return a snapshot list of every registered block
     */
    public static List<CustomBlock> getBlocks() {
        return new ArrayList<>(BLOCKS.values());
    }

    /**
     * Returns the blocks that can appear for a given material: those registered under that material
     * plus all "ANY" blocks.
     *
     * @param material the material to look up
     * @return the matching blocks
     */
    public static List<CustomBlock> getBlocksByMaterial(Material material) {
        List<CustomBlock> result = new ArrayList<>(CUSTOM_BLOCK_MATERIALS.getOrDefault(material, List.of()));
        result.addAll(ANY_BLOCKS);
        return result;
    }
    
}
