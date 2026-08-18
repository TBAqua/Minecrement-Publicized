package net.minecrement.util;

import net.kyori.adventure.key.Key;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Block handler that preserves hanging-sign block-entity data (waxed flag and front/back text) so
 * placed hanging signs keep their contents.
 */
public class HangingSignBlockHandler implements BlockHandler {

    public static final HangingSignBlockHandler INSTANCE = new HangingSignBlockHandler();

    @Override
    public @NotNull Collection<Tag<?>> getBlockEntityTags() {
        return List.of(
                Tag.Boolean("is_waxed"),
                Tag.NBT("front_text"),
                Tag.NBT("back_text")
        );
    }

    @Override
    public Key getKey() {
        return Key.key("minecraft:hanging_sign");
    }
}
