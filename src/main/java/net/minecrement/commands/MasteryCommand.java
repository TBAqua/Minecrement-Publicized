package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.MasterySelectGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /mastery} — opens the Mastery selection menu ({@link MasterySelectGUI}).
 */
public class MasteryCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /mastery} command.
     */
    public MasteryCommand() {
        super("mastery");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }
            InventoryGUIHandler.openGUI(player, new MasterySelectGUI());
        });
    }
}
