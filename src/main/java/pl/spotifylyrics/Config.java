package pl.spotifylyrics;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

public class Config {
    public static Config I = new Config();

    public boolean enabled = true, showLyrics = true, showCover = true, showProgress = true, showBackground = true,
                   animations = true, karaoke = true, floating = false, world = false, bold = false, mcStyle = false;
    public int refreshMs = 50, syncOffsetMs = 0, lines = 5, animMs = 280, floatingSeconds = 6;
    public int xPct = 50, yPct = 3, width = 270, scalePct = 100, radius = 8, borderWidth = 1, theme = 0, font = 0;
    public int worldRadius = 5, worldHeight = 5, worldScalePct = 100, worldLines = 4, worldSpin = 15;
    // kolory ARGB (alfa = przezroczystość)
    public int textColor, activeColor, titleColor, bgColor, accentColor, borderColor, coverBgColor;

    public static final String[] THEME_NAMES = {"Spotify", "Niebieski", "Neon cyan", "Neon różowy", "Neon zielony",
        "Pomarańczowy", "Czerwony", "Fioletowy", "Midnight", "Szkło", "Jasny"};
    // text, active, title, bg, accent, border, coverBg
    private static final int[][] THEMES = {
        {0xB3FFFFFF, 0xFF1ED760, 0xFFFFFFFF, 0xD9121212, 0xFF1ED760, 0x661ED760, 0xFF2A2A2A},
        {0xCC9FC4F0, 0xFF3EA6FF, 0xFFFFFFFF, 0xE60B1624, 0xFF3EA6FF, 0xFF3EA6FF, 0xFF16263A},
        {0xAA9BF6FF, 0xFF00F0FF, 0xFFFFFFFF, 0xD0030B14, 0xFF00F0FF, 0xFF00F0FF, 0xFF0A2230},
        {0xAAFFB3EC, 0xFFFF2EC8, 0xFFFFFFFF, 0xD014021A, 0xFFFF2EC8, 0xFFFF2EC8, 0xFF2A0F2E},
        {0xAAB6FFC8, 0xFF39FF14, 0xFFFFFFFF, 0xD0030F05, 0xFF39FF14, 0xFF39FF14, 0xFF0F2A12},
        {0xCCFFD2A8, 0xFFFF8A1F, 0xFFFFFFFF, 0xE61C1008, 0xFFFF8A1F, 0xFFFF8A1F, 0xFF3A2410},
        {0xCCFFB0B0, 0xFFFF3B3B, 0xFFFFFFFF, 0xE61A0808, 0xFFFF3B3B, 0xFFFF3B3B, 0xFF3A1414},
        {0xCCD9C2FF, 0xFFA970FF, 0xFFFFFFFF, 0xE6140A24, 0xFFA970FF, 0xFFA970FF, 0xFF2A1A44},
        {0xAA8899AA, 0xFFFFFFFF, 0xFFFFFFFF, 0xF0080C14, 0xFF6C8CFF, 0xFF2A3A55, 0xFF18202E},
        {0xCCFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0x55000000, 0xFFFFFFFF, 0x66FFFFFF, 0x44FFFFFF},
        {0xCC444444, 0xFF111111, 0xFF111111, 0xEEF4F4F4, 0xFF1ED760, 0xFFCCCCCC, 0xFFD0D0D0}};

    public Config() { applyTheme(0); }

    public static int[] themeColors(int i) { return THEMES[i]; }

    public void applyTheme(int i) {
        theme = ((i % THEMES.length) + THEMES.length) % THEMES.length;
        int[] t = THEMES[theme];
        textColor = t[0]; activeColor = t[1]; titleColor = t[2]; bgColor = t[3]; accentColor = t[4]; borderColor = t[5]; coverBgColor = t[6];
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("spotifylyrics.json"); }

    public static void load() {
        try {
            if (Files.exists(file())) {
                Config c = new Gson().fromJson(Files.readString(file()), Config.class);
                if (c != null) I = c;
            }
        } catch (Exception e) { System.err.println("[SpotifyLyrics] config: " + e); }
        save();
    }

    public static void save() {
        try { Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(I)); }
        catch (Exception e) { System.err.println("[SpotifyLyrics] config save: " + e); }
    }
}
