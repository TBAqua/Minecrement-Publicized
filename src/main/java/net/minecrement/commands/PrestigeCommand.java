package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.RebirthGUI;
import net.minecrement.ui.custom.prestigegui.PrestigeGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /prestige} (alias {@code /pres}) — opens the prestige menu ({@link PrestigeGUI}). Unlocked
 * after the first prestige this season, or for ranks of weight 30 or higher.
 */
public class PrestigeCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /prestige} command and its unlock condition.
     */
    public PrestigeCommand() {
        super("prestige", "pres");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) {
                return false;
            }

            BigDouble seasonalLifetimePrestige = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE);
            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            double rankWeight = rank.getWeight();
            return seasonalLifetimePrestige.gte(1) || rankWeight >= 30;
        });

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new PrestigeGUI());
        });

    }

}
