package net.minecrement.ui.custom;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticPositions;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.advancedwarp.CaveOneAdvancedWarpGUI;
import net.minecrement.ui.custom.advancedwarp.CaveTwoAdvancedWarpGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.TeleportHandler;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.Set;

/**
 * Opens the player settings/options menu of toggleable preferences.
 */
public class SettingsGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {

        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Options!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        boolean startAtTier1 = PlayerData.getData(player, PlayerDataKey.RESTART_AT_TIER_1_GEAR);

        ItemStack startAtTier1Item = ItemStack.builder(startAtTier1 ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green>Start at Tier 1 Gear"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to toggle")
                )
                .build();

        boolean runeLuckEnabled = PlayerData.getData(player, PlayerDataKey.RUNE_LUCK_ENABLED);

        ItemStack runeLuckEnabledItem = ItemStack.builder(runeLuckEnabled ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green>Rune Luck Enabled"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to toggle")
                )
                .build();

        boolean autoAbilities = PlayerData.getData(player, PlayerDataKey.AUTO_ABILITIES);

        ItemStack autoAbilitiesItem = ItemStack.builder(autoAbilities ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green>Auto Abilities"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Automatically activates abilities"),
                        miniMessage.deserialize("<!italic><gray>when their cooldown runs out."),
                        miniMessage.deserialize("<!italic><gray>Requires the <white>YOU ALL WANTED THIS <gray>upgrade."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to toggle")
                )
                .build();

        inventory.setItemStack(10, startAtTier1Item);
        inventory.setItemStack(11, runeLuckEnabledItem);
        inventory.setItemStack(12, autoAbilitiesItem);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            if (event.getClickedItem().equals(startAtTier1Item)) {
                PlayerData.setData(player, PlayerDataKey.RESTART_AT_TIER_1_GEAR, !startAtTier1);
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, new SettingsGUI());
            } else if (event.getClickedItem().equals(runeLuckEnabledItem)) {
                PlayerData.setData(player, PlayerDataKey.RUNE_LUCK_ENABLED, !runeLuckEnabled);
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, new SettingsGUI());
            } else if (event.getClickedItem().equals(autoAbilitiesItem)) {
                PlayerData.setData(player, PlayerDataKey.AUTO_ABILITIES, !autoAbilities);
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, new SettingsGUI());
            }
        });

        return inventory;
    }

}
