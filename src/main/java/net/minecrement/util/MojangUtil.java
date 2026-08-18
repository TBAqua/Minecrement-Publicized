package net.minecrement.util;

import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous lookups against Mojang's public APIs to resolve a player name to a UUID and vice
 * versa. Failures and non-200 responses resolve to {@code null} rather than throwing.
 */
public class MojangUtil {
    private static final HttpClient httpClient = HttpClient.newHttpClient();
    private static final JSONObject gson = new JSONObject();

    /**
     * Resolves a Minecraft username to its UUID via the Mojang profiles API.
     *
     * @param name the username
     * @return a future of the UUID, or {@code null} if the name is unknown or the request fails
     */
    public static CompletableFuture<UUID> getUUIDFromName(String name) {
        String url = "https://api.mojang.com/users/profiles/minecraft/" + name;
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) return null;
                    JSONObject json = new JSONObject(response.body());
                    String id = json.getString("id");
                    return UUID.fromString(id.replaceFirst(
                            "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{12})",
                            "$1-$2-$3-$4-$5"
                    ));
                }).exceptionally(ex -> null);
    }

    /**
     * Resolves a UUID to its current Minecraft username via the Mojang session server.
     *
     * @param uuid the player UUID
     * @return a future of the username, or {@code null} if unknown or the request fails
     */
    public static CompletableFuture<String> getNameFromUUID(UUID uuid) {
        String undashedUuid = uuid.toString().replace("-", "");
        String url = "https://sessionserver.mojang.com/session/minecraft/profile/" + undashedUuid;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) return null;

                    JSONObject json = new JSONObject(response.body());
                    return json.getString("name");
                })
                .exceptionally(ex -> null);
    }

}
