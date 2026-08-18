package net.minecrement.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.ServerSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /clearchat} — floods every online player's chat with blank lines to clear it, then announces
 * who cleared it. Restricted to staff ranks (weight 100+).
 */
public class ClearChatCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /clearchat} command and its staff-rank condition.
     */
    public ClearChatCommand() {
        super("clearchat");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return rank.getWeight() >= 100;
        });

        setDefaultExecutor((sender, context) -> {

            Player player = (Player) sender;

            for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                String clearLines = "\n".repeat(1000);
                onlinePlayer.sendMessage(clearLines);
                onlinePlayer.sendMessage(miniMessage.deserialize("<check> <green>Chat has been cleared by " + player.getUsername()));
            }

        });
    }
}
