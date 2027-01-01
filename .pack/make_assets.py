#!/usr/bin/env python3
"""Generates MinePhone textures (phone item, spawn eggs, mod icon) into src/main/resources.

Runs with the Python standard library on CI before Gradle builds, so the PNGs end up in the jar.
"""
import os
import struct
import sys
import zlib


def png(w, h, pix):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = pix(x, y)
            raw.extend((r, g, b, a))

    def chunk(t, d):
        return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)

    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(bytes(raw), 9))
            + chunk(b'IEND', b''))


T = (0, 0, 0, 0)
APPS = [(255, 112, 67), (171, 71, 188), (38, 166, 154),
        (30, 136, 229), (67, 160, 71), (216, 27, 96),
        (229, 57, 53), (251, 140, 0), (142, 36, 170)]


def phone_pixel(x, y):
    """32x32 pixel-art smartphone."""
    if x < 9 or x > 22 or y < 2 or y > 29:
        return T
    if (x, y) in ((9, 2), (22, 2), (9, 29), (22, 29)):
        return T
    if 10 <= x <= 21 and 3 <= y <= 28 and (x, y) not in ((10, 3), (21, 3), (10, 28), (21, 28)):
        # screen
        if 11 <= x <= 20 and 5 <= y <= 24:
            if y == 5 or y == 24:
                return (5, 8, 12, 255)
            for ci, x0 in enumerate((12, 15, 18)):
                for ri, y0 in enumerate((8, 11, 14)):
                    if x0 <= x <= x0 + 1 and y0 <= y <= y0 + 1:
                        c = APPS[ri * 3 + ci]
                        return (c[0], c[1], c[2], 255)
            if y == 22:
                return (30, 41, 59, 255)
            if y == 21:
                if x in (13, 15, 17, 19):
                    return (203, 213, 225, 255)
                return (30, 41, 59, 255)
            t = (y - 6) / 17.0
            return (int(14 + 20 * t), int(116 + 95 * t), int(144 + 94 * t), 255)
        if y == 3 and 14 <= x <= 17:
            return (71, 85, 105, 255)
        if y in (25, 26) and x in (15, 16):
            return (100, 116, 139, 255)
        return (15, 23, 42, 255)
    return (30, 41, 59, 255)


def make_icon(size=128):
    scale = 3
    off = (size - 32 * scale) // 2

    def pix(x, y):
        sx = (x - off) // scale
        sy = (y - off) // scale
        if 0 <= sx < 32 and 0 <= sy < 32:
            p = phone_pixel(sx, sy)
            if p[3] == 255:
                return p
        dx = x - size / 2.0
        dy = y - size / 2.0
        d = min(1.0, ((dx * dx + dy * dy) ** 0.5) / (size * 0.62))
        return (int(18 - 12 * d), int(52 - 42 * d), int(92 - 76 * d), 255)

    return png(size, size, pix)


EGG_ROWS = {1: (6, 9), 2: (5, 10), 3: (5, 10), 4: (4, 11), 5: (4, 11), 6: (4, 11), 7: (3, 12),
            8: (3, 12), 9: (3, 12), 10: (3, 12), 11: (3, 12), 12: (4, 11), 13: (4, 11), 14: (5, 10)}


def inside_egg(x, y):
    if y not in EGG_ROWS:
        return False
    a, b = EGG_ROWS[y]
    return a <= x <= b


def egg_pixel(base, spot):
    def pix(x, y):
        if not inside_egg(x, y):
            return T
        edge = not (inside_egg(x - 1, y) and inside_egg(x + 1, y)
                    and inside_egg(x, y - 1) and inside_egg(x, y + 1))
        if edge:
            return (int(base[0] * 0.55), int(base[1] * 0.55), int(base[2] * 0.55), 255)
        if ((x * 7 + y * 11) % 13) in (0, 1):
            return (spot[0], spot[1], spot[2], 255)
        if x + y < 10:
            return (min(255, base[0] + 34), min(255, base[1] + 34), min(255, base[2] + 34), 255)
        return (base[0], base[1], base[2], 255)

    return pix


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(data)
    print('wrote', path, len(data), 'bytes')


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else '.'
    assets = os.path.join(root, 'src', 'main', 'resources', 'assets', 'minephone')
    write(os.path.join(assets, 'textures', 'item', 'phone.png'), png(32, 32, phone_pixel))
    write(os.path.join(assets, 'icon.png'), make_icon(128))
    eggs = {
        'egg_miner': ((84, 110, 122), (245, 197, 66)),
        'egg_builder': ((161, 136, 127), (255, 213, 79)),
        'egg_farmer': ((111, 168, 75), (255, 224, 130)),
        'egg_blacksmith': ((55, 71, 79), (255, 112, 67)),
    }
    for name, (base, spot) in eggs.items():
        write(os.path.join(assets, 'textures', 'item', name + '.png'), png(16, 16, egg_pixel(base, spot)))
    return 0


if __name__ == '__main__':
    sys.exit(main())
