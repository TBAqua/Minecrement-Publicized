package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.StaffCheckHandler;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

/**
 * {@code /staffcheck <player>} (alias {@code /sc}) — starts a staff check on another player via the
 * {@link StaffCheckHandler}. Restricted to ranks of weight 110 or higher; a staff member cannot check
 * themselves.
 */
public class StaffCheckCommand extends Command {

    private static final MiniMessage mm = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /staffcheck} command, its rank condition and the player argument.
     */
    public StaffCheckCommand() {
        super("staffcheck", "sc");

        setDefaultExecutor((sender, context) ->
                sender.sendMessage(mm.deserialize("<x> <red>Usage: /staffcheck <player>")));

        setCondition((sender, commandString) -> {
            if (!(sender instanceof Player player)) return false;
            return PlayerData.getData(player, PlayerDataKey.RANK).getWeight() >= 110;
        });

        var playerArg = ArgumentType.String("player");
        playerArg.setSuggestionCallback((sender, context, suggestion) -> {
            for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                suggestion.addEntry(new SuggestionEntry(online.getUsername()));
            }
        });

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player staff)) {
                sender.sendMessage(mm.deserialize("<x> <red>This command can only be used by players."));
                return;
            }
            Rank rank = PlayerData.getData(staff, PlayerDataKey.RANK);
            if (rank.getWeight() < 110) {
                staff.sendMessage(mm.deserialize("<x> <red>You don't have permission to use this command."));
                return;
            }

            String targetName = context.get(playerArg);
            Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(targetName);
            if (target == null) {
                staff.sendMessage(mm.deserialize("<x> <red>Player not found: " + targetName));
                return;
            }
            if (target.equals(staff)) {
                staff.sendMessage(mm.deserialize("<x> <red>You cannot staff check yourself."));
                return;
            }

            StaffCheckHandler.startCheck(staff, target);
        }, playerArg);
    }
}
