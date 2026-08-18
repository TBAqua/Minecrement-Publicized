package net.minecrement.events;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.commands.MuteChatCommand;
import net.minecrement.items.BookHandler;
import net.minecrement.punish.PunishHandler;
import net.minecrement.punish.Punishment;
import net.minecrement.punish.PunishmentType;
import net.minecrement.stats.LevelHandler;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.player.PlayerChatEvent;
import net.minecrement.Main;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.GGWave;
import net.minecrement.util.StaffCheckHandler;
import net.minecrement.statics.StaticSymbols;
import net.minestom.server.inventory.TransactionOption;
import net.minestom.server.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Processes and formats public chat. It routes staff-check chat, handles the hunt's portal phrase and
 * the "GG wave" event, blocks chat from muted players and during a global mute, runs messages through a
 * leet-speak-aware profanity filter (staff exempt), and finally formats each message with the sender's
 * level prefix, rank, optional team tag and the chat divider.
 */
public class EPlayerChatEvent implements EventInterface {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Random random = new Random();
    private static final Logger log = LoggerFactory.getLogger(EPlayerChatEvent.class);

    private static final List<Pattern> FILTER_PATTERNS = new ArrayList<>();

    static {


        FILTER_PATTERNS.add(createBypassPattern("nigger"));
        FILTER_PATTERNS.add(createBypassPattern("nigga"));
        FILTER_PATTERNS.add(createBypassPattern("niglet"));
        FILTER_PATTERNS.add(createBypassPattern("fuck"));
        FILTER_PATTERNS.add(createBypassPattern("shit"));
        FILTER_PATTERNS.add(createBypassPattern("shat"));
        FILTER_PATTERNS.add(createBypassPattern("shart"));
        FILTER_PATTERNS.add(createBypassPattern("cunt"));
        FILTER_PATTERNS.add(createBypassPattern("pussy"));
        FILTER_PATTERNS.add(createBypassPattern("dick"));
        FILTER_PATTERNS.add(createBypassPattern("vagina"));
        FILTER_PATTERNS.add(createBypassPattern("boobs"));
        FILTER_PATTERNS.add(createBypassPattern("tits"));
        FILTER_PATTERNS.add(createBypassPattern("breasts"));
        FILTER_PATTERNS.add(createBypassPattern("nipples"));
        FILTER_PATTERNS.add(createBypassPattern("methamphetamine"));
        FILTER_PATTERNS.add(createBypassPattern("marijuana"));
        FILTER_PATTERNS.add(createBypassPattern("cocaine"));
        FILTER_PATTERNS.add(createBypassPattern("heroin"));
        FILTER_PATTERNS.add(createBypassPattern("kys"));
        FILTER_PATTERNS.add(createBypassPattern("gay"));
        FILTER_PATTERNS.add(createBypassPattern("epstein"));
        FILTER_PATTERNS.add(createBypassPattern("faggot"));
        FILTER_PATTERNS.add(createBypassPattern("fagot"));
        FILTER_PATTERNS.add(createBypassPattern("bitch"));
        FILTER_PATTERNS.add(createBypassPattern("whore"));
        FILTER_PATTERNS.add(createBypassPattern("sex"));
        FILTER_PATTERNS.add(createBypassPattern("incest"));
        FILTER_PATTERNS.add(createBypassPattern("anal"));
        FILTER_PATTERNS.add(createBypassPattern("rape"));
        FILTER_PATTERNS.add(createBypassPattern("rapist"));
        FILTER_PATTERNS.add(createBypassPattern("clit"));
        FILTER_PATTERNS.add(createBypassPattern("clitoris"));
        FILTER_PATTERNS.add(createBypassPattern("penis"));
        FILTER_PATTERNS.add(createBypassPattern("slut"));
        FILTER_PATTERNS.add(createBypassPattern("retard"));
        FILTER_PATTERNS.add(createBypassPattern("tiddies"));
        FILTER_PATTERNS.add(createBypassPattern("titties"));
    }

    /**
     * Compiles a case-insensitive regex for a filtered word that also matches common leet-speak
     * substitutions, so simple bypasses are still caught.
     *
     * @param word the base word to match
     * @return the compiled pattern
     */
    private static Pattern createBypassPattern(String word) {
        String p = word.toLowerCase()
                .replace("a", "[a4@]")
                .replace("e", "[e3€]")
                .replace("i", "[i1l!|]")
                .replace("l", "[l1|]")
                .replace("o", "[o0Q]")
                .replace("s", "[s5$]")
                .replace("t", "[t7+]")
                .replace("g", "[g69]");
        return Pattern.compile("(?i)" + p);
    }

    /**
     * Registers the listener on construction.
     */
    public EPlayerChatEvent() {
        register();
    }

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(PlayerChatEvent.class, event -> {

            if (StaffCheckHandler.handleChat(event.getPlayer(), event.getRawMessage())) {
                event.setCancelled(true);
                return;
            }

            Rank rank = PlayerData.getData(event.getPlayer(), PlayerDataKey.RANK);

            if (event.getRawMessage().contains("${open_portal}") && PlayerData.getData(event.getPlayer(), PlayerDataKey.HUNT_PROGRESS).equals("RITUALIST_2")) {
                event.setCancelled(true);
                PlayerData.setData(event.getPlayer(), PlayerDataKey.HUNT_PROGRESS, "INVERTED_BLOCK");
                ItemStack book = BookHandler.getRitualBook();
                event.getPlayer().getInventory().takeItemStack(book, TransactionOption.ALL);
                MinecraftServer.getSchedulerManager().buildTask(() -> {
                    event.getPlayer().sendMessage(MiniMessage.miniMessage().deserialize("<dark_gray>Something has changed..."));
                }).delay(Duration.ofMillis(1000)).schedule();
            }

            if (GGWave.isGGWave()) {
                event.setFormattedMessage(miniMessage.deserialize(
                        rank.getDisplayName()
                                + " " + event.getPlayer().getUsername()
                                + " <heavy_gray>" + StaticSymbols.DOUBLE_ARROW_DIVIDER.getSymbol() + " <white>"
                ).append(miniMessage.deserialize("<rainbow>" + "GG".repeat(random.nextInt(2, 10)))));

                List<UUID> ggPlayers = GGWave.getGGPlayers();

                if (ggPlayers.contains(event.getPlayer().getUuid())) {
                    ggPlayers.remove(event.getPlayer().getUuid());
                    double shards = PlayerData.getData(event.getPlayer(), PlayerDataKey.SHARD);
                    PlayerData.setData(event.getPlayer(), PlayerDataKey.SHARD, shards + 5);
                    event.getPlayer().sendMessage(miniMessage.deserialize("<gray>You have received <shard:5:none:false:true><medium_purple>s <gray>for saying <rainbow>GG<gray>!"));
                }

                log.info("[GG-WAVE] {} originally said: {}", event.getPlayer().getUsername(), event.getRawMessage());

                return;
            }

            List<Punishment> activePunishments = PunishHandler.getActivePunishments(event.getPlayer().getUuid());

            for (Punishment p : activePunishments) {
                if (p.type() == PunishmentType.MUTE) {
                    String reason = p.reason().name();
                    long time = p.unix();

                    event.setCancelled(true);
                    event.getPlayer().sendMessage(miniMessage.deserialize(
                            "<red>You are muted\nReason: " + reason + "\nTime: " + formatTime(time)
                    ));
                    return;
                }
            }

            if (MuteChatCommand.chatMuted && rank.getWeight() < 100) {
                event.setCancelled(true);
                event.getPlayer().sendMessage(miniMessage.deserialize("<red>Chat is currently muted!"));
            }

            String originalMessage = event.getRawMessage();


            String processed = Normalizer.normalize(originalMessage, Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "");


            String stripped = processed.replaceAll("[^a-zA-Z0-9]", "");

            if (rank.getWeight() < 120) {
                for (Pattern pattern : FILTER_PATTERNS) {
                    if (pattern.matcher(processed).find() || pattern.matcher(stripped).find()) {
                        event.setCancelled(true);
                        event.getPlayer().sendMessage(miniMessage.deserialize("<red>Your message was blocked by the chat filter."));
                        log.warn("[FILTER] {} blocked: {}", event.getPlayer().getUsername(), originalMessage);
                        return;
                    }
                }
            }

            double level = PlayerData.getData(event.getPlayer(), PlayerDataKey.LEVEL);
            String levelPrefix = LevelHandler.getLevelPrefix(event.getPlayer());
            String teamTag = PlayerData.getData(event.getPlayer(), PlayerDataKey.TEAM_TAG);
            boolean isTurtle = event.getPlayer().getUsername().equalsIgnoreCase("Slingexe");
            String turtleTag = isTurtle ? " <#346c1d><bold>TURTLE</bold><medium_green>+" : "";

            if (!teamTag.isEmpty()) {
                event.setFormattedMessage(miniMessage.deserialize(
                        levelPrefix + " " + rank.getDisplayName() + " " + event.getPlayer().getUsername()
                                + turtleTag + " <dark_gray>[<yellow>" + teamTag + "<dark_gray>] <heavy_gray>" + StaticSymbols.DOUBLE_ARROW_DIVIDER.getSymbol() + " <white>"
                ).append(Component.text(event.getRawMessage())));
            } else {
                event.setFormattedMessage(miniMessage.deserialize(
                        levelPrefix + " " + rank.getDisplayName() + " " + event.getPlayer().getUsername()
                        + turtleTag + " <heavy_gray>" + StaticSymbols.DOUBLE_ARROW_DIVIDER.getSymbol() + " <white>"
                ).append(Component.text(event.getRawMessage())));
            }

            log.info("{} {}: {}", rank.name(), event.getPlayer().getUsername(), event.getRawMessage());
        });
    }

    /**
     * Formats a mute's expiry timestamp as a human-readable remaining-time string.
     *
     * @param unix the expiry epoch millis, or -1 for permanent/warn
     * @return a display string such as "Permanent/Warn", "Expired" or "1d 2h 3m left"
     */
    private static String formatTime(long unix) {
        if (unix == -1) return "Permanent/Warn";
        long millis = unix - System.currentTimeMillis();
        if (millis <= 0) return "Expired";

        long days = TimeUnit.MILLISECONDS.toDays(millis);
        long hours = TimeUnit.MILLISECONDS.toHours(millis) % 24;
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        sb.append(minutes).append("m left");
        return sb.toString();
    }

}
