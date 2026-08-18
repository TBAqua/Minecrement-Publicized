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
 * Coin Ability. While active, multiplies the player's incoming coin gain (the multiplier itself is
 * applied where coins are awarded). Common rarity, unlocks at pickaxe level 5000.
 */
public class CoinAbility implements PickaxeAbility {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final ItemStack ITEM = ItemStack.builder(Material.BOOK)
            .itemModel("minecraft:bolt_armor_trim_smithing_template")
            .customName(miniMessage.deserialize("<!italic><light_gray>Coin Ability"))
            .lore(
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Cooldown: <medium_red>1m"),
                    miniMessage.deserialize("<!italic> <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Active Duration: <medium_green>10s"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><gray>Multiplies your incoming <coins> <gray>gain by <white>10x <gray>during active duration!"),
                    miniMessage.deserialize(""),
                    miniMessage.deserialize("<!italic><light_gray><bold>COMMON")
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

    /** Requires pickaxe level 5000. */
    @Override
    public double getRequiredLevel() {
        return 5000;
    }

    @Override
    public String getID() {
        return "coin";
    }

    /**
     * No per-tick work is needed; the active flag set by the handler is what boosts coin gain, so this
     * simply reports success to start the active window.
     */
    @Override
    public boolean use(Player player) {
        return true;
    }
}
