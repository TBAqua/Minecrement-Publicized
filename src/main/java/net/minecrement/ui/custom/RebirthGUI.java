package net.minecrement.ui.custom;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.commands.AutoMineCommand;
import net.minecrement.playerdata.Rank;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSymbols;
import io.github.ad417.BreakInfinity.BigDouble;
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
import net.minecrement.items.ItemHandler;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.ActionBar;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Opens the rebirth menu, showing the player's pending rebirth gain and letting them rebirth.
 */
public class RebirthGUI implements InventoryGUI {

    private static final Logger log = LoggerFactory.getLogger(RebirthGUI.class);
    private final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Rebirth Here!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack rebirthInfo = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>REBIRTH INFO"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><rebirth> <gray>are the first <medium_gold>Reset Layer<gray>."),
                        miniMessage.deserialize("<!italic><rebirth> <gray><full_red><bold>RESET <reset><!italic><medium_green>Tools<gray>, <medium_green>Armor <gray>and <coins><gray> but dont"),
                        miniMessage.deserialize("<!italic><gray>worry! <rebirth> <gray>provide a boost to your <fortune><gray>,"),
                        miniMessage.deserialize("<!italic><gray>making it easy to get back where you were before!"),
                        miniMessage.deserialize("<!italic><gray>Rebirths are gained using the formula:"),
                        miniMessage.deserialize("<!italic><medium_gold>floor(coins / 100,000)^0.9 <gray>× <rebirth> <medium_gold>Multiplier<gray>."),
                        miniMessage.deserialize("<!italic><gray>Scaling is sublinear — bulk rebirths cost slightly"),
                        miniMessage.deserialize("<!italic><gray>more per <rebirth> <gray>than doing them individually."),
                        miniMessage.deserialize("<!italic><rebirth> <gray>provide a boost to your <fortune><gray>, "),
                        miniMessage.deserialize("<!italic><gray>where <medium_green>each digit<gray> in your <rebirth> <gray>amount"),
                        miniMessage.deserialize("<!italic><gray>will provide a <medium_gold>2x <fortune> <medium_gold>Multiplier<gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>For example, having <rebirth:1:none:false:true> <gray>will give a"),
                        miniMessage.deserialize("<!italic><gray><medium_gold>2x <fortune> <medium_gold>Multiplier <gray>, whereas having"),
                        miniMessage.deserialize("<!italic><rebirth:10:none:false:true> <gray>will give another <medium_gold>2x <fortune> <medium_gold>Multiplier<gray>,"),
                        miniMessage.deserialize("<!italic><gray>leading to a <medium_gold>4x <fortune> <medium_gold>Multiplier<gray>. Having"),
                        miniMessage.deserialize("<!italic><rebirth:100:none:false:true> <gray>will give another <medium_gold>2x <fortune> <medium_gold>Multiplier<gray>,"),
                        miniMessage.deserialize("<!italic><gray>leading to a <medium_gold>8x <fortune> <medium_gold>Multiplier <gray>and so on...")
                )
                .build();

        BigDouble coins = PlayerData.getData(player, PlayerDataKey.COINS);
        BigDouble rebirths = PlayerData.getData(player, PlayerDataKey.REBIRTH);
        BigDouble seasonalRebirth = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH);
        BigDouble lifetimeRebirths = PlayerData.getData(player, PlayerDataKey.LIFETIME_REBIRTH);
        BigDouble rebirthMultiplier = Multiplier.getRebirthMultiplier(player);
        BigDouble rebirthsGained = coins.div(1e5).pow(0.9).floor().times(rebirthMultiplier);
        BigDouble fortuneMultiplierFromRebirths = Multiplier.getFortuneMultiplierFromRebirths(player);

        boolean canRebirth = coins.gte(1e5);

        ItemStack rebirth = ItemStack.builder(canRebirth ? Material.NETHER_WART : Material.BARRIER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>REBIRTH"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Cost per <rebirth> <gray>≈ <coins:100000><gray> (sublinear scaling)<gray>."),
                        miniMessage.deserialize("<!italic><full_red>Resets <coins><gray>, <medium_green>Tools <gray>and <medium_green>Armor<gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <rebirth:" + rebirthsGained + ":none:false:true> <gray>upon rebirthing!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic>" + (canRebirth ? "<medium_yellow>Click to rebirth" : "<red>You need <coins:100000><red> to <rebirth><red>."))
                )
                .build();

        ItemStack rebirthStats = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>REBIRTH STATS"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <rebirth:" + rebirthsGained + ":none:false:true> <gray>upon rebirthing with your current balance of <coins:" + coins + ":none:false:true>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Your <rebirth:" + rebirths + ":none:false:true> <gray>is boosting your <fortune> <gray>by <medium_gold>" + NumberFormatUtil.format(fortuneMultiplierFromRebirths) + "x")
                )
                .build();

        ItemStack rebirthNodesButton = ItemStack.builder(Material.CHEST)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>REBIRTH UPGRADE NODES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open Rebirth Upgrade Nodes")
                )
                .build();

        inventory.setItemStack(11, rebirthInfo);
        inventory.setItemStack(13, rebirth);
        inventory.setItemStack(15, rebirthStats);
        inventory.setItemStack(31, rebirthNodesButton);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            Player eventPlayer = event.getPlayer();

            if (event.getClickedItem().equals(rebirthNodesButton)) {
                InventoryGUIHandler.openGUI(eventPlayer, new RebirthNodesGUI());
                return;
            }

            if (event.getClickedItem().equals(rebirth)) {
                BigDouble clickCoins = PlayerData.getData(eventPlayer, PlayerDataKey.COINS);
                BigDouble clickRebirths = PlayerData.getData(eventPlayer, PlayerDataKey.REBIRTH);
                BigDouble clickSeasonalRebirth = PlayerData.getData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH);
                BigDouble clickLifetimeRebirths = PlayerData.getData(eventPlayer, PlayerDataKey.LIFETIME_REBIRTH);
                Map<String, Integer> treeUpgrades = PlayerData.getData(eventPlayer, PlayerDataKey.TREE_UPGRADES);
                double rebirthExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.91 : 0.9;
                BigDouble clickRebirthsGained = clickCoins.div(1e5).pow(rebirthExponent).floor().times(Multiplier.getRebirthMultiplier(eventPlayer));
                boolean doubled = treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
                if (doubled) clickRebirthsGained = clickRebirthsGained.times(2);
                boolean clickCanRebirth = clickCoins.gte(1e5);

                if (!clickCanRebirth) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You need <coins:100000> <red>to <rebirth><red>."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                PlayerData.setData(eventPlayer, PlayerDataKey.REBIRTH, clickRebirths.add(clickRebirthsGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH, clickSeasonalRebirth.add(clickRebirthsGained));
                PlayerData.setData(eventPlayer, PlayerDataKey.LIFETIME_REBIRTH, clickLifetimeRebirths.add(clickRebirthsGained));
                BigDouble currentHighestRebirth = PlayerData.getData(eventPlayer, PlayerDataKey.HIGHEST_REBIRTH);
                if (clickRebirthsGained.gt(currentHighestRebirth)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.HIGHEST_REBIRTH, clickRebirthsGained);
                }
                BigDouble currentSingularityHighestRebirth = PlayerData.getData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_REBIRTH);
                if (clickRebirthsGained.gt(currentSingularityHighestRebirth)) {
                    PlayerData.setData(eventPlayer, PlayerDataKey.SINGULARITY_HIGHEST_REBIRTH, clickRebirthsGained);
                }
                PlayerData.setData(eventPlayer, PlayerDataKey.COINS, BigDouble.ZERO);

                long pickaxeTier = PlayerData.getData(player, PlayerDataKey.PICKAXE_TIER);
                long helmetTier = PlayerData.getData(player, PlayerDataKey.HELMET_TIER);
                long chestplateTier = PlayerData.getData(player, PlayerDataKey.CHESTPLATE_TIER);
                long leggingsTier = PlayerData.getData(player, PlayerDataKey.LEGGINGS_TIER);
                long bootsTier = PlayerData.getData(player, PlayerDataKey.BOOTS_TIER);

                PlayerData.resetGear(player);

                eventPlayer.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have rebirthed for <rebirth:" + clickRebirthsGained + ":none:false:true><green>!"));
                eventPlayer.playSound(StaticSounds.SUCCESS.getSound());
                LogHandler.logReset(eventPlayer, "rebirth", clickRebirthsGained.toString());

                boolean pickaxeCorrect = pickaxeTier == 16;
                boolean helmetCorrect = helmetTier == 8;
                boolean chestplateCorrect = chestplateTier == 3;
                boolean leggingsCorrect = leggingsTier == 12;
                boolean bootsCorrect = bootsTier == 2;
                boolean stateCorrect = PlayerData.getData(eventPlayer, PlayerDataKey.HUNT_PROGRESS).equals("RITUALIST_1");

                boolean allConditionsMet = pickaxeCorrect && helmetCorrect && chestplateCorrect && leggingsCorrect && bootsCorrect && stateCorrect;

                if (allConditionsMet) {
                    String rebirthPrefix = "<!italic> <dark_gray>[<medium_red><bold>REBIRTH NPC</bold><dark_gray>] <white>";
                    PlayerData.setData(eventPlayer, PlayerDataKey.HUNT_PROGRESS, "REBIRTH_DONE");

                    int delay = 0;

                    String[] dialogue = {
                            "Hm.",
                            "That sure is very interesting.",
                            "Listen. Whatever’s calling you down there, it’s not new.",
                            "People follow it. They don’t always come back the same."
                    };

                    for (String line : dialogue) {

                        int currentDelay = delay;

                        MinecraftServer.getSchedulerManager().buildTask(() -> {

                            player.playSound(StaticSounds.HUMAN.getSound());

                            eventPlayer.sendMessage(
                                    miniMessage.deserialize(rebirthPrefix + line)
                            );

                        }).delay(TaskSchedule.seconds(currentDelay)).schedule();

                        delay += 2;
                    }

                    MinecraftServer.getSchedulerManager().buildTask(() -> {
                        eventPlayer.sendMessage(miniMessage.deserialize("<gray>You feel the ground beneath you tremble as rocks scrape against each other."));
                    }).delay(TaskSchedule.seconds(8)).schedule();
                }



                ItemHandler.updateInventoryItems(eventPlayer);
                PlayerData.updateTemporaryData(eventPlayer);

                if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
                    AutoMineCommand.startAutoMineTask(eventPlayer);
                } else {
                    AutoMineCommand.stopAutoMineTask(eventPlayer, true);
                }

                eventPlayer.closeInventory();
            }

        });

        return inventory;
    }

}