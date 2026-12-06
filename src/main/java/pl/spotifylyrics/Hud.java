package pl.spotifylyrics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;

public final class Hud {
    private Hud() {}

    private static final String[] DEMO = {"♪", "To jest podgląd tekstu", "Aktywna linia z karaoke", "Kolejna linia wygląda tak", "A to następna"};
    private static long lastSample, animStart;
    private static int idx = -1;
    private static float progress;
    /** Ostatnio narysowany prostokąt HUD (współrzędne przed skalowaniem) - do przeciągania w ustawieniach. */
    public static int lastX, lastY, lastW, lastH;

    public static int currentIdx() { sample(); return idx; }

    private static void sample() {
        long now = System.currentTimeMillis();
        if (now - lastSample < Math.max(1, Config.I.refreshMs)) return;
        lastSample = now;
        long pos = SpotifyService.positionMs();
        int ni = Lyrics.index(pos);
        Lrc l = Lyrics.lrc;
        if (ni != idx) {
            idx = ni; animStart = now;
            if (Config.I.floating && l != null && ni >= 0 && ni < l.size()) Floating.spawn(l.s[ni]);
        }
        progress = 0;
        if (l != null && l.size() > 0) {
            long end = l.t[l.size() - 1] + 4000;
            progress = Math.min(1f, Math.max(0f, (pos + Config.I.syncOffsetMs) / (float) end));
        }
    }

    private static float ease(float t) { t = Math.max(0, Math.min(1, t)); return 1 - (1 - t) * (1 - t) * (1 - t); }

    public static void render(DrawContext c, boolean preview) {
        Config cf = Config.I;
        if (!cf.enabled && !preview) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!preview && mc.options.hudHidden) return;
        boolean demo = !SpotifyService.hasTrack && preview;
        sample();

        int rad = cf.mcStyle ? 0 : cf.radius;
        int bw = cf.mcStyle ? Math.max(1, cf.borderWidth) : cf.borderWidth;
        float s = cf.scalePct / 100f;
        int W = cf.width, pad = 8;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();

        // brak utworu: mały pasek ze statusem (widać, czy mod łączy się ze Spotify)
        if (!SpotifyService.hasTrack && !demo) {
            int H = 26;
            int x = Math.max(0, (int) ((sw / s - W) * cf.xPct / 100f)), y = Math.max(0, (int) ((sh / s - H) * cf.yPct / 100f));
            c.getMatrices().push(); c.getMatrices().scale(s, s, 1f);
            if (cf.showBackground) Rounded.box(c, x, y, W, H, rad, cf.bgColor, cf.borderColor, bw);
            Ui.center(c, Ui.fit(SpotifyService.status, W - 16), x + W / 2, y + 9, cf.textColor);
            c.getMatrices().pop();
            lastX = x; lastY = y; lastW = W; lastH = H;
            return;
        }

        String title = demo ? "Przykładowy utwór" : Lyrics.shownTitle;
        String artist = demo ? "Wykonawca" : Lyrics.shownArtist;
        Lrc l = Lyrics.lrc;
        int n = Math.max(1, cf.lines) | 1, mid = n / 2, lineH = 12;
        int count = demo ? DEMO.length : (l == null ? 0 : l.size());
        int cur = demo ? 2 : idx;
        float prog = demo ? 0.4f : progress;
        boolean showText = cf.showLyrics;

        int head = cf.showCover ? 36 : 24;
        int H = pad + head + (cf.showProgress ? 9 : 4) + (showText ? n * lineH : 0) + pad;
        int x = Math.max(0, (int) ((sw / s - W) * cf.xPct / 100f));
        int y = Math.max(0, (int) ((sh / s - H) * cf.yPct / 100f));
        lastX = x; lastY = y; lastW = W; lastH = H;

        c.getMatrices().push();
        c.getMatrices().scale(s, s, 1f);
        if (cf.showBackground) Rounded.box(c, x, y, W, H, rad, cf.bgColor, cf.borderColor, bw);

        int tx = x + pad;
        if (cf.showCover) {
            int cs = 36;
            if (Cover.id != null && !demo) {
                c.drawTexture(RenderLayer::getGuiTextured, Cover.id, x + pad, y + pad, 0f, 0f, cs, cs, Cover.SIZE, Cover.SIZE, Cover.SIZE, Cover.SIZE);
            } else {
                Rounded.fill(c, x + pad, y + pad, cs, cs, Math.max(0, rad / 2 + 1 - (cf.mcStyle ? 1 : 0)), cf.coverBgColor);
            }
            tx = x + pad + cs + 8;
        }
        int tw = x + W - pad - tx;
        Ui.draw(c, Ui.fit(title, tw), tx, y + pad + (cf.showCover ? 6 : 0), cf.titleColor);
        Ui.draw(c, Ui.fit(artist, tw), tx, y + pad + (cf.showCover ? 18 : 12), cf.textColor);

        int ly = y + pad + head + 4;
        if (cf.showProgress) {
            Rounded.fill(c, x + pad, ly, W - pad * 2, 3, cf.mcStyle ? 0 : 1, Rounded.alpha(cf.textColor, 0.3f));
            Rounded.fill(c, x + pad, ly, Math.max(0, Math.round((W - pad * 2) * prog)), 3, cf.mcStyle ? 0 : 1, cf.accentColor);
            ly += 5;
        }
        if (showText) {
            if (count == 0) {
                String st = Lyrics.status;
                if (!st.isEmpty()) Ui.center(c, Ui.fit(st, W - pad * 2), x + W / 2, ly + mid * lineH, cf.textColor);
            } else {
                long now = System.currentTimeMillis();
                float e = cf.animations ? ease((now - animStart) / (float) Math.max(50, cf.animMs)) : 1f;
                float off = (1 - e) * lineH;
                int top = ly, bottom = ly + n * lineH;
                c.enableScissor(x + 2, top, x + W - 2, bottom);
                for (int i = -1; i < n; i++) {
                    int li = cur + i - mid;
                    if (li < 0 || li >= count) continue;
                    String line = Ui.fit(demo ? DEMO[li] : l.s[li], W - pad * 2);
                    int dist = Math.abs(i - mid);
                    int dim = Rounded.alpha(cf.textColor, Math.max(0.25f, 1f - 0.22f * dist));
                    int col;
                    if (i == mid) col = Rounded.lerp(dim, cf.activeColor, e);
                    else if (i == mid - 1) col = Rounded.lerp(cf.activeColor, dim, e);
                    else col = dim;
                    int lw = Ui.w(line), lx = x + W / 2 - lw / 2, yy = ly + i * lineH + Math.round(off);
                    if (i == mid && cf.karaoke) {
                        Ui.draw(c, line, lx, yy, Rounded.lerp(dim, cf.textColor | 0xFF000000, 0.35f));
                        float frac = demo ? ((now / 40) % 100) / 100f : karaokeFrac(l, li);
                        int cw = Math.round(lw * frac);
                        if (cw > 0) { c.enableScissor(lx, yy - 2, lx + cw, yy + 11); Ui.draw(c, line, lx, yy, cf.activeColor); c.disableScissor(); }
                    } else Ui.draw(c, line, lx, yy, col);
                }
                c.disableScissor();
            }
        }
        c.getMatrices().pop();
    }

    private static float karaokeFrac(Lrc l, int li) {
        long pos = SpotifyService.positionMs() + Config.I.syncOffsetMs;
        long start = l.t[li], end = li + 1 < l.size() ? l.t[li + 1] : start + 4000;
        long span = Math.max(300, Math.min(end - start, 8000));
        return Math.max(0f, Math.min(1f, (pos - start) / (span * 0.85f)));
    }
}
