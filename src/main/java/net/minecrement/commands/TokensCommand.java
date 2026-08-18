package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.TokenGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /tokens} — opens the Token upgrade menu ({@link TokenGUI}).
 */
public class TokensCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /tokens} command.
     */
    public TokensCommand() {
        super("tokens");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }
            InventoryGUIHandler.openGUI(player, new TokenGUI());
        });
    }
}
