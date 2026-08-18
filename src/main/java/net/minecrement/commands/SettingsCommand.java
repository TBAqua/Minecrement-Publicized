package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticPositions;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.SettingsGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.TeleportHandler;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /settings} (aliases {@code /options}, {@code /setting}, {@code /option}) — opens the player
 * settings menu ({@link SettingsGUI}).
 */
public class SettingsCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /settings} command and its aliases.
     */
    public SettingsCommand() {
        super("settings", "options", "setting", "option");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new SettingsGUI());
        });

    }

}
