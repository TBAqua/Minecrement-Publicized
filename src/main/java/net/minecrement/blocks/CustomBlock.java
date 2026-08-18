package net.minecrement.blocks;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;

import java.util.HashMap;
import java.util.List;

/**
 * A mineable custom block loaded from configuration. Bundles the block's id, the underlying Minestom
 * {@link Block} state (null for "ANY" blocks that match any material), its hardness and resistance,
 * the region it belongs to, the break sound, the base Coins and XP it yields, the talismans it can
 * drop mapped to their drop chances, and its display name and menu icon.
 *
 * @param id          the unique block id
 * @param type        the Minestom block state, or {@code null} for an "ANY" block
 * @param hardness    how long the block takes to mine
 * @param resistance  the pickaxe power required to break it
 * @param region      the region this block belongs to
 * @param sound       the sound played when broken
 * @param coins       the base coin yield
 * @param xp          the base XP yield
 * @param talismans   talisman id to drop-chance mapping
 * @param displayName the human-readable name shown to players
 * @param icon        the menu icon identifier
 */
public record CustomBlock(String id, Block type, double hardness, double resistance, String region, Sound sound, double coins, double xp, HashMap<String, Double> talismans, String displayName, String icon) {

}
