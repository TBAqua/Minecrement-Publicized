package net.minecrement.commands;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.items.ItemHandler;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.enchants.EnchantClaimGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.LogHandler;
import net.minecrement.util.SingularityResetHelper;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * {@code /run <type>} — performs a progression reset of the given kind (rebirth, prestige, ascension,
 * transcension, singularity or purification). Each reset checks access and the cost, awards the gained
 * currency (with the Lucky Resetting double chance and Empowered Resets exponents applied), resets the
 * appropriate lower layers and gear, logs the reset and restarts auto-mine where configured. A short
 * per-type cooldown guards against spam.
 */
public class RunCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Map<String, Long> cooldowns = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long COOLDOWN_MS = 500;

    /**
     * Registers the {@code /run} command and its reset-type argument.
     */
    public RunCommand() {
        super("run");

        setDefaultExecutor((sender, context) ->
                sender.sendMessage(miniMessage.deserialize("<x> <red>Usage: /run <rebirth|prestige|ascension|transcension|singularity|purification>")));

        var typeArg = ArgumentType.String("type");
        typeArg.setSuggestionCallback((s, c, sug) -> {
            for (String option : new String[]{"rebirth", "prestige", "ascension", "transcension", "singularity", "purification"}) {
                sug.addEntry(new SuggestionEntry(option));
            }
        });

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>This command can only be used by players."));
                return;
            }
            String type = context.get(typeArg).toLowerCase();
            String cooldownKey = player.getUuid() + ":" + type;
            long now = System.currentTimeMillis();
            long remaining = COOLDOWN_MS - (now - cooldowns.getOrDefault(cooldownKey, 0L));
            if (remaining > 0) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You can use /run " + type + " again in <yellow>" + String.format("%.1f", remaining / 1000.0) + "s<red>."));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }
            cooldowns.put(cooldownKey, now);
            LogHandler.logCommand(player, "run " + type);
            switch (type) {
                case "rebirth" -> attemptRebirth(player);
                case "prestige" -> attemptPrestige(player);
                case "ascension" -> attemptAscension(player);
                case "transcension" -> attemptTranscension(player);
                case "singularity" -> attemptSingularity(player);
                case "purification", "purify" -> attemptPurification(player);
                default -> player.sendMessage(miniMessage.deserialize("<x> <red>Unknown reset type. Use: rebirth, prestige, ascension, transcension, singularity, or purification."));
            }
        }, typeArg);
    }

    /**
     * Performs a rebirth: requires 100k coins, awards {@code (coins/1e5)^exp × rebirth multiplier}
     * rebirths (exponent raised by Empowered Resets, doubled by Lucky Resetting), wipes coins, resets
     * gear and may trigger the hunt's rebirth dialogue.
     *
     * @param player the resetting player
     */
    private void attemptRebirth(Player player) {
        BigDouble seasonalLifetimeRebirth = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH);
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        if (seasonalLifetimeRebirth.lt(1) && rank.getWeight() < 20) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You don't have access to <rebirth><red> yet."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        BigDouble clickCoins = PlayerData.getData(player, PlayerDataKey.COINS);
        BigDouble clickRebirths = PlayerData.getData(player, PlayerDataKey.REBIRTH);
        BigDouble clickSeasonalRebirth = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH);
        BigDouble clickLifetimeRebirths = PlayerData.getData(player, PlayerDataKey.LIFETIME_REBIRTH);
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double rebirthExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.91 : 0.9;
        BigDouble clickRebirthsGained = clickCoins.div(1e5).pow(rebirthExponent).floor().times(Multiplier.getRebirthMultiplier(player));
        boolean doubled = treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
        if (doubled) clickRebirthsGained = clickRebirthsGained.times(2);

        if (!clickCoins.gte(1e5)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need <coins:100000> <red>to <rebirth><red>."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        PlayerData.setData(player, PlayerDataKey.REBIRTH, clickRebirths.add(clickRebirthsGained));
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH, clickSeasonalRebirth.add(clickRebirthsGained));
        PlayerData.setData(player, PlayerDataKey.LIFETIME_REBIRTH, clickLifetimeRebirths.add(clickRebirthsGained));
        BigDouble currentHighestRebirth = PlayerData.getData(player, PlayerDataKey.HIGHEST_REBIRTH);
        if (clickRebirthsGained.gt(currentHighestRebirth)) {
            PlayerData.setData(player, PlayerDataKey.HIGHEST_REBIRTH, clickRebirthsGained);
        }
        BigDouble currentSingularityHighestRebirth = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_REBIRTH);
        if (clickRebirthsGained.gt(currentSingularityHighestRebirth)) {
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_REBIRTH, clickRebirthsGained);
        }
        PlayerData.setData(player, PlayerDataKey.COINS, BigDouble.ZERO);

        long pickaxeTier = PlayerData.getData(player, PlayerDataKey.PICKAXE_TIER);
        long helmetTier = PlayerData.getData(player, PlayerDataKey.HELMET_TIER);
        long chestplateTier = PlayerData.getData(player, PlayerDataKey.CHESTPLATE_TIER);
        long leggingsTier = PlayerData.getData(player, PlayerDataKey.LEGGINGS_TIER);
        long bootsTier = PlayerData.getData(player, PlayerDataKey.BOOTS_TIER);

        PlayerData.resetGear(player);

        player.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have rebirthed for <rebirth:" + clickRebirthsGained + ":none:false:true><green>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
        LogHandler.logReset(player, "rebirth", clickRebirthsGained.toString());

        boolean allConditionsMet = pickaxeTier == 16 && helmetTier == 8 && chestplateTier == 3
                && leggingsTier == 12 && bootsTier == 2
                && PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS).equals("RITUALIST_1");

        if (allConditionsMet) {
            String rebirthPrefix = "<!italic> <dark_gray>[<medium_red><bold>REBIRTH NPC</bold><dark_gray>] <white>";
            PlayerData.setData(player, PlayerDataKey.HUNT_PROGRESS, "REBIRTH_DONE");
            int delay = 0;
            for (String line : new String[]{
                    "Hm.",
                    "That sure is very interesting.",
                    "Listen. Whatever's calling you down there, it's not new.",
                    "People follow it. They don't always come back the same."
            }) {
                int currentDelay = delay;
                MinecraftServer.getSchedulerManager().buildTask(() -> {
                    player.playSound(StaticSounds.HUMAN.getSound());
                    player.sendMessage(miniMessage.deserialize(rebirthPrefix + line));
                }).delay(TaskSchedule.seconds(currentDelay)).schedule();
                delay += 2;
            }
            MinecraftServer.getSchedulerManager().buildTask(() ->
                    player.sendMessage(miniMessage.deserialize("<gray>You feel the ground beneath you tremble as rocks scrape against each other."))
            ).delay(TaskSchedule.seconds(8)).schedule();
        }

        ItemHandler.updateInventoryItems(player);
        PlayerData.updateTemporaryData(player);

        if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
            AutoMineCommand.startAutoMineTask(player);
        } else {
            AutoMineCommand.stopAutoMineTask(player, true);
        }
    }

    /**
     * Performs a prestige: requires 1e11 rebirths, awards {@code (rebirth/1e11)^exp × prestige
     * multiplier} prestige, wipes rebirths (and coins unless Soul-Bound Prestige is owned) and resets
     * gear.
     *
     * @param player the resetting player
     */
    private void attemptPrestige(Player player) {
        BigDouble seasonalLifetimePrestige = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        if (seasonalLifetimePrestige.lt(1) && rank.getWeight() < 30) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You don't have access to <prestige><red> yet."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        BigDouble clickRebirth = PlayerData.getData(player, PlayerDataKey.REBIRTH);
        BigDouble clickPrestige = PlayerData.getData(player, PlayerDataKey.PRESTIGE);
        BigDouble clickSeasonalPrestige = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
        BigDouble clickLifetimePrestige = PlayerData.getData(player, PlayerDataKey.LIFETIME_PRESTIGE);
        boolean clickCanPrestige = clickRebirth.gte(1E11);
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double prestigeExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.76 : 0.75;
        BigDouble clickPrestigeGained = clickCanPrestige
                ? clickRebirth.div(1e11).pow(prestigeExponent).floor().times(Multiplier.getPrestigeMultiplier(player))
                : BigDouble.ZERO;
        boolean doubled = clickCanPrestige && treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
        if (doubled) clickPrestigeGained = clickPrestigeGained.times(2);

        if (!clickCanPrestige) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need <rebirth:1E11> <red>to <prestige><red>."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        PlayerData.setData(player, PlayerDataKey.PRESTIGE, clickPrestige.add(clickPrestigeGained));
        PlayerData.setData(player, PlayerDataKey.LIFETIME_PRESTIGE, clickLifetimePrestige.add(clickPrestigeGained));
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE, clickSeasonalPrestige.add(clickPrestigeGained));
        BigDouble currentHighestPrestige = PlayerData.getData(player, PlayerDataKey.HIGHEST_PRESTIGE);
        if (clickPrestigeGained.gt(currentHighestPrestige)) {
            PlayerData.setData(player, PlayerDataKey.HIGHEST_PRESTIGE, clickPrestigeGained);
        }
        BigDouble currentSingularityHighestPrestige = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_PRESTIGE);
        if (clickPrestigeGained.gt(currentSingularityHighestPrestige)) {
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_PRESTIGE, clickPrestigeGained);
        }
        PlayerData.setData(player, PlayerDataKey.REBIRTH, BigDouble.ZERO);
        if (!treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_PRESTIGE.name())) {
            PlayerData.setData(player, PlayerDataKey.COINS, BigDouble.ZERO);
        }

        PlayerData.resetGear(player);

        player.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have prestiged for <prestige:" + clickPrestigeGained + ":none:false:true>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
        LogHandler.logReset(player, "prestige", clickPrestigeGained.toString());

        ItemHandler.updateInventoryItems(player);
        PlayerData.updateTemporaryData(player);

        if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
            AutoMineCommand.startAutoMineTask(player);
        } else {
            AutoMineCommand.stopAutoMineTask(player, true);
        }
    }

    /**
     * Performs an ascension: requires 1e6 prestige, awards {@code (prestige/1e6)^exp × ascension
     * multiplier} ascension, wipes prestige (and rebirth/coins unless Soul-Bound Ascension is owned),
     * resets gear and re-equips starter gear.
     *
     * @param player the resetting player
     */
    private void attemptAscension(Player player) {
        BigDouble seasonalLifetimeAscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        if (seasonalLifetimeAscension.lt(1) && rank.getWeight() < 30) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You don't have access to <ascension><red> yet."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        BigDouble clickPrestige = PlayerData.getData(player, PlayerDataKey.PRESTIGE);
        BigDouble clickAscension = PlayerData.getData(player, PlayerDataKey.ASCENSION);
        BigDouble clickSeasonalAscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
        BigDouble clickLifetimeAscension = PlayerData.getData(player, PlayerDataKey.LIFETIME_ASCENSION);
        boolean clickCanAscension = clickPrestige.gte(1E6);
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double ascensionExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.51 : 0.5;
        BigDouble clickAscensionGained = clickCanAscension
                ? clickPrestige.div(1e6).pow(ascensionExponent).floor().times(Multiplier.getAscensionMultiplier(player))
                : BigDouble.ZERO;
        boolean doubled = clickCanAscension && treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
        if (doubled) clickAscensionGained = clickAscensionGained.times(2);

        if (!clickCanAscension) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need <prestige:1E6> <red>to <ascension><red>."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        PlayerData.setData(player, PlayerDataKey.ASCENSION, clickAscension.add(clickAscensionGained));
        PlayerData.setData(player, PlayerDataKey.LIFETIME_ASCENSION, clickLifetimeAscension.add(clickAscensionGained));
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION, clickSeasonalAscension.add(clickAscensionGained));
        BigDouble currentHighestAscension = PlayerData.getData(player, PlayerDataKey.HIGHEST_ASCENSION);
        if (clickAscensionGained.gt(currentHighestAscension)) {
            PlayerData.setData(player, PlayerDataKey.HIGHEST_ASCENSION, clickAscensionGained);
        }
        BigDouble currentSingularityHighestAscension = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_ASCENSION);
        if (clickAscensionGained.gt(currentSingularityHighestAscension)) {
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_ASCENSION, clickAscensionGained);
        }
        PlayerData.setData(player, PlayerDataKey.PRESTIGE, BigDouble.ZERO);
        if (!treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_ASCENSION.name())) {
            PlayerData.setData(player, PlayerDataKey.REBIRTH, BigDouble.ZERO);
            PlayerData.setData(player, PlayerDataKey.COINS, BigDouble.ZERO);
        }

        PlayerData.resetGear(player);

        ItemStack ascPickaxe = ItemHandler.getPhysicalItemFromString("pickaxe_1");
        player.getInventory().setItemStack(0, ascPickaxe);
        player.setItemInMainHand(ascPickaxe);
        player.setHelmet(ItemHandler.getPhysicalItemFromString("helmet_1"));
        player.setChestplate(ItemHandler.getPhysicalItemFromString("chestplate_1"));
        player.setLeggings(ItemHandler.getPhysicalItemFromString("leggings_1"));
        player.setBoots(ItemHandler.getPhysicalItemFromString("boots_1"));

        player.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have ascended for <ascension:" + clickAscensionGained + ":none:false:true>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
        LogHandler.logReset(player, "ascension", clickAscensionGained.toString());

        ItemHandler.updateInventoryItems(player);
        PlayerData.updateTemporaryData(player);

        if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
            AutoMineCommand.startAutoMineTask(player);
        } else {
            AutoMineCommand.stopAutoMineTask(player, true);
        }
    }

    /**
     * Performs a transcension: requires 1e7 ascension, awards {@code (ascension/1e7)^exp × transcension
     * multiplier} transcension, wipes ascension (and prestige/rebirth unless Soul-Bound Transcension is
     * owned), resets gear and re-equips starter gear.
     *
     * @param player the resetting player
     */
    private void attemptTranscension(Player player) {
        BigDouble seasonalLifetimeTranscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        if (seasonalLifetimeTranscension.lt(1) && rank.getWeight() < 40) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You don't have access to <transcension><red> yet."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        BigDouble clickAscension = PlayerData.getData(player, PlayerDataKey.ASCENSION);
        BigDouble clickTranscension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);
        BigDouble clickSeasonalTranscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);
        BigDouble clickLifetimeTranscension = PlayerData.getData(player, PlayerDataKey.LIFETIME_TRANSCENSION);
        boolean clickCanTranscension = clickAscension.gte(1E7);
        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        double transcensionExponent = treeUpgrades.containsKey(TreeUpgrade.EMPOWERED_RESETS.name()) ? 0.31 : 0.3;
        BigDouble clickTranscensionGained = clickCanTranscension
                ? clickAscension.div(1e7).pow(transcensionExponent).floor().times(Multiplier.getTranscensionMultiplier(player))
                : BigDouble.ZERO;
        boolean doubled = clickCanTranscension && treeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
        if (doubled) clickTranscensionGained = clickTranscensionGained.times(2);

        if (!clickCanTranscension) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need <ascension:1E7> <red>to <transcension><red>."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        PlayerData.setData(player, PlayerDataKey.TRANSCENSION, clickTranscension.add(clickTranscensionGained));
        PlayerData.setData(player, PlayerDataKey.LIFETIME_TRANSCENSION, clickLifetimeTranscension.add(clickTranscensionGained));
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION, clickSeasonalTranscension.add(clickTranscensionGained));
        BigDouble currentHighestTranscension = PlayerData.getData(player, PlayerDataKey.HIGHEST_TRANSCENSION);
        if (clickTranscensionGained.gt(currentHighestTranscension)) {
            PlayerData.setData(player, PlayerDataKey.HIGHEST_TRANSCENSION, clickTranscensionGained);
        }
        BigDouble currentSingularityHighestTranscension = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_TRANSCENSION);
        if (clickTranscensionGained.gt(currentSingularityHighestTranscension)) {
            PlayerData.setData(player, PlayerDataKey.SINGULARITY_HIGHEST_TRANSCENSION, clickTranscensionGained);
        }
        PlayerData.setData(player, PlayerDataKey.ASCENSION, BigDouble.ZERO);
        if (!treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_TRANSCENSION.name())) {
            PlayerData.setData(player, PlayerDataKey.PRESTIGE, BigDouble.ZERO);
            PlayerData.setData(player, PlayerDataKey.REBIRTH, BigDouble.ZERO);
        }

        PlayerData.resetGear(player);

        ItemStack transcPickaxe = ItemHandler.getPhysicalItemFromString("pickaxe_1");
        player.getInventory().setItemStack(0, transcPickaxe);
        player.setItemInMainHand(transcPickaxe);
        player.setHelmet(ItemHandler.getPhysicalItemFromString("helmet_1"));
        player.setChestplate(ItemHandler.getPhysicalItemFromString("chestplate_1"));
        player.setLeggings(ItemHandler.getPhysicalItemFromString("leggings_1"));
        player.setBoots(ItemHandler.getPhysicalItemFromString("boots_1"));

        player.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have transcended for <transcension:" + clickTranscensionGained + ":none:false:true>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
        LogHandler.logReset(player, "transcension", clickTranscensionGained.toString());

        ItemHandler.updateInventoryItems(player);
        PlayerData.updateTemporaryData(player);

        if (treeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
            AutoMineCommand.startAutoMineTask(player);
        } else {
            AutoMineCommand.stopAutoMineTask(player, true);
        }
    }

    /**
     * Performs a Singularity: requires transcension to reach the player's Singularity threshold, awards
     * the Singularity multiplier (doubled by Lucky Resetting) and delegates the deep reset to
     * {@link SingularityResetHelper#performSingularityReset}.
     *
     * @param player the resetting player
     */
    private void attemptSingularity(Player player) {
        BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        if (singularity.lt(1) && rank.getWeight() < 40) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You don't have access to <singularity><red> yet."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        BigDouble clickTranscension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);
        BigDouble clickThreshold = SingularityResetHelper.getSingularityThreshold(player);

        if (clickTranscension.lt(clickThreshold)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need <transcension:" + clickThreshold + ":none:false:true> <red>to <singularity><red>."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        Map<String, Integer> clickTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        BigDouble singularityGained = Multiplier.getSingularityMultiplier(player);

        boolean doubled = clickTreeUpgrades.containsKey(TreeUpgrade.LUCKY_RESETTING.name()) && ThreadLocalRandom.current().nextDouble() < 0.1;
        if (doubled) singularityGained = singularityGained.times(2);

        SingularityResetHelper.performSingularityReset(player, singularityGained);

        if (clickTreeUpgrades.containsKey(TreeUpgrade.SOUL_BOUND_AUTO_MINE.name())) {
            AutoMineCommand.startAutoMineTask(player);
        } else {
            AutoMineCommand.stopAutoMineTask(player, true);
        }

        player.sendMessage(miniMessage.deserialize((doubled ? "<!italic><medium_red><bold>[DOUBLED]</bold> " : "") + "<check> <green>You have performed <singularity> <green>and gained <singularity:" + singularityGained + ":none:false:true>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
        LogHandler.logReset(player, "singularity", singularityGained.toString());
    }

    /**
     * Performs a Purification: requires enough Singularity and no unclaimed pending enchant, delegates
     * the deep reset to {@link SingularityResetHelper#performPurification}, and opens the enchant claim
     * menu.
     *
     * @param player the resetting player
     */
    private void attemptPurification(Player player) {
        if (!SingularityResetHelper.canPurify(player)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need <singularity:" + SingularityResetHelper.PURIFICATION_THRESHOLD + ":none:false:true> <red>to Purify."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }
        if (!PlayerData.getData(player, PlayerDataKey.PENDING_PURIFY_ENCHANTS).isEmpty()) {
            player.sendMessage(miniMessage.deserialize("<x> <red>Claim your pending enchant before purifying again!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        SingularityResetHelper.performPurification(player);

        if (PlayerData.getData(player, PlayerDataKey.AUTO_MINE)) {
            AutoMineCommand.startAutoMineTask(player);
        } else {
            AutoMineCommand.stopAutoMineTask(player, true);
        }

        player.sendMessage(miniMessage.deserialize("<check> <full_green>You have <bold>PURIFIED</bold>! Choose your enchant reward."));
        player.playSound(StaticSounds.SUCCESS.getSound());
        LogHandler.logReset(player, "purification", "1");
        InventoryGUIHandler.openGUI(player, new EnchantClaimGUI());
    }
}
