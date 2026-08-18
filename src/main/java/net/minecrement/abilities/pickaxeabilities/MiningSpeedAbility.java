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
 * Mining Speed Ability. While active, multiplies the player's mining speed by 5x. Uncommon rarity,
 * unlocks at pickaxe level 125000.
 */
public class MiningSpeedAbility implements PickaxeAbility {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final ItemStack ITEM = ItemStack.builder(Material.BOOK)
            .itemModel("minecraft:ward_armor_trim_smithing_template")
            .customName(miniMessage.deserialize("<!italic><medium_green>Mining Speed Ability"))
            .lore(
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Cooldown: <medium_red>1m"),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Active Duration: <medium_green>25s"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><gray>Multiplies your <mining_speed> <gray>by <white>5x <gray>during active duration!"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><medium_green><bold>UNCOMMON")
            )
            .build();

    /** One minute between activations. */
    @Override
    public long getCooldown() {
        return TimeUnit.MINUTES.toMillis(1);
    }

    /** Stays active for twenty-five seconds. */
    @Override
    public long getActiveDuration() {
        return TimeUnit.SECONDS.toMillis(25);
    }

    @Override
    public ItemStack getIcon() {
        return ITEM;
    }

    /** Requires pickaxe level 125000. */
    @Override
    public double getRequiredLevel() {
        return 125000;
    }

    @Override
    public String getID() {
        return "mining_speed";
    }

    /** The active flag is what applies the speed boost, so this just starts the window. */
    @Override
    public boolean use(Player player) {
        return true;
    }
}
