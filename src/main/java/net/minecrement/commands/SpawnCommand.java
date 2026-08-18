package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.statics.StaticPositions;
import net.minecrement.util.TeleportHandler;

/**
 * {@code /spawn} — teleports the player to the spawn position.
 */
public class SpawnCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /spawn} command.
     */
    public SpawnCommand() {
        super("spawn");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            TeleportHandler.teleportPlayerToPos(player, StaticPositions.SPAWN.getPos(), true);
        });

    }

}
