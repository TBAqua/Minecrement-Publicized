package net.minecrement.commands;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.Main;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.play.BlockActionPacket;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code /ringring <player>} — a novelty staff command that briefly places a ringing bell above a
 * target player (restoring the original block afterward) to get their attention. Restricted to ranks
 * of weight 120+ or a specific whitelisted UUID.
 */
public class RingRingCommand extends Command {

    /**
     * Registers the {@code /ringring} command, its condition and the player argument.
     */
    public RingRingCommand() {
        super("ringring");
        ArgumentString playerArg = ArgumentType.String("player");

        playerArg.setSuggestionCallback((sender, context, suggestion)-> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                suggestion.addEntry(new SuggestionEntry(player.getUsername()));
            }
        });

        setDefaultExecutor((sender, context)-> {
            sender.sendMessage("say a player");
        });

        setCondition((sender, context)-> {
            if (!(sender instanceof Player player)) return false;

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);

            return rank.getWeight() >= 120 || player.getUuid().toString().equals("ea91ee95-38fa-4946-b8a1-243befd37cd6");
        });

        addSyntax((sender, context) -> {
            Player player = (Player) sender;
            Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(context.get(playerArg));
            if (target == null) return;

            BlockVec blockpos = target.getPosition().asBlockVec().add(0, 2, 0);

            InstanceContainer instanceContainer = Main.getInstanceContainer();

            int material = instanceContainer.getBlock(blockpos).id();

            instanceContainer.setBlock(blockpos, Block.BELL);

            Block bell = instanceContainer.getBlock(blockpos);
            AtomicInteger iteration = new AtomicInteger();

            MinecraftServer.getSchedulerManager().submitTask(() -> {

                instanceContainer.sendGroupedPacket(
                        new BlockActionPacket(
                                (Point) blockpos,
                                (byte) 1,
                                (byte) 2,
                                bell
                        )
                );

                instanceContainer.playSound(
                        Sound.sound(
                                Key.key("minecraft:block.bell.use"),
                                Sound.Source.BLOCK,
                                1f,
                                1f
                        ),
                        blockpos
                );

                if (iteration.incrementAndGet() > 50) {
                    Block newBlock = Block.fromBlockId(material);

                    if (newBlock != null) {
                        instanceContainer.setBlock(blockpos, newBlock);
                    }

                    return TaskSchedule.stop();
                }

                return TaskSchedule.tick(1);
            });

            player.sendMessage(MiniMessage.miniMessage().deserialize("<!italic><check> <green>Successfully woke up " + target.getUsername()));
            target.sendMessage(MiniMessage.miniMessage().deserialize("<sprite:\"minecraft:items\":item/bell> <gold>Ring Ring!"));
        }, playerArg);

    }
}
