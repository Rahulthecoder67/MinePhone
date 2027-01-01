package dev.minephone.client.camera;

import com.mojang.blaze3d.platform.NativeImage;
import dev.minephone.client.gui.PngEncoder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.util.function.Consumer;

/**
 * Camera support for the in-game phone camera:
 * - zoom (applied to the player's FOV by AbstractClientPlayerMixin while the camera app is open)
 * - exact viewfinder rectangle (set by PhoneScreen) so captures match what you see
 * - screenshot capture of the real Minecraft framebuffer
 */
public final class LiveCamera {
    public static volatile boolean active = false;
    private static final float[] ZOOM_STEPS = {1.0f, 1.5f, 2.0f, 3.0f, 4.0f};
    private static volatile int zoomStep = 0;
    private static volatile double rectX = -1.0, rectY = -1.0, rectW = 0.0, rectH = 0.0;
    private static boolean busy = false;

    private LiveCamera() {
    }

    public static void register() {
    }

    /** Stores the viewfinder rectangle as fractions (0..1) of the window GUI size. */
    public static void setViewfinder(double xFrac, double yFrac, double wFrac, double hFrac) {
        rectX = xFrac;
        rectY = yFrac;
        rectW = wFrac;
        rectH = hFrac;
    }

    public static float getZoom() {
        return ZOOM_STEPS[zoomStep];
    }

    public static int getZoomPercent() {
        return Math.round(ZOOM_STEPS[zoomStep] * 100f);
    }

    public static void zoomIn() {
        if (zoomStep < ZOOM_STEPS.length - 1) zoomStep++;
    }

    public static void zoomOut() {
        if (zoomStep > 0) zoomStep--;
    }

    public static void resetZoom() {
        zoomStep = 0;
    }

    /** FOV multiplier: < 1 zooms in. 1.0 when the camera app is closed. */
    public static float fovModifier() {
        return active ? 1.0f / ZOOM_STEPS[zoomStep] : 1.0f;
    }

    /** Take a screenshot of the current framebuffer and hand over the NativeImage. */
    public static void captureRaw(Consumer<NativeImage> callback) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || busy) return;
        busy = true;
        try {
            Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), img -> {
                busy = false;
                try {
                    callback.accept(img);
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable t) {
            busy = false;
        }
    }

    /** Captures the viewfinder region of the framebuffer, scaled down to maxSide, as PNG bytes. */
    public static void captureViewfinder(int maxSide, Consumer<byte[]> callback) {
        captureRaw(img -> {
            try {
                int w = img.getWidth(), h = img.getHeight();
                int cx, cy, cw, ch;
                if (rectX >= 0.0 && rectW > 0.0 && rectH > 0.0) {
                    cx = (int) Math.round(rectX * w);
                    cy = (int) Math.round(rectY * h);
                    cw = (int) Math.round(rectW * w);
                    ch = (int) Math.round(rectH * h);
                } else {
                    cw = (int) (w * 0.72f);
                    ch = Math.min(h, cw);
                    cx = (w - cw) / 2;
                    cy = (h - ch) / 2;
                }
                if (cx < 0) cx = 0;
                if (cy < 0) cy = 0;
                if (cx + cw > w) cw = w - cx;
                if (cy + ch > h) ch = h - cy;
                if (cw < 1 || ch < 1) {
                    cx = 0;
                    cy = 0;
                    cw = w;
                    ch = h;
                }
                NativeImage crop = new NativeImage(cw, ch, false);
                for (int y = 0; y < ch; y++) {
                    for (int x = 0; x < cw; x++) {
                        crop.setPixel(x, y, img.getPixel(cx + x, cy + y));
                    }
                }
                NativeImage small = PngEncoder.downscale(crop, maxSide);
                byte[] png = PngEncoder.encode(small);
                if (small != crop) small.close();
                crop.close();
                img.close();
                if (png != null) callback.accept(png);
            } catch (Throwable t) {
                try {
                    img.close();
                } catch (Throwable ignored) {
                }
            }
        });
    }
}
