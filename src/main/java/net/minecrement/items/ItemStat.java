package net.minecrement.items;

/**
 * A single stat granted by an item: which stat, how it applies, and by how much.
 *
 * @param statKey  the stat this affects
 * @param modifier how the value applies (add, multiply, subtract or power)
 * @param value    the magnitude
 */
public record ItemStat(ItemStatKey statKey, ItemStatModifier modifier, double value) {
}
