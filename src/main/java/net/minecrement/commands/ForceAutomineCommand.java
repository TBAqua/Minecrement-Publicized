package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

import java.util.Collection;

/**
 * {@code /forceautomine} (alias {@code /fa}) — force-enables auto-mine for every online player. It
 * silently no-ops for players who aren't looking at a block. Restricted to staff ranks (weight 100+).
 */
public class ForceAutomineCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /forceautomine} command and its staff-rank condition.
     */
    public ForceAutomineCommand() {
        super("forceautomine", "fa");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return rank.getWeight() >= 100;
        });

        setDefaultExecutor((sender, context) -> {
            Collection<Player> players = MinecraftServer.getConnectionManager().getOnlinePlayers();
            int activatedCount = 0;

            for (Player target : players) {
                PlayerData.setData(target, PlayerDataKey.AUTO_MINE, true);

                AutoMineCommand.startAutoMineTask(target);

                activatedCount++;
            }

            sender.sendMessage(miniMessage.deserialize(
                    "<check> <green>Attempted to force auto-mine for <white>" + activatedCount + " <green>players!"
            ));
        });
    }

}
