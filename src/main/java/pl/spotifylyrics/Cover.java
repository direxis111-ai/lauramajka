package pl.spotifylyrics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.concurrent.CompletableFuture;

public final class Cover {
    private Cover() {}
    public static final int SIZE = 128;
    public static volatile Identifier id;
    private static int counter;

    public static void clear() { MinecraftClient.getInstance().execute(Cover::release); }

    private static void release() {
        if (id != null) { MinecraftClient.getInstance().getTextureManager().destroyTexture(id); id = null; }
    }

    public static void load(String url, int gen) {
        CompletableFuture.runAsync(() -> {
            try {
                BufferedImage src = ImageIO.read(new ByteArrayInputStream(Http.bytes(url)));
                if (src == null) return;
                BufferedImage scaled = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = scaled.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.drawImage(src, 0, 0, SIZE, SIZE, null); g.dispose();
                BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);  // zaokrąglone rogi
                g = out.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setPaint(new TexturePaint(scaled, new Rectangle(0, 0, SIZE, SIZE)));
                g.fill(new RoundRectangle2D.Float(0, 0, SIZE, SIZE, SIZE * 0.24f, SIZE * 0.24f));
                g.dispose();
                MinecraftClient mc = MinecraftClient.getInstance();
                mc.execute(() -> {
                    if (gen != SpotifyService.generation) return;
                    NativeImage ni = new NativeImage(SIZE, SIZE, false);
                    for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) ni.setColorArgb(x, y, out.getRGB(x, y));
                    release();
                    Identifier nid = Identifier.of("spotifylyrics", "cover/" + (counter++));
                    mc.getTextureManager().registerTexture(nid, new NativeImageBackedTexture(ni));
                    id = nid;
                });
            } catch (Exception ignored) {}
        });
    }
}
