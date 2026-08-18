package net.minecrement.ui.custom.ascensiongui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.commands.AutoMineCommand;
import net.minecrement.items.ItemHandler;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.ActionBar;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.LogHandler;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Opens the ascension menu, showing the player's pending ascension gain and letting them ascend.
 */
public class AscensionGUI implements InventoryGUI {

    private final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Ascend Here!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack ascensionInfo = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><dark_purple><bold>ASCENSION INFO"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><ascension> <gray>are the third <medium_gold>Reset Layer<gray>."),
                        miniMessage.deserialize("<!italic><ascension> <gray><full_red><bold>RESET EVERYTHING <reset><!italic><gray>that <prestige>"),
                        miniMessage.deserialize("<!italic><gray>reset as well as all your <prestige><gray>!"),
                        miniMessage.deserialize("<!italic><ascension> <gray>grants a multiplier to your <prestige>"),
                        miniMessage.deserialize("<!italic><gray>gained, using the same formula as what <prestige> <gray>does with <rebirth><gray>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Ascensions are gained using the formula:"),
                        miniMessage.deserialize("<!italic><medium_gold>floor(prestige / 1M)^0.5 <gray>× <ascension> <medium_gold>Multiplier<gray>."),
                        miniMessage.deserialize("<!italic><gray>Scaling is sublinear — bulk ascensions cost slightly"),
                        miniMessage.deserialize("<!italic><gray>more per <ascension> <gray>than doing them individually.")
                )
                .build();

        BigDouble ascension = PlayerData.getData(player, PlayerDataKey.ASCENSION);
        BigDouble seasonalAscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
        BigDouble lifetimeAscension = PlayerData.getData(player, PlayerDataKey.LIFETIME_ASCENSION);
        BigDouble prestige = PlayerData.getData(player, PlayerDataKey.PRESTIGE);
        BigDouble ascensionGained = BigDouble.ZERO;

        boolean canAscension = prestige.gte(1E6);

        if (canAscension) {
            BigDouble ascensionMultiplier = Multiplier.getAscensionMultiplier(player);
            ascensionGained = prestige.div(1e6).pow(0.5).floor().times(ascensionMultiplier);
        }

        BigDouble prestigeMultiplierFromAscension = Multiplier.getPrestigeMultiplierFromAscensions(player);

        ItemStack ascensionItem = ItemStack.builder(canAscension ? Material.END_CRYSTAL : Material.BARRIER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><magenta_purple><bold>ASCENSION"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Cost per <ascension> <gray>= <prestige:1E6><gray>."),
                        miniMessage.deserialize("<!italic><full_red>Resets <coins><gray>, <medium_green>Tools <gray>, <medium_green>Armor<gray>, <rebirth><gray> and <prestige><gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <ascension:" + ascensionGained + ":none:false:true> <gray>upon ascension!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic>" + (canAscension ? "<medium_yellow>Click to ascension" : "<red>You need <prestige:1E6><red> to <ascension><red>."))
                )
                .build();

        ItemStack ascensionStats = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>ASCENSION STATS"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <ascension:" + ascensionGained + ":none:false:true> <gray>upon ascension with your current prestige of <prestige:" + prestige + ":none:false:true>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Your <ascension:" + ascension + ":none:false:true> <gray>is boosting your <prestige> <gray>by <medium_gold>" + NumberFormatUtil.format(prestigeMultiplierFromAscension) + "x")
                )
                .build();

        ItemStack ascensionTree = ItemStack.builder(Material.CHEST)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>ASCENSION UPGRADE NODES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open Ascension Upgrade Nodes")
                )
                .build();

        inventory.setItemStack(11, ascensionInfo);
        inventory.setItemStack(13, ascensionItem);
        inventory.setItemStack(15, ascensionStats);
        inventory.setItemStack(31, ascensionTree);

        inventory.setTag(Tag.Boolean("custom"), true);

        BigDouble finalAscensionGained = ascensionGained;
        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            Player eventPlayer = event.getPlayer();

            if (event.getClickedItem().equals(ascensionItem)) {
                BigDouble clickPrestige = PlayerData.getData(eventPlayer, PlayerDataKey.PRESTIGE);
                BigDouble clickAscension = PlayerData.getData(eventPlayer, PlayerDataKey.ASCENSION);
                BigDouble clickSeasonalAscension = PlayerData.getData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
                BigDouble clickLifetimeAscension = PlayerData.getData(eventPlayer, PlayerDataKey.LIFETIME_ASCENSION);
                boolean clickCanAscension = clickPrestige.gte(1E6);
                Map<String, Integer> treeUpgrades = PlayerData.getData(eventPlayer, PlayerDataKey.TREE_UPGRADES);
                double ascensionExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.51 : 0.5;
                BigDouble clickAscensionGained = clickCanAscension
                        ? clickPrestige.div(1e6).pow(ascensionExponent).floor().times(Multiplier.getAscensionMultiplier(eventPlayer))
                        : BigDouble.ZERO;
                boolean doubled = clickCanAscension && treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
                if (doubled) clickAscensionGained = clickAscensionGained.times(2);

                if (!clickCanAscension) {
                    eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You need <prestige:1E6> <red>to <ascension><red>."));
                    eventPlayer.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                PlayerData.setData(eventPlayer, PlayerDataKey.ASCENSION, clickAscension.add(clickAscensionGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.LIFETIME_ASCENSION, clickLifetimeAscension.add(clickAscensionGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION, clickSeasonalAscension.add(clickAscensionGained));
                BigDouble currentHighestAscension = PlayerData.getData(eventPlayer, PlayerDataKey.HIGHEST_ASCENSION);
                if (clickAscensionGained.gt(currentHighestAscension)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.HIGHEST_ASCENSION, clickAscensionGained);
                }
                BigDouble currentSingularityHighestAscension = PlayerData.getData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_ASCENSION);
                if (clickAscensionGained.gt(currentSingularityHighestAscension)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_ASCENSION, clickAscensionGained);
                }
                PlayerData.setData(eventPlayer, PlayerDataKey.PRESTIGE, BigDouble.ZERO);
                if (!treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_ASCENSION.name())) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.REBIRTH, BigDouble.ZERO);
                    PlayerData.setData(eventPlayer, PlayerDataKey.COINS, BigDouble.ZERO);
                }

                PlayerData.resetGear(eventPlayer);

                ItemStack ascPickaxe = ItemHandler.getPhysicalItemFromString("pickaxe_1");
                eventPlayer.getInventory().setItemStack(0, ascPickaxe);
                eventPlayer.setItemInMainHand(ascPickaxe);
                eventPlayer.setHelmet(ItemHandler.getPhysicalItemFromString("helmet_1"));
                eventPlayer.setChestplate(ItemHandler.getPhysicalItemFromString("chestplate_1"));
                eventPlayer.setLeggings(ItemHandler.getPhysicalItemFromString("leggings_1"));
                eventPlayer.setBoots(ItemHandler.getPhysicalItemFromString("boots_1"));

                eventPlayer.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have ascensiond for <ascension:" + clickAscensionGained + ":none:false:true>!"));
                eventPlayer.playSound(StaticSounds.SUCCESS.getSound());
                LogHandler.logReset(eventPlayer, "ascension", clickAscensionGained.toString());

                ItemHandler.updateInventoryItems(eventPlayer);
                PlayerData.updateTemporaryData(eventPlayer);

                if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
                    AutoMineCommand.startAutoMineTask(eventPlayer);
                } else {
                    AutoMineCommand.stopAutoMineTask(eventPlayer, true);
                }

                eventPlayer.closeInventory();
            } else if (event.getClickedItem().equals(ascensionTree)) {
                InventoryGUIHandler.openGUI(eventPlayer, new AscensionNodesGUI());
            }

        });

        return inventory;
    }

}