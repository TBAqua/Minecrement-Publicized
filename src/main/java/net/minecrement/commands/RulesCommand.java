package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.StatsGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /rules} — prints the server rules to the player.
 */
public class RulesCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /rules} command.
     */
    public RulesCommand() {
        super("rules");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>1. <white>Cheating, Exploits and Bugs are not allowed."));
            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>2. <white>Racism, sexism and toxic behavior are not allowed."));
            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>3. <white>Use common sense."));
            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>4. <white>Show respect towards other players."));
            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>5. <white>Do not evade punishments."));
            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>6. <white>This list can be changed without notice at any time."));
            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>7. <white>Staff are allowed to punish at their own discretion"));
            player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <red>8. <white>By playing on this server, you agree to these rules."));

        });

    }

}
