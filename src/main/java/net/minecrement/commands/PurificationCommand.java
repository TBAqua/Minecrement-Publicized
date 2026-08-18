package net.minecrement.commands;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.purification.PurificationGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /purification} (aliases {@code /purify}, {@code /pur}) — opens the Purification menu
 * ({@link PurificationGUI}). Opening it only requires having reached Singularity once (or rank weight
 * 40+, or any Purification); actually purifying requires 1e85 current Singularity.
 */
public class PurificationCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /purification} command and its unlock condition.
     */
    public PurificationCommand() {
        super("purification", "purify", "pur");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;
            BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY);
            BigDouble purification = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION);
            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return singularity.gte(1) || rank.getWeight() >= 40 || purification.gte(1);
        });

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }
            InventoryGUIHandler.openGUI(player, new PurificationGUI());
        });
    }
}
