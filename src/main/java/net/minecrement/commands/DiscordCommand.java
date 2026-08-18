package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.storegui.StoreGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /discord} — sends the player a clickable link to the server's Discord.
 */
public class DiscordCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /discord} command.
     */
    public DiscordCommand() {
        super("discord");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            player.sendMessage("");
            player.sendMessage(miniMessage.deserialize(
                    "<dark_gray>" + StaticSymbols.DIAMOND.getSymbol()
                            + " <gray>Click <medium_yellow><bold><click:open_url:'https://discord.gg/QqK8yr6557'>HERE</click><reset> <gray>to join our <blue><bold>DISCORD<reset><gray>!"
            ));
            player.sendMessage("");

        });

    }

}
