package net.minecrement.commands;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.challenges.ChallengeHandler;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Admin diagnostic command: /statsbreakdown &lt;player&gt; &lt;stat key&gt;
 *
 * Decomposes a stat into every source that feeds it — gear, talismans, runes, teams, passes, rank,
 * upgrade trees/nodes, reset chains, enchants, Purification, Singularity passives — so a bad number
 * can be traced to its origin. Each isolatable source is shown as a multiplicative factor with its
 * share of the total scaling (log-share, so additive-within-a-source and exponents compose sensibly).
 * Anything that can't be isolated (additive bases, rank/challenge exponents, formula interactions) is
 * reconciled into a clearly-labelled residual so the breakdown always adds back up to the real value.
 */
public class StatsBreakdownCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /** Stats stored as a live temporary value built from a gear/talisman base × a multiplier. */
    private static final Set<PlayerDataKey<?>> STORED_STATS = Set.of(
            PlayerDataKey.FORTUNE, PlayerDataKey.PICKAXE_POWER, PlayerDataKey.XP_YIELD,
            PlayerDataKey.MINING_SPEED, PlayerDataKey.WALK_SPEED, PlayerDataKey.TALISMAN_LUCK,
            PlayerDataKey.RUNE_LUCK, PlayerDataKey.RUNE_SPEED, PlayerDataKey.RUNE_BULK, PlayerDataKey.RUNE_CLONE
    );

    /**
     * Registers the {@code /statsbreakdown} command, its rank condition and the player/key arguments.
     */
    public StatsBreakdownCommand() {
        super("statsbreakdown");

        setCondition((sender, context) -> sender instanceof Player player
                && ((Rank) PlayerData.getData(player, PlayerDataKey.RANK)).getWeight() >= 120);

        setDefaultExecutor((sender, context) ->
                sender.sendMessage(miniMessage.deserialize("<x> <red>Usage: /statsbreakdown <player> <stat key>")));

        var targetArg = ArgumentType.String("player");
        var keyArg = ArgumentType.String("key");

        targetArg.setSuggestionCallback((s, c, sug) ->
                MinecraftServer.getConnectionManager().getOnlinePlayers()
                        .forEach(p -> sug.addEntry(new SuggestionEntry(p.getUsername()))));

        keyArg.setSuggestionCallback((s, c, sug) -> {
            for (String name : SUPPORTED_KEY_NAMES) sug.addEntry(new SuggestionEntry(name));
        });

        addSyntax((s, c) -> handle(s, c.get(targetArg), c.get(keyArg)), targetArg, keyArg);
    }

    private static final String[] SUPPORTED_KEY_NAMES = {
            "FORTUNE", "PICKAXE_POWER", "XP_YIELD", "MINING_SPEED", "WALK_SPEED", "TALISMAN_LUCK",
            "RUNE_LUCK", "RUNE_SPEED", "RUNE_BULK", "RUNE_CLONE", "COINS", "XP", "LEVEL",
            "REBIRTH", "PRESTIGE", "ASCENSION", "TRANSCENSION", "SINGULARITY"
    };

    /**
     * Resolves the target and stat key, then prints the full breakdown: the gear/talisman base (for
     * stored stats), each isolatable multiplier source with its log-share of the total, a reconciled
     * residual for anything that can't be isolated, the applied exponents, and a final reconciliation
     * against the actual stored value (capturing trait/ability adjustments).
     *
     * @param sender     the admin running the command
     * @param targetName the target player's name
     * @param keyName    the stat key name
     */
    private void handle(CommandSender sender, String targetName, String keyName) {
        Player target = MinecraftServer.getConnectionManager().findOnlinePlayer(targetName);
        if (target == null) {
            sender.sendMessage(miniMessage.deserialize("<x> <red>Player not found!"));
            return;
        }

        PlayerDataKey<?> key;
        try {
            key = PlayerDataKey.valueOf(keyName.toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(miniMessage.deserialize("<x> <red>Unknown stat key: " + keyName));
            return;
        }

        BigDouble multiplier = Multiplier.getMultiplierValue(target, key);
        if (multiplier == null) {
            sender.sendMessage(miniMessage.deserialize("<x> <red>No multiplier breakdown is available for <yellow>" + key.name() + "<red>."));
            return;
        }

        LinkedHashMap<String, BigDouble> factors = Multiplier.getMultiplierBreakdown(target, key);

        sender.sendMessage(miniMessage.deserialize("<!italic><dark_gray><st>                              "));
        sender.sendMessage(miniMessage.deserialize("<!italic><medium_purple><bold>Stats Breakdown</bold> <gray>— <white>" + key.name() + " <gray>for <white>" + target.getUsername()));

        boolean stored = STORED_STATS.contains(key);
        double combinedBase = 1.0;
        if (stored) {
            double[] b = PlayerData.getBaseBreakdown(target, key);
            double defaultBase = defaultBaseOf(key);
            double gearAdd = b[0], gearMult = b[1], talisAdd = b[2], talisMult = b[3];
            combinedBase = (defaultBase + gearAdd + talisAdd) * gearMult * talisMult;

            sender.sendMessage(miniMessage.deserialize("<!italic><gold>Base (gear + talismans):"));
            sender.sendMessage(line("Default base", fmt(defaultBase)));
            if (notZero(gearAdd)) sender.sendMessage(line("Gear (additive)", "+" + fmt(gearAdd)));
            if (notOne(gearMult)) sender.sendMessage(line("Gear (multiplicative)", "×" + fmt(gearMult)));
            if (notZero(talisAdd)) sender.sendMessage(line("Talismans (additive)", "+" + fmt(talisAdd)));
            if (notOne(talisMult)) sender.sendMessage(line("Talismans (multiplicative)", "×" + fmt(talisMult)));
            sender.sendMessage(line("→ Combined base", fmt(combinedBase)));
        }

        double logTotal = multiplier.log10();
        boolean canShare = logTotal > 1e-9;

        BigDouble product = BigDouble.ONE;
        for (BigDouble v : factors.values()) product = product.times(v);
        BigDouble residual = product.eq(BigDouble.ZERO) ? BigDouble.ONE : multiplier.div(product);

        sender.sendMessage(miniMessage.deserialize("<!italic><gold>Multiplier sources <gray>(× applied to base):"));
        for (Map.Entry<String, BigDouble> e : factors.entrySet()) {
            sender.sendMessage(factorLine(e.getKey(), e.getValue(), logTotal, canShare));
        }
        if (!approxOne(residual) || factors.isEmpty()) {
            sender.sendMessage(factorLine("Bases, exponents & interactions", residual, logTotal, canShare));
        }
        sender.sendMessage(line("→ Final multiplier", "×" + fmt(multiplier)));

        double rankExp = Multiplier.getRankExponent(target, key);
        double fortuneChallengeExp = key == PlayerDataKey.FORTUNE ? ChallengeHandler.fortuneExponent(target) : 1.0;
        if (notOne(rankExp) || notOne(fortuneChallengeExp)) {
            sender.sendMessage(miniMessage.deserialize("<!italic><gold>Exponents <gray>(applied to result):"));
            if (notOne(rankExp)) sender.sendMessage(line("Rank exponent", "^" + fmt(rankExp)));
            if (notOne(fortuneChallengeExp)) sender.sendMessage(line("Challenge (Fortune)", "^" + fmt(fortuneChallengeExp)));
        }

        if (stored) {
            BigDouble actual = asBigDouble(PlayerData.getData(target, key));
            sender.sendMessage(miniMessage.deserialize("<!italic><dark_gray><st>              "));
            sender.sendMessage(line("Current stored value", fmt(actual)));
            BigDouble expected = new BigDouble(combinedBase).times(multiplier);
            if (!expected.eq(BigDouble.ZERO)) {
                BigDouble postAdjust = actual.div(expected);
                if (!approxOne(postAdjust)) {
                    sender.sendMessage(line("Trait / abilities / rounding", "×" + fmt(postAdjust)));
                }
            }
        }
        sender.sendMessage(miniMessage.deserialize("<!italic><dark_gray><st>                              "));
    }

    /**
     * Formats one multiplier source as a display line, including its percentage share of the total
     * log-scaling when a share can be computed.
     *
     * @param name     the source name
     * @param factor   the source's multiplicative factor
     * @param logTotal the log10 of the total multiplier
     * @param canShare whether a meaningful share can be shown
     * @return the formatted component
     */
    private net.kyori.adventure.text.Component factorLine(String name, BigDouble factor, double logTotal, boolean canShare) {
        String share = "";
        if (canShare) {
            double pct = (factor.log10() / logTotal) * 100.0;
            share = " <dark_gray>(" + String.format("%.1f", pct) + "%)";
        }
        return miniMessage.deserialize("<!italic>  <gray>" + name + ": <white>×" + fmt(factor) + share);
    }

    /**
     * Formats a labelled name/value line for the breakdown.
     *
     * @param name  the label
     * @param value the value text
     * @return the formatted component
     */
    private net.kyori.adventure.text.Component line(String name, String value) {
        return miniMessage.deserialize("<!italic>  <gray>" + name + ": <white>" + value);
    }

    /**
     * @param key the stat key
     * @return the key's default base value as a double (1.0 if it has no numeric base)
     */
    private static double defaultBaseOf(PlayerDataKey<?> key) {
        Object b = key.getBase();
        if (b instanceof BigDouble bd) return bd.toDouble();
        if (b instanceof Number n) return n.doubleValue();
        return 1.0;
    }

    /**
     * @param value a numeric value
     * @return the value as a {@link BigDouble}, or zero if it is not numeric
     */
    private static BigDouble asBigDouble(Object value) {
        if (value instanceof BigDouble bd) return bd;
        if (value instanceof Number n) return new BigDouble(n.doubleValue());
        return BigDouble.ZERO;
    }

    /**
     * @param d a value
     * @return whether {@code d} differs meaningfully from 1.0
     */
    private static boolean notOne(double d) {
        return Math.abs(d - 1.0) > 1e-9;
    }

    /**
     * @param d a value
     * @return whether {@code d} differs meaningfully from 0.0
     */
    private static boolean notZero(double d) {
        return Math.abs(d) > 1e-9;
    }

    /**
     * @param b a value
     * @return whether {@code b} is finite and approximately 1.0
     */
    private static boolean approxOne(BigDouble b) {
        double d = b.toDouble();
        return Double.isFinite(d) && Math.abs(d - 1.0) < 1e-6;
    }

    /**
     * Formats a {@link BigDouble} compactly, using a trimmed fixed-point form in the normal range and
     * the full BigDouble string otherwise.
     *
     * @param b the value
     * @return the formatted string
     */
    private static String fmt(BigDouble b) {
        double d = b.toDouble();
        if (Double.isFinite(d) && Math.abs(d) < 1e6 && Math.abs(d) >= 1e-4) return trim(d);
        if (d == 0.0) return "0";
        return b.toString();
    }

    /**
     * Formats a double compactly, trimming trailing zeros in the normal range.
     *
     * @param d the value
     * @return the formatted string
     */
    private static String fmt(double d) {
        if (Double.isFinite(d) && Math.abs(d) < 1e6) return trim(d);
        return new BigDouble(d).toString();
    }

    /**
     * Formats a double to three decimal places and strips trailing zeros and any trailing dot.
     *
     * @param d the value
     * @return the trimmed string
     */
    private static String trim(double d) {
        String s = String.format("%.3f", d);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }
}
