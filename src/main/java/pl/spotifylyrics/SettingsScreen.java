package pl.spotifylyrics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.*;
import java.util.function.*;

/** Wyśrodkowane okno ustawień (klawisz K): boczne zakładki, motywy, czcionki, kolory, animacje. */
public class SettingsScreen extends Screen {
    private static final int PW = 480, PH = 304, SB = 116;
    private static final String[] TABS = {"Ogólne", "Motywy", "Czcionka", "Kolory", "Animacje", "Świat"};
    private static final int BG = 0xF2121212, SIDE = 0xFF1A1A1A, CARD = 0xFF262626, HOVER = 0xFF303030, BTN = 0xFF3A3A3A, ACC = 0xFF1ED760;

    private int tab = 0, px, py, mouseX, mouseY;
    private final List<List<Row>> pages = new ArrayList<>();
    private ColorRow dragRow; private int dragCh = -1;
    private boolean dragHud; private double hx, hy;

    public SettingsScreen() { super(Text.literal("Spotify Lyrics")); build(); }

    @Override public boolean shouldPause() { return false; }
    @Override public void removed() { Config.save(); }

    // ---------- wiersze ----------
    abstract static class Row {
        int x, y, w, h = 22; boolean hover; String label = "";
        abstract void draw(DrawContext c);
        boolean click(double mx, double my) { return false; }
        boolean in(double mx, double my, int rx, int ry, int rw, int rh) { return mx >= rx && mx < rx + rw && my >= ry && my < ry + rh; }
        void base(DrawContext c) { Rounded.fill(c, x, y, w, h, 6, hover ? HOVER : CARD); Ui.draw(c, label, x + 9, y + (h - 8) / 2, 0xFFFFFFFF); }
        void btn(DrawContext c, int bx, int by, int bw, String t, boolean hov) {
            Rounded.fill(c, bx, by, bw, 14, 5, hov ? 0xFF4A4A4A : BTN); Ui.center(c, t, bx + bw / 2, by + 3, 0xFFFFFFFF);
        }
    }

    class Toggle extends Row {
        final BooleanSupplier g; final Consumer<Boolean> s;
        Toggle(String l, BooleanSupplier g, Consumer<Boolean> s) { label = l; this.g = g; this.s = s; }
        void draw(DrawContext c) {
            base(c); boolean on = g.getAsBoolean();
            int bx = x + w - 40, by = y + 4;
            Rounded.fill(c, bx, by, 32, 14, 7, on ? ACC : 0xFF555555);
            Rounded.fill(c, on ? bx + 19 : bx + 2, by + 2, 11, 10, 5, 0xFFFFFFFF);
        }
        boolean click(double mx, double my) { if (in(mx, my, x, y, w, h)) { s.accept(!g.getAsBoolean()); return true; } return false; }
    }

    class Step extends Row {
        final int min, max, step; final IntSupplier g; final IntConsumer s; final String unit; final int[] presets;
        Step(String l, int min, int max, int step, String unit, int[] presets, IntSupplier g, IntConsumer s) {
            label = l; this.min = min; this.max = max; this.step = step; this.unit = unit; this.presets = presets; this.g = g; this.s = s;
        }
        void draw(DrawContext c) {
            base(c);
            int r = x + w - 8;
            if (presets != null) { r -= 22; btn(c, r, y + 4, 22, "↻", in(mouseX, mouseY, r, y + 4, 22, 14)); r -= 4; }
            r -= 16; btn(c, r, y + 4, 16, "+", in(mouseX, mouseY, r, y + 4, 16, 14));
            r -= 58; Ui.center(c, g.getAsInt() + unit, r + 29, y + 7, ACC);
            r -= 16; btn(c, r, y + 4, 16, "-", in(mouseX, mouseY, r, y + 4, 16, 14));
        }
        boolean click(double mx, double my) {
            int r = x + w - 8, mult = Screen.hasShiftDown() ? 5 : 1;
            if (presets != null) {
                r -= 22;
                if (in(mx, my, r, y + 4, 22, 14)) { int cur = g.getAsInt(), nx = presets[0]; for (int p : presets) if (p > cur) { nx = p; break; } s.accept(nx); return true; }
                r -= 4;
            }
            r -= 16; if (in(mx, my, r, y + 4, 16, 14)) { s.accept(Math.min(max, g.getAsInt() + step * mult)); return true; }
            r -= 58; r -= 16; if (in(mx, my, r, y + 4, 16, 14)) { s.accept(Math.max(min, g.getAsInt() - step * mult)); return true; }
            return false;
        }
    }

    class Choice extends Row {
        final String[] opts; final IntSupplier g; final IntConsumer s;
        Choice(String l, String[] o, IntSupplier g, IntConsumer s) { label = l; opts = o; this.g = g; this.s = s; }
        void draw(DrawContext c) {
            base(c); int bx = x + w - 138;
            btn(c, bx, y + 4, 12, "‹", false); btn(c, x + w - 20, y + 4, 12, "›", false);
            Ui.center(c, Ui.fit(opts[g.getAsInt() % opts.length], 106), bx + 69, y + 7, ACC);
        }
        boolean click(double mx, double my) {
            if (!in(mx, my, x + w - 140, y, 140, h)) return false;
            int d = mx < x + w - 70 ? -1 : 1;
            s.accept(((g.getAsInt() + d) % opts.length + opts.length) % opts.length); return true;
        }
    }

    class ColorRow extends Row {
        final IntSupplier g; final IntConsumer s;
        final int[] SHIFT = {16, 8, 0, 24}; final int[] TINT = {0xFFFF5555, 0xFF55FF55, 0xFF5599FF, 0xFFDDDDDD};
        ColorRow(String l, IntSupplier g, IntConsumer s) { label = l; this.g = g; this.s = s; }
        int sx(int i) { return x + w - 24 - 4 * 50 + i * 50; }
        void draw(DrawContext c) {
            base(c); int col = g.getAsInt();
            for (int i = 0; i < 4; i++) {
                int v = (col >>> SHIFT[i]) & 255, bx = sx(i);
                Rounded.fill(c, bx, y + 8, 44, 6, 3, 0xFF444444);
                Rounded.fill(c, bx, y + 8, Math.max(4, v * 44 / 255), 6, 3, TINT[i]);
            }
            Rounded.fill(c, x + w - 20, y + 4, 14, 14, 4, 0xFF888888);
            Rounded.fill(c, x + w - 19, y + 5, 12, 12, 3, (col & 0xFFFFFF) | 0xFF000000);
        }
        int channelAt(double mx, double my) { for (int i = 0; i < 4; i++) if (in(mx, my, sx(i) - 2, y, 48, h)) return i; return -1; }
        void setFrom(int ch, double mx) {
            int v = (int) Math.round(Math.max(0, Math.min(1, (mx - sx(ch)) / 44.0)) * 255);
            s.accept((g.getAsInt() & ~(255 << SHIFT[ch])) | (v << SHIFT[ch]));
        }
    }

    class ThemeGrid extends Row {
        ThemeGrid() { h = 3 * 30; }
        int bw() { return (w - 3 * 5) / 4; }
        void draw(DrawContext c) {
            for (int i = 0; i < Config.THEME_NAMES.length; i++) {
                int bx = x + (i % 4) * (bw() + 5), by = y + (i / 4) * 30;
                int[] t = Config.themeColors(i);
                boolean sel = Config.I.theme == i;
                Rounded.fill(c, bx, by, bw(), 26, 6, (t[3] & 0xFFFFFF) | 0xFF000000);
                Rounded.outline(c, bx, by, bw(), 26, 6, sel ? 2 : 1, sel ? 0xFFFFFFFF : (t[5] | 0xFF000000));
                Ui.center(c, Ui.fit(Config.THEME_NAMES[i], bw() - 8), bx + bw() / 2, by + 9, t[1] | 0xFF000000);
            }
        }
        boolean click(double mx, double my) {
            for (int i = 0; i < Config.THEME_NAMES.length; i++) {
                int bx = x + (i % 4) * (bw() + 5), by = y + (i / 4) * 30;
                if (in(mx, my, bx, by, bw(), 26)) { Config.I.applyTheme(i); return true; }
            }
            return false;
        }
    }

    class FontPreview extends Row {
        FontPreview() { h = 62; }
        void draw(DrawContext c) {
            Rounded.fill(c, x, y, w, h, 6, CARD);
            boolean g = Ui.gui; Ui.gui = false;
            Config cf = Config.I;
            Ui.draw(c, "Zażółć gęślą jaźń 0123456789", x + 10, y + 8, cf.titleColor | 0xFF000000);
            Ui.draw(c, "Hej, to jest podgląd czcionki w HUD", x + 10, y + 22, cf.activeColor);
            Ui.draw(c, "♪ Spotify Lyrics – Wykonawca", x + 10, y + 36, cf.textColor | 0xFF000000);
            Ui.gui = g;
        }
    }

    private void build() {
        Config c = Config.I;
        pages.add(List.of(
            new Toggle("Mod włączony", () -> c.enabled, v -> c.enabled = v),
            new Toggle("Pokazuj tekst piosenki", () -> c.showLyrics, v -> c.showLyrics = v),
            new Toggle("Okładka utworu", () -> c.showCover, v -> c.showCover = v),
            new Toggle("Pasek postępu", () -> c.showProgress, v -> c.showProgress = v),
            new Toggle("Tło okienka", () -> c.showBackground, v -> c.showBackground = v),
            new Step("Odświeżanie tekstu", 10, 1000, 10, " ms", new int[]{10, 25, 50, 100, 250, 500}, () -> c.refreshMs, v -> c.refreshMs = v),
            new Step("Korekta synchronizacji", -3000, 3000, 50, " ms", null, () -> c.syncOffsetMs, v -> c.syncOffsetMs = v),
            new Step("Linie tekstu", 1, 9, 2, "", null, () -> c.lines, v -> c.lines = v)));
        pages.add(List.of(
            new ThemeGrid(),
            new Toggle("Styl Minecraft (kwadratowy)", () -> c.mcStyle, v -> c.mcStyle = v),
            new Step("Zaokrąglenie", 0, 16, 1, " px", null, () -> c.radius, v -> c.radius = v),
            new Step("Grubość ramki", 0, 4, 1, " px", null, () -> c.borderWidth, v -> c.borderWidth = v),
            new Step("Pozycja X", 0, 100, 5, " %", null, () -> c.xPct, v -> c.xPct = v),
            new Step("Pozycja Y", 0, 100, 5, " %", null, () -> c.yPct, v -> c.yPct = v)));
        pages.add(List.of(
            new Choice("Czcionka", Ui.FONT_NAMES, () -> c.font, v -> c.font = v),
            new Toggle("Pogrubienie", () -> c.bold, v -> c.bold = v),
            new Step("Skala HUD", 50, 200, 10, " %", null, () -> c.scalePct, v -> c.scalePct = v),
            new Step("Szerokość HUD", 160, 420, 10, " px", null, () -> c.width, v -> c.width = v),
            new FontPreview()));
        pages.add(List.of(
            new ColorRow("Tekst", () -> c.textColor, v -> c.textColor = v),
            new ColorRow("Aktywna linia", () -> c.activeColor, v -> c.activeColor = v),
            new ColorRow("Tytuł", () -> c.titleColor, v -> c.titleColor = v),
            new ColorRow("Tło", () -> c.bgColor, v -> c.bgColor = v),
            new ColorRow("Ramka", () -> c.borderColor, v -> c.borderColor = v),
            new ColorRow("Akcent / pasek", () -> c.accentColor, v -> c.accentColor = v),
            new ColorRow("Tło okładki", () -> c.coverBgColor, v -> c.coverBgColor = v)));
        pages.add(List.of(
            new Toggle("Animacje przejść linii", () -> c.animations, v -> c.animations = v),
            new Step("Czas animacji", 50, 800, 50, " ms", null, () -> c.animMs, v -> c.animMs = v),
            new Toggle("Karaoke (podświetlanie)", () -> c.karaoke, v -> c.karaoke = v),
            new Toggle("Napisy pływające na ekranie", () -> c.floating, v -> { c.floating = v; Floating.clear(); }),
            new Step("Czas napisów pływających", 2, 20, 1, " s", null, () -> c.floatingSeconds, v -> c.floatingSeconds = v)));
        pages.add(List.of(
            new Toggle("Napisy dookoła gracza", () -> c.world, v -> c.world = v),
            new Step("Odległość od gracza", 2, 12, 1, " bl.", null, () -> c.worldRadius, v -> c.worldRadius = v),
            new Step("Wysokość (×0,1 bloku)", -20, 30, 1, "", null, () -> c.worldHeight, v -> c.worldHeight = v),
            new Step("Rozmiar napisów", 50, 300, 10, " %", null, () -> c.worldScalePct, v -> c.worldScalePct = v),
            new Step("Liczba napisów", 2, 8, 1, "", null, () -> c.worldLines, v -> c.worldLines = v),
            new Step("Obrót", 0, 90, 5, " °/s", null, () -> c.worldSpin, v -> c.worldSpin = v)));
    }

    private void layout() {
        px = (width - PW) / 2; py = (height - PH) / 2;
        int yy = py + 14;
        for (Row r : pages.get(tab)) {
            r.x = px + SB + 12; r.w = PW - SB - 24; r.y = yy; yy += r.h + 4;
            r.hover = r.in(mouseX, mouseY, r.x, r.y, r.w, r.h);
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        mouseX = mx; mouseY = my;
        layout();
        c.fill(0, 0, width, height, 0x99000000);
        Ui.gui = true;
        Rounded.fill(c, px, py, PW, PH, 14, BG);
        Rounded.fill(c, px + 6, py + 6, SB, PH - 12, 10, SIDE);
        // logo + nazwa
        Rounded.fill(c, px + 16, py + 16, 16, 16, 8, ACC);
        Rounded.fill(c, px + 20, py + 21, 8, 2, 1, 0xFF121212); Rounded.fill(c, px + 21, py + 25, 6, 2, 1, 0xFF121212);
        Ui.draw(c, "Lyrics HUD", px + 38, py + 20, 0xFFFFFFFF);
        for (int i = 0; i < TABS.length; i++) {
            int ty = py + 44 + i * 25;
            boolean sel = i == tab, hov = mx >= px + 12 && mx < px + 12 + SB - 12 && my >= ty && my < ty + 22;
            Rounded.fill(c, px + 12, ty, SB - 12, 22, 7, sel ? ACC : hov ? HOVER : SIDE);
            Ui.draw(c, TABS[i], px + 22, ty + 7, sel ? 0xFF000000 : 0xFFFFFFFF);
        }
        btnSide(c, py + PH - 58, "Domyślne", 0xFF3A3A3A, 0xFFFFFFFF, mx, my);
        btnSide(c, py + PH - 32, "Gotowe", ACC, 0xFF000000, mx, my);
        for (Row r : pages.get(tab)) r.draw(c);
        Ui.draw(c, "Przeciągnij HUD myszką • Shift = szybciej • K = to okno", px + SB + 14, py + PH - 16, 0xFF777777);
        Ui.gui = false;
        Hud.render(c, true);
        Floating.render(c);
    }

    private void btnSide(DrawContext c, int y, String t, int bg, int fg, int mx, int my) {
        boolean hov = mx >= px + 12 && mx < px + SB && my >= y && my < y + 22;
        Rounded.fill(c, px + 12, y, SB - 12, 22, 7, hov ? Rounded.lerp(bg, 0xFFFFFFFF, 0.15f) : bg);
        Ui.center(c, t, px + 12 + (SB - 12) / 2, y + 7, fg);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        layout();
        for (int i = 0; i < TABS.length; i++) { int ty = py + 44 + i * 25; if (mx >= px + 12 && mx < px + SB && my >= ty && my < ty + 22) { tab = i; return true; } }
        if (mx >= px + 12 && mx < px + SB && my >= py + PH - 32 && my < py + PH - 10) { close(); return true; }
        if (mx >= px + 12 && mx < px + SB && my >= py + PH - 58 && my < py + PH - 36) { Config.I = new Config(); pages.clear(); build(); return true; }
        boolean inPanel = mx >= px && mx < px + PW && my >= py && my < py + PH;
        float s = Config.I.scalePct / 100f;
        if (!inPanel && mx >= Hud.lastX * s && mx < (Hud.lastX + Hud.lastW) * s && my >= Hud.lastY * s && my < (Hud.lastY + Hud.lastH) * s) {
            dragHud = true; hx = Hud.lastX; hy = Hud.lastY; return true;
        }
        for (Row r : pages.get(tab)) {
            if (r instanceof ColorRow cr) { int ch = cr.channelAt(mx, my); if (ch >= 0) { dragRow = cr; dragCh = ch; cr.setFrom(ch, mx); return true; } }
            else if (r.click(mx, my)) return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragRow != null) { dragRow.setFrom(dragCh, mx); return true; }
        if (dragHud) {
            Config cf = Config.I; float s = cf.scalePct / 100f;
            hx += dx / s; hy += dy / s;
            double rx = width / s - cf.width, ry = height / s - Hud.lastH;
            if (rx > 0) cf.xPct = (int) Math.max(0, Math.min(100, Math.round(hx / rx * 100)));
            if (ry > 0) cf.yPct = (int) Math.max(0, Math.min(100, Math.round(hy / ry * 100)));
            return true;
        }
        return super.mouseDragged(mx, my, b, dx, dy);
    }
    @Override public boolean mouseReleased(double mx, double my, int b) { dragRow = null; dragCh = -1; dragHud = false; return super.mouseReleased(mx, my, b); }
}
