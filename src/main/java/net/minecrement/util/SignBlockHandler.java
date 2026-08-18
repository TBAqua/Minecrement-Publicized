package net.minecrement.util;

import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.tag.Tag;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Block handler that preserves sign block-entity data (waxed flag and front/back text) so placed
 * signs keep their contents.
 */
public class SignBlockHandler implements BlockHandler {

    public static final SignBlockHandler INSTANCE = new SignBlockHandler();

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
        return Key.key("minecraft:sign");
    }
}
