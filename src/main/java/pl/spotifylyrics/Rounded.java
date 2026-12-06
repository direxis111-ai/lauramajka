package pl.spotifylyrics;

import net.minecraft.client.gui.DrawContext;

/** Zaokrąglone prostokąty i ramki rysowane linia po linii. */
public final class Rounded {
    private Rounded() {}

    private static int inset(int row, int h, int r) {
        int j = Math.min(row, h - 1 - row);
        if (j >= r) return 0;
        double dy = r - j - 0.5;
        return (int) Math.ceil(r - Math.sqrt(Math.max(0, r * (double) r - dy * dy)));
    }

    public static void fill(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { c.fill(x, y, x + w, y + h, color); return; }
        for (int i = 0; i < h; i++) { int in = inset(i, h, r); c.fill(x + in, y + i, x + w - in, y + i + 1, color); }
    }

    /** Ramka o grubości bw wewnątrz prostokąta. */
    public static void outline(DrawContext c, int x, int y, int w, int h, int r, int bw, int color) {
        if ((color >>> 24) == 0 || bw <= 0 || w <= 2 * bw || h <= 2 * bw) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        int ir = Math.max(0, r - bw);
        for (int i = 0; i < h; i++) {
            int out = r == 0 ? 0 : inset(i, h, r);
            if (i < bw || i >= h - bw) { c.fill(x + out, y + i, x + w - out, y + i + 1, color); continue; }
            int in = bw + (ir == 0 ? 0 : inset(i - bw, h - 2 * bw, ir));
            in = Math.max(in, out + 1);
            c.fill(x + out, y + i, x + in, y + i + 1, color);
            c.fill(x + w - in, y + i, x + w - out, y + i + 1, color);
        }
    }

    public static void box(DrawContext c, int x, int y, int w, int h, int r, int bg, int border, int bw) {
        fill(c, x, y, w, h, r, bg);
        outline(c, x, y, w, h, r, bw, border);
    }

    public static int alpha(int color, float mul) {
        int a = Math.max(0, Math.min(255, Math.round((color >>> 24) * mul)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0;
        for (int s = 0; s <= 24; s += 8) r |= (Math.round(((a >>> s) & 255) * (1 - t) + ((b >>> s) & 255) * t) & 255) << s;
        return r;
    }
}
