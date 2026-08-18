package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticPositions;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.TeleportHandler;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /runearea} — teleports the player to the rune area.
 */
public class RuneTPCommand extends Command {

    private static final MiniMessage miniMessage = new CustomMiniMessage().getMiniMessage();

    /**
     * Registers the {@code /runearea} command.
     */
    public RuneTPCommand() {
        super("runearea");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            TeleportHandler.teleportPlayerToPos(player, StaticPositions.RUNE_AREA.getPos(), true);
        });

    }

}
