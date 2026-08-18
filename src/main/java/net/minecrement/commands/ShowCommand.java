package net.minecrement.commands;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.punish.PunishHandler;
import net.minecrement.punish.Punishment;
import net.minecrement.punish.PunishmentType;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.stats.LevelHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

import java.util.List;

/**
 * {@code /show <stat>} — broadcasts one of the player's whitelisted stats to the whole server,
 * formatted with their level prefix and rank. Blocked while chat is muted or the player is muted, and
 * limited to the {@link #SHOWABLE_STATS} set.
 */
public class ShowCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /** Stats that players are allowed to broadcast with {@code /show}. */
    private static final List<PlayerDataKey<?>> SHOWABLE_STATS = List.of(
            PlayerDataKey.COINS,
            PlayerDataKey.SEASONAL_LIFETIME_COINS,
            PlayerDataKey.LIFETIME_COINS,
            PlayerDataKey.REBIRTH,
            PlayerDataKey.SEASONAL_LIFETIME_REBIRTH,
            PlayerDataKey.LIFETIME_REBIRTH,
            PlayerDataKey.PRESTIGE,
            PlayerDataKey.SEASONAL_LIFETIME_PRESTIGE,
            PlayerDataKey.LIFETIME_PRESTIGE,
            PlayerDataKey.ASCENSION,
            PlayerDataKey.SEASONAL_LIFETIME_ASCENSION,
            PlayerDataKey.LIFETIME_ASCENSION,
            PlayerDataKey.TRANSCENSION,
            PlayerDataKey.SEASONAL_LIFETIME_TRANSCENSION,
            PlayerDataKey.LIFETIME_TRANSCENSION,
            PlayerDataKey.SINGULARITY,
            PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY,
            PlayerDataKey.LIFETIME_SINGULARITY,
            PlayerDataKey.PURIFICATION,
            PlayerDataKey.SEASONAL_LIFETIME_PURIFICATION,
            PlayerDataKey.LIFETIME_PURIFICATION,
            PlayerDataKey.SHARD,
            PlayerDataKey.LEVEL,
            PlayerDataKey.LIFETIME_LEVEL,
            PlayerDataKey.XP,
            PlayerDataKey.SEASONAL_LIFETIME_XP,
            PlayerDataKey.LIFETIME_XP,
            PlayerDataKey.FORTUNE,
            PlayerDataKey.MINING_SPEED,
            PlayerDataKey.PICKAXE_POWER,
            PlayerDataKey.XP_YIELD,
            PlayerDataKey.WALK_SPEED,
            PlayerDataKey.TALISMAN_LUCK,
            PlayerDataKey.BLOCKS_BROKEN,
            PlayerDataKey.LIFETIME_BLOCKS_BROKEN,
            PlayerDataKey.SECONDS_PLAYED,
            PlayerDataKey.LIFETIME_SECONDS_PLAYED
    );

    /**
     * Registers the {@code /show} command, its mute condition and the stat argument.
     */
    public ShowCommand() {
        super("show");

        setCondition((sender, context) -> sender instanceof Player && !MuteChatCommand.chatMuted);

        setDefaultExecutor((sender, context) -> {
            sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid arguments for command!"));
        });

        ArgumentString statArgument = ArgumentType.String("stat");

        statArgument.setSuggestionCallback((sender, context, suggestion) -> {
            for (PlayerDataKey<?> key : SHOWABLE_STATS) {
                suggestion.addEntry(new SuggestionEntry(key.name().toLowerCase()));
            }
        });

        addSyntax((sender, context) -> {
            Player player = (Player) sender;
            String inputName = context.get(statArgument).toUpperCase();

            List<Punishment> activePunishments = PunishHandler.getActivePunishments(player.getUuid());

            for (Punishment p : activePunishments) {
                if (p.type() == PunishmentType.MUTE) {
                    String reason = p.reason().name();
                    long time = p.unix();

                    player.sendMessage(miniMessage.deserialize(
                            "<red>You are muted\nReason: " + reason + "\nTime: " + NumberFormatUtil.formatTime(time)
                    ));
                    return;
                }
            }


            PlayerDataKey<?> statKey;
            try {
                statKey = PlayerDataKey.valueOf(inputName);
                if (!SHOWABLE_STATS.contains(statKey)) {
                    throw new IllegalArgumentException();
                }
            } catch (IllegalArgumentException e) {
                sender.sendMessage(miniMessage.deserialize("<x> <red>You cannot show that stat!"));
                return;
            }


            Object rawStatValue = PlayerData.getData(player, statKey);
            String formattedStatValue;
            if (rawStatValue instanceof BigDouble bd) {
                formattedStatValue = bd.toString();
            } else if (rawStatValue instanceof Number n) {
                formattedStatValue = String.valueOf(n.doubleValue());
            } else {
                formattedStatValue = String.valueOf(rawStatValue);
            }

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            String levelPrefix = LevelHandler.getLevelPrefix(player);

            boolean isSeasonal = statKey.name().contains("SEASONAL");
            boolean isLifetime = statKey.name().contains("LIFETIME") && !isSeasonal;

            String statModifierDisplay;

            if (isSeasonal) statModifierDisplay = " <gray>(Seasonal)";
            else if (isLifetime) statModifierDisplay = " <gray>(Lifetime)";
            else statModifierDisplay = "";

            String statTag = statKey.name()
                    .replace("SEASONAL_LIFETIME_", "")
                    .replace("SEASONAL_", "")
                    .replace("LIFETIME_", "")
                    .toLowerCase();

            if (statKey == PlayerDataKey.SECONDS_PLAYED || statKey == PlayerDataKey.LIFETIME_SECONDS_PLAYED) {
                formattedStatValue = String.valueOf(((Number) rawStatValue).doubleValue() / 3600.0);
                statTag = "hours_played";
            }

            var broadcastMessage = miniMessage.deserialize(
                    String.format("%s %s %s <gray>has <%s:%s:none:false:true>%s<gray>!",
                            levelPrefix,
                            rank.getDisplayName(),
                            player.getUsername(),
                            statTag,
                            formattedStatValue,
                            statModifierDisplay)
            );


            MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(p ->
                    p.sendMessage(broadcastMessage)
            );

        }, statArgument);
    }

}
