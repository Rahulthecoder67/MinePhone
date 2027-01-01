package dev.minephone.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/** Decodes raw PNG/JPEG bytes into registered dynamic GL textures (26.3 NativeImage + DynamicTexture). */
public final class ImageCache {
    private static final Map<String, Identifier> IDS = new HashMap<>();
    private static final Map<String, int[]> SIZES = new HashMap<>();
    private static int seq = 0;

    private ImageCache() {
    }

    public static Identifier get(String key, byte[] bytes) {
        if (key == null) key = "k" + (seq++);
        Identifier id = IDS.get(key);
        if (id != null) return id;
        if (bytes == null || bytes.length == 0) return null;
        try {
            BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(bytes));
            if (buffered == null) return null;
            int w = buffered.getWidth(), h = buffered.getHeight();
            NativeImage img = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    img.setPixel(x, y, buffered.getRGB(x, y));
                }
            }
            Identifier rid = Identifier.fromNamespaceAndPath("minephone", "dyn/" + (seq++) + "_" + key.replaceAll("[^A-Za-z0-9_]", ""));
            Minecraft.getInstance().getTextureManager().register(rid, new DynamicTexture(rid::toString, img));
            IDS.put(key, rid);
            SIZES.put(key, new int[]{w, h});
            return rid;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Returns the registered texture for a key, or null if it is not loaded. */
    public static Identifier id(String key) {
        return IDS.get(key);
    }

    public static void putDirect(String key, Identifier id, int w, int h) {
        IDS.put(key, id);
        SIZES.put(key, new int[]{w, h});
    }

    public static int width(String key) {
        int[] s = SIZES.get(key);
        return s == null ? 0 : s[0];
    }

    public static int height(String key) {
        int[] s = SIZES.get(key);
        return s == null ? 0 : s[1];
    }

    public static boolean has(String key) {
        return IDS.containsKey(key);
    }

    public static void clear() {
        IDS.clear();
        SIZES.clear();
    }

    public static boolean drawFit(GuiGraphicsExtractor ctx, String key, int x, int y, int w, int h) {
        Identifier id = IDS.get(key);
        if (id == null) return false;
        int iw = width(key), ih = height(key);
        if (iw <= 0 || ih <= 0) return false;
        float scale = Math.min((float) w / iw, (float) h / ih);
        int dw = Math.max(1, (int) (iw * scale));
        int dh = Math.max(1, (int) (ih * scale));
        int dx = x + (w - dw) / 2;
        int dy = y + (h - dh) / 2;
        ctx.blit(RenderPipelines.GUI_TEXTURED, id, dx, dy, 0.0F, 0.0F, dw, dh, iw, ih);
        return true;
    }

    public static void drawFill(GuiGraphicsExtractor ctx, String key, int x, int y, int w, int h) {
        Identifier id = IDS.get(key);
        if (id == null) return;
        int iw = Math.max(1, width(key)), ih = Math.max(1, height(key));
        ctx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, w, h, iw, ih);
    }
}
