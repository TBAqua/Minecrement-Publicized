package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /givealltalismans} — adds every talisman the player is missing to their collection and
 * refreshes their stats. A testing/admin convenience.
 */
public class GiveAllTalismansCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /givealltalismans} command.
     */
    public GiveAllTalismansCommand() {
        super("givealltalismans");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            List<String> current = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.TALISMANS));
            List<String> all = ItemHandler.getAllTalismanKeys();

            int added = 0;
            for (String key : all) {
                if (!current.contains(key)) {
                    current.add(key);
                    added++;
                }
            }

            PlayerData.setData(player, PlayerDataKey.TALISMANS, current);
            PlayerData.updateTemporaryData(player);

            player.sendMessage(miniMessage.deserialize("<check> <green>Gave you all " + added + " missing talismans (" + current.size() + " total)."));
        });
    }
}
