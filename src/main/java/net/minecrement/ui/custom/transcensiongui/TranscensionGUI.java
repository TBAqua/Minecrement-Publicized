package net.minecrement.ui.custom.transcensiongui;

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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Opens the transcension menu, showing the player's pending transcension gain and letting them transcend.
 */
public class TranscensionGUI implements InventoryGUI {

    private final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Transcend Here!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack transcensionInfo = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_aqua><bold>TRANSCENSION INFO"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><transcension> <gray>are the fourth <medium_gold>Reset Layer<gray>."),
                        miniMessage.deserialize("<!italic><transcension> <gray><full_red><bold>RESETS <reset><!italic><medium_green>Tools<gray>, <medium_green>Armor<gray>, <rebirth> <gray>and <ascension><gray>."),
                        miniMessage.deserialize("<!italic><gray><coins> <gray>and <prestige> <gray>are <medium_green>kept<gray>."),
                        miniMessage.deserialize("<!italic><transcension> <gray>grants a multiplier to your <ascension>"),
                        miniMessage.deserialize("<!italic><gray>gained, using the same formula as what <ascension> <gray>does with <prestige><gray>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Transcensions are gained using the formula:"),
                        miniMessage.deserialize("<!italic><medium_gold>floor(ascensions / 10M)^0.3 <gray>× <transcension> <medium_gold>Multiplier<gray>.")
                )
                .build();

        BigDouble transcension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);
        BigDouble seasonalTranscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);
        BigDouble lifetimeTranscension = PlayerData.getData(player, PlayerDataKey.LIFETIME_TRANSCENSION);
        BigDouble ascension = PlayerData.getData(player, PlayerDataKey.ASCENSION);
        BigDouble transcensionGained = BigDouble.ZERO;
        Map<String, Integer> displayTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);

        boolean canTranscension = ascension.gte(1E7);

        if (canTranscension) {
            BigDouble transcensionMultiplier = Multiplier.getTranscensionMultiplier(player);
            double displayExponent = displayTreeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.31 : 0.3;
            transcensionGained = ascension.div(1e7).pow(displayExponent).floor().times(transcensionMultiplier);
        }

        BigDouble ascensionMultiplierFromTranscension = Multiplier.getAscensionMultiplierFromTranscensions(player);
        BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);

        ItemStack transcensionItem = ItemStack.builder(canTranscension ? Material.NETHER_STAR : Material.BARRIER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_aqua><bold>TRANSCENSION"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Cost per <transcension> <gray>= <ascension:1E7><gray>."),
                        miniMessage.deserialize("<!italic><full_red>Resets <medium_green>Tools <gray>, <medium_green>Armor<gray>, <rebirth> <gray>and <ascension><gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <transcension:" + transcensionGained + ":none:false:true> <gray>upon transcension!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic>" + (canTranscension ? "<medium_yellow>Click to transcend" : "<red>You need <ascension:1E7><red> to <transcension><red>."))
                )
                .build();

        List<net.kyori.adventure.text.Component> transcensionStatsLore = new ArrayList<>();
        transcensionStatsLore.add(miniMessage.deserialize(""));
        transcensionStatsLore.add(miniMessage.deserialize("<!italic><gray>You will gain <transcension:" + transcensionGained + ":none:false:true> <gray>upon transcension with your current ascensions of <ascension:" + ascension + ":none:false:true>!"));
        transcensionStatsLore.add(miniMessage.deserialize(""));
        transcensionStatsLore.add(miniMessage.deserialize("<!italic><gray>Your <transcension:" + transcension + ":none:false:true> <gray>is boosting your <ascension> <gray>by <medium_gold>" + NumberFormatUtil.format(ascensionMultiplierFromTranscension) + "x"));
        if (displayTreeUpgrades.containsKey(TreeUpgrade.TRANSCENDING_SYNERGISM.name())) {
            transcensionStatsLore.add(miniMessage.deserialize(""));
            transcensionStatsLore.add(miniMessage.deserialize("<!italic><gray>Unspent <singularity> <gray>bonus: <medium_gold>+" + NumberFormatUtil.format(Multiplier.effectiveSl(singularity).times(0.1)) + " <gray>additive <dark_gray>(<singularity:" + singularity + ":none:false:true> <dark_gray>× 0.1)"));
        }

        ItemStack transcensionStats = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>TRANSCENSION STATS"))
                .lore(transcensionStatsLore)
                .build();

        ItemStack transcensionTree = ItemStack.builder(Material.CHEST)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>TRANSCENSION UPGRADE NODES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open Transcension Upgrade Nodes")
                )
                .build();

        inventory.setItemStack(11, transcensionInfo);
        inventory.setItemStack(13, transcensionItem);
        inventory.setItemStack(15, transcensionStats);
        inventory.setItemStack(31, transcensionTree);

        inventory.setTag(Tag.Boolean("custom"), true);

        BigDouble finalTranscensionGained = transcensionGained;
        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            Player eventPlayer = event.getPlayer();

            if (event.getClickedItem().equals(transcensionItem)) {
                BigDouble clickAscension = PlayerData.getData(eventPlayer, PlayerDataKey.ASCENSION);
                BigDouble clickTranscension = PlayerData.getData(eventPlayer, PlayerDataKey.TRANSCENSION);
                BigDouble clickSeasonalTranscension = PlayerData.getData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);
                BigDouble clickLifetimeTranscension = PlayerData.getData(eventPlayer, PlayerDataKey.LIFETIME_TRANSCENSION);
                boolean clickCanTranscension = clickAscension.gte(1E7);
                Map<String, Integer> treeUpgrades = PlayerData.getData(eventPlayer, PlayerDataKey.TREE_UPGRADES);
                double transcensionExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.31 : 0.3;
                BigDouble clickTranscensionGained = clickCanTranscension
                        ? clickAscension.div(1e7).pow(transcensionExponent).floor().times(Multiplier.getTranscensionMultiplier(eventPlayer))
                        : BigDouble.ZERO;
                boolean doubled = clickCanTranscension && treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
                if (doubled) clickTranscensionGained = clickTranscensionGained.times(2);

                if (!clickCanTranscension) {
                    eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You need <ascension:1E7> <red>to <transcension><red>."));
                    eventPlayer.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                PlayerData.setData(eventPlayer, PlayerDataKey.TRANSCENSION, clickTranscension.add(clickTranscensionGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.LIFETIME_TRANSCENSION, clickLifetimeTranscension.add(clickTranscensionGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION, clickSeasonalTranscension.add(clickTranscensionGained));
                BigDouble currentHighestTranscension = PlayerData.getData(eventPlayer, PlayerDataKey.HIGHEST_TRANSCENSION);
                if (clickTranscensionGained.gt(currentHighestTranscension)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.HIGHEST_TRANSCENSION, clickTranscensionGained);
                }
                BigDouble currentSingularityHighestTranscension = PlayerData.getData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_TRANSCENSION);
                if (clickTranscensionGained.gt(currentSingularityHighestTranscension)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_TRANSCENSION, clickTranscensionGained);
                }
                if (!treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_TRANSCENSION.name())) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.ASCENSION, BigDouble.ZERO);
                    PlayerData.setData(eventPlayer, PlayerDataKey.REBIRTH, BigDouble.ZERO);
                }

                PlayerData.resetGear(eventPlayer);

                ItemStack transcPickaxe = ItemHandler.getPhysicalItemFromString("pickaxe_1");
                eventPlayer.getInventory().setItemStack(0, transcPickaxe);
                eventPlayer.setItemInMainHand(transcPickaxe);
                eventPlayer.setHelmet(ItemHandler.getPhysicalItemFromString("helmet_1"));
                eventPlayer.setChestplate(ItemHandler.getPhysicalItemFromString("chestplate_1"));
                eventPlayer.setLeggings(ItemHandler.getPhysicalItemFromString("leggings_1"));
                eventPlayer.setBoots(ItemHandler.getPhysicalItemFromString("boots_1"));

                eventPlayer.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have transcended for <transcension:" + clickTranscensionGained + ":none:false:true>!"));
                eventPlayer.playSound(StaticSounds.SUCCESS.getSound());
                LogHandler.logReset(eventPlayer, "transcension", clickTranscensionGained.toString());


                ItemHandler.updateInventoryItems(eventPlayer);
                PlayerData.updateTemporaryData(eventPlayer);

                if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
                    AutoMineCommand.startAutoMineTask(eventPlayer);
                } else {
                    AutoMineCommand.stopAutoMineTask(eventPlayer, true);
                }

                eventPlayer.closeInventory();
            } else if (event.getClickedItem().equals(transcensionTree)) {
                InventoryGUIHandler.openGUI(eventPlayer, new TranscensionNodesGUI());
            }

        });

        return inventory;
    }

}