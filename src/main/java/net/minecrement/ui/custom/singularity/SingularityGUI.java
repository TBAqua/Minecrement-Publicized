package net.minecrement.ui.custom.singularity;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.commands.AutoMineCommand;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.LogHandler;
import net.minecrement.util.NumberFormatUtil;
import net.minecrement.util.SingularityResetHelper;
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
 * Opens the Singularity hub menu, the entry point to the Singularity tree and end-game systems.
 */
public class SingularityGUI implements InventoryGUI {

    private final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Singularity!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        BigDouble threshold = SingularityResetHelper.getSingularityThreshold(player);
        BigDouble transcension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);
        BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
        BigDouble slSingularity = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY);
        BigDouble purificationSingularity = Multiplier.getSingularityThisPurification(player);
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        boolean canSingularity = transcension.gte(threshold);
        boolean brokenSingularity = SingularityResetHelper.hasFullSingularityTree(player);
        BigDouble singularityGainDisplay = Multiplier.getSingularityMultiplier(player);

        List<net.kyori.adventure.text.Component> infoLore = new ArrayList<>();
        infoLore.add(miniMessage.deserialize(""));
        if (brokenSingularity) {
            infoLore.add(miniMessage.deserialize("<!italic><full_green><bold>SINGULARITY BROKEN!"));
            infoLore.add(miniMessage.deserialize("<!italic><singularity> <gray>now scales with <transcension><gray>,"));
            infoLore.add(miniMessage.deserialize("<!italic><gray>just like other <medium_gold>Reset Layers<gray>."));
        } else {
            infoLore.add(miniMessage.deserialize("<!italic><singularity> <gray>is the fifth <medium_gold>Reset Layer<gray>."));
        }
        infoLore.add(miniMessage.deserialize(""));
        infoLore.add(miniMessage.deserialize("<!italic><singularity> <gray><full_red><bold>RESETS EVERYTHING<reset><gray>, including"));
        infoLore.add(miniMessage.deserialize("<!italic><gray>all <transcension><gray>, <ascension><gray>, <prestige><gray>, <rebirth> <gray>and <coins><gray>."));
        infoLore.add(miniMessage.deserialize("<!italic><gray>Grants <singularity:" + singularityGainDisplay + ":none:false:true> <gray>per reset."));
        if (brokenSingularity) {
            infoLore.add(miniMessage.deserialize(""));
            infoLore.add(miniMessage.deserialize("<!italic><dark_gray>(scales as 2^(log10(<transcension><dark_gray>) + 1))"));
        }
        infoLore.add(miniMessage.deserialize(""));
        infoLore.add(miniMessage.deserialize("<!italic><gray>Preserved across resets: <blocks_broken><gray>, <playtime>,"));
        infoLore.add(miniMessage.deserialize("<!italic><gray><level>, <xp> <gray>and <medium_green>Seasonal<dark_gray>/<medium_blue>Lifetime <gray>stats."));
        infoLore.add(miniMessage.deserialize(""));
        infoLore.add(miniMessage.deserialize("<!italic><medium_gold><bold>ACTIVE UPGRADES"));
        infoLore.add(miniMessage.deserialize("<!italic>" + (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_PACT.name())
                ? "<medium_green>✔ Normal runes kept" : "<medium_red>✘ Normal runes reset")));
        infoLore.add(miniMessage.deserialize("<!italic>" + (treeUpgrades.containsKey(TreeUpgrade.CHAINS_OF_INFINITY.name())
                ? "<medium_green>✔ Secret runes kept" : "<medium_red>✘ Secret runes reset")));
        infoLore.add(miniMessage.deserialize("<!italic>" + (treeUpgrades.containsKey(TreeUpgrade.SUPERB_NODE_BINDING.name())
                ? "<medium_green>✔ Upgrade nodes kept" : "<medium_red>✘ Upgrade nodes reset")));
        infoLore.add(miniMessage.deserialize("<!italic>" + (treeUpgrades.containsKey(TreeUpgrade.ETERNAL_TALISMANS.name())
                ? "<medium_green>✔ All talismans kept" : "<medium_red>✘ Talismans reset (secret kept)")));

        ItemStack infoItem = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize(brokenSingularity
                        ? "<!italic><full_green><bold>SINGULARITY INFO <medium_red>[BROKEN]"
                        : "<!italic><medium_purple><bold>SINGULARITY INFO"))
                .lore(infoLore)
                .build();

        Material resetMaterial = !canSingularity ? Material.BARRIER : Material.SLIME_BALL;
        ItemStack resetItem = ItemStack.builder(resetMaterial)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize(brokenSingularity
                        ? "<!italic><full_green><bold>SINGULARITY <medium_red>[BROKEN]"
                        : "<!italic><medium_purple><bold>SINGULARITY"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Requires: <transcension:" + threshold + ":none:false:true>"),
                        miniMessage.deserialize("<!italic><full_red>Resets <coins><gray>, <medium_green>Gear<gray>, <rebirth><gray>,"),
                        miniMessage.deserialize("<!italic><full_red><prestige><gray>, <ascension> <gray>and <transcension><gray>."),
                        miniMessage.deserialize("<!italic><gray>Keeps <blocks_broken><gray>, <playtime>, <level>, <xp>"),
                        miniMessage.deserialize("<!italic><gray>and all seasonal lifetime stats."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You will gain <singularity:" + singularityGainDisplay + ":none:false:true> <gray>upon singularity!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic>" + (canSingularity
                                ? "<medium_yellow>Click to perform Singularity"
                                : "<red>You need <transcension:" + threshold + ":none:false:true> <red>to <singularity><red>."))
                )
                .build();

        double rankRebirth      = Multiplier.getRankMultiplier(player, PlayerDataKey.REBIRTH);
        double rankPrestige     = Multiplier.getRankMultiplier(player, PlayerDataKey.PRESTIGE);
        double rankAscension    = Multiplier.getRankMultiplier(player, PlayerDataKey.ASCENSION);
        double rankTranscension = Multiplier.getRankMultiplier(player, PlayerDataKey.TRANSCENSION);
        double rankFortune      = Multiplier.getRankMultiplier(player, PlayerDataKey.FORTUNE);
        double rankXp           = Multiplier.getRankMultiplier(player, PlayerDataKey.XP);
        double rankRuneLuck     = Multiplier.getRankMultiplier(player, PlayerDataKey.RUNE_LUCK);
        double rankRuneBulk     = Multiplier.getRankMultiplier(player, PlayerDataKey.RUNE_BULK);
        double rankTalisman     = Multiplier.getRankMultiplier(player, PlayerDataKey.TALISMAN_LUCK);

        BigDouble effSl            = Multiplier.effectiveSl(purificationSingularity);
        BigDouble baseRebirth      = effSl.add(rankRebirth);
        BigDouble basePrestige     = effSl.add(rankPrestige);
        BigDouble baseAscension    = effSl.add(rankAscension);
        BigDouble baseTranscension = effSl.times(0.5).add(rankTranscension);
        BigDouble baseFortune      = effSl.add(rankFortune);
        BigDouble baseXp           = effSl.add(1.0).times(rankXp);
        BigDouble baseRuneLuck     = effSl.times(0.5).add(1.0).times(rankRuneLuck);
        BigDouble baseRuneBulk     = effSl.times(0.5).add(1.0).times(rankRuneBulk);
        BigDouble baseTalisman     = effSl.times(0.1).add(1.0).times(rankTalisman);

        List<net.kyori.adventure.text.Component> statsLore = new ArrayList<>();
        statsLore.add(miniMessage.deserialize(""));
        statsLore.add(miniMessage.deserialize("<!italic><gray>Current <singularity><gray>: <singularity:" + singularity + ":none:false:true>"));
        statsLore.add(miniMessage.deserialize("<!italic><gray>Seasonal <singularity><gray>: <singularity:" + slSingularity + ":none:false:true>"));
        statsLore.add(miniMessage.deserialize("<!italic><gray>This <purification><gray>: <singularity:" + purificationSingularity + ":none:false:true>"));
        if (purificationSingularity.gt(10000)) {
            statsLore.add(miniMessage.deserialize("<!italic><dark_gray>  (Effective: <singularity:" + Multiplier.effectiveSl(purificationSingularity) + ":none:false:true><dark_gray> — doubles per digit above 10k)"));
        }
        statsLore.add(miniMessage.deserialize(""));
        statsLore.add(miniMessage.deserialize("<!italic><medium_gold><bold>PASSIVE BASE MULTIPLIERS</bold> <dark_gray>(from <singularity> this <purification><dark_gray>)"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><rebirth><gray>: <medium_gold>" + NumberFormatUtil.format(baseRebirth) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><prestige><gray>: <medium_gold>" + NumberFormatUtil.format(basePrestige) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><ascension><gray>: <medium_gold>" + NumberFormatUtil.format(baseAscension) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><transcension><gray>: <medium_gold>" + NumberFormatUtil.format(baseTranscension) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><fortune><gray>: <medium_gold>" + NumberFormatUtil.format(baseFortune) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><xp_yield><gray>: <medium_gold>" + NumberFormatUtil.format(baseXp) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><rune_luck><gray>: <medium_gold>" + NumberFormatUtil.format(baseRuneLuck) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><rune_bulk><gray>: <medium_gold>" + NumberFormatUtil.format(baseRuneBulk) + "x"));
        statsLore.add(miniMessage.deserialize("<!italic><gray><talisman_luck><gray>: <medium_gold>" + NumberFormatUtil.format(baseTalisman) + "x"));

        List<PlayerDataKey<?>> exponentStats = List.of(
                PlayerDataKey.COINS, PlayerDataKey.FORTUNE, PlayerDataKey.XP,
                PlayerDataKey.REBIRTH, PlayerDataKey.PRESTIGE, PlayerDataKey.ASCENSION, PlayerDataKey.TRANSCENSION,
                PlayerDataKey.MINING_SPEED, PlayerDataKey.SINGULARITY,
                PlayerDataKey.RUNE_LUCK, PlayerDataKey.RUNE_BULK
        );
        List<net.kyori.adventure.text.Component> exponentLines = new ArrayList<>();
        for (PlayerDataKey<?> exponentKey : exponentStats) {
            double exp = Multiplier.getRankExponent(player, exponentKey);
            if (exp <= 1.0) continue;
            String tag = exponentKey == PlayerDataKey.XP ? "xp_yield" : exponentKey.name().toLowerCase();
            exponentLines.add(miniMessage.deserialize("<!italic><gray><" + tag + "><gray>: <medium_gold>^" + exp));
        }
        if (!exponentLines.isEmpty()) {
            statsLore.add(miniMessage.deserialize(""));
            statsLore.add(miniMessage.deserialize("<!italic><medium_gold><bold>RANK EXPONENTS</bold> <dark_gray>(applied to final multiplier)"));
            statsLore.addAll(exponentLines);
        }

        boolean hasSingularityResonance = treeUpgrades.containsKey(TreeUpgrade.SINGULARITY_RESONANCE.name());
        boolean hasTranscendingSynergism = treeUpgrades.containsKey(TreeUpgrade.TRANSCENDING_SYNERGISM.name());
        if (hasSingularityResonance || (hasTranscendingSynergism && singularity.gte(1))) {
            BigDouble resonanceBonus = Multiplier.effectiveSl(singularity).times(0.1);
            String bonusStr = NumberFormatUtil.format(resonanceBonus);
            statsLore.add(miniMessage.deserialize(""));
            statsLore.add(miniMessage.deserialize("<!italic><medium_gold><bold>UPGRADE BONUSES</bold> <dark_gray>(from unspent <singularity><dark_gray>)"));
            if (hasSingularityResonance) {
                statsLore.add(miniMessage.deserialize("<!italic><gray><fortune><gray>: <medium_gold>+" + bonusStr));
                statsLore.add(miniMessage.deserialize("<!italic><gray><xp_yield><gray>: <medium_gold>+" + bonusStr));
                statsLore.add(miniMessage.deserialize("<!italic><gray><talisman_luck><gray>: <medium_gold>+" + bonusStr));
                statsLore.add(miniMessage.deserialize("<!italic><gray><rune_luck><gray>: <medium_gold>+" + bonusStr));
                statsLore.add(miniMessage.deserialize("<!italic><gray><rune_bulk><gray>: <medium_gold>+" + bonusStr));
            }
            if (hasTranscendingSynergism && singularity.gte(1)) {
                statsLore.add(miniMessage.deserialize("<!italic><gray><transcension><gray>: <medium_gold>+" + bonusStr));
            }
        }

        ItemStack statsItem = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>SINGULARITY STATS"))
                .lore(statsLore)
                .build();

        ItemStack treeItem = ItemStack.builder(Material.CHEST)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>SINGULARITY TREE"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open the Singularity Tree")
                )
                .build();

        ItemStack breakItem = ItemStack.builder(Material.CHEST)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green><bold>BREAK SINGULARITY"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open Break Singularity Upgrades")
                )
                .build();

        inventory.setItemStack(11, infoItem);
        inventory.setItemStack(13, resetItem);
        inventory.setItemStack(15, statsItem);
        inventory.setItemStack(30, treeItem);
        if (brokenSingularity) inventory.setItemStack(32, breakItem);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            Player eventPlayer = event.getPlayer();

            if (event.getClickedItem().equals(resetItem)) {
                BigDouble clickTranscension = PlayerData.getData(eventPlayer, PlayerDataKey.TRANSCENSION);
                BigDouble clickThreshold = SingularityResetHelper.getSingularityThreshold(eventPlayer);

                if (clickTranscension.lt(clickThreshold)) {
                    eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You need <transcension:" + clickThreshold + ":none:false:true> <red>to <singularity><red>."));
                    eventPlayer.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Map<String, Integer> clickTreeUpgrades = PlayerData.getData(eventPlayer, PlayerDataKey.TREE_UPGRADES);
                BigDouble singularityGained = Multiplier.getSingularityMultiplier(eventPlayer);

                boolean doubled = clickTreeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
                if (doubled) singularityGained = singularityGained.times(2);

                SingularityResetHelper.performSingularityReset(eventPlayer, singularityGained);

                if (clickTreeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
                    AutoMineCommand.startAutoMineTask(eventPlayer);
                } else {
                    AutoMineCommand.stopAutoMineTask(eventPlayer, true);
                }


                eventPlayer.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have performed <singularity> <green>and gained <singularity:" + singularityGained + ":none:false:true>!"));
                eventPlayer.playSound(StaticSounds.SUCCESS.getSound());
                LogHandler.logReset(eventPlayer, "singularity", singularityGained.toString());
                eventPlayer.closeInventory();

            } else if (event.getClickedItem().equals(treeItem)) {
                InventoryGUIHandler.openGUI(eventPlayer, new MainTree());
            } else if (event.getClickedItem().equals(breakItem)) {
                InventoryGUIHandler.openGUI(eventPlayer, new BreakSingularityGUI());
            }
        });

        return inventory;
    }
}
