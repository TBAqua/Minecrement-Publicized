package net.minecrement.ui.custom.prestigegui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.commands.AutoMineCommand;
import net.minecrement.items.ItemHandler;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.ActionBar;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.LogHandler;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Opens the prestige menu, showing the player's pending prestige gain and letting them prestige.
 */
public class PrestigeGUI implements InventoryGUI {

    private final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Prestige Here!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack prestigeInfo = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><dark_purple><bold>PRESTIGE INFO"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><prestige> <gray>are the second <medium_gold>Reset Layer<gray>."),
                        miniMessage.deserialize("<!italic><prestige> <gray><full_red><bold>RESET EVERYTHING <reset><!italic><gray>that <rebirth>"),
                        miniMessage.deserialize("<!italic><gray>reset as well as all your <rebirth><gray>!"),
                        miniMessage.deserialize("<!italic><prestige> <gray>grants a multiplier to your <rebirth>"),
                        miniMessage.deserialize("<!italic><gray>gained, using the same formula as what <rebirth> <gray>does with <fortune><gray>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Prestiges are gained using the formula:"),
                        miniMessage.deserialize("<!italic><medium_gold>floor(rebirth / 100B)^0.75 <gray>× <prestige> <medium_gold>Multiplier<gray>."),
                        miniMessage.deserialize("<!italic><gray>Scaling is sublinear — bulk prestiges cost slightly"),
                        miniMessage.deserialize("<!italic><gray>more per <prestige> <gray>than doing them individually.")
                )
                .build();

        BigDouble prestige = PlayerData.getData(player, PlayerDataKey.PRESTIGE);
        BigDouble seasonalPrestige = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
        BigDouble lifetimePrestige = PlayerData.getData(player, PlayerDataKey.LIFETIME_PRESTIGE);
        BigDouble rebirth = PlayerData.getData(player, PlayerDataKey.REBIRTH);
        BigDouble prestigeGained = BigDouble.ZERO;

        boolean canPrestige = rebirth.gte(1E11);

        if (canPrestige) {
            BigDouble prestigeMultiplier = Multiplier.getPrestigeMultiplier(player);
            prestigeGained = rebirth.div(1e11).pow(0.75).floor().times(prestigeMultiplier);
        }

        BigDouble rebirthMultiplierFromPrestige = Multiplier.getRebirthMultiplierFromPrestige(player);

        ItemStack prestigeItem = ItemStack.builder(canPrestige ? Material.PURPLE_CANDLE : Material.BARRIER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>PRESTIGE"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Cost per <prestige> <gray>= <rebirth:1E11><gray>."),
                        miniMessage.deserialize("<!italic><full_red>Resets <coins><gray>, <medium_green>Tools <gray>, <medium_green>Armor<gray> and <rebirth><gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <prestige:" + prestigeGained + ":none:false:true> <gray>upon prestige!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic>" + (canPrestige ? "<medium_yellow>Click to prestige" : "<red>You need <rebirth:1E11><red> to <prestige><red>."))
                )
                .build();

        ItemStack prestigeStats = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>PRESTIGE STATS"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <prestige:" + prestigeGained + ":none:false:true> <gray>upon prestigeing with your current rebirth of <rebirth:" + rebirth + ":none:false:true>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Your <prestige:" + prestige + ":none:false:true> <gray>is boosting your <rebirth> <gray>by <medium_gold>" + NumberFormatUtil.format(rebirthMultiplierFromPrestige) + "x")
                )
                .build();

        ItemStack prestigeTree = ItemStack.builder(Material.CHEST)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>PRESTIGE UPGRADE NODES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open Prestige Upgrade Nodes")
                )
                .build();

        inventory.setItemStack(11, prestigeInfo);
        inventory.setItemStack(13, prestigeItem);
        inventory.setItemStack(15, prestigeStats);
        inventory.setItemStack(31, prestigeTree);

        inventory.setTag(Tag.Boolean("custom"), true);

        BigDouble finalPrestigeGained = prestigeGained;
        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            Player eventPlayer = event.getPlayer();

            if (event.getClickedItem().equals(prestigeItem)) {
                BigDouble clickRebirth = PlayerData.getData(eventPlayer, PlayerDataKey.REBIRTH);
                BigDouble clickPrestige = PlayerData.getData(eventPlayer, PlayerDataKey.PRESTIGE);
                BigDouble clickSeasonalPrestige = PlayerData.getData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
                BigDouble clickLifetimePrestige = PlayerData.getData(eventPlayer, PlayerDataKey.LIFETIME_PRESTIGE);
                boolean clickCanPrestige = clickRebirth.gte(1E11);
                Map<String, Integer> treeUpgrades = PlayerData.getData(eventPlayer, PlayerDataKey.TREE_UPGRADES);
                double prestigeExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.76 : 0.75;
                BigDouble clickPrestigeGained = clickCanPrestige
                        ? clickRebirth.div(1e11).pow(prestigeExponent).floor().times(Multiplier.getPrestigeMultiplier(eventPlayer))
                        : BigDouble.ZERO;
                boolean doubled = clickCanPrestige && treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
                if (doubled) clickPrestigeGained = clickPrestigeGained.times(2);

                if (!clickCanPrestige) {
                    eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You need <rebirth:1E11> <red>to <prestige><red>."));
                    eventPlayer.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                PlayerData.setData(eventPlayer, PlayerDataKey.PRESTIGE, clickPrestige.add(clickPrestigeGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.LIFETIME_PRESTIGE, clickLifetimePrestige.add(clickPrestigeGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE, clickSeasonalPrestige.add(clickPrestigeGained));
                BigDouble currentHighestPrestige = PlayerData.getData(eventPlayer, PlayerDataKey.HIGHEST_PRESTIGE);
                if (clickPrestigeGained.gt(currentHighestPrestige)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.HIGHEST_PRESTIGE, clickPrestigeGained);
                }
                BigDouble currentSingularityHighestPrestige = PlayerData.getData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_PRESTIGE);
                if (clickPrestigeGained.gt(currentSingularityHighestPrestige)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_PRESTIGE, clickPrestigeGained);
                }
                PlayerData.setData(eventPlayer, PlayerDataKey.REBIRTH, BigDouble.ZERO);
                if (!treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_PRESTIGE.name())) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.COINS, BigDouble.ZERO);
                }

                PlayerData.resetGear(player);

                eventPlayer.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have prestiged for <prestige:" + clickPrestigeGained + ":none:false:true>!"));
                eventPlayer.playSound(StaticSounds.SUCCESS.getSound());
                LogHandler.logReset(eventPlayer, "prestige", clickPrestigeGained.toString());

                ItemHandler.updateInventoryItems(eventPlayer);
                PlayerData.updateTemporaryData(eventPlayer);

                if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
                    AutoMineCommand.startAutoMineTask(eventPlayer);
                } else {
                    AutoMineCommand.stopAutoMineTask(eventPlayer, true);
                }

                eventPlayer.closeInventory();
            } else if (event.getClickedItem().equals(prestigeTree)) {
                InventoryGUIHandler.openGUI(eventPlayer, new PrestigeNodesGUI());
            }

        });

        return inventory;
    }

}