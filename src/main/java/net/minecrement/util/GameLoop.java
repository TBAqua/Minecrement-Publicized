package net.minecrement.util;

import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.leaderboards.LeaderboardHandler;
import net.minecrement.mastery.MasteryHandler;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.npcs.ritual.RitualHuntNPC;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.runes.OpenableRune;
import net.minecrement.runes.Rune;
import net.minecrement.runes.RuneHandler;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.teams.Team;
import net.minecrement.teams.TeamHandler;
import net.minecrement.playerdata.TreeUpgrade;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minecrement.ui.ActionBar;
import net.minecrement.ui.Scoreboard;
import net.minecrement.ui.custom.runegui.SubRuneGUI;
import net.minestom.server.tag.Tag;
import net.minestom.server.tag.TagReadable;
import net.minestom.server.tag.TagSerializer;
import net.minestom.server.tag.TagWritable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecrement.util.StaffCheckHandler;

import java.time.Duration;
import java.util.*;

/**
 * Registers all of the server's repeating gameplay tasks. Per-second work updates the action bar,
 * play time and position, grants rune-opening Mastery XP and the auto-gain reset bonuses, and
 * auto-activates abilities; faster ticks drive the rune-open title animation and scoreboard; slower
 * ticks update the tab list, and a per-minute task rotates broadcast tips, awards Tokens and team XP
 * and runs the Trophy Factory auto-buy. A 50ms loop handles the core rune-opening interaction —
 * charging the cost, rolling runes by weight with luck/bulk/clone/mastery applied, and tallying the
 * session results.
 */
public class GameLoop {

    private static final Logger log = LoggerFactory.getLogger(GameLoop.class);
    private static long cycle = 1;
    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Random random = new Random();
    private static final Tag<Byte> OPENING_RUNES_TAG = Tag.Byte("opening_runes");
    private static final Tag<Map<String, Double>> RUNE_DISPLAY_BUFFER = Tag.Structure("rune_display_buffer", new TagSerializer<>() {
        @Override
        public @NotNull Map<String, Double> read(@NotNull TagReadable reader) {
            CompoundBinaryTag compound = (CompoundBinaryTag) reader.getTag(Tag.NBT("data"));
            if (compound == null) return new HashMap<>();
            Map<String, Double> map = new HashMap<>();
            for (String key : compound.keySet()) map.put(key, compound.getDouble(key));
            return map;
        }
        @Override
        public void write(@NotNull TagWritable writer, @Nullable Map<String, Double> value) {
            if (value == null) { writer.removeTag(Tag.NBT("data")); return; }
            CompoundBinaryTag.Builder builder = CompoundBinaryTag.builder();
            value.forEach(builder::putDouble);
            writer.setTag(Tag.NBT("data"), builder.build());
        }
    });

    /**
     * Schedules every repeating game-loop task. Called once during server startup.
     */
    public static void init() {
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                ActionBar.sendActionBar(player);
                long playTimeInSeconds = PlayerData.getData(player, PlayerDataKey.SECONDS_PLAYED);
                long playTimeInSecondsLifetime = PlayerData.getData(player, PlayerDataKey.LIFETIME_SECONDS_PLAYED);
                playTimeInSecondsLifetime++;
                playTimeInSeconds++;
                Pos pos = player.getPosition();
                ArrayList<Double> positions = new ArrayList<>(List.of(pos.x(), pos.y(), pos.z(), (double) pos.yaw(), (double) pos.pitch()));
                PlayerData.setData(player, PlayerDataKey.POSITION, positions);
                PlayerData.setData(player, PlayerDataKey.SECONDS_PLAYED, playTimeInSeconds);
                PlayerData.setData(player, PlayerDataKey.LIFETIME_SECONDS_PLAYED, playTimeInSecondsLifetime);

                if (player.hasTag(OPENING_RUNES_TAG)) {
                    String activeRuneId = player.getTag(Tag.String("active_rune"));
                    if (activeRuneId != null) {
                        OpenableRune activeRune = RuneHandler.getOpenableRune(activeRuneId);
                        if (activeRune != null) {
                            try {
                                @SuppressWarnings("unchecked")
                                PlayerDataKey<BigDouble> currencyKey =
                                        (PlayerDataKey<BigDouble>) PlayerDataKey.valueOf(activeRune.costCurrency().toUpperCase());
                                if (!PlayerData.getData(player, currencyKey).lt(activeRune.costAmount())) {
                                    double yield = Math.min(1e12, PlayerData.getData(player, PlayerDataKey.MASTERY_XP_YIELD).toDouble());
                                    MasteryHandler.addRuneMasteryXp(player, activeRuneId, 10.0 * yield);
                                }
                            } catch (IllegalArgumentException ignored) {}
                        }
                    }
                }

                Map<String, Integer> playerTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
                double gainFactor = playerTreeUpgrades.containsKey(TreeUpgrade.ULTIMATE_AUTOMATIC_RESETS.name()) ? 0.02 : 0.01;

                if (playerTreeUpgrades.containsKey(TreeUpgrade.REBIRTH_AUTO_GAIN.name())) {
                    BigDouble highestRebirth = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_REBIRTH);
                    if (highestRebirth.gte(1)) {
                        BigDouble gain = highestRebirth.times(gainFactor);
                        PlayerData.setData(player, PlayerDataKey.REBIRTH, PlayerData.getData(player, PlayerDataKey.REBIRTH).add(gain));
                        PlayerData.setData(player, PlayerDataKey.LIFETIME_REBIRTH, PlayerData.getData(player, PlayerDataKey.LIFETIME_REBIRTH).add(gain));
                        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH, PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH).add(gain));
                    }
                }

                if (playerTreeUpgrades.containsKey(TreeUpgrade.PRESTIGE_AUTO_GAIN.name())) {
                    BigDouble highestPrestige = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_PRESTIGE);
                    if (highestPrestige.gte(1)) {
                        BigDouble gain = highestPrestige.times(gainFactor);
                        PlayerData.setData(player, PlayerDataKey.PRESTIGE, PlayerData.getData(player, PlayerDataKey.PRESTIGE).add(gain));
                        PlayerData.setData(player, PlayerDataKey.LIFETIME_PRESTIGE, PlayerData.getData(player, PlayerDataKey.LIFETIME_PRESTIGE).add(gain));
                        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE, PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE).add(gain));
                    }
                }

                if (playerTreeUpgrades.containsKey(TreeUpgrade.ASCENSION_AUTO_GAIN.name())) {
                    BigDouble highestAscension = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_ASCENSION);
                    if (highestAscension.gte(1)) {
                        BigDouble gain = highestAscension.times(gainFactor);
                        PlayerData.setData(player, PlayerDataKey.ASCENSION, PlayerData.getData(player, PlayerDataKey.ASCENSION).add(gain));
                        PlayerData.setData(player, PlayerDataKey.LIFETIME_ASCENSION, PlayerData.getData(player, PlayerDataKey.LIFETIME_ASCENSION).add(gain));
                        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION, PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION).add(gain));
                    }
                }

                if (playerTreeUpgrades.containsKey(TreeUpgrade.AUTO_TRANSCENDANCE.name())) {
                    BigDouble highestTranscension = PlayerData.getData(player, PlayerDataKey.SINGULARITY_HIGHEST_TRANSCENSION);
                    if (highestTranscension.gte(1)) {
                        BigDouble gain = highestTranscension.times(gainFactor);
                        PlayerData.setData(player, PlayerDataKey.TRANSCENSION, PlayerData.getData(player, PlayerDataKey.TRANSCENSION).add(gain));
                        PlayerData.setData(player, PlayerDataKey.LIFETIME_TRANSCENSION, PlayerData.getData(player, PlayerDataKey.LIFETIME_TRANSCENSION).add(gain));
                        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION, PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION).add(gain));
                    }
                }

                if (playerTreeUpgrades.containsKey(TreeUpgrade.YOU_ALL_WANTED_THIS.name())
                        && PlayerData.getData(player, PlayerDataKey.AUTO_ABILITIES)
                        && !net.minecrement.challenges.ChallengeHandler.modifierActive(player, 1)) {
                    List<String> equippedAbilities = PlayerData.getData(player, PlayerDataKey.EQUIPED_ABILITIES);
                    Map<String, Long> activeAbilities = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);
                    Map<String, Long> cooldowns = PlayerData.getData(player, PlayerDataKey.COOLDOWNS);
                    long now = System.currentTimeMillis();
                    for (String abilityId : equippedAbilities) {
                        long activeEnd = activeAbilities.getOrDefault(abilityId, 0L);
                        long cooldownEnd = cooldowns.getOrDefault(abilityId, 0L);
                        if (now >= activeEnd && now >= cooldownEnd) {
                            PickaxeAbility ability = AbilityHandler.get(abilityId);
                            if (ability != null) AbilityHandler.useAbility(player, ability);
                        }
                    }
                }
            }
        }).repeat(Duration.ofSeconds(1)).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (!player.hasTag(OPENING_RUNES_TAG)) continue;

                Map<String, Double> displayBuffer = player.getTag(RUNE_DISPLAY_BUFFER);
                if (displayBuffer == null || displayBuffer.isEmpty()) continue;

                String activeRuneId = player.getTag(Tag.String("active_rune"));
                if (activeRuneId == null) continue;
                OpenableRune openableRune = RuneHandler.getOpenableRune(activeRuneId);
                if (openableRune == null) continue;

                player.setTag(RUNE_DISPLAY_BUFFER, new HashMap<>());
                PlayerData.updateTemporaryData(player);
                SubRuneGUI.tryRefresh(player);

                List<Rune> sortedRunes = new ArrayList<>(openableRune.possibleRunes());
                sortedRunes.sort(Comparator.comparingDouble(Rune::weight));

                StringBuilder sb = new StringBuilder();
                for (Rune r : sortedRunes) {
                    Double amt = displayBuffer.get(r.id());
                    if (amt == null || amt <= 0) continue;
                    sb.append("<gray>+").append(r.colorTag())
                            .append(NumberFormatUtil.format(amt))
                            .append(" <heavy_gray>| ");
                }
                String titleStr = sb.length() > 14 ? sb.substring(0, sb.length() - 14) : "";

                player.playSound(StaticSounds.RUNE_OPEN.getSound());
                player.sendTitlePart(TitlePart.TIMES, Title.Times.times(Duration.ofMillis(0), Duration.ofMillis(1500), Duration.ofMillis(500)));
                player.sendTitlePart(TitlePart.TITLE, Component.text(""));
                player.sendTitlePart(TitlePart.SUBTITLE, miniMessage.deserialize(titleStr));
            }
        }).repeat(Duration.ofSeconds(1)).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                Scoreboard.updatePlayer(player);
            }
        }).repeat(Duration.ofMillis(2500)).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                TabUtils.updateTeam(player);
                TabUtils.updateDisplayName(player);
            }
        }).repeat(Duration.ofSeconds(5)).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            LeaderboardHandler.updateLeaderboards();
            Collection<Player> onlinePlayers = MinecraftServer.getConnectionManager().getOnlinePlayers();

            for (Player onlinePlayer : onlinePlayers) {
                onlinePlayer.sendMessage(miniMessage.deserialize(""));

                Component tip = switch ((int) cycle) {
                    case 1 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <gray>Click <medium_yellow><bold><click:open_url:'https://discord.gg/QqK8yr6557'>HERE</click><reset> <gray>to join our <blue><bold>DISCORD<reset><gray>!");
                    case 2 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>DID YOU KNOW?<reset> <gray>You can run <red>/automine <gray>to automatically break blocks!");
                    case 3 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <gray>Click <medium_yellow><bold><click:open_url:'https://minecrement.tebex.io'>HERE</click><reset> <gray>to view our <medium_purple><bold>STORE<reset><gray>!");
                    case 4 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>DID YOU KNOW?<reset> <gray>If your <mining_speed> <gray>is greater than the <resistance> <gray>x <hardness> <gray>of a block, you will <red><bold>INSTAMINE <reset><gray>it!");
                    case 5 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>PRO TIP!<reset> <gray>Reach your first <rebirth> <gray>to unlock the <red>/gear <gray>command!");
                    case 6 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>GOAL!<reset> <gray>Reach your first <prestige> <gray>to unlock the <red>/rebirth <gray>command!");
                    case 7 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>HELP!<reset> <gray>Confused? Use <red>/wiki <gray>to access our fandom wiki!");
                    case 8 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>DID YOU KNOW?<reset> <gray>Runes give powerful stat bonuses! Visit the <medium_green>Rune Area <gray>and open rune spawners to collect them!");
                    case 9 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>PRO TIP!<reset> <gray>Talismans boost your stats passively — equip them in <red>/talismans <gray>and collect as many as you can!");
                    case 10 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>GOAL!<reset> <gray>Reach your first <ascension> <gray>to unlock the <red>/ascension <gray>command and a whole new layer of progression!");
                    case 11 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>DID YOU KNOW?<reset> <gray>Abilities can massively boost your stats! Use <red>/abilities <gray>to manage and equip them!");
                    case 12 -> miniMessage.deserialize("<dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <medium_blue><bold>PRO TIP!<reset> <gray>The Singularity upgrade tree persists across resets — invest your <singularity> <gray>wisely!");
                    default -> Component.empty();
                };

                onlinePlayer.sendMessage(tip);
                onlinePlayer.sendMessage(miniMessage.deserialize(""));
                onlinePlayer.playSound(StaticSounds.ALERT.getSound());

                String team = PlayerData.getData(onlinePlayer, PlayerDataKey.TEAM);
                if (!team.isEmpty()) {
                    double xp = TeamHandler.getXP(team);
                    TeamHandler.setXP(team, xp + 1);
                }

                BigDouble tokenYield = PlayerData.getData(onlinePlayer, PlayerDataKey.TOKEN_YIELD);
                PlayerData.setData(onlinePlayer, PlayerDataKey.TOKEN,
                        PlayerData.getData(onlinePlayer, PlayerDataKey.TOKEN).add(tokenYield));

                Map<String, Integer> minuteTreeUpgrades = PlayerData.getData(onlinePlayer, PlayerDataKey.TREE_UPGRADES);

                if (minuteTreeUpgrades.containsKey(TreeUpgrade.TROPHY_FACTORY.name())
                        && !team.isEmpty()) {
                    Team trophyTeam = TeamHandler.getTeam(team);
                    boolean anyBought = true;
                    while (anyBought && trophyTeam != null) {
                        anyBought = false;
                        for (TreeUpgrade teamUpgrade : TreeUpgrade.values()) {
                            if (!teamUpgrade.isTeamUpgrade()) continue;
                            int currentLevel = trophyTeam.upgrades().getOrDefault(teamUpgrade, 0);
                            if (currentLevel >= teamUpgrade.getMaxUpgradeLevel()) continue;
                            if (trophyTeam.level() < teamUpgrade.getRequiredTeamLevel()) continue;
                            Team captured = trophyTeam;
                            if (!teamUpgrade.arePrerequisitesMet(u -> captured.upgrades().getOrDefault(u, 0))) continue;
                            double cost = teamUpgrade.getCostAtLevel(currentLevel).toDouble();
                            if (trophyTeam.trophies() < cost) continue;
                            Map<TreeUpgrade, Integer> updatedUpgrades = new HashMap<>(trophyTeam.upgrades());
                            updatedUpgrades.merge(teamUpgrade, 1, Integer::sum);
                            trophyTeam = new Team(
                                trophyTeam.trophies() - cost, trophyTeam.level(), trophyTeam.xp(),
                                trophyTeam.owner(), trophyTeam.members(), trophyTeam.invited(),
                                trophyTeam.maxMembers(), trophyTeam.tag(), updatedUpgrades
                            );
                            TeamHandler.modifyTeam(team, trophyTeam);
                            anyBought = true;
                            break;
                        }
                    }
                }
            }

            cycle++;
            if (cycle > 12) cycle = 1;
        }).repeat(Duration.ofMinutes(1)).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (player.getInstance() == null) continue;

                if (StaffCheckHandler.isUnderCheck(player)) {
                    if (player.hasTag(OPENING_RUNES_TAG)) {
                        player.removeTag(OPENING_RUNES_TAG);
                        player.setTag(SESSION_RUNES, new HashMap<>());
                        player.setTag(RUNE_DISPLAY_BUFFER, new HashMap<>());
                    }
                    continue;
                }

                Collection<Entity> entities = player.getInstance().getNearbyEntities(player.getPosition(), 0.75);

                boolean foundRune = false;
                for (Entity entity : entities) {
                    if (!entity.hasTag(Tag.String("rune"))) {
                        if (!entity.hasTag(Tag.String("huntdisplay"))) continue;
                        RitualHuntNPC.enterHuntDisplay(player);
                    };

                    foundRune = true;
                    if (player.hasTag(Tag.Byte("rune_cooldown"))) continue;

                    String runeId = entity.getTag(Tag.String("rune"));
                    OpenableRune rune = RuneHandler.getOpenableRune(runeId);
                    if (rune == null) continue;

                    double costAmount = rune.costAmount();
                    PlayerDataKey<?> rawCurrencyKey;
                    try {
                        rawCurrencyKey = PlayerDataKey.valueOf(rune.costCurrency().toUpperCase());
                    } catch (IllegalArgumentException e) {
                        log.error("Invalid currency type for rune {}: {}", runeId, rune.costCurrency().toUpperCase());
                        continue;
                    }
                    @SuppressWarnings("unchecked")
                    PlayerDataKey<BigDouble> costCurrency = (PlayerDataKey<BigDouble>) rawCurrencyKey;

                    BigDouble ownedCurrency = PlayerData.getData(player, costCurrency);
                    if (ownedCurrency.lt(costAmount)) {
                        player.setTag(Tag.Byte("rune_cooldown"), (byte) 1);
                        player.playSound(StaticSounds.ERROR.getSound());
                        player.sendMessage(miniMessage.deserialize("<x> <red>You cannot afford this!"));

                        MinecraftServer.getSchedulerManager().buildTask(() -> {
                            player.removeTag(Tag.Byte("rune_cooldown"));
                        }).delay(Duration.ofMillis(1000)).schedule();
                        continue;
                    }

                    PlayerData.setData(player, costCurrency, ownedCurrency.sub(costAmount));

                    if (!player.hasTag(OPENING_RUNES_TAG)) {
                        player.setTag(OPENING_RUNES_TAG, (byte) 1);
                        LogHandler.logRuneSessionStart(player, runeId);
                    }

                    player.setTag(Tag.String("active_rune"), runeId);

                    double runeBulk = Math.max(1, Math.floor(Math.min(Double.MAX_VALUE, PlayerData.getData(player, PlayerDataKey.RUNE_BULK).toDouble())));
                    double runeLuck = Math.max(1, Math.floor(Math.min(Double.MAX_VALUE, PlayerData.getData(player, PlayerDataKey.RUNE_LUCK).toDouble())));
                    boolean runeLuckEnabled = PlayerData.getData(player, PlayerDataKey.RUNE_LUCK_ENABLED);
                    if (!runeLuckEnabled) runeLuck = 1;
                    double runeClone = Math.max(1, Math.floor(PlayerData.getData(player, PlayerDataKey.RUNE_CLONE)));
                    double runeSpeed = Math.floor(PlayerData.getData(player, PlayerDataKey.RUNE_SPEED));

                    double runeMasteryExp = MasteryHandler.runeMasteryExponent(player, runeId);
                    if (runeMasteryExp != 1.0) {
                        runeBulk = Math.min(Double.MAX_VALUE, Math.pow(runeBulk, runeMasteryExp));
                        runeLuck = Math.min(Double.MAX_VALUE, Math.pow(runeLuck, runeMasteryExp));
                    }

                    if (runeSpeed > 10) {
                        runeBulk *= runeSpeed / 10.0;
                        runeSpeed = 10;
                    }

                    Map<String, Long> activeAbilities = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);

                    List<Rune> runeList = new ArrayList<>(rune.possibleRunes());
                    runeList.sort(Comparator.comparingDouble(Rune::weight));

                    Map<String, Integer> runePlayerUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
                    boolean echoesOfSecrets = runePlayerUpgrades.containsKey(TreeUpgrade.ECHOES_OF_SECRETS.name());
                    Map<Rune, Double> runeWeights = new LinkedHashMap<>();
                    for (Rune r : runeList) {
                        double w = r.weight();
                        if (echoesOfSecrets && r.isSecret()) w *= 1.15;
                        runeWeights.put(r, w);
                    }
                    double originalTotalWeight = runeWeights.values().stream().mapToDouble(Double::doubleValue).sum();
                    Map<Rune, Double> results = new LinkedHashMap<>();

                    if (runeBulk < 50) {
                        int rolls = (int) runeBulk;
                        for (int i = 0; i < rolls; i++) {
                            double roll = random.nextDouble() * originalTotalWeight;
                            double cumulative = 0;
                            for (Rune r : runeList) {
                                cumulative += runeWeights.get(r);
                                if (roll <= cumulative) {
                                    results.merge(r, 1.0, Double::sum);
                                    break;
                                }
                            }
                            if (runeLuck > 1) {
                                for (Rune r : runeList) {
                                    double extraProb = Math.min(1.0, runeWeights.get(r) * (runeLuck - 1) / originalTotalWeight);
                                    if (random.nextDouble() < extraProb) {
                                        results.merge(r, 1.0, Double::sum);
                                    }
                                }
                            }
                        }
                    } else {
                        for (Rune r : runeList) {
                            double boostedWeight = runeWeights.get(r) * runeLuck;
                            double probability = Math.min(1.0, boostedWeight / originalTotalWeight);
                            double expected = runeBulk * probability;
                            double variance = runeBulk * probability * (1 - probability);
                            double stdDev = Math.sqrt(Math.max(0, variance));
                            double rolledAmount = Math.floor(expected + (random.nextGaussian() * stdDev) + 0.5);
                            rolledAmount = Math.max(0, rolledAmount);
                            if (rolledAmount > 0) results.put(r, rolledAmount);
                        }
                    }

                    if (runeClone > 1 && !results.isEmpty()) {
                        results.replaceAll((r, amt) -> amt * runeClone);
                    }

                    if (!results.isEmpty()) {
                        HashMap<String, io.github.ad417.BreakInfinity.BigDouble> totalRunes = new HashMap<>(PlayerData.getData(player, PlayerDataKey.RUNES_OWNED));
                        Map<String, Double> currentSession = player.getTag(SESSION_RUNES);
                        HashMap<String, Double> sessionRunes = new HashMap<>(currentSession != null ? currentSession : new HashMap<>());
                        Map<String, Double> currentBuffer = player.getTag(RUNE_DISPLAY_BUFFER);
                        HashMap<String, Double> displayBuffer = new HashMap<>(currentBuffer != null ? currentBuffer : new HashMap<>());

                        List<Map.Entry<Rune, Double>> sortedResults = new ArrayList<>(results.entrySet());
                        sortedResults.sort(Comparator.comparingDouble(e -> e.getKey().weight()));

                        for (Map.Entry<Rune, Double> entry : sortedResults) {
                            Rune type = entry.getKey();
                            double addedAmt = Math.floor(entry.getValue());
                            String typeId = type.id();
                            totalRunes.put(typeId, totalRunes.getOrDefault(typeId, io.github.ad417.BreakInfinity.BigDouble.ZERO).add(addedAmt));
                            sessionRunes.put(typeId, sessionRunes.getOrDefault(typeId, 0.0) + addedAmt);
                            displayBuffer.merge(typeId, addedAmt, Double::sum);
                        }

                        player.setTag(RUNE_DISPLAY_BUFFER, displayBuffer);
                        player.setTag(SESSION_RUNES, sessionRunes);
                        PlayerData.setData(player, PlayerDataKey.RUNES_OWNED, totalRunes);
                    }


                    long tickDelay = (long) Math.max(2, Math.ceil(20.0 / Math.max(1.0, runeSpeed)));
                    player.setTag(Tag.Byte("rune_cooldown"), (byte) 1);
                    MinecraftServer.getSchedulerManager().buildTask(() -> {
                        player.removeTag(Tag.Byte("rune_cooldown"));
                    }).delay(Duration.ofMillis(tickDelay * 50)).schedule();
                }

                if (!foundRune && player.hasTag(OPENING_RUNES_TAG)) {
                    Map<String, Double> sessionMap = player.getTag(SESSION_RUNES);
                    String endRuneId = player.getTag(Tag.String("active_rune"));
                    LogHandler.logRuneSessionEnd(player, endRuneId, sessionMap);
                    player.sendMessage(miniMessage.deserialize("<medium_gray>You finished opening <medium_green><bold>" + endRuneId.toUpperCase().replace("_", " ") + "<reset><medium_gray> and received:"));

                    List<String> sortedKeys = getStrings(sessionMap, endRuneId);
                    for (String key : sortedKeys) {
                        OpenableRune openable = RuneHandler.getOpenableRune(endRuneId);
                        Rune runeType = openable.possibleRunes().stream()
                                .filter(r -> r.id().equals(key))
                                .findFirst()
                                .orElse(null);

                        if (runeType != null) {
                            String name = runeType.displayName();
                            String amount = NumberFormatUtil.format(sessionMap.get(key));
                            player.sendMessage(miniMessage.deserialize(" <medium_gray>" + StaticSymbols.DIAMOND.getSymbol() + " " + name + " <light_gray>x" + amount));
                        }
                    }
                    player.removeTag(OPENING_RUNES_TAG);
                    player.setTag(SESSION_RUNES, new HashMap<>());
                    player.setTag(RUNE_DISPLAY_BUFFER, new HashMap<>());
                    PlayerData.updateTemporaryData(player);
                }
            }
        }).repeat(Duration.ofMillis(50)).schedule();
    }

    /**
     * Orders a rune-opening session's result keys by rune rarity (rarest first) for the summary message.
     *
     * @param sessionMap the runes obtained this session, by rune id
     * @param entityName the openable-rune id that was opened
     * @return the session's rune ids sorted by weight
     */
    private static @NotNull List<String> getStrings(Map<String, Double> sessionMap, String entityName) {
        if (sessionMap == null) return new ArrayList<>();
        OpenableRune openable = RuneHandler.getOpenableRune(entityName);
        Map<String, Double> weightMap = new HashMap<>();
        if (openable != null) {
            for (Rune r : openable.possibleRunes()) weightMap.put(r.id(), r.weight());
        }
        List<String> sortedKeys = new ArrayList<>(sessionMap.keySet());
        sortedKeys.sort(Comparator.comparingDouble(k -> weightMap.getOrDefault(k, 0.0)));
        return sortedKeys;
    }

    private static final Tag<Map<String, Double>> SESSION_RUNES = Tag.Structure("session_runes", new TagSerializer<>() {
        @Override
        public @NotNull Map<String, Double> read(@NotNull TagReadable reader) {
            CompoundBinaryTag compound = (CompoundBinaryTag) reader.getTag(Tag.NBT("data"));
            if (compound == null) return new HashMap<>();
            Map<String, Double> map = new HashMap<>();
            for (String key : compound.keySet()) {
                map.put(key, compound.getDouble(key));
            }
            return map;
        }

        @Override
        public void write(@NotNull TagWritable writer, @Nullable Map<String, Double> value) {
            if (value == null) {
                writer.removeTag(Tag.NBT("data"));
                return;
            }
            CompoundBinaryTag.Builder builder = CompoundBinaryTag.builder();
            value.forEach(builder::putDouble);
            writer.setTag(Tag.NBT("data"), builder.build());
        }
    });

    /**
     * @param player the player
     * @return the runes the player has obtained in their current opening session, by rune id
     */
    public static Map<String, Double> getSessionRunes(Player player) {
        return player.getTag(SESSION_RUNES);
    }
}