package net.minecrement.commands;

import net.kyori.adventure.text.Component;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.util.sprite.SpriteManager;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /loadcustomtextures} — scans the {@code custom_sprites/} folder and asynchronously uploads any
 * changed sprite tiles via the {@link SpriteManager}. Restricted to ranks of weight 120 or higher.
 */
public class LoadCustomTexturesCommand extends Command {

    /**
     * Registers the {@code /loadcustomtextures} command and its rank condition.
     */
    public LoadCustomTexturesCommand() {
        super("loadcustomtextures");

        setCondition((sender, commandString) -> PlayerData.getData((Player) sender, PlayerDataKey.RANK).getWeight() >= 120);

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("[Sprites] Must be run as a player."));
                return;
            }
            player.sendMessage(Component.text("[Sprites] Scanning custom_sprites/ and uploading changed tiles (async)..."));
            SpriteManager.loadSprites(player);
        });
    }
}
