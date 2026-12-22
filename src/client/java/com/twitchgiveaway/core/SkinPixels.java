package com.twitchgiveaway.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Downloads public Mojang skin textures asynchronously and converts the front-facing
 * skin into a tiny 16x32 pixel-art character. No network request runs on the render thread.
 */
public final class SkinPixels {
    private static final int W = 16, H = 32;
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();
    private static final Map<String, int[]> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, CompletableFuture<Void>> PENDING = new ConcurrentHashMap<>();

    private SkinPixels() {}

    public static int[] pixels(String username) {
        if (username == null || !username.matches("[A-Za-z0-9_]{1,16}")) return null;
        String key = username.toLowerCase(Locale.ROOT);
        int[] found = CACHE.get(key);
        if (found != null) return found;
        PENDING.computeIfAbsent(key, ignored -> load(username, key));
        return null;
    }

    private static CompletableFuture<Void> load(String username, String key) {
        HttpRequest profileRequest = HttpRequest.newBuilder()
            .uri(URI.create("https://api.mojang.com/users/profiles/minecraft/" + username))
            .timeout(Duration.ofSeconds(8)).GET().build();

        return HTTP.sendAsync(profileRequest, HttpResponse.BodyHandlers.ofString())
            .thenCompose(profile -> {
                if (profile.statusCode() != 200) return CompletableFuture.failedFuture(new IllegalStateException("Minecraft profile not found"));
                JsonObject profileJson = JsonParser.parseString(profile.body()).getAsJsonObject();
                String uuid = profileJson.get("id").getAsString();
                HttpRequest sessionRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid))
                    .timeout(Duration.ofSeconds(8)).GET().build();
                return HTTP.sendAsync(sessionRequest, HttpResponse.BodyHandlers.ofString());
            })
            .thenCompose(session -> {
                if (session.statusCode() != 200) return CompletableFuture.failedFuture(new IllegalStateException("Minecraft skin profile unavailable"));
                JsonObject root = JsonParser.parseString(session.body()).getAsJsonObject();
                String encoded = root.getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
                JsonObject textures = JsonParser.parseString(new String(Base64.getDecoder().decode(encoded))).getAsJsonObject();
                String skinUrl = textures.getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
                HttpRequest skinRequest = HttpRequest.newBuilder().uri(URI.create(skinUrl))
                    .timeout(Duration.ofSeconds(10)).GET().build();
                return HTTP.sendAsync(skinRequest, HttpResponse.BodyHandlers.ofByteArray());
            })
            .thenAccept(response -> {
                if (response.statusCode() != 200) return;
                try {
                    BufferedImage image = ImageIO.read(new ByteArrayInputStream(response.body()));
                    if (image != null && image.getWidth() >= 64 && image.getHeight() >= 32) {
                        CACHE.put(key, buildSprite(image));
                    }
                } catch (Exception ignored) {}
            })
            .exceptionally(error -> null)
            .whenComplete((ignored, error) -> PENDING.remove(key));
    }

    private static int[] buildSprite(BufferedImage skin) {
        int[] out = new int[W * H];
        // Head: front face (8,8), including the transparent pixels in the skin.
        copy(skin, out, 4, 0, 8, 8, 8, 8);
        // Arms and torso: front-facing UV regions from the classic 64x64 skin layout.
        copy(skin, out, 0, 8, 44, 20, 4, 12);
        copy(skin, out, 4, 8, 20, 20, 8, 12);
        copy(skin, out, 12, 8, 36, 52, 4, 12);
        // Legs.
        copy(skin, out, 4, 20, 4, 20, 4, 12);
        copy(skin, out, 8, 20, 20, 52, 4, 12);
        // Older 64x32 skins are also valid; their arm/leg layout is handled above where possible.
        return out;
    }

    private static void copy(BufferedImage image, int[] out, int dx, int dy, int sx, int sy, int width, int height) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int tx = dx + x, ty = dy + y, ix = sx + x, iy = sy + y;
                if (tx >= 0 && tx < W && ty >= 0 && ty < H && ix >= 0 && ix < image.getWidth() && iy >= 0 && iy < image.getHeight()) {
                    int argb = image.getRGB(ix, iy);
                    // Avoid invisible texture pixels leaving holes in the tiny avatar.
                    out[ty * W + tx] = (argb >>> 24) == 0 ? 0 : argb;
                }
            }
        }
    }

    /** Placeholder silhouette used only while a skin is loading or if lookup fails. */
    public static int placeholderColor(String username, int x, int y, int accent) {
        if (y < 8) return accent;
        if (y < 20 && (x < 4 || x >= 12 || (x >= 4 && x < 12))) {
            if (y < 11 && x >= 4 && x < 12) return 0xFFFFC58E;
            return accent;
        }
        return accent;
    }
}
