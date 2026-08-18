package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;

/**
 * {@code /teleport <player>} (alias {@code /tp}) — teleports the caller to another online player.
 * Restricted to staff ranks (weight 100+).
 */
public class TeleportCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /teleport} command, its rank condition and the player argument.
     */
    public TeleportCommand() {
        super("teleport", "tp");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return rank.getWeight() >= 100;
        });

        setDefaultExecutor((sender, context) -> {
            sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid arguments for command!"));
        });

        ArgumentString teleportArg = ArgumentType.String("player");

        teleportArg.setSuggestionCallback((sender, context, suggestion) -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                suggestion.addEntry(new SuggestionEntry(player.getUsername()));
            }
        });

        addSyntax((sender, context) -> {

            Player player = (Player) sender;

            try {
                Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(context.get(teleportArg));

                player.teleport(target.getPosition());
            } catch (IllegalArgumentException e) {
                player.sendMessage(miniMessage.deserialize("<x> <red>Invalid player!"));
                return;
            }
            sender.sendMessage(miniMessage.deserialize("<check> <green>Teleported to " + context.get(teleportArg)));

        }, teleportArg);

    }

}
