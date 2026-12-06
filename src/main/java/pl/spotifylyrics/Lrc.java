package pl.spotifylyrics;

import java.util.*;
import java.util.regex.*;

public final class Lrc {
    public final long[] t;
    public final String[] s;
    private Lrc(long[] t, String[] s) { this.t = t; this.s = s; }

    private static final Pattern TAG = Pattern.compile("\\[(\\d+):(\\d+)(?:[.:](\\d+))?]");

    public static Lrc parse(String text) {
        List<long[]> times = new ArrayList<>();
        List<String> txt = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            Matcher m = TAG.matcher(line);
            List<Long> ts = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                long ms = Long.parseLong(m.group(1)) * 60000L + Long.parseLong(m.group(2)) * 1000L;
                String f = m.group(3);
                if (f != null) {
                    long v = Long.parseLong(f);
                    ms += f.length() == 1 ? v * 100 : f.length() == 2 ? v * 10 : v;
                }
                ts.add(ms);
                end = m.end();
            }
            if (ts.isEmpty()) continue;
            String body = line.substring(end).trim();
            if (body.isEmpty()) body = "♪";
            for (long x : ts) { times.add(new long[]{x, txt.size()}); txt.add(body); }
        }
        times.sort(Comparator.comparingLong(a -> a[0]));
        long[] t = new long[times.size()];
        String[] s = new String[times.size()];
        for (int i = 0; i < t.length; i++) { t[i] = times.get(i)[0]; s[i] = txt.get((int) times.get(i)[1]); }
        return new Lrc(t, s);
    }

    public int size() { return t.length; }

    /** Indeks aktualnej linii dla pozycji w ms (-1 przed pierwszą). */
    public int index(long posMs) {
        int lo = 0, hi = t.length - 1, r = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (t[mid] <= posMs) { r = mid; lo = mid + 1; } else hi = mid - 1;
        }
        return r;
    }
}
