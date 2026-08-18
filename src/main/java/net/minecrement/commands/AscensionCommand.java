package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.ascensiongui.AscensionGUI;
import net.minecrement.ui.custom.prestigegui.PrestigeGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /ascension} (alias {@code /asc}) — opens the ascension menu ({@link AscensionGUI}). Unlocked
 * after the first ascension this season, or for ranks of weight 30 or higher.
 */
public class AscensionCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /ascension} command and its unlock condition.
     */
    public AscensionCommand() {
        super("ascension", "asc");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) {
                return false;
            }

            BigDouble seasonalLifetimeAscension = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_ASCENSION);
            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            double rankWeight = rank.getWeight();
            return rankWeight >= 30 || seasonalLifetimeAscension.gte(1);
        });

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new AscensionGUI());
        });

    }

}
