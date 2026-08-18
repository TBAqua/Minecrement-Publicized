package net.minecrement.abilities.pickaxeabilities;

import net.minecrement.abilities.PickaxeAbility;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * Placeholder ability returned for empty loadout slots. It has no cooldown, no effect and an air
 * icon, so it can be handled like any other ability without special-casing the empty case.
 */
public class EmptyAbility implements PickaxeAbility {

    private static final ItemStack ITEM = ItemStack.builder(Material.AIR).build();

    @Override
    public long getCooldown() {
        return 0;
    }

    @Override
    public long getActiveDuration() {
        return 0;
    }

    @Override
    public ItemStack getIcon() {
        return ITEM;
    }

    @Override
    public double getRequiredLevel() {
        return 0;
    }

    @Override
    public String getID() {
        return "empty";
    }

    /** Does nothing and never activates. */
    @Override
    public boolean use(Player player) {
        return false;
    }
}
