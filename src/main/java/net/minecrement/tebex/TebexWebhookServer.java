package net.minecrement.tebex;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.commands.DiscordCommand;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.utils.time.TimeUnit;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataHandler;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.GGWave;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * A small HTTP server that receives Tebex store webhooks. It answers the validation handshake and, on a
 * completed payment, grants the purchased Shards to the buyer (online or offline), announces the
 * purchase server-wide with a firework fanfare, and kicks off a GG Wave.
 */
public class TebexWebhookServer {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(TebexWebhookServer.class);

    /**
     * Starts the webhook HTTP server, handling Tebex validation and {@code payment.completed} events.
     *
     * @param port the port to listen on
     * @throws IOException if the server cannot bind
     */
    public static void startWebhookServer(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/tebex-webhook", (HttpExchange exchange) -> {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            InputStream inputStream = exchange.getRequestBody();
            String body = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);

            JSONObject json = new JSONObject(body);
            String type = json.optString("type");
            String response;

            exchange.getResponseHeaders().add("Content-Type", "application/json");

            if ("validation.webhook".equals(type)) {

                String id = json.getString("id");
                JSONObject jsonResponse = new JSONObject();
                jsonResponse.put("id", id);
                response = jsonResponse.toString();
            } else if ("payment.completed".equals(type)) {

                log.info("Received Tebex Purchase (payment.completed)!");
                handlePayments(json);

                JSONObject jsonResponse = new JSONObject();
                jsonResponse.put("success", true);
                response = jsonResponse.toString();
            } else {

                log.info("Received unhandled Tebex webhook type: {}", type);
                response = new JSONObject().put("success", true).toString();
            }

            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        });

        server.start();
        log.info("Webhook server started on port: {}", port);
    }

    /**
     * Processes a completed-payment webhook: for each purchased product it maps the package to a Shard
     * amount, credits the buyer (online via live data, offline via their data file), announces the
     * purchase to everyone with the fanfare, and starts a GG Wave if one isn't running.
     *
     * @param json the webhook payload
     */
    private static void handlePayments(JSONObject json) {
        JSONArray products = json.getJSONObject("subject")
                .getJSONArray("products");

        for (int i = 0; i < products.length(); i++) {
            JSONObject product = products.getJSONObject(i);
            int qty = product.getInt("quantity");

            for (int j = 0; j < qty; j++) {
                String custom = product.getString("custom");

                String username = product.getJSONObject("username")
                        .getString("username");

                String rawUuid = product.getJSONObject("username")
                        .getString("id");

                Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(username);

                double shardsGained;
                try {
                    shardsGained = switch (custom) {
                        case "package:shards_10000" -> 12000;
                        case "package:shards_5000" -> 5750;
                        case "package:shards_2500" -> 2750;
                        case "package:shards_1000" -> 1050;
                        case "package:shards_500" -> 500;
                        default -> -1;
                    };
                } catch (Exception e) { continue; }

                if (shardsGained == -1) continue;

                String playerRankDisplayName;

                UUID uuid = parseUndashedUuid(rawUuid);
                if (player == null) {
                    double shards = PlayerDataHandler.getOfflineData(uuid, PlayerDataKey.SHARD);
                    PlayerDataHandler.setOfflineData(uuid, PlayerDataKey.SHARD, shards + shardsGained);

                    Rank rank = PlayerDataHandler.getOfflineData(uuid, PlayerDataKey.RANK);
                    playerRankDisplayName = rank.getDisplayName();
                } else {
                    double shards = PlayerData.getData(player, PlayerDataKey.SHARD);
                    PlayerData.setData(player, PlayerDataKey.SHARD, shards + shardsGained);
                    playerRankDisplayName = ((Rank) PlayerData.getData(player, PlayerDataKey.RANK)).getDisplayName();
                }

                for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                    playSound(onlinePlayer);
                    onlinePlayer.sendMessage("");
                    onlinePlayer.sendMessage(
                            miniMessage.deserialize(
                                    "<medium_gold><bold>GG! <reset>" + playerRankDisplayName + " " + username
                                    + " <gray>has purchased <shard:" + shardsGained + ":none:false:true><medium_purple>s"
                                    + " <gray>on <tiny:minecrement.tebex.io>"
                            )
                    );
                    onlinePlayer.sendMessage("");
                }

                if (!GGWave.isGGWave()) {
                    GGWave.startGGWave();
                }

            }
        }
        
    }

    /**
     * Plays a multi-second firework launch/blast fanfare to a player to celebrate a purchase.
     *
     * @param player the player to play the fanfare to
     */
    private static void playSound(Player player) {

        Sound fireworkLaunch = Sound.sound(Key.key("entity.firework_rocket.launch"), Sound.Source.VOICE, 1f, 1f);
        Sound fireworkBlast = Sound.sound(Key.key("entity.firework_rocket.blast"), Sound.Source.VOICE, 1f, 1f);

        player.playSound(fireworkLaunch);

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            player.playSound(fireworkLaunch);
        }).delay(1, TimeUnit.SECOND).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            player.playSound(fireworkLaunch);
            player.playSound(fireworkBlast);
        }).delay(2, TimeUnit.SECOND).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            player.playSound(fireworkLaunch);
            player.playSound(fireworkBlast);
        }).delay(3, TimeUnit.SECOND).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            player.playSound(fireworkLaunch);
            player.playSound(fireworkBlast);
        }).delay(4, TimeUnit.SECOND).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            player.playSound(fireworkBlast);
        }).delay(5, TimeUnit.SECOND).schedule();

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            player.playSound(fireworkBlast);
        }).delay(6, TimeUnit.SECOND).schedule();
    }

    /**
     * Parses a 32-character undashed UUID string into a {@link UUID}.
     *
     * @param undashedUuid the undashed UUID
     * @return the parsed UUID
     */
    public static UUID parseUndashedUuid(String undashedUuid) {

        String dashed = undashedUuid.replaceFirst(
                "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{12})",
                "$1-$2-$3-$4-$5"
        );
        return UUID.fromString(dashed);
    }

}