package net.minecrement.util;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minecrement.util.sprite.SpriteManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the game's shared {@link MiniMessage} instance, pre-loaded with all of the custom tags used
 * throughout chat and menus: extra named colours, per-stat tags that render a coloured value with its
 * sprite icon (with optional +/-/x/^ operators and labels), a time tag, a "tiny" small-caps tag, the
 * coloured tree-node squares, the checkmark/x icons and an {@code <image:...>} tag backed by the
 * {@link SpriteManager}. The configured singleton is exposed as {@link #INSTANCE}.
 */
public class CustomMiniMessage {

    public static final MiniMessage INSTANCE = new CustomMiniMessage().getMiniMessage();

    private final MiniMessage MINI_MESSAGE;

    /**
     * Registers every custom tag resolver and builds the configured MiniMessage instance.
     */
    public CustomMiniMessage() {

        List<TagResolver> tags = new ArrayList<>();

        addColorTag(tags, "brown", 0x775533);
        addColorTag(tags, "light_gray", 0xDDDDDD);
        addColorTag(tags, "medium_gray", 0x888888);
        addColorTag(tags, "heavy_gray", 0x333333);
        addColorTag(tags, "medium_gold", 0xFFDD22);
        addColorTag(tags, "medium_red", 0xDD2222);
        addColorTag(tags, "medium_blue", 0x2222DD);
        addColorTag(tags, "light_blue", 0x55AAFF);
        addColorTag(tags, "medium_green", 0x22DD22);
        addColorTag(tags, "medium_yellow", 0xFFEE44);
        addColorTag(tags, "full_red", 0xFF0000);
        addColorTag(tags, "full_green", 0x00FF00);
        addColorTag(tags, "full_blue", 0x0000FF);
        addColorTag(tags, "full_aqua", 0x00FFFF);
        addColorTag(tags, "magenta", 0xFF00FF);
        addColorTag(tags, "full_yellow", 0xFFFF00);
        addColorTag(tags, "orange", 0xFF8800);
        addColorTag(tags, "heavy_orange", 0xFF5500);
        addColorTag(tags, "medium_magenta", 0xDD00DD);
        addColorTag(tags, "medium_purple", 0x7722DD);
        addColorTag(tags, "magenta_purple", 0xAA11DD);
        addColorTag(tags, "heavy_blue", 0x111166);

        addStatTag(tags, "pickaxe_power", "<heavy_orange>", "<sprite:\"minecraft:items\":item/fire_charge>", "Pickaxe Power");
        addStatTag(tags, "mining_speed", "<orange>", "<sprite:\"minecraft:items\":item/golden_pickaxe>", "Mining Speed");
        addStatTag(tags, "xp_yield", "<light_blue>", "<sprite:\"minecraft:items\":item/experience_bottle>", "XP Yield");
        addStatTag(tags, "walk_speed", "<light_gray>", "<sprite:gui:mob_effect/speed>", "Walk Speed");
        addStatTag(tags, "fortune", "<medium_green>", "<sprite:gui:mob_effect/luck>", "Fortune");
        addStatTag(tags, "hardness", "<full_yellow>", "<sprite:gui:mob_effect/absorption>", "Hardness");
        addStatTag(tags, "resistance", "<full_red>", "<sprite:gui:mob_effect/fire_resistance>", "Resistance");
        addStatTag(tags, "talisman_luck", "<medium_gold>", "<sprite:gui:mob_effect/unluck>", "Talisman Luck");
        addStatTag(tags, "rune_luck", "<medium_green>", "<sprite:gui:mob_effect/luck>", "Rune Luck");
        addStatTag(tags, "rune_bulk", "<light_blue>", "<sprite:gui:mob_effect/jump_boost>", "Rune Bulk");
        addStatTag(tags, "rune_speed", "<light_gray>", "<sprite:gui:mob_effect/wind_charged>", "Rune Speed");
        addStatTag(tags, "rune_clone", "<dark_green>", "<sprite:gui:mob_effect/oozing>", "Rune Clone");

        addStatTag(tags, "coins", "<medium_gold>", "<sprite:\"minecraft:items\":item/gold_ingot>", "Coins");
        addStatTag(tags, "rebirth", "<medium_red>", "<sprite:\"minecraft:items\":item/nether_wart>", "Rebirth");
        addStatTag(tags, "prestige", "<dark_purple>", "<sprite:\"minecraft:items\":item/purple_candle>", "Prestige");
        addStatTag(tags, "ascension", "<magenta>", "<sprite:\"minecraft:items\":item/end_crystal>", "Ascension");
        addStatTag(tags, "transcension", "<full_aqua>", "<sprite:\"minecraft:items\":item/breeze_spawn_egg>", "Transcension");
        addStatTag(tags, "singularity", "<full_green>", "<sprite:\"minecraft:items\":item/slime_ball>", "Singularity");
        addStatTag(tags, "purification", "<light_gray>", "<sprite:\"minecraft:items\":item/potion>", "Purification");
        addStatTag(tags, "permanence", "<medium_gray>", "<sprite:blocks:block/bedrock>", "Permanence");
        addStatTag(tags, "enchants", "<medium_purple>", "<sprite:\"minecraft:items\":item/book>", "Enchants");
        addStatTag(tags, "level", "<light_blue>", "<sprite:\"minecraft:items\":item/experience_bottle>", "Level");
        addStatTag(tags, "team_xp", "<light_blue>", "<sprite:\"minecraft:items\":item/experience_bottle>", "Team XP");
        addStatTag(tags, "team_level_0", "<full_red>", "<sprite:gui:notification/more>", "");
        addStatTag(tags, "team_level_1", "<full_red>", "<sprite:gui:notification/1>", "");
        addStatTag(tags, "team_level_2", "<full_red>", "<sprite:gui:notification/2>", "");
        addStatTag(tags, "team_level_3", "<full_red>", "<sprite:gui:notification/3>", "");
        addStatTag(tags, "team_level_4", "<full_red>", "<sprite:gui:notification/4>", "");
        addStatTag(tags, "team_level_5", "<full_red>", "<sprite:gui:notification/5>", "");
        addStatTag(tags, "team_members", "<light_gray>", "<sprite:gui:spectator/teleport_to_team>", " Team Members");
        addStatTag(tags, "trophies", "<medium_yellow>", "<sprite:\"minecraft:items\":item/bell>", "Trophies");
        addStatTag(tags, "xp", "<light_blue>", "<sprite:\"minecraft:items\":item/experience_bottle>", "XP");
        addStatTag(tags, "shard", "<medium_purple>", "<sprite:\"minecraft:items\":item/amethyst_shard>", "Shard");
        addStatTag(tags, "blocks_broken", "<heavy_gray>", "<sprite:\"minecraft:items\":item/netherite_pickaxe>", "Blocks Broken");
        addStatTag(tags, "seconds_played", "<magenta>", "<sprite:\"minecraft:items\":item/clock_00>", "Seconds Played");
        addStatTag(tags, "minutes_played", "<magenta>", "<sprite:\"minecraft:items\":item/clock_00>", "Minutes Played");
        addStatTag(tags, "hours_played", "<magenta>", "<sprite:\"minecraft:items\":item/clock_00>", "Hours Played");
        addStatTag(tags, "playtime", "<magenta>", "<sprite:\"minecraft:items\":item/clock_00>", "Playtime");
        addStatTag(tags, "ability_slots", "<medium_gray>", "<sprite:gui:container/cartography_table/locked>", "Ability Slots");
        addStatTag(tags, "mastery_xp_yield", "<medium_yellow>", "<sprite:gui:hud/heart/absorbing_hardcore_full_blinking>", "Mastery XP Yield");
        addStatTag(tags, "token", "<medium_yellow>", "<sprite:blocks:block/sunflower_front>", "Tokens");
        addStatTag(tags, "token_yield", "<medium_yellow>", "<sprite:blocks:block/sunflower_front>", "Token Yield");

        addTimeTag(tags, "time", "<magenta>", "<sprite:\"minecraft:items\":item/clock_00>", "Hours Played");

        tags.add(TagResolver.resolver("tiny", (args, ctx) -> {

            String tinyText = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";
            String normal = "abcdefghijklmnopqrstuvwxyz";
            String input = args.pop().value();

            StringBuilder converted = new StringBuilder();
            for (char c : input.toLowerCase().toCharArray()) {
                int index = normal.indexOf(c);
                converted.append(index == -1 ? c : tinyText.charAt(index));
            }

            return Tag.inserting(Component.text(converted.toString()));
        }));

        tags.add(TagResolver.resolver("x", (args, ctx) ->
                Tag.inserting(ctx.deserialize("<sprite:gui:container/beacon/cancel>"))
        ));

        tags.add(TagResolver.resolver("o", (args, ctx) ->
                Tag.inserting(ctx.deserialize("<#22DD22>⬛"))
        ));

        tags.add(TagResolver.resolver("a", (args, ctx) ->
                Tag.inserting(ctx.deserialize("<#FFEE44>⬛"))
        ));

        tags.add(TagResolver.resolver("l", (args, ctx) ->
                Tag.inserting(ctx.deserialize("<#DD2222>⬛"))
        ));

        tags.add(TagResolver.resolver("c", (args, ctx) ->
                Tag.inserting(ctx.deserialize("<#555555>⬛"))
        ));

        tags.add(TagResolver.resolver("e", (args, ctx) ->
                Tag.inserting(ctx.deserialize("<#DDDDDD>⬛"))
        ));

        tags.add(TagResolver.resolver("check", (args, ctx) ->
                Tag.inserting(ctx.deserialize("<sprite:gui:icon/checkmark>"))
        ));

        tags.add(TagResolver.resolver("image", (args, ctx) -> {
            if (!args.hasNext()) return Tag.inserting(Component.text("[image: missing name]"));
            String imageName = args.pop().value();
            return Tag.inserting(SpriteManager.buildImageComponent(imageName));
        }));

        tags.add(TagResolver.standard());

        TagResolver combined = TagResolver.resolver(
                tags
        );

        this.MINI_MESSAGE = MiniMessage.builder()
                .tags(combined)
                .build();
    }

    /**
     * Registers a named colour tag that styles its contents with a fixed hex colour.
     *
     * @param tags the resolver list to add to
     * @param name the tag name
     * @param hex  the RGB colour
     */
    private static void addColorTag(List<TagResolver> tags, String name, int hex) {
        tags.add(TagResolver.resolver(name, (args, ctx) -> Tag.styling(style -> style.color(TextColor.color(hex)))));
    }

    /**
     * Registers a stat tag that renders a stat's icon and (optionally) a coloured value. Tag arguments
     * are {@code value:operation:hasFrontText:hasEndText} — the value is abbreviated, the operation
     * picks a +/-/x/^ sign, and the flags toggle a leading/trailing label. With no value it renders
     * just the icon and label.
     *
     * @param tags               the resolver list to add to
     * @param tagName            the tag name
     * @param colorAsMiniMessage the MiniMessage colour for the stat
     * @param spriteId           the sprite tag for the stat's icon
     * @param frontEndText       the stat's label text
     */
    private static void addStatTag(List<TagResolver> tags, String tagName, String colorAsMiniMessage, String spriteId, String frontEndText) {
        tags.add(TagResolver.resolver(tagName, (args, ctx) -> {
            BigDouble value = null;
            String operation = "none";
            boolean hasFrontText = false;
            boolean hasEndText = false;

            if (args.hasNext()) {
                String rawValue = args.pop().value();
                try {
                    value = new BigDouble(rawValue);
                } catch (Exception ignored) {
                    double parsed = NumberFormatUtil.parse(rawValue);
                    if (parsed != 0) value = new BigDouble(parsed);
                }
            }

            if (args.hasNext()) {
                operation = args.pop().value();
            }

            if (args.hasNext()) {
                hasFrontText = args.pop().value().equalsIgnoreCase("true");
            }

            if (args.hasNext()) {
                hasEndText = args.pop().value().equalsIgnoreCase("true");
            }

            if (value == null) {
                Component result = ctx.deserialize(
                        "<white>" + spriteId + " " + colorAsMiniMessage + frontEndText
                );
                return Tag.inserting(result);
            }

            String valueText = NumberFormatUtil.format(value);

            String sign = switch (operation) {
                case "add" -> "+";
                case "subtract" -> "-";
                case "multiply" -> "x";
                case "power" -> "^";
                default -> "";
            };

            Component result = Component.text()
                    .append(ctx.deserialize(
                            (hasFrontText ? colorAsMiniMessage + frontEndText + " " : "") +
                                    colorAsMiniMessage + sign + valueText + "<reset>"
                    ))
                    .append(ctx.deserialize(
                            " <reset><white>" + spriteId +
                                    (hasEndText ? " " + colorAsMiniMessage + frontEndText : "")
                    ))
                    .build();

            return Tag.inserting(result);
        }));
    }

    /**
     * Registers a time tag that renders a clock icon and a seconds count formatted as {@code h/m/s}.
     * Tag arguments are {@code seconds:hasFrontText:hasEndText}.
     *
     * @param tags         the resolver list to add to
     * @param tagName      the tag name
     * @param colorTag     the MiniMessage colour for the time text
     * @param spriteId     the sprite tag for the clock icon
     * @param frontEndText the label text
     */
    private static void addTimeTag(List<TagResolver> tags, String tagName, String colorTag, String spriteId, String frontEndText) {
        tags.add(TagResolver.resolver(tagName, (args, ctx) -> {
            long totalSeconds = 0;
            boolean hasFrontText = false;
            boolean hasEndText = false;

            if (args.hasNext()) {
                try {
                    totalSeconds = (long) Double.parseDouble(args.pop().value());
                } catch (NumberFormatException ignored) {}
            }

            if (args.hasNext()) {
                hasFrontText = args.pop().value().equalsIgnoreCase("true");
            }

            if (args.hasNext()) {
                hasEndText = args.pop().value().equalsIgnoreCase("true");
            }

            long h = totalSeconds / 3600;
            long m = (totalSeconds % 3600) / 60;
            long s = totalSeconds % 60;

            StringBuilder timeStr = new StringBuilder();
            if (h > 0) timeStr.append(h).append("h ");
            if (m > 0 || h > 0) timeStr.append(m).append("m ");
            timeStr.append(s).append("s");

            Component result = Component.text()
                    .append(ctx.deserialize(
                            (hasFrontText ? colorTag + frontEndText + " " : "") +
                                    colorTag + timeStr.toString() + "<reset>"
                    ))
                    .append(ctx.deserialize(
                            " <white>" + spriteId +
                                    (hasEndText ? " " + colorTag + frontEndText : "")
                    ))
                    .build();

            return Tag.inserting(result);
        }));
    }

    /**
     * @return the configured MiniMessage instance with all custom tags registered
     */
    public MiniMessage getMiniMessage() {
        return MINI_MESSAGE;
    }
}