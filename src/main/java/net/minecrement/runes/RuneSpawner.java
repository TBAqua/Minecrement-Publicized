package net.minecrement.runes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.Main;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityCreature;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.entity.metadata.display.TextDisplayMeta;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.scoreboard.Team;
import net.minestom.server.scoreboard.TeamBuilder;
import net.minestom.server.tag.Tag;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Builds the in-world display for a rune station: a floating, idly-drifting item display of the
 * rune's material, a pressure-plate item the player stands on (tagged with the rune id), and a text
 * display listing the possible rolls with their odds and the open cost. A coloured scoreboard team
 * per glow colour is created once so the item display can glow in the rune's colour.
 */
public class RuneSpawner {

    private static final Random RANDOM = new Random();
    private static final MiniMessage MINI_MESSAGE = CustomMiniMessage.INSTANCE;

    private static final Map<NamedTextColor, Team> TEAMS = new HashMap<>();

    static {
        for (NamedTextColor color : NamedTextColor.NAMES.values()) {
            Team team = new TeamBuilder(color.toString().toLowerCase() + "_rune", Main.getTeamManager())
                    .teamColor(color)
                    .build();

            TEAMS.put(color, team);
        }
    }

    /**
     * Spawns the item, pressure-plate and text displays for a rune at its configured position and
     * facing, offsetting and rotating the item and text relative to the station's yaw/pitch, and
     * schedules the item display's idle drifting animation.
     *
     * @param rune the openable rune to build a station for
     */
    public static void spawn(OpenableRune rune) {
        Material material = rune.material();
        float x = rune.position()[0];
        float y = rune.position()[1];
        float z = rune.position()[2];
        float yaw = rune.position()[3];
        float pitch = rune.position()[4];
        boolean isGlowing = rune.isGlowing();
        NamedTextColor glowColor = rune.glowColor();

        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);

        double itemOffsetX = 1.0;
        double itemOffsetY = 1.0;
        double itemOffsetZ = -2.0;
        
        double textOffsetX = -2.0;
        double textOffsetY = 0.0;
        double textOffsetZ = -2.0;

        double rotatedItemX = itemOffsetX * Math.cos(yawRad) - itemOffsetZ * Math.sin(yawRad);
        double rotatedItemZ = itemOffsetX * Math.sin(yawRad) + itemOffsetZ * Math.cos(yawRad);
        
        double rotatedTextX = textOffsetX * Math.cos(yawRad) - textOffsetZ * Math.sin(yawRad);
        double rotatedTextZ = textOffsetX * Math.sin(yawRad) + textOffsetZ * Math.cos(yawRad);

        double finalItemY = itemOffsetY * Math.cos(pitchRad) - rotatedItemZ * Math.sin(pitchRad);
        double finalItemZ = itemOffsetY * Math.sin(pitchRad) + rotatedItemZ * Math.cos(pitchRad);
        
        double finalTextY = textOffsetY * Math.cos(pitchRad) - rotatedTextZ * Math.sin(pitchRad);
        double finalTextZ = textOffsetY * Math.sin(pitchRad) + rotatedTextZ * Math.cos(pitchRad);
        
        EntityCreature itemDisplay = new EntityCreature(EntityType.ITEM_DISPLAY);

        itemDisplay.editEntityMeta(ItemDisplayMeta.class, meta -> {
            meta.setItemStack(ItemStack.of(material));
            meta.setTransformationInterpolationDuration(20);
            meta.setPosRotInterpolationDuration(20);
        });

        itemDisplay.setInstance(Main.getInstanceContainer(), new Pos(x + rotatedItemX, y + 0.5 + finalItemY, z + finalItemZ, yaw, pitch));
        itemDisplay.setNoGravity(true);
        itemDisplay.setGlowing(isGlowing);
        itemDisplay.setTeam(TEAMS.get(glowColor));

        float[] currentRotation = {0f, 0f};
        float[] velocity = {1.0f / 3f, 0.3f / 2f};
        float[] targetVelocity = {1.0f / 3f, 0.3f / 2f};

        EntityCreature plate = new EntityCreature(EntityType.ITEM_DISPLAY);

        plate.editEntityMeta(ItemDisplayMeta.class, meta -> {
            meta.setItemStack(ItemStack.of(Material.LIGHT_WEIGHTED_PRESSURE_PLATE));
        });

        plate.setInstance(Main.getInstanceContainer(), new Pos(x, y+0.5, z, yaw, pitch));
        plate.setNoGravity(true);
        plate.setTag(Tag.String("rune"), rune.id());

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!itemDisplay.isActive()) return;

            if (RANDOM.nextFloat() < 0.02f) {
                targetVelocity[0] = (RANDOM.nextFloat() * 2f - 1f);
                targetVelocity[1] = (RANDOM.nextFloat() * 2f - 1f) * (1.0f / 2f);
            }

            float steerSmooth = 0.05f;

            velocity[0] += (targetVelocity[0] - velocity[0]) * steerSmooth;
            velocity[1] += (targetVelocity[1] - velocity[1]) * steerSmooth;

            currentRotation[0] += velocity[0];
            currentRotation[1] += velocity[1];

            currentRotation[1] = Math.max(-60, Math.min(60, currentRotation[1]));

            itemDisplay.teleport(
                    itemDisplay.getPosition().withView(currentRotation[0], currentRotation[1])
            );

        }).repeat(Duration.ofMillis(50)).delay(Duration.ofSeconds(5)).schedule();

        Entity text = new Entity(EntityType.TEXT_DISPLAY);

        text.editEntityMeta(TextDisplayMeta.class, meta -> {
            StringBuilder sb = new StringBuilder("\n        <medium_green><bold>")
                    .append(rune.id().toUpperCase().replace("_", " "))
                    .append("<reset>        \n\n");

            double totalWeight = rune.possibleRunes().stream()
                    .mapToDouble(Rune::weight)
                    .sum();

            rune.possibleRunes().stream()
                    .sorted((r1, r2) -> Double.compare(r2.weight(), r1.weight()))
                    .forEach(trueRune -> {
                        if (trueRune.isSecret()) return;

                        double oneInX = totalWeight / trueRune.weight();

                        String fractionStr;
                        if (oneInX < 1.05) {
                            fractionStr = "1/1";
                        } else {
                            fractionStr = "1/" + NumberFormatUtil.format(oneInX);
                        }

                        sb.append(trueRune.displayName())
                                .append(" <dark_gray>(<gray>").append(fractionStr).append("<dark_gray>)")
                                .append("\n<reset>");
                    });

            double costAmount = rune.costAmount();
            String costCurrency = rune.costCurrency();

            sb.append("\n").append("<").append(costCurrency.toLowerCase())
                    .append(":").append(costAmount).append(":none:false:true>\n");

            meta.setText(MINI_MESSAGE.deserialize(sb.toString()));
            meta.setShadow(true);
        });

        text.setInstance(Main.getInstanceContainer(), new Pos(x + rotatedTextX, y + finalTextY + 0.5, z + finalTextZ, yaw-15, pitch));
        text.setNoGravity(true);
    }
}