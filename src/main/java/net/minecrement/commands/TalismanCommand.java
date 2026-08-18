package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticPositions;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.TalismanGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.TeleportHandler;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /talisman} — opens the player's talisman menu ({@link TalismanGUI}).
 */
public class TalismanCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /talisman} command.
     */
    public TalismanCommand() {
        super("talisman");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new TalismanGUI());
        });

    }

}
