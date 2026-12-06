package pl.spotifylyrics;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/** Napisy tekstu piosenki krążące dookoła gracza, renderowane w świecie gry. */
public final class WorldText {
    private WorldText() {}

    public static void init() { WorldRenderEvents.AFTER_TRANSLUCENT.register(WorldText::render); }

    private static void render(WorldRenderContext ctx) {
        Config cf = Config.I;
        if (!cf.enabled || !cf.world || !cf.showLyrics || !SpotifyService.hasTrack) return;
        Lrc l = Lyrics.lrc;
        MatrixStack m = ctx.matrixStack();
        VertexConsumerProvider vc = ctx.consumers();
        if (l == null || l.size() == 0 || m == null || vc == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        Camera cam = ctx.camera();
        int cur = Hud.currentIdx();
        int n = Math.max(2, cf.worldLines);
        double base = (System.currentTimeMillis() / 1000.0 * cf.worldSpin) % 360.0;
        float sc = 0.025f * cf.worldScalePct / 100f;
        for (int k = 0; k < n; k++) {
            int li = cur + k;
            if (li < 0 || li >= l.size()) continue;
            double a = Math.toRadians(base + k * 360.0 / n);
            double dx = cf.worldRadius * Math.sin(a), dz = cf.worldRadius * Math.cos(a), dy = cf.worldHeight / 10.0;
            Text t = Ui.t(l.s[li]);
            int col = k == 0 ? cf.activeColor : Rounded.alpha(cf.textColor, 0.85f);
            m.push();
            m.translate(dx, dy, dz);
            m.multiply(cam.getRotation());
            m.scale(-sc, -sc, sc);
            tr.draw(t, -tr.getWidth(t) / 2f, 0f, col, false,
                m.peek().getPositionMatrix(), vc, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
            m.pop();
        }
        if (vc instanceof VertexConsumerProvider.Immediate im) im.draw();
    }
}
