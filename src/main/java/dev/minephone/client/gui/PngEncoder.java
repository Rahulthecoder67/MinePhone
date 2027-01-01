package dev.minephone.client.gui;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/** Minimal PNG encoder for captured Minecraft screen frames (no external dependencies). */
public final class PngEncoder {
    private PngEncoder() {
    }

    public static byte[] encode(NativeImage image) {
        try {
            int w = image.getWidth();
            int h = image.getHeight();
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            for (int y = 0; y < h; y++) {
                raw.write(0x00);
                for (int x = 0; x < w; x++) {
                    int c = image.getPixel(x, y); // ARGB
                    raw.write((c >> 16) & 0xFF);  // R
                    raw.write((c >> 8) & 0xFF);   // G
                    raw.write(c & 0xFF);         // B
                    raw.write((c >>> 24) & 0xFF); // A
                }
            }
            ByteArrayOutputStream zb = new ByteArrayOutputStream();
            DeflaterOutputStream def = new DeflaterOutputStream(zb);
            def.write(raw.toByteArray());
            def.close();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(out);
            dos.write(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

            ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
            DataOutputStream d2 = new DataOutputStream(ihdr);
            d2.writeInt(w);
            d2.writeInt(h);
            d2.writeByte(8);
            d2.writeByte(6);
            d2.writeByte(0);
            d2.writeByte(0);
            d2.writeByte(0);
            chunk(dos, "IHDR", ihdr.toByteArray());
            chunk(dos, "IDAT", zb.toByteArray());
            chunk(dos, "IEND", new byte[0]);
            dos.flush();
            return out.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException {
        out.writeInt(data.length);
        byte[] t = type.getBytes("ISO-8859-1");
        out.write(t);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(t);
        crc.update(data);
        out.writeInt((int) crc.getValue());
    }

    /** Downscales an image using nearest sampling so the long side is at most maxSide. */
    public static NativeImage downscale(NativeImage src, int maxSide) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxSide && h <= maxSide) return src;
        float scale = Math.min((float) maxSide / w, (float) maxSide / h);
        int nw = Math.max(1, (int) (w * scale));
        int nh = Math.max(1, (int) (h * scale));
        NativeImage dst = new NativeImage(nw, nh, false);
        for (int y = 0; y < nh; y++) {
            int sy = Math.min(h - 1, (int) (y / scale));
            for (int x = 0; x < nw; x++) {
                int sx = Math.min(w - 1, (int) (x / scale));
                dst.setPixel(x, y, src.getPixel(sx, sy));
            }
        }
        return dst;
    }
}
