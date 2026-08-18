package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.transcensiongui.TranscensionGUI;
import net.minecrement.ui.custom.ascensiongui.AscensionGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /transcension} (alias {@code /trans}) — opens the transcension menu ({@link TranscensionGUI}).
 * Unlocked after the first transcension this season, or for ranks of weight 40 or higher.
 */
public class TranscensionCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /transcension} command and its unlock condition.
     */
    public TranscensionCommand() {
        super("transcension", "trans");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) {
                return false;
            }

            BigDouble seasonalLifetimeTranscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION);

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            double rankWeight = rank.getWeight();
            return rankWeight >= 40 || seasonalLifetimeTranscension.gte(1);
        });

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new TranscensionGUI());
        });

    }

}
