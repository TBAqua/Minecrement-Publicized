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
 * Shard Finder Ability. While active, multiplies the player's chance to find shards by 3x. Epic
 * rarity with a long one-hour cooldown and a ten-minute active window; unlocks at pickaxe level
 * 10000.
 */
public class ShardFinderAbility implements PickaxeAbility {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final ItemStack ITEM = ItemStack.builder(Material.BOOK)
            .itemModel("minecraft:spire_armor_trim_smithing_template")
            .customName(miniMessage.deserialize("<!italic><magenta_purple>Shard Finder Ability"))
            .lore(
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Cooldown: <medium_red>1h"),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Active Duration: <medium_green>10m"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><gray>Multiplies your chance to get <shard> <gray>by <white>3x <gray>during active duration!"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><magenta_purple><bold>EPIC")
            )
            .build();

    /** One hour between activations. */
    @Override
    public long getCooldown() {
        return TimeUnit.HOURS.toMillis(1);
    }

    /** Stays active for ten minutes. */
    @Override
    public long getActiveDuration() {
        return TimeUnit.MINUTES.toMillis(10);
    }

    @Override
    public ItemStack getIcon() {
        return ITEM;
    }

    /** Requires pickaxe level 10000. */
    @Override
    public double getRequiredLevel() {
        return 10000;
    }

    @Override
    public String getID() {
        return "shard";
    }

    /** The active flag drives the boosted shard chance, so this just starts the window. */
    @Override
    public boolean use(Player player) {
        return true;
    }
}
