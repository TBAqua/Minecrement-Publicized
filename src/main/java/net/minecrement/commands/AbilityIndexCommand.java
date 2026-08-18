package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.AbilityGUI;
import net.minecrement.ui.custom.AbilityIndexGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /abilityindex} — opens the index of all abilities ({@link AbilityIndexGUI}).
 */
public class AbilityIndexCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /abilityindex} command.
     */
    public AbilityIndexCommand() {
        super("abilityindex");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new AbilityIndexGUI());

        });
    }
}
