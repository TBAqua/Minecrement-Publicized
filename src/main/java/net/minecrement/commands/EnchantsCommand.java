package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.enchants.EnchantsGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /enchants} (aliases {@code /enchant}, {@code /ench}) — opens the enchants menu
 * ({@link EnchantsGUI}).
 */
public class EnchantsCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /enchants} command and its aliases.
     */
    public EnchantsCommand() {
        super("enchants", "enchant", "ench");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }
            InventoryGUIHandler.openGUI(player, new EnchantsGUI());
        });
    }
}
