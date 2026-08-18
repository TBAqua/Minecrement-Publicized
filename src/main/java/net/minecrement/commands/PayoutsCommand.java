package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /payouts} — prints the seasonal leaderboard reward tiers (Shard payouts for the top coins/
 * rebirth/level and blocks/playtime ranks, plus the top-player cosmetic tag).
 */
public class PayoutsCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /payouts} command.
     */
    public PayoutsCommand() {
        super("payouts");

        setDefaultExecutor((sender, context) -> {

            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            player.sendMessage("");
            player.sendMessage(miniMessage.deserialize("<coins><gray>, <rebirth> <light_gray>& <level> <gold>Payouts:"));
            player.sendMessage(miniMessage.deserialize("<light_gray>#1 <gray>- <shard:2500:none:false:true>"));
            player.sendMessage(miniMessage.deserialize("<light_gray>#2 <gray>- <shard:1500:none:false:true>"));
            player.sendMessage(miniMessage.deserialize("<light_gray>#3 <gray>- <shard:1000:none:false:true>"));
            player.sendMessage("");
            player.sendMessage(miniMessage.deserialize("<blocks_broken> <light_gray>& <playtime> <gold>Payouts:"));
            player.sendMessage(miniMessage.deserialize("<light_gray>#1 <gray>- <shard:1500:none:false:true>"));
            player.sendMessage(miniMessage.deserialize("<light_gray>#2 <gray>- <shard:1000:none:false:true>"));
            player.sendMessage(miniMessage.deserialize("<light_gray>#3 <gray>- <shard:500:none:false:true>"));
            player.sendMessage("");
            player.sendMessage(miniMessage.deserialize("<light_gray>The <medium_gold>Top Player <light_gray>on the <shard> <light_gray>leaderboard each season will receive a <medium_green>Custom Cosmetic Tag<light_gray>!"));
            player.sendMessage("");

        });

    }

}
