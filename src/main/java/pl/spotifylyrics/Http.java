package pl.spotifylyrics;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;

public final class Http {
    private Http() {}
    private static final HttpClient C = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6))
        .followRedirects(HttpClient.Redirect.NORMAL).build();

    public static byte[] bytes(String url) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
            .header("User-Agent", "SpotifyLyricsHUD/1.1 (Minecraft Fabric mod)").GET().build();
        HttpResponse<byte[]> res = C.send(r, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() / 100 != 2) throw new RuntimeException("HTTP " + res.statusCode());
        return res.body();
    }

    public static String text(String url) throws Exception { return new String(bytes(url), java.nio.charset.StandardCharsets.UTF_8); }
    public static String enc(String s) { return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8); }
}
