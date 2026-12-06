package pl.spotifylyrics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Czcionki: ładne zwykłe fonty (zbundlowane TTF) albo oryginalna czcionka Minecrafta. */
public final class Ui {
    private Ui() {}
    public static final String[] FONT_NAMES = {"Spotify (DM Sans)", "Montserrat", "Poppins", "Roboto", "Open Sans", "Fira Sans", "Carlito", "Liberation Sans", "Minecraft"};
    private static final String[] IDS = {"dm", "montserrat", "poppins", "roboto", "opensans", "fira", "carlito", "liberation"};
    /** true = rysujemy interfejs ustawień (stała czcionka DM Sans). */
    public static boolean gui;

    public static Style style(int font, boolean bold) {
        Style s = Style.EMPTY;
        if (font >= 0 && font < IDS.length) s = s.withFont(Identifier.of("spotifylyrics", IDS[font]));
        return bold ? s.withBold(true) : s;
    }
    private static Style cur() { return gui ? style(0, false) : style(Config.I.font, Config.I.bold); }

    public static Text t(String s) { return Text.literal(s).setStyle(cur()); }
    public static Text t(String s, int font, boolean bold) { return Text.literal(s).setStyle(style(font, bold)); }
    public static int w(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(t(s)); }

    public static void draw(DrawContext c, String s, int x, int y, int color) {
        if ((color >>> 24) < 4) return;
        c.drawText(MinecraftClient.getInstance().textRenderer, t(s), x, y, color, false);
    }
    public static void draw(DrawContext c, Text t, int x, int y, int color) {
        if ((color >>> 24) < 4) return;
        c.drawText(MinecraftClient.getInstance().textRenderer, t, x, y, color, false);
    }
    public static void center(DrawContext c, String s, int cx, int y, int color) { draw(c, s, cx - w(s) / 2, y, color); }

    public static String fit(String s, int max) {
        if (w(s) <= max) return s;
        while (s.length() > 1 && w(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }
}
