package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /hide} — toggles whether the player can see other players, hiding or showing everyone via a
 * viewer rule and persisting the preference.
 */
public class HideCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /hide} command.
     */
    public HideCommand() {
        super("hide");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<red>Invalid executor for command!"));
                return;
            }

            boolean isCurrentlyHidden = PlayerData.getData(player, PlayerDataKey.HIDDEN_PLAYERS);
            boolean newState = !isCurrentlyHidden;

            PlayerData.setData(player, PlayerDataKey.HIDDEN_PLAYERS, newState);

            if (newState) {
                player.updateViewerRule(entity -> !(entity instanceof Player));
                player.sendMessage(miniMessage.deserialize("<gray>All players are now <red>hidden</red>."));
            } else {
                player.updateViewerRule(null);
                player.sendMessage(miniMessage.deserialize("<gray>All players are now <green>visible</green>."));
            }
        });
    }
}