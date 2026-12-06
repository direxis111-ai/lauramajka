package pl.spotifylyrics;

import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.ptr.IntByReference;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/**
 * Wykrywanie utworu. Windows: okna procesu spotify.exe (JNA EnumWindows - tak jak w pierwszej wersji),
 * zapasowo PowerShell. Linux: playerctl. macOS: osascript.
 */
public final class SpotifyService {
    private SpotifyService() {}

    public static volatile String artist = "", title = "";
    public static volatile String status = "Łączenie ze Spotify…";
    public static volatile boolean playing, hasTrack;
    public static volatile int generation;
    private static volatile long baseMs, baseAt;

    public static long positionMs() { return playing ? baseMs + (System.currentTimeMillis() - baseAt) : baseMs; }
    public static void resync() { baseMs = 0; baseAt = System.currentTimeMillis(); }

    public static void start() {
        ScheduledExecutorService ex = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r, "SpotifyLyrics-poll"); t.setDaemon(true); return t; });
        ex.scheduleWithFixedDelay(() -> { try { poll(); } catch (Throwable t) { status = "Błąd: " + t.getClass().getSimpleName(); } }, 1, 1, TimeUnit.SECONDS);
    }

    // ---------- Windows ----------
    private static boolean isSpotify(WinDef.HWND hwnd) {
        IntByReference pid = new IntByReference();
        User32.INSTANCE.GetWindowThreadProcessId(hwnd, pid);
        WinNT.HANDLE h = Kernel32.INSTANCE.OpenProcess(0x1000, false, pid.getValue());
        if (h == null) return false;
        try {
            char[] p = new char[1024];
            IntByReference sz = new IntByReference(1024);
            if (Kernel32.INSTANCE.QueryFullProcessImageName(h, 0, p, sz))
                return new String(p, 0, sz.getValue()).toLowerCase(Locale.ROOT).endsWith("spotify.exe");
        } finally { Kernel32.INSTANCE.CloseHandle(h); }
        return false;
    }

    private static List<String> windowsTitles() {
        List<String> titles = new ArrayList<>();
        try {
            User32.INSTANCE.EnumWindows((hwnd, data) -> {
                try {
                    char[] buf = new char[512];
                    int n = User32.INSTANCE.GetWindowText(hwnd, buf, 512);
                    if (n > 0 && isSpotify(hwnd)) titles.add(new String(buf, 0, n));
                } catch (Throwable ignored) {}
                return true;
            }, null);
            return titles;
        } catch (Throwable t) {
            // zapas: PowerShell
            String w = run("powershell", "-NoProfile", "-Command",
                "[Console]::OutputEncoding=[Text.Encoding]::UTF8;Get-Process Spotify -ErrorAction SilentlyContinue | Where-Object {$_.MainWindowTitle} | ForEach-Object {$_.MainWindowTitle}");
            if (w != null) for (String l : w.split("\\r?\\n")) if (!l.isBlank()) titles.add(l.trim());
            return titles;
        }
    }

    private static void poll() throws Exception {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String a = null, t = null; long pos = -1; boolean play = true; String st = null;
        if (os.contains("win")) {
            List<String> titles = windowsTitles();
            if (titles.isEmpty()) { st = "Nie wykryto aplikacji Spotify na komputerze"; play = false; }
            else {
                for (String w : titles) { int i = w.indexOf(" - "); if (i > 0) { a = w.substring(0, i).trim(); t = w.substring(i + 3).trim(); break; } }
                if (t == null) { play = false; st = hasTrack ? "Pauza" : "Spotify otwarty - nic nie gra"; }
            }
        } else if (os.contains("mac")) {
            String o = run("osascript", "-e", "tell application \"Spotify\" to (artist of current track) & \"|\" & (name of current track) & \"|\" & (player position * 1000 as integer) & \"|\" & (player state as string)");
            if (o != null && o.contains("|")) { String[] p = o.trim().split("\\|"); if (p.length >= 4) { a = p[0]; t = p[1]; pos = Long.parseLong(p[2].replaceAll("\\D", "")); play = p[3].contains("playing"); } }
            if (t == null) { st = "Nie wykryto Spotify"; play = false; }
        } else {
            String o = run("playerctl", "-p", "spotify", "metadata", "--format", "{{artist}}|{{title}}|{{position}}|{{status}}");
            if (o != null && o.contains("|")) { String[] p = o.trim().split("\\|"); if (p.length >= 4) { a = p[0]; t = p[1]; pos = Long.parseLong(p[2]) / 1000; play = p[3].equalsIgnoreCase("Playing"); } }
            if (t == null) { st = "Nie wykryto Spotify (Linux: zainstaluj playerctl)"; play = false; }
        }
        long now = System.currentTimeMillis();
        if (t != null && !t.isEmpty()) {
            status = "Wykryto: " + a + " - " + t;
            if (!t.equals(title) || !a.equals(artist)) {
                artist = a; title = t; hasTrack = true;
                baseMs = Math.max(0, pos); baseAt = now; playing = play;
                int g = ++generation;
                Lyrics.load(a, t, g);
                return;
            }
        } else if (st != null) status = st;
        if (!hasTrack) return;
        if (pos >= 0 && Math.abs(positionMs() - pos) > 1500) { baseMs = pos; baseAt = now; }
        if (play != playing) { if (playing) baseMs = positionMs(); baseAt = now; playing = play; }
    }

    private static String run(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor(5, TimeUnit.SECONDS);
            return out;
        } catch (Exception e) { return null; }
    }
}
