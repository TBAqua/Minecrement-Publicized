package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.enchants.Enchant;
import net.minecrement.enchants.EnchantHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.Argument;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.entity.Player;

/**
 * Dev/admin helper: spawns random enchants (uses the same roll Purification will use) so the
 * enchant system can be tested before Purification exists.
 */
public class GiveEnchantCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /giveenchant} command with an optional count argument (default 1).
     */
    public GiveEnchantCommand() {
        super("giveenchant");

        Argument<Integer> countArg = ArgumentType.Integer("count");

        setDefaultExecutor((sender, context) -> giveEnchants(sender, 1));
        addSyntax((sender, context) -> giveEnchants(sender, context.get(countArg)), countArg);
    }

    /**
     * Rolls and grants {@code count} random enchants (at least one) to the calling player.
     *
     * @param sender the command sender (must be a player)
     * @param count  the number of enchants to grant
     */
    private void giveEnchants(CommandSender sender, int count) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
            return;
        }
        int amount = Math.max(1, count);
        for (int i = 0; i < amount; i++) {
            Enchant enchant = EnchantHandler.roll(player);
            EnchantHandler.add(player, enchant);
        }
        player.sendMessage(miniMessage.deserialize("<check> <green>Gave you " + amount + " random enchant(s)! Open <medium_yellow>/enchants<green>."));
    }
}
