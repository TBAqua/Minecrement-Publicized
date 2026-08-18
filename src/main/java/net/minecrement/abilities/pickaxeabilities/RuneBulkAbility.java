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
 * Rune Bulk Ability. While active, multiplies the player's rune bulk by a flat 5x. Rare rarity,
 * unlocks at pickaxe level 250000.
 */
public class RuneBulkAbility implements PickaxeAbility {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final ItemStack ITEM = ItemStack.builder(Material.BOOK)
            .itemModel("minecraft:wayfinder_armor_trim_smithing_template")
            .customName(miniMessage.deserialize("<!italic><medium_blue>Rune Bulk Ability"))
            .lore(
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Cooldown: <medium_red>1m"),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Active Duration: <medium_green>10s"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><gray>Multiplies your <rune_bulk> <gray>by a flat <white>5x <gray>while active!"),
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

    /** Requires pickaxe level 250000. */
    @Override
    public double getRequiredLevel() {
        return 250000;
    }

    @Override
    public String getID() {
        return "rune_bulk";
    }

    /** The active flag drives the rune bulk boost, so this just starts the window. */
    @Override
    public boolean use(Player player) {
        return true;
    }
}
