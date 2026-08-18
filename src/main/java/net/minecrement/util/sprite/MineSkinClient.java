package net.minecrement.util.sprite;

import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Uploads a generated skin PNG to the MineSkin API and returns the resulting texture value (used to
 * back custom player-head sprites). Honours the API's rate limiting — waiting until the next allowed
 * request time and backing off on HTTP 429 — and sends progress feedback to the requesting player.
 */
public class MineSkinClient {

    private static final String UPLOAD_URL = "https://api.mineskin.org/generate/upload";

    private static final Logger log = LoggerFactory.getLogger(MineSkinClient.class);

    /** MineSkin API key used for higher rate limits; may be blank for anonymous use. */
    public static String API_KEY = "msk_12PoPiKT_AqkSwgIAvRY2Us9ZfGM8Nrip5RAY-IIwytzXv6oYTx-fTCm27M1GBbmZUF9PVL7e";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    /** Epoch millis at which the next MineSkin request is allowed. */
    private static volatile long nextRequestAt = 0;

    /**
     * Uploads a skin PNG to MineSkin and returns its texture value, waiting out the rate limit first
     * and retrying once on a 429. Updates {@link #nextRequestAt} from the response.
     *
     * @param skinPng the skin image bytes
     * @param player  the player to send progress messages to, or {@code null}
     * @return the MineSkin texture value
     * @throws Exception if the upload fails or the response is malformed
     */
    public static String upload(byte[] skinPng, Player player) throws Exception {
        awaitRateLimit(player);

        String boundary = "MineSkinBoundary" + Long.toHexString(System.currentTimeMillis());
        byte[] body = buildMultipart(boundary, skinPng);

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(UPLOAD_URL))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("User-Agent", "TycoonMineMinestom/1.0")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .timeout(Duration.ofSeconds(60));

        if (!API_KEY.isEmpty()) {
            reqBuilder.header("Authorization", "Bearer " + API_KEY);
        }

        HttpResponse<String> response = HTTP.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 429) {
            long backoff = 10_000;
            sendLog(player, "[Sprites] Rate limited by MineSkin, waiting " + (backoff / 1000) + "s...");
            Thread.sleep(backoff);
            nextRequestAt = System.currentTimeMillis() + backoff;
            return upload(skinPng, player);
        }

        if (response.statusCode() != 200) {
            throw new RuntimeException("MineSkin HTTP " + response.statusCode() + ": " + response.body());
        }

        JSONObject json = new JSONObject(response.body());

        if (json.has("nextRequest")) {
            nextRequestAt = json.getLong("nextRequest");
        } else {
            nextRequestAt = System.currentTimeMillis() + 2_000;
        }

        JSONObject data = json.optJSONObject("data");
        if (data == null) throw new RuntimeException("MineSkin response missing 'data': " + response.body());
        JSONObject texture = data.optJSONObject("texture");
        if (texture == null) throw new RuntimeException("MineSkin response missing 'texture': " + response.body());

        return texture.getString("value");
    }

    /**
     * Blocks until the MineSkin rate limit allows the next request, messaging the player if it waits.
     *
     * @param player the player to notify, or {@code null}
     * @throws InterruptedException if interrupted while waiting
     */
    private static void awaitRateLimit(Player player) throws InterruptedException {
        long wait = nextRequestAt - System.currentTimeMillis();
        if (wait > 0) {
            sendLog(player, "[Sprites] Waiting " + wait + "ms for MineSkin rate limit...");
            Thread.sleep(wait);
        }
    }

    /**
     * Builds the multipart/form-data body for the upload: the skin file plus a visibility field of 1
     * (unlisted, so the skin does not appear in MineSkin's public gallery).
     *
     * @param boundary the multipart boundary token
     * @param skinPng  the skin image bytes
     * @return the encoded request body
     * @throws IOException if encoding fails
     */
    private static byte[] buildMultipart(String boundary, byte[] skinPng) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        writeLine(out, "--" + boundary);
        writeLine(out, "Content-Disposition: form-data; name=\"file\"; filename=\"skin.png\"");
        writeLine(out, "Content-Type: image/png");
        writeLine(out, "");
        out.write(skinPng);
        writeLine(out, "");

        writeLine(out, "--" + boundary);
        writeLine(out, "Content-Disposition: form-data; name=\"visibility\"");
        writeLine(out, "");
        out.write("1".getBytes(StandardCharsets.UTF_8));
        writeLine(out, "");

        writeLine(out, "--" + boundary + "--");
        return out.toByteArray();
    }

    /**
     * Writes a line terminated with CRLF to a multipart body stream.
     *
     * @param out  the output stream
     * @param line the line content
     * @throws IOException if writing fails
     */
    private static void writeLine(ByteArrayOutputStream out, String line) throws IOException {
        out.write((line + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Logs a message and, if a player is given, sends it to them too.
     *
     * @param player the player to message, or {@code null}
     * @param msg    the message
     */
    private static void sendLog(Player player, String msg) {
        log.info(msg);
        if (player != null) player.sendMessage(Component.text(msg));
    }
}
