package net.minecrement.items;

import net.minecrement.playerdata.PlayerDataKey;

/**
 * The price of a purchasable item: an amount of a given currency.
 *
 * @param currency the currency stat the cost is paid in
 * @param value    the amount required
 */
public record ItemCost(PlayerDataKey<?> currency, double value) {
}
