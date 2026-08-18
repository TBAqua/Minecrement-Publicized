package net.minecrement.npcs;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.*;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.entity.metadata.avatar.MannequinMeta;
import net.minestom.server.network.player.ResolvableProfile;
import net.minestom.server.scoreboard.Team;
import net.minestom.server.scoreboard.TeamBuilder;
import net.minestom.server.tag.Tag;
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
import java.util.Map;
import java.util.Objects;

/**
 * Loads NPC entities from the {@code npcs} config folder, spawning each at its configured position with
 * its name, scale, optional skin (for mannequins) and optional glow colour, and tagging it with its id
 * (which interaction handlers match on). A coloured scoreboard team per glow colour is created once so
 * NPCs can glow.
 */
public class NPCHandler {

    private static final String NPCS_PATH = "npcs";
    private static final HashMap<String, Entity> NPCS = new HashMap<>();
    private static final MiniMessage MINI_MESSAGE = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(NPCHandler.class);

    private static final Map<NamedTextColor, Team> TEAMS = new HashMap<>();

    static {
        for (NamedTextColor color : NamedTextColor.NAMES.values()) {
            Team team = new TeamBuilder(color.toString().toLowerCase(), Main.getTeamManager())
                    .teamColor(color)
                    .build();

            TEAMS.put(color, team);
        }
    }

    /**
     * Loads and spawns every NPC defined in the npcs folder, creating the folder if it does not exist.
     *
     * @throws IOException if an NPC file cannot be read
     */
    public static void loadNPCs() throws IOException {

        File NPCsFolder = new File(NPCS_PATH);

        if (!NPCsFolder.exists()) {
            log.warn("NPCs folder not found, creating...");
            NPCsFolder.mkdir();
            log.info("NPCs folder created");
        }

        for (File NPCFile : NPCsFolder.listFiles()) {
            if (NPCFile.isFile()) {

                String content = Files.readString(NPCFile.toPath());

                JSONObject fullFile = new JSONObject(content);

                log.info("Loading NPC file: {}", NPCFile.getName());

                for (String key : fullFile.keySet()) {
                    JSONObject npcJson = fullFile.getJSONObject(key);

                    log.info("Loading NPC: {} ({})", key, NPCFile.getName());

                    EntityType entityType = EntityType.fromKey(Key.key(npcJson.getString("type")));

                    EntityCreature entity;

                    entity = new EntityCreature(Objects.requireNonNullElse(entityType, EntityType.VILLAGER));

                    entity.set(DataComponents.CUSTOM_NAME, MINI_MESSAGE.deserialize(npcJson.getString("name")));
                    entity.setCustomNameVisible(true);
                    entity.getAttribute(Attribute.SCALE).setBaseValue(npcJson.getDouble("scale"));
                    entity.setNoGravity(true);

                    JSONArray positionJson = npcJson.getJSONArray("position");
                    Pos pos = new Pos(
                            positionJson.getDouble(0),
                            positionJson.getDouble(1),
                            positionJson.getDouble(2),
                            positionJson.getFloat(3),
                            positionJson.getFloat(4)
                    );

                    Main.getInstanceContainer().loadChunk(pos.chunkX(), pos.chunkZ());
                    entity.setInstance(Main.getInstanceContainer(), pos);

                    if (entity.getEntityType().equals(EntityType.MANNEQUIN)) {
                        if (npcJson.has("skin")) {

                            JSONObject skinJson = npcJson.getJSONObject("skin");

                            PlayerSkin playerSkin = new PlayerSkin(skinJson.getString("value"), skinJson.getString("signature"));

                            ResolvableProfile profile = new ResolvableProfile(playerSkin);

                            entity.editEntityMeta(MannequinMeta.class, mannequinMeta -> {
                                mannequinMeta.setProfile(profile);
                                mannequinMeta.setDescription(null);
                            });
                        }
                    }

                    if (npcJson.has("glow")) {
                        entity.setGlowing(true);

                        String colorText = npcJson.getString("glow").toLowerCase();

                        NamedTextColor color = NamedTextColor.NAMES.value(colorText);
                        if (color == null) {
                            color = NamedTextColor.WHITE;
                        }

                        Team team = TEAMS.get(color);
                        if (team != null) {
                            entity.setTeam(team);
                        }
                    }

                    entity.setTag(Tag.String("id"), key);

                    NPCS.put(key, entity);

                }

            }

        }

    }

    /**
     * @param key the NPC id
     * @return the NPC entity with that id, or {@code null} if none
     */
    public static Entity getNPC(String key) {
        return NPCS.get(key);
    }

}
