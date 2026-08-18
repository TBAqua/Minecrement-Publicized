package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

import java.util.concurrent.TimeUnit;

/**
 * {@code /daily} — claims a once-per-day Shard reward on a 24-hour cooldown. Normal claims give 10
 * Shards; every fifth claim gives a boosted 25 Shards.
 */
public class DailyCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /daily} command.
     */
    public DailyCommand() {
        super("daily");

        setDefaultExecutor((sender, context) -> {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid executor for command!"));
                return;
            }

            long cooldown = PlayerData.getData(player, PlayerDataKey.DAILY_COOLDOWN);
            long claims = PlayerData.getData(player, PlayerDataKey.DAILY_CLAIMS);
            double shards = PlayerData.getData(player, PlayerDataKey.SHARD);

            if (cooldown > System.currentTimeMillis()) {
                long remaining = cooldown - System.currentTimeMillis();
                sender.sendMessage(miniMessage.deserialize("<x> <red>You have already claimed your daily reward today! Check back in " + NumberFormatUtil.formatNormalTime(remaining) + "!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            claims++;

            cooldown = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1);

            if (claims % 5 == 0) {
                player.sendMessage(miniMessage.deserialize("<check> <green>You have claimed your " + claims + "th daily reward and received <shard:25:none:false:true><green>!"));
                shards += 25;
            } else {
                long nextBoosted = 5 - (claims % 5);
                player.sendMessage(miniMessage.deserialize("<check> <green>You have claimed your daily reward and received <shard:10:none:false:true><green>! Your next boosted reward is in " + nextBoosted + " claims."));
                shards += 10;
            }

            player.playSound(StaticSounds.SUCCESS.getSound());
            PlayerData.setData(player, PlayerDataKey.SHARD, shards);
            PlayerData.setData(player, PlayerDataKey.DAILY_COOLDOWN, cooldown);
            PlayerData.setData(player, PlayerDataKey.DAILY_CLAIMS, claims);
        });
    }
}
