package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.GearMerchantGUI;
import net.minecrement.ui.custom.RebirthGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /rebirth} (alias {@code /rb}) — opens the rebirth menu ({@link RebirthGUI}). Unlocked after
 * the first rebirth this season, or for ranks of weight 20 or higher.
 */
public class RebirthCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /rebirth} command and its unlock condition.
     */
    public RebirthCommand() {
        super("rebirth", "rb");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) {
                return false;
            }

            BigDouble seasonalLifetimeRebirth = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_REBIRTH);
            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            double rankWeight = rank.getWeight();
            return seasonalLifetimeRebirth.gte(1) || rankWeight >= 20;
        });

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            InventoryGUIHandler.openGUI(player, new RebirthGUI());
        });

    }

}
