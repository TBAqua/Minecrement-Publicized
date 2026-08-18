package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.storegui.StoreGUI;
import net.minecrement.util.CustomMiniMessage;

/**
 * {@code /store} — opens the in-game store menu ({@link StoreGUI}).
 */
public class StoreCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /store} command.
     */
    public StoreCommand() {
        super("store");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new StoreGUI());

        });

    }

}
