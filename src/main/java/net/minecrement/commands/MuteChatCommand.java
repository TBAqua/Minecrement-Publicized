package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /mutechat} — toggles a server-wide chat mute, broadcasting the change. The mute state is held
 * in the static {@link #chatMuted} flag that the chat handler consults. Restricted to staff ranks
 * (weight 100+).
 */
public class MuteChatCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /** Whether chat is currently muted server-wide. */
    public static boolean chatMuted = false;

    /**
     * Registers the {@code /mutechat} command and its staff-rank condition.
     */
    public MuteChatCommand() {
        super("mutechat");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;
            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return rank.getWeight() >= 100;
        });

        setDefaultExecutor((sender, context) -> {
            Player player = (Player) sender;

            chatMuted = !chatMuted;

            String status = chatMuted ? "muted" : "unmuted";

            for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                onlinePlayer.sendMessage(miniMessage.deserialize("<check> <green>Chat has been " + status + " by " + player.getUsername()));
            }
        });
    }
}