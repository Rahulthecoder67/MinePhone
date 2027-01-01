package dev.minephone.client.camera;

import com.mojang.blaze3d.platform.NativeImage;
import dev.minephone.client.gui.PngEncoder;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.ByteArrayInputStream;
import java.util.function.Consumer;

/**
 * Captures the real Minecraft world framebuffer for the in-game camera (26.3 Screenshot API).
 * The phone camera viewfinder is a transparent cutout so the world shows live, and photos are
 * cropped from the screenshots' centered viewfinder region.
 */
public final class LiveCamera {
    public static boolean active = false;
    private static int tickCounter = 0;
    private static boolean busy = false;
    private static long lastShotAt = 0L;

    private LiveCamera() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!active || busy || client.level == null || client.player == null) return;
            long now = System.currentTimeMillis();
            if (now - lastShotAt < 250L) return;
            lastShotAt = now;
            captureRaw(NativeImage::close);
        });
    }

    /** Take a screenshot of the current framebuffer and hand over the NativeImage on the render thread. */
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

    /**
     * Capture and crop the screenshot to a centered region representing the camera viewfinder,
     * scaled down to maxSide, encoded as PNG bytes.
     */
    public static void captureViewfinder(int maxSide, Consumer<byte[]> callback) {
        captureRaw(img -> {
            try {
                int w = img.getWidth(), h = img.getHeight();
                int cropW = (int) (w * 0.72f);
                int cropH = (int) Math.min(h * 0.9f, cropW);
                int x0 = (w - cropW) / 2;
                int y0 = (h - cropH) / 2;
                NativeImage crop = new NativeImage(cropW, cropH, false);
                for (int y = 0; y < cropH; y++) {
                    for (int x = 0; x < cropW; x++) {
                        crop.setPixel(x, y, img.getPixel(x0 + x, y0 + y));
                    }
                }
                NativeImage small = PngEncoder.downscale(crop, maxSide);
                byte[] png = PngEncoder.encode(small);
                if (small != crop) small.close();
                crop.close();
                img.close();
                if (png != null) callback.accept(png);
            } catch (Throwable t) {
                try { img.close(); } catch (Throwable ignored) {}
            }
        });
    }
}
