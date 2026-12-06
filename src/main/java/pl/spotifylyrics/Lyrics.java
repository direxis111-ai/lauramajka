package pl.spotifylyrics;

import com.google.gson.*;
import java.util.concurrent.CompletableFuture;

/**
 * Pobieranie i WERYFIKACJA tekstu: metadane utworu (tytuł, wykonawca, długość, okładka) bierzemy
 * z iTunes Search (kanoniczne dane jak w serwisach), potem wybieramy tekst z LRCLIB tylko jeśli
 * tytuł + wykonawca + długość pasują (ocena punktowa).
 */
public final class Lyrics {
    private Lyrics() {}

    public static volatile Lrc lrc;
    public static volatile String status = "";
    public static volatile String info = "";
    public static volatile String shownTitle = "", shownArtist = "";

    public static int index(long posMs) {
        Lrc l = lrc;
        return l == null ? -1 : l.index(posMs + Config.I.syncOffsetMs);
    }

    public static void load(String artist, String title, int gen) {
        lrc = null; info = ""; status = "Szukam tekstu…";
        shownTitle = title; shownArtist = artist;
        Cover.clear();
        CompletableFuture.runAsync(() -> {
            try {
                String cArtist = artist, cTitle = title; long dur = 0;
                // 1) kanoniczne dane utworu
                try {
                    JsonArray res = JsonParser.parseString(Http.text("https://itunes.apple.com/search?entity=song&limit=10&term=" + Http.enc(artist + " " + title)))
                        .getAsJsonObject().getAsJsonArray("results");
                    JsonObject best = null; double bs = 0;
                    for (JsonElement e : res) {
                        JsonObject o = e.getAsJsonObject();
                        double s = Fuzzy.sim(title, str(o, "trackName")) * 2 + Fuzzy.simArtist(artist, str(o, "artistName")) * 2;
                        if (s > bs) { bs = s; best = o; }
                    }
                    if (best != null && bs >= 2.6) {
                        cArtist = str(best, "artistName"); cTitle = str(best, "trackName");
                        dur = best.has("trackTimeMillis") ? best.get("trackTimeMillis").getAsLong() : 0;
                        String art = str(best, "artworkUrl100");
                        if (!art.isEmpty() && gen == SpotifyService.generation) Cover.load(art.replace("100x100bb", "300x300bb"), gen);
                        if (gen == SpotifyService.generation) { shownTitle = cTitle; shownArtist = cArtist; }
                    }
                } catch (Exception ignored) {}
                // 2) tekst z weryfikacją
                JsonObject bestL = null; double bestS = 0;
                String[] urls = {
                    "https://lrclib.net/api/search?track_name=" + Http.enc(cTitle) + "&artist_name=" + Http.enc(cArtist),
                    "https://lrclib.net/api/search?q=" + Http.enc(cArtist + " " + cTitle)};
                for (String u : urls) {
                    try {
                        for (JsonElement e : JsonParser.parseString(Http.text(u)).getAsJsonArray()) {
                            JsonObject o = e.getAsJsonObject();
                            if (str(o, "syncedLyrics").isEmpty()) continue;
                            long d = o.has("duration") && !o.get("duration").isJsonNull() ? (long) (o.get("duration").getAsDouble() * 1000) : 0;
                            double s = Fuzzy.sim(cTitle, str(o, "trackName")) * 3 + Fuzzy.simArtist(cArtist, str(o, "artistName")) * 2 + Fuzzy.durScore(dur, d) * 2;
                            if (s > bestS) { bestS = s; bestL = o; }
                        }
                    } catch (Exception ignored) {}
                    if (bestL != null && bestS >= 5.5) break;
                }
                if (gen != SpotifyService.generation) return;
                if (bestL != null && bestS >= 3.8) {
                    Lrc l = Lrc.parse(str(bestL, "syncedLyrics"));
                    if (l.size() > 0) {
                        info = "dopasowanie " + Math.min(100, Math.round(bestS / 7 * 100)) + "%";
                        lrc = l; status = ""; return;
                    }
                }
                status = "Brak pewnego, zsynchronizowanego tekstu";
            } catch (Exception e) {
                if (gen == SpotifyService.generation) status = "Błąd pobierania tekstu";
            }
        });
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }
}
