package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentDouble;
import net.minestom.server.entity.Player;

/**
 * {@code /shardall <amount>} — gifts the given number of Shards to every online player, with an
 * announcement and sound. Restricted to the CO-OWNER rank.
 */
public class ShardAllCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /shardall} command, its CO-OWNER condition and the amount argument.
     */
    public ShardAllCommand() {
        super("shardall");

        setCondition((sender, commandString) -> {
            if (!(sender instanceof Player player)) return false;
            return PlayerData.getData(player, PlayerDataKey.RANK) == Rank.CO_OWNER;
        });

        setDefaultExecutor((sender, context) ->
                sender.sendMessage(miniMessage.deserialize("<x> <red>Usage: /shardall <amount>")));

        ArgumentDouble amountArg = ArgumentType.Double("amount");
        amountArg.min(1D);

        addSyntax((sender, context) -> {
            double amount = context.get(amountArg);

            for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                double current = PlayerData.getData(online, PlayerDataKey.SHARD);
                PlayerData.setData(online, PlayerDataKey.SHARD, current + amount);

                online.sendMessage(miniMessage.deserialize(""));
                online.sendMessage(miniMessage.deserialize(
                        "<medium_purple>★ <gray>All players have been gifted <shard:" + amount + ":none:false:true><medium_purple>s<gray>!"
                ));
                online.sendMessage(miniMessage.deserialize(""));
                online.playSound(StaticSounds.LEVEL_UP.getSound());
            }
        }, amountArg);
    }
}
