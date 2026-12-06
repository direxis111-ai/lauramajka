package pl.spotifylyrics;

import java.text.Normalizer;
import java.util.*;

/** Porównywanie tytułów/wykonawców odporne na drobne różnice (feat., remaster, znaki diakrytyczne). */
public final class Fuzzy {
    private Fuzzy() {}

    public static String norm(String s) {
        if (s == null) return "";
        s = s.toLowerCase(Locale.ROOT).replace('ł', 'l');
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        s = s.replaceAll("\\(.*?\\)|\\[.*?\\]", " ");
        s = s.replaceAll("\\s-\\s.*(remaster|version|mix|edit|live|mono|stereo).*", " ");
        s = s.replaceAll("\\b(feat|ft|featuring|with)\\b.*", " ");
        s = s.replaceAll("[^a-z0-9]+", " ").trim();
        return s;
    }

    public static double sim(String a, String b) {
        String x = norm(a), y = norm(b);
        if (x.isEmpty() || y.isEmpty()) return 0;
        if (x.equals(y)) return 1;
        if (x.contains(y) || y.contains(x)) return 0.85;
        Set<String> ta = new HashSet<>(Arrays.asList(x.split(" ")));
        Set<String> tb = new HashSet<>(Arrays.asList(y.split(" ")));
        Set<String> inter = new HashSet<>(ta); inter.retainAll(tb);
        Set<String> uni = new HashSet<>(ta); uni.addAll(tb);
        return uni.isEmpty() ? 0 : (double) inter.size() / uni.size();
    }

    /** Wykonawcy mogą być zapisani jako "A, B" lub "A & B" - bierzemy najlepsze dopasowanie. */
    public static double simArtist(String a, String b) {
        double best = sim(a, b);
        for (String p : a.split(",|&| x | feat\\.?")) best = Math.max(best, sim(p, b));
        for (String p : b.split(",|&| x | feat\\.?")) best = Math.max(best, sim(a, p));
        return best;
    }

    public static double durScore(long aMs, long bMs) {
        if (aMs <= 0 || bMs <= 0) return 0.5;
        double d = Math.abs(aMs - bMs) / 1000.0;
        return d <= 2 ? 1 : d <= 5 ? 0.5 : d <= 10 ? 0.15 : 0;
    }
}
