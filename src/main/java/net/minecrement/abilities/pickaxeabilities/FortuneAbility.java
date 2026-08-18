package net.minecrement.abilities.pickaxeabilities;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.concurrent.TimeUnit;

/**
 * Fortune Ability. While active, the player's Fortune is multiplied by 1.05x for every block broken,
 * the stacks being tracked via {@link PlayerDataKey#FORTUNE_ABILITY_STACKS}. Uncommon rarity,
 * unlocks at pickaxe level 50000.
 */
public class FortuneAbility implements PickaxeAbility {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final ItemStack ITEM = ItemStack.builder(Material.BOOK)
            .itemModel("minecraft:eye_armor_trim_smithing_template")
            .customName(miniMessage.deserialize("<!italic><medium_green>Fortune Ability"))
            .lore(
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Cooldown: <medium_red>1m"),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Active Duration: <medium_green>10s"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><gray>Multiplies your <fortune> <gray>by <white>1.05x <gray>for every block broken during active duration!"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><medium_green><bold>UNCOMMON")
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

    /** Requires pickaxe level 50000. */
    @Override
    public double getRequiredLevel() {
        return 50000;
    }

    @Override
    public String getID() {
        return "fortune";
    }

    /** Resets the per-activation Fortune stack counter to zero, then begins the active window. */
    @Override
    public boolean use(Player player) {
        PlayerData.setData(player, PlayerDataKey.FORTUNE_ABILITY_STACKS, 0L);
        return true;
    }
}
