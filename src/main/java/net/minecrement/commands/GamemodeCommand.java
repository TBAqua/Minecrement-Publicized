package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;

/**
 * {@code /gamemode <gamemode>} — changes the player's game mode (survival, creative, adventure or
 * spectator). Restricted to ranks of weight 120 or higher.
 */
public class GamemodeCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /gamemode} command, its rank condition and the gamemode argument.
     */
    public GamemodeCommand() {
        super("gamemode");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return rank.getWeight() >= 120;
        });

        setDefaultExecutor((sender, context) -> {
            sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid arguments for command!"));
        });

        ArgumentString gamemodeArg = ArgumentType.String("gamemode");

        gamemodeArg.setSuggestionCallback((sender, context, suggestion) -> {
            suggestion.addEntry(new SuggestionEntry("survival"));
            suggestion.addEntry(new SuggestionEntry("creative"));
            suggestion.addEntry(new SuggestionEntry("adventure"));
            suggestion.addEntry(new SuggestionEntry("spectator"));
        });

        addSyntax((sender, context) -> {

            Player player = (Player) sender;

            try {
                player.setGameMode(GameMode.valueOf(context.get(gamemodeArg).toUpperCase()));
            } catch (IllegalArgumentException e) {
                player.sendMessage(miniMessage.deserialize("<x> <red>Invalid gamemode!"));
                return;
            }
            sender.sendMessage(miniMessage.deserialize("<check> <green>Set gamemode to " + context.get(gamemodeArg).toLowerCase()));

        }, gamemodeArg);

    }

}
