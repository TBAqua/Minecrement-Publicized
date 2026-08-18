package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.StatsGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

/**
 * {@code /stats [player]} — opens the stats menu ({@link StatsGUI}) for the caller, or for the named
 * online player when an argument is given.
 */
public class StatsCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /stats} command and its optional player argument.
     */
    public StatsCommand() {
        super("stats");

        var playerArg = ArgumentType.String("player");
        playerArg.setSuggestionCallback((sender, context, suggestion) ->
                MinecraftServer.getConnectionManager().getOnlinePlayers()
                        .forEach(p -> suggestion.addEntry(new SuggestionEntry(p.getUsername()))));

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }
            InventoryGUIHandler.openGUI(player, new StatsGUI(player));
        });

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }
            String targetName = context.get(playerArg);
            Player target = MinecraftServer.getConnectionManager().getOnlinePlayers().stream()
                    .filter(p -> p.getUsername().equalsIgnoreCase(targetName))
                    .findFirst().orElse(null);
            if (target == null) {
                player.sendMessage(miniMessage.deserialize("<x> <red>Player not found!"));
                return;
            }
            InventoryGUIHandler.openGUI(player, new StatsGUI(target));
        }, playerArg);

    }

}
