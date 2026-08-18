package net.minecrement.util;

import net.minestom.server.instance.block.BlockHandler;

import net.kyori.adventure.key.Key;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Block handler that preserves player-head/skull block-entity data (profile, note-block sound and
 * custom name) so placed heads keep their skin and properties.
 */
public class PlayerHeadBlockHandler implements BlockHandler {

    public static final PlayerHeadBlockHandler INSTANCE = new PlayerHeadBlockHandler();

    @Override
    public @NotNull Collection<Tag<?>> getBlockEntityTags() {
        return List.of(
                Tag.NBT("profile"),
                Tag.String("note_block_sound"),
                Tag.NBT("custom_name")
        );
    }

    @Override
    public Key getKey() {
        return Key.key("minecraft:skull");
    }

}