package net.minecrement.events;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.teams.Team;
import net.minecrement.teams.TeamHandler;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.util.SingularityResetHelper;
import net.minecrement.ui.ActionBar;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Metadata;
import net.minestom.server.entity.MetadataDef;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerCancelDiggingEvent;
import net.minestom.server.event.player.PlayerStartDiggingEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.play.*;
import net.minestom.server.timer.Task;
import net.minecrement.Main;
import net.minecrement.blocks.BlockHandler;
import net.minecrement.blocks.CustomBlock;
import net.minecrement.challenges.ChallengeHandler;
import net.minecrement.mastery.MasteryHandler;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.regions.RegionHandler;
import net.minecrement.stats.LevelHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.statics.StaticSounds;

import java.text.DecimalFormat;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The core mining loop. Starting to dig a recognised block (when not auto-mining, when the Cave 4
 * mine is unlocked and the player has enough pickaxe power) begins a repeating task that accrues break
 * progress from mining speed against the block's effective hardness and, once full, breaks the block.
 * {@link #breakBlock} awards coins and XP (with mastery, multipliers, team and Lucky Mining bonuses),
 * rolls talisman, shard, trophy and hunt-paper drops, updates the player's level, and shows the
 * floating gain text. Active mining tasks are tracked per player in {@link #playerTasks}.
 */
public class EPlayerStartStopDiggingEvent implements EventInterface {

    public static final Map<UUID, Task> playerTasks = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> lastBreakTime = new ConcurrentHashMap<>();
    private static final Random random = new Random();
    private static final MiniMessage MINI_MESSAGE = CustomMiniMessage.INSTANCE;
    private static final DecimalFormat df = new DecimalFormat("0.##########");

    /**
     * The global UBER RARE talisman broadcast only fires when the effective chance (after talisman
     * luck) is at most this — i.e. it isn't shown for talismans the player's luck has made more common
     * than 1/10k.
     */
    private static final double TALISMAN_MESSAGE_MAX_CHANCE = 1.0 / 10000.0;

    /**
     * Registers the listener on construction.
     */
    public EPlayerStartStopDiggingEvent() {
        register();
    }

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(PlayerStartDiggingEvent.class, event -> {

            Player player = event.getPlayer();

            boolean autoMine = PlayerData.getData(player, PlayerDataKey.AUTO_MINE);

            if (autoMine) {
                player.sendMessage(MINI_MESSAGE.deserialize("<x> <red>You cannot mine blocks while auto mining is enabled!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            Point blockPoint = event.getBlockPosition();

            List<CustomBlock> blocks = BlockHandler.getBlocksByMaterial(event.getBlock().registry().material());

            CustomBlock matchedBlock = null;

            for (CustomBlock block : blocks) {
                String regionId = block.region();

                if (RegionHandler.isWithinRegion(blockPoint, regionId)) {
                    matchedBlock = block;
                    break;
                }
            }

            if (matchedBlock == null) {
                return;
            }

            int cave4Required = SingularityResetHelper.CAVE4_REGION_UNLOCK_LEVEL.getOrDefault(matchedBlock.region(), 0);
            if (cave4Required > 0) {
                Map<String, Integer> playerTree = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
                int unlocked = playerTree.getOrDefault(TreeUpgrade.UNLOCK_CAVE_4_MINES.name(), 0);
                if (unlocked < cave4Required) {
                    player.sendMessage(MINI_MESSAGE.deserialize("<x> <red>You need <medium_purple>Unlock Cave 4 Mines <red>level <white>" + cave4Required + " <red>to mine here!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
            }

            final CustomBlock block = matchedBlock;

            event.setCancelled(true);

            if (PlayerData.getData(player, PlayerDataKey.PICKAXE_POWER) < block.resistance()) {
                Map<String, Integer> playerTreeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
                if (!playerTreeUpgrades.containsKey(TreeUpgrade.OVERSEER.name()) && !ChallengeHandler.modifierActive(player, 3)) {
                    player.sendMessage(MINI_MESSAGE.deserialize("<x> <red>You need at least <reset><pickaxe_power:" + block.resistance() + ":none:true> <red>to break this block!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
            }

            if (playerTasks.containsKey(player.getUuid())) {
                playerTasks.get(player.getUuid()).cancel();
            }

            final double[] breakStage = {0};
            final double hardness = block.hardness() * block.resistance();

            final double[] coinsGained = {block.coins()};
            final double[] xpGained = {block.xp()};

            AtomicReference<Task> taskRef = new AtomicReference<>();

            Task task = MinecraftServer.getSchedulerManager().buildTask(() -> {
                if (playerTasks.get(player.getUuid()) != taskRef.get()) return;

                boolean autoMine2 = PlayerData.getData(player, PlayerDataKey.AUTO_MINE);
                if (autoMine2) {
                    player.sendMessage(MINI_MESSAGE.deserialize("<x> <red>You cannot mine blocks while auto mining is enabled!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    playerTasks.remove(player.getUuid());
                    taskRef.get().cancel();
                    return;
                }

                BigDouble currentMiningSpeed = PlayerData.getData(player, PlayerDataKey.MINING_SPEED);
                double currentProgressRate = Math.min(currentMiningSpeed.div(hardness).times(10).toDouble(), 10);

                breakStage[0] += currentProgressRate;
                if (!(breakStage[0] >= 10)) {
                    player.sendPacket(new BlockBreakAnimationPacket(-1, event.getBlockPosition(), (byte) Math.floor(breakStage[0])));
                }

                if (breakStage[0] >= 10) {
                    long now = System.currentTimeMillis();
                    long last = lastBreakTime.getOrDefault(player.getUuid(), 0L);
                    if (now - last >= 100) {
                        lastBreakTime.put(player.getUuid(), now);
                        breakBlock(player, event.getBlockPosition().asPos(), event.getBlock().registry().material(), block.sound(), coinsGained[0], xpGained[0], block.talismans(), block, false);
                    }
                    breakStage[0] = 0;
                }

            }).repeat(Duration.ofMillis(50)).schedule();

            taskRef.set(task);
            playerTasks.put(player.getUuid(), task);
        });

        Main.getGlobalEventHandler().addListener(PlayerCancelDiggingEvent.class, event -> {
            Player player = event.getPlayer();
            Task task = playerTasks.remove(player.getUuid());
            if (task != null) {
                task.cancel();
            }
            player.sendPacket(new BlockBreakAnimationPacket(-1, event.getBlockPosition(), (byte) -1));
        });
    }

    /**
     * Breaks a block for a player and applies all of its rewards. Raises the base coins and XP by the
     * mine's mastery exponent, applies the coin/XP multipliers, team and Lucky Mining bonuses, then
     * credits coins, XP, block counts and Mastery XP. Rolls each talisman (scaled by talisman luck,
     * with the secret-talisman and UBER RARE broadcasts), the shard, team-trophy and hunt-paper drops,
     * updates the player's level, and — unless auto-mining — spawns the floating gain text.
     *
     * @param player        the mining player
     * @param blockPosition the broken block's position
     * @param material      the broken block's material
     * @param sound         the break sound
     * @param coinsGained   the block's base coin yield
     * @param xpGained      the block's base XP yield
     * @param talismans     the block's talisman drop table (id to percent chance)
     * @param block         the custom block definition
     * @param isAutoMine    whether the break came from auto-mining (suppresses the floating text)
     */
    public static void breakBlock(Player player, Pos blockPosition, Material material, Sound sound, double coinsGained, double xpGained, HashMap<String, Double> talismans, CustomBlock block, boolean isAutoMine) {

        double masteryExponent = MasteryHandler.blockMasteryExponent(player, block.id());
        if (masteryExponent != 1.0) {
            coinsGained = Math.pow(coinsGained, masteryExponent);
            xpGained = Math.pow(xpGained, masteryExponent);
        }

        final float yOffset = 2f;

        int[] entityId1 = new int[1];
        entityId1[0] = random.nextInt() & Integer.MAX_VALUE;
        entityId1[0] = -1 - entityId1[0];

        float playerYaw = player.getPosition().yaw();

        player.playSound(sound, blockPosition);

        BigDouble coins = PlayerData.getData(player, PlayerDataKey.COINS);
        BigDouble seasonalLifetimeCoins = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_COINS);
        BigDouble lifetimeCoins = PlayerData.getData(player, PlayerDataKey.LIFETIME_COINS);
        BigDouble xp = PlayerData.getData(player, PlayerDataKey.XP);
        BigDouble seasonalLifetimeXp = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_XP);
        BigDouble lifetimeXp = PlayerData.getData(player, PlayerDataKey.LIFETIME_XP);
        long blocksBroken = PlayerData.getData(player, PlayerDataKey.BLOCKS_BROKEN);
        long lifetimeBlocksBroken = PlayerData.getData(player, PlayerDataKey.LIFETIME_BLOCKS_BROKEN);

        Map<String, Long> activeAbilities = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);
        if (activeAbilities.containsKey("fortune")) {
            long currentStacks = PlayerData.getData(player, PlayerDataKey.FORTUNE_ABILITY_STACKS);

            PlayerData.setData(player, PlayerDataKey.FORTUNE_ABILITY_STACKS, currentStacks + 1);

            PlayerData.updateTemporaryData(player);
        }

        if (activeAbilities.containsKey("xp")) {
            long currentStacks = PlayerData.getData(player, PlayerDataKey.XP_ABILITY_STACKS);

            PlayerData.setData(player, PlayerDataKey.XP_ABILITY_STACKS, currentStacks + 1);

            PlayerData.updateTemporaryData(player);
        }

        BigDouble coinMultiplier = Multiplier.getCoinMultiplier(player);
        BigDouble xpMultiplier = Multiplier.getXPMultiplier(player);

        BigDouble xpGainedBig = xpMultiplier.times(xpGained);

        String teamStringXp = PlayerData.getData(player, PlayerDataKey.TEAM);
        if (teamStringXp != null && !teamStringXp.isEmpty()) {
            Team teamXp = TeamHandler.getTeam(teamStringXp);
            if (teamXp != null) {
                int memberCount = teamXp.members().length;
                if (memberCount == 1) xpGainedBig = xpGainedBig.times(3.0);
                else if (memberCount == 2) xpGainedBig = xpGainedBig.times(2.0);
            }
        }

        BigDouble totalCoinsGained = coinMultiplier.times(coinsGained);

        Map<String, Integer> treeUpgrades = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        boolean luckyMining = treeUpgrades.containsKey(TreeUpgrade.LUCKY_MINING.name()) && random.nextDouble() < 0.05;
        if (luckyMining) {
            totalCoinsGained = totalCoinsGained.times(2);
            xpGainedBig = xpGainedBig.times(2);
        }

        coins = coins.add(totalCoinsGained);
        xp = xp.add(xpGainedBig);
        blocksBroken++;
        if (luckyMining) blocksBroken++;

        PlayerData.setData(player, PlayerDataKey.COINS, coins);
        PlayerData.setData(player, PlayerDataKey.LIFETIME_COINS, lifetimeCoins.add(totalCoinsGained));
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_COINS, seasonalLifetimeCoins.add(totalCoinsGained));
        PlayerData.setData(player, PlayerDataKey.XP, xp);
        PlayerData.setData(player, PlayerDataKey.LIFETIME_XP, lifetimeXp.add(xpGainedBig));
        PlayerData.setData(player, PlayerDataKey.SEASONAL_LIFETIME_XP, seasonalLifetimeXp.add(xpGainedBig));
        PlayerData.setData(player, PlayerDataKey.BLOCKS_BROKEN, blocksBroken);
        PlayerData.setData(player, PlayerDataKey.LIFETIME_BLOCKS_BROKEN, lifetimeBlocksBroken + 1);

        double masteryXpGain = Math.min(1e12, PlayerData.getData(player, PlayerDataKey.MASTERY_XP_YIELD).toDouble());
        MasteryHandler.addBlockMasteryXp(player, block.id(), masteryXpGain);

        List<String> currentTalismans = PlayerData.getData(player, PlayerDataKey.TALISMANS);

        List<String> updatedTalismans = new ArrayList<>(currentTalismans);

        double talismanLuck = PlayerData.getData(player, PlayerDataKey.TALISMAN_LUCK).toDouble();

        if (treeUpgrades.containsKey(TreeUpgrade.OVERKILL_SWINGS.name())) {
            long pickaxePower = PlayerData.getData(player, PlayerDataKey.PICKAXE_POWER);
            long excess = (long) (pickaxePower - block.resistance());
            if (excess > 0) talismanLuck += 0.1 * excess;
        }

        for (String talismanKey : talismans.keySet()) {

            double talismanChance = talismans.get(talismanKey);
            talismanChance /= 100;
            double ogTalismanChance = talismanChance;
            talismanChance *= talismanLuck;
            talismanChance = Math.min(talismanChance, 0.5);
            double randomDouble = random.nextDouble();
            if (randomDouble <= talismanChance) {
                if (updatedTalismans.contains(talismanKey)) {
                    continue;
                }

                ItemStack talisman = ItemHandler.getPhysicalItemFromString(talismanKey);

                Component name = talisman.get(DataComponents.CUSTOM_NAME);

                if (name == null) {
                    name = Component.text("ERROR! Please notify a staff member of this!");
                }

                if (talismanKey.equals("quarts_talisman")) {
                    double posX = blockPosition.x();
                    double posY = blockPosition.y();
                    double posZ = blockPosition.z();
                    long pickaxeTier = PlayerData.getData(player, PlayerDataKey.PICKAXE_TIER);
                    long helmetTier = PlayerData.getData(player, PlayerDataKey.HELMET_TIER);
                    long chestplateTier = PlayerData.getData(player, PlayerDataKey.CHESTPLATE_TIER);
                    long leggingsTier = PlayerData.getData(player, PlayerDataKey.LEGGINGS_TIER);
                    long bootsTier = PlayerData.getData(player, PlayerDataKey.BOOTS_TIER);
                    double level = PlayerData.getData(player, PlayerDataKey.LEVEL);

                    boolean posXBool = posX == 2000;
                    boolean posYBool = posY == 7;
                    boolean posZBool = posZ == 1990;
                    boolean pickaxeCorrect = pickaxeTier == 82;
                    boolean helmetCorrect = helmetTier == 2;
                    boolean chestplateCorrect = chestplateTier == 22;
                    boolean leggingsCorrect = leggingsTier == 2;
                    boolean bootsCorrect = bootsTier == 22;
                    boolean hasLevel = level >= 7222;

                    boolean allConditionsMet = posXBool && posYBool && posZBool && pickaxeCorrect && helmetCorrect
                            && chestplateCorrect && leggingsCorrect && bootsCorrect && hasLevel;

                    if (allConditionsMet) {
                        for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
                            onlinePlayer.playSound(StaticSounds.SECRET.getSound());
                            onlinePlayer.sendMessage(MINI_MESSAGE.deserialize("<heavy_gray><bold><obfuscated>???????<reset> "
                                    + rank.getDisplayName() + " " + player.getUsername()
                                    + " <gray>has found a <heavy_gray><obfuscated>????? ????????<reset><gray>! <dark_gray>("
                                    + df.format(Math.min(talismanChance * 100, 50)) + "%<dark_gray>)")
                            );
                        }
                    } else {
                        continue;
                    }
                }

                player.playSound(StaticSounds.PICKUP.getSound());
                player.sendMessage(
                        MINI_MESSAGE.deserialize("<gold><bold>TALISMAN!<reset> <gray>You got a ")
                                .append(name)
                                .append(MINI_MESSAGE.deserialize("<gray>!"))
                                .append(MINI_MESSAGE.deserialize(" <dark_gray>(<gray>" + df.format(Math.min(talismanChance * 100, 50)) + "%<dark_gray>)"))
                );
                updatedTalismans.add(talismanKey);
                PlayerData.setData(player, PlayerDataKey.TALISMANS, updatedTalismans);
                PlayerData.updateTemporaryData(player);

                Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);

                if (ogTalismanChance <= 0.00001 && talismanChance <= TALISMAN_MESSAGE_MAX_CHANCE) {
                    for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                        onlinePlayer.playSound(StaticSounds.UBER_RARE_DROP_SOUND.getSound());
                        onlinePlayer.sendMessage(MINI_MESSAGE.deserialize("<red><bold>UBER RARE DROP!<reset> "
                                        + rank.getDisplayName() + " " + player.getUsername()
                                        + " <gray>dropped a "
                                )
                                .append(name)
                                .append(MINI_MESSAGE.deserialize("<gray>!"))
                                .append(MINI_MESSAGE.deserialize(" <dark_gray>(<gray>" + df.format(Math.min(talismanChance * 100, 50)) + "%<dark_gray>)"))
                        );
                    }
                }
            }
        }

        double shard = PlayerData.getData(player, PlayerDataKey.SHARD);

        double shardChance = 0.00033333;
        if (activeAbilities.containsKey("shard")) {
            shardChance *= 3;
        }
        double randomDouble = random.nextDouble();
        if (randomDouble <= shardChance) {
            shard += 1;
            PlayerData.setData(player, PlayerDataKey.SHARD, shard);
            player.playSound(StaticSounds.SHARD.getSound());
            player.sendMessage(MINI_MESSAGE.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol()
                    + "<gray>You found a <shard><gray>! <dark_gray>(" + df.format(Math.min(shardChance * 100, 50))
                    + "%<dark_gray>)")
            );
        }

        int paperChance = 10000;

        if (random.nextInt(paperChance) == 0 && PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS).equals("NONE") && RegionHandler.isWithinRegion((Point) blockPosition, "overworld")) {
            ItemStack paper = ItemStack.builder(Material.PAPER)
                    .set(DataComponents.CUSTOM_NAME, MINI_MESSAGE.deserialize("<!italic><gray>Mysterious Invite"))
                    .set(DataComponents.LORE, List.of(
                            MINI_MESSAGE.deserialize("<!italic><dark_gray>Something feels off about this."),
                            MINI_MESSAGE.deserialize("<!italic><dark_gray>Some sort of invite to <black><obfuscated>ritual")
                    )).build();
            player.getInventory().setItemStack(9, paper);
            player.sendMessage(MINI_MESSAGE.deserialize("<!italic><sprite:\"minecraft:items\":item/paper> <dark_gray><italic>You find a strange piece of paper hidden between the cracks of the blocks."));
            PlayerData.setData(player, PlayerDataKey.HUNT_PROGRESS, "OBTAINED_PAPER");
        }

        String teamString = PlayerData.getData(player, PlayerDataKey.TEAM);

        if (teamString != null && !teamString.isEmpty()) {
            Team team = TeamHandler.getTeam(teamString);
            if (team == null) return;

            double trophyChance = 0.01;
            double randoDouble = random.nextDouble();

            if (randoDouble <= trophyChance) {
                int trophyLevel = team.upgrades().getOrDefault(TreeUpgrade.TROPHY_MULTIPLIER, 0);

                double trophiesEarned = (trophyLevel > 0)
                        ? TreeUpgrade.TROPHY_MULTIPLIER.getValueAtLevel(trophyLevel)
                        : 1.0;

                if (luckyMining) trophiesEarned *= 2;

                int memberCount = team.members().length;
                if (memberCount == 1) trophiesEarned *= 3.0;
                else if (memberCount == 2) trophiesEarned *= 2.0;

                double totalTrophies = team.trophies() + trophiesEarned;
                TeamHandler.setTrophies(teamString, totalTrophies);

                player.playSound(StaticSounds.TROPHY.getSound());
                player.sendMessage(MINI_MESSAGE.deserialize(
                        "<gold><bold>TROPHY!<reset> <gray>You got <trophies:" + trophiesEarned + ":none:false:true> <gray>for your team!"
                ));
            }
        }

        LevelHandler.updateLevel(player);

        player.playSound(StaticSounds.XP_GAIN.getSound());

        if (isAutoMine) return;

        Component component = MINI_MESSAGE.deserialize(
                "<level:" + xpGainedBig + ":add> <heavy_gray>| <coins:" + totalCoinsGained + ":add>"
        );

        player.sendPacket(new SpawnEntityPacket(
                entityId1[0],
                UUID.randomUUID(),
                EntityType.TEXT_DISPLAY,
                blockPosition.add(0.5, yOffset + 0.25, 0.5).withYaw(playerYaw + 180),
                0f,
                0,
                Vec.ZERO
        ));

        player.sendPacket(new EntityMetaDataPacket(entityId1[0], Map.of(
                MetadataDef.TextDisplay.TEXT.index(), Metadata.Component(component),
                MetadataDef.TextDisplay.BACKGROUND_COLOR.index(), Metadata.VarInt(0x00000000),
                MetadataDef.TextDisplay.TEXT_DISPLAY_FLAGS.index(), Metadata.Byte((byte) 0x01),
                MetadataDef.TextDisplay.POSITION_ROTATION_INTERPOLATION_DURATION.index(), Metadata.VarInt(2),
                MetadataDef.TextDisplay.TRANSFORMATION_INTERPOLATION_DURATION.index(), Metadata.VarInt(2),
                MetadataDef.TextDisplay.INTERPOLATION_DELAY.index(), Metadata.VarInt(2)
        )));

        MinecraftServer.getSchedulerManager().buildTask(() -> {

                player.sendPacket(new DestroyEntitiesPacket(entityId1[0]));

        }).delay(Duration.ofSeconds(1)).schedule();

    }

}
