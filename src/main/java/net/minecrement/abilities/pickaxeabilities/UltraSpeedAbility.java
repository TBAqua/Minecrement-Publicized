package net.minecrement.abilities.pickaxeabilities;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.concurrent.TimeUnit;

/**
 * Ultra Speed Ability. While active, raises the player's mining speed to the power of 1.1 (a
 * compounding boost rather than a flat multiplier). Rare rarity, unlocks at pickaxe level 150000.
 */
public class UltraSpeedAbility implements PickaxeAbility {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final ItemStack ITEM = ItemStack.builder(Material.BOOK)
            .itemModel("minecraft:silence_armor_trim_smithing_template")
            .customName(miniMessage.deserialize("<!italic><medium_blue>Ultra Speed Ability"))
            .lore(
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Cooldown: <medium_red>1m"),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Active Duration: <medium_green>10s"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><gray>Multiplies your <mining_speed> <gray>by <white>^1.1 <gray>during active duration!"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><medium_blue><bold>RARE")
            )
            .build();

    /** One minute between activations. */
    @Override
    public long getCooldown() {
        return TimeUnit.MINUTES.toMillis(1);
    }

    /** Stays active for ten seconds. */
    @Override
    public long getActiveDuration() {
        return TimeUnit.SECONDS.toMillis(10);
    }

    @Override
    public ItemStack getIcon() {
        return ITEM;
    }

    /** Requires pickaxe level 150000. */
    @Override
    public double getRequiredLevel() {
        return 150000;
    }

    @Override
    public String getID() {
        return "ultra_speed";
    }

    /** The active flag drives the speed exponent, so this just starts the window. */
    @Override
    public boolean use(Player player) {
        return true;
    }
}
