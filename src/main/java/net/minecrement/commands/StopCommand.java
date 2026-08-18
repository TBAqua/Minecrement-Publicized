package net.minecrement.commands;

import net.minestom.server.MinecraftServer;
import net.minestom.server.command.ServerSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /stop} — shuts the server down cleanly. Ignored for player senders.
 */
public class StopCommand extends Command {
    /**
     * Registers the {@code /stop} command.
     */
    public StopCommand() {
        super("stop");
        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof ServerSender)) {
                if (sender instanceof Player) {
                    return;
                }
                MinecraftServer.getCommandManager().executeServerCommand("stop");
            }
            MinecraftServer.stopCleanly();
        });
    }
}
