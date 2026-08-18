package net.minecrement.ui.custom;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticPositions;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.stats.LevelHandler;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.TeleportHandler;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.Set;

/**
 * The {@code /stats} menu, showing a target player's headline progression and combat stats. The window
 * title and self-only controls adapt to whether the viewer is looking at their own stats or another
 * player's.
 */
public class StatsGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private final Player target;

    /**
     * @param target the player whose stats are shown
     */
    public StatsGUI(Player target) {
        this.target = target;
    }

    /**
     * Builds and opens the stats menu for the target player.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        boolean isSelf = player.equals(target);
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, isSelf ? "Your Stats!" : target.getUsername() + "'s Stats!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack current = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red>Current Stats"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><coins:" + PlayerData.getData(target, PlayerDataKey.COINS) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><level:" + PlayerData.getData(target, PlayerDataKey.LEVEL) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><xp:" + PlayerData.getData(target, PlayerDataKey.XP) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><xp:" + LevelHandler.getXPRequired(target) + ":none:false:true> <light_blue>Required"),
                        miniMessage.deserialize("<!italic><rebirth:" + PlayerData.getData(target, PlayerDataKey.REBIRTH) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><prestige:" + PlayerData.getData(target, PlayerDataKey.PRESTIGE) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><ascension:" + PlayerData.getData(target, PlayerDataKey.ASCENSION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><transcension:" + PlayerData.getData(target, PlayerDataKey.TRANSCENSION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><singularity:" + PlayerData.getData(target, PlayerDataKey.SINGULARITY) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><purification:" + PlayerData.getData(target, PlayerDataKey.PURIFICATION) + ":none:false:true>")

                )
                .build();

        ItemStack seasonal = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green>Seasonal Stats"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><coins:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_COINS) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><xp:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_XP) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><rebirth:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><prestige:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><ascension:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><transcension:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><singularity:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><purification:" + PlayerData.getData(target, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><hours_played:" + (((long) PlayerData.getData(target, PlayerDataKey.SECONDS_PLAYED)) / 3600.0) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><blocks_broken:" + PlayerData.getData(target, PlayerDataKey.BLOCKS_BROKEN) + ":none:false:true>")
                )
                .build();

        ItemStack lifetime = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_blue>Lifetime Stats"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><coins:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_COINS) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><level:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_LEVEL) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><xp:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_XP) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><rebirth:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_REBIRTH) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><prestige:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_PRESTIGE) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><ascension:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_ASCENSION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><transcension:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_TRANSCENSION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><singularity:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_SINGULARITY) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><purification:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_PURIFICATION) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><hours_played:" + (((long) PlayerData.getData(target, PlayerDataKey.LIFETIME_SECONDS_PLAYED)) / 3600.0) + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><blocks_broken:" + PlayerData.getData(target, PlayerDataKey.LIFETIME_BLOCKS_BROKEN) + ":none:false:true>")
                )
                .build();

        inventory.setItemStack(10, current);
        inventory.setItemStack(13, seasonal);
        inventory.setItemStack(16, lifetime);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
        });

        return inventory;
    }

}
