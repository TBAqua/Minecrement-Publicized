package net.minecrement.commands;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.blocks.BlockHandler;
import net.minecrement.blocks.CustomBlock;
import net.minecrement.events.EPlayerStartStopDiggingEvent;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.util.SingularityResetHelper;
import net.minecrement.regions.RegionHandler;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.LogHandler;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.server.play.BlockBreakAnimationPacket;
import net.minestom.server.timer.Task;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code /automine} (alias {@code /am}) — toggles auto-mining of the block the player is looking at.
 * While active, a repeating task swings at the block, accrues break progress from the player's mining
 * speed against the block's hardness, and triggers the normal break effect each time it completes.
 * Running tasks are tracked per player in {@link #autoMineTasks}.
 */
public class AutoMineCommand extends Command {

    /** Active auto-mine tasks, keyed by player UUID. */
    public static final Map<UUID, Task> autoMineTasks = new ConcurrentHashMap<>();
    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /automine} command, toggling the auto-mine state on each use.
     */
    public AutoMineCommand() {
        super("automine", "am");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            boolean autoMineBool = PlayerData.getData(player, PlayerDataKey.AUTO_MINE);

            boolean isActivating = !autoMineBool;
            PlayerData.setData(player, PlayerDataKey.AUTO_MINE, isActivating);

            if (isActivating) {
                startAutoMineTask(player);
            } else {
                stopAutoMineTask(player, true);
                player.sendMessage(miniMessage.deserialize("<check> <green>Auto mine has been <medium_red>disabled<green>!"));
                player.playSound(StaticSounds.ERROR.getSound());
            }
        });
    }

    /**
     * Starts (or restarts) the auto-mine task for a player. Validates that they are looking at a
     * mineable block within reach, that any Cave 4 unlock requirement is met, and that they have enough
     * pickaxe power (unless they own Overseer); any failure disables auto-mine with feedback. On success
     * a 50ms task drives the break progress until the player moves away, disables it or goes offline.
     *
     * @param player the player to auto-mine for
     */
    public static void startAutoMineTask(Player player) {
        stopAutoMineTask(player, false);

        Point blockPoint = player.getTargetBlockPosition(5);
        if (blockPoint == null) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You must be looking at a block to start auto-mining!"));
            player.playSound(StaticSounds.ERROR.getSound());
            PlayerData.setData(player, PlayerDataKey.AUTO_MINE, false);
            return;
        }

        Instance instance = player.getInstance();
        Block minestomBlock = instance.getBlock(blockPoint);

        List<CustomBlock> blocks = BlockHandler.getBlocksByMaterial(minestomBlock.registry().material());
        CustomBlock matchedBlock = null;

        for (CustomBlock cb : blocks) {
            if (RegionHandler.isWithinRegion(blockPoint, cb.region())) {
                matchedBlock = cb;
                break;
            }
        }

        if (matchedBlock == null) {
            player.sendMessage(miniMessage.deserialize("<x> <red>This block cannot be auto-mined!"));
            player.playSound(StaticSounds.ERROR.getSound());
            PlayerData.setData(player, PlayerDataKey.AUTO_MINE, false);
            return;
        }

        int cave4Required = SingularityResetHelper.CAVE4_REGION_UNLOCK_LEVEL.getOrDefault(matchedBlock.region(), 0);
        if (cave4Required > 0) {
            Map<String, Integer> playerTree = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
            int unlocked = playerTree.getOrDefault(TreeUpgrade.UNLOCK_CAVE_4_MINES.name(), 0);
            if (unlocked < cave4Required) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You need <medium_purple>Unlock Cave 4 Mines <red>level <white>" + cave4Required + " <red>to mine here!"));
                player.playSound(StaticSounds.ERROR.getSound());
                PlayerData.setData(player, PlayerDataKey.AUTO_MINE, false);
                return;
            }
        }

        Map<String, Integer> autoTree = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        if ((long) PlayerData.getData(player, PlayerDataKey.PICKAXE_POWER) < matchedBlock.resistance()
                && !autoTree.containsKey(TreeUpgrade.OVERSEER.name())) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need more power to break this!"));
            player.playSound(StaticSounds.ERROR.getSound());
            PlayerData.setData(player, PlayerDataKey.AUTO_MINE, false);
            return;
        }

        final CustomBlock block = matchedBlock;
        final double[] breakStage = {0};

        player.sendMessage(miniMessage.deserialize("<check> <green>Auto mine has been <medium_green>enabled<green>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
        LogHandler.logAutoMineStart(player);

        Task task = MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!player.isOnline() || !(boolean)PlayerData.getData(player, PlayerDataKey.AUTO_MINE)) {
                stopAutoMineTask(player, true);
                return;
            }

            if (player.getPosition().distance(blockPoint) > 4.0) {
                player.sendMessage(miniMessage.deserialize("<x> <red>Auto-mine stopped! You moved too far away."));
                player.playSound(StaticSounds.ERROR.getSound());
                PlayerData.setData(player, PlayerDataKey.AUTO_MINE, false);
                stopAutoMineTask(player, true);
                return;
            }

            double hardness = block.hardness() * block.resistance();
            BigDouble miningSpeed = PlayerData.getData(player, PlayerDataKey.MINING_SPEED);
            double progressRate = Math.min(miningSpeed.div(hardness).times(10).toDouble(), 10);

            if (breakStage[0] >= 10) {
                breakStage[0] = 0;
                EPlayerStartStopDiggingEvent.breakBlock(
                        player,
                        blockPoint.asPos(),
                        minestomBlock.registry().material(),
                        block.sound(),
                        block.coins(),
                        block.xp(),
                        block.talismans(),
                        block,
                        true
                );
            }

            player.swingMainHand();
            breakStage[0] += progressRate;

        }).repeat(Duration.ofMillis(50)).schedule();

        autoMineTasks.put(player.getUuid(), task);
    }

    /**
     * Stops a player's auto-mine task, cancelling the scheduled task and clearing the block-break
     * animation. When {@code resetData} is set it also clears the AUTO_MINE flag and logs the stop.
     *
     * @param player    the player to stop auto-mining for
     * @param resetData whether to clear the persisted auto-mine flag and log the stop
     */
    public static void stopAutoMineTask(Player player, boolean resetData) {
        if (resetData) {
            PlayerData.setData(player, PlayerDataKey.AUTO_MINE, false);
            if (autoMineTasks.containsKey(player.getUuid())) {
                LogHandler.logAutoMineStop(player);
            }
        }

        Task task = autoMineTasks.remove(player.getUuid());
        if (task != null) {
            task.cancel();
        }

        if (player.getInstance() == null || !player.isOnline()) {
            return;
        }

        Point blockPoint = player.getTargetBlockPosition(5);
        if (blockPoint != null) {
            player.sendPacket(new BlockBreakAnimationPacket(-1, blockPoint, (byte) -1));
        }
    }
}