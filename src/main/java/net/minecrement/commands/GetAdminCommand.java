package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.storegui.StoreGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /getadmin} — grants the caller an admin rank (CO-OWNER for the owner account "AquaTB",
 * otherwise ADMIN). Intended as a bootstrap/dev convenience.
 */
public class GetAdminCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /getadmin} command.
     */
    public GetAdminCommand() {
        super("getadmin");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);

            Rank adminRank;

            if (player.getUsername().equals("AquaTB")) {
                adminRank = Rank.CO_OWNER;
            } else {
                adminRank = Rank.ADMIN;
            }

            if (!rank.name().equals(adminRank.name())) {
                player.sendMessage(miniMessage.deserialize("<check> <green>Successfully set your rank to " + adminRank.getDisplayName()));
                PlayerData.setData(player, PlayerDataKey.RANK, adminRank);
            } else {
                player.sendMessage(miniMessage.deserialize("<x> <red>You are already " + rank.getDisplayName()));
            }

        });

    }

}
