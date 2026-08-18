package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /wiki} — sends the player a clickable link to the server's fandom wiki.
 */
public class WikiCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /wiki} command.
     */
    public WikiCommand() {
        super("wiki");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            player.sendMessage("");
            player.sendMessage(miniMessage.deserialize(
                    "<dark_gray>" + StaticSymbols.DIAMOND.getSymbol()
                            + " <gray>Click <medium_yellow><bold><click:open_url:'https://minecrement.fandom.com/wiki/Minecrement_Wiki'>HERE</click><reset> <gray>to open the wiki!"
            ));
            player.sendMessage("");

        });

    }

}
