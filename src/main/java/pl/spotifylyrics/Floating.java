package pl.spotifylyrics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Pływające, znikające napisy (kolejne linie tekstu) w losowych miejscach ekranu. */
public final class Floating {
    private Floating() {}
    private record Item(String text, int x, int y, float scale, long born) {}
    private static final List<Item> items = new ArrayList<>();

    public static void spawn(String text) {
        if (text == null || text.isBlank() || text.equals("♪")) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        float sc = 0.9f + r.nextFloat() * 0.6f;
        int w = Math.round((Ui.w(text) + 16) * sc), h = Math.round(20 * sc);
        if (w > sw - 20) return;
        for (int attempt = 0; attempt < 14; attempt++) {
            int x = 10 + r.nextInt(Math.max(1, sw - w - 20)), y = 10 + r.nextInt(Math.max(1, sh - h - 20));
            boolean overlap = false;
            for (Item it : items) {
                int iw = Math.round((Ui.w(it.text) + 16) * it.scale), ih = Math.round(20 * it.scale);
                if (x < it.x + iw + 6 && x + w + 6 > it.x && y < it.y + ih + 6 && y + h + 6 > it.y) { overlap = true; break; }
            }
            if (!overlap) { items.add(new Item(text, x, y, sc, System.currentTimeMillis())); break; }
        }
        while (items.size() > 8) items.remove(0);
    }

    public static void clear() { items.clear(); }

    public static void render(DrawContext c) {
        Config cf = Config.I;
        if (!cf.floating || items.isEmpty()) return;
        long now = System.currentTimeMillis();
        float life = Math.max(1, cf.floatingSeconds);
        int rad = cf.mcStyle ? 0 : cf.radius;
        for (Iterator<Item> it = items.iterator(); it.hasNext(); ) {
            Item i = it.next();
            float age = (now - i.born) / 1000f;
            if (age > life) { it.remove(); continue; }
            float a = Math.min(1f, age / 0.35f) * Math.min(1f, (life - age) / 0.6f);
            int w = Ui.w(i.text) + 16;
            c.getMatrices().push();
            c.getMatrices().translate(i.x, i.y - age * 6f, 0f);
            c.getMatrices().scale(i.scale, i.scale, 1f);
            Rounded.box(c, 0, 0, w, 20, rad, Rounded.alpha(cf.bgColor, a), Rounded.alpha(cf.borderColor, a), cf.borderWidth);
            Ui.draw(c, i.text, 8, 6, Rounded.alpha(cf.activeColor, a));
            c.getMatrices().pop();
        }
    }
}
