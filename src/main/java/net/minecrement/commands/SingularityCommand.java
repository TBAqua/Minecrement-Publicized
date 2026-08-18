package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.singularity.SingularityGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /singularity} (alias {@code /sing}) — opens the Singularity menu ({@link SingularityGUI}).
 * Unlocked once the player has any Singularity, or for ranks of weight 40 or higher.
 */
public class SingularityCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /singularity} command and its unlock condition.
     */
    public SingularityCommand() {
        super("singularity", "sing");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;
            io.github.ad417.BreakInfinity.BigDouble singularity = PlayerData.getData(player, PlayerDataKey.SINGULARITY);
            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return singularity.gte(1) || rank.getWeight() >= 40;
        });

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }
            InventoryGUIHandler.openGUI(player, new SingularityGUI());
        });
    }
}
