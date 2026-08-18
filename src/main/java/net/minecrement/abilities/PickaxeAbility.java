package net.minecrement.abilities;

import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

/**
 * A pickaxe ability that a player can equip and activate. Implementations define their own
 * cooldown, active window, unlock requirement and the effect applied when triggered.
 */
public interface PickaxeAbility {

    /**
     * @return how long the player must wait between activations, in milliseconds
     */
    long getCooldown();

    /**
     * @return how long the ability stays active once triggered, in milliseconds
     */
    long getActiveDuration();

    /**
     * @return the item shown for this ability in menus
     */
    ItemStack getIcon();

    /**
     * @return the pickaxe level the player needs before this ability can be used
     */
    double getRequiredLevel();

    /**
     * @return the stable identifier used to store and look up this ability
     */
    String getID();

    /**
     * Applies the ability's effect to the player.
     *
     * @param player the player triggering the ability
     * @return {@code true} if the effect was applied and the cooldown should start
     */
    boolean use(Player player);

}
