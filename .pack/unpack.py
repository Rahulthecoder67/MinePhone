#!/usr/bin/env python3
"""Unpacks the compressed MinePhone source pack in .pack/data/part_*.txt into the repository root."""
import base64
import glob
import hashlib
import os
import sys

RAW_SHA256 = "4059dbe5cc7453e29678da2d3529f602dd7a880969f4e3515a67c7dac0e68e08"

def lz4_decode(src):
    out = bytearray()
    i = 0
    n = len(src)
    while i < n:
        token = src[i]
        i += 1
        lit = token >> 4
        if lit == 15:
            while True:
                b = src[i]
                i += 1
                lit += b
                if b != 255:
                    break
        out += src[i:i + lit]
        i += lit
        if i >= n:
            break
        off = src[i] | (src[i + 1] << 8)
        i += 2
        mlen = (token & 15) + 4
        if (token & 15) == 15:
            while True:
                b = src[i]
                i += 1
                mlen += b
                if b != 255:
                    break
        start = len(out) - off
        for k in range(mlen):
            out.append(out[start + k])
    return bytes(out)

def main():
    root = sys.argv[1] if len(sys.argv) > 1 else '.'
    parts = sorted(glob.glob(os.path.join(root, '.pack', 'data', 'part_*.txt')))
    if not parts:
        print('no pack parts found')
        return 1
    b64 = ''.join(open(p, 'r', encoding='utf-8').read().strip() for p in parts)
    raw = base64.b64decode(b64)
    got = hashlib.sha256(raw).hexdigest()
    print('raw sha256', got)
    if RAW_SHA256 and got != RAW_SHA256:
        print('PACK CHECKSUM MISMATCH - pack is incomplete or corrupted')
        return 1
    blob = lz4_decode(raw)
    sep = blob.find(b'\n\n')
    header = blob[:sep].decode('utf-8').split('\n')
    body = blob[sep + 2:]
    pos = 0
    count = 0
    for line in header:
        if not line:
            continue
        ln, rel, size = line.split(':', 2)
        size = int(size)
        data = body[pos:pos + size]
        pos += size
        dest = os.path.join(root, rel)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        with open(dest, 'wb') as f:
            f.write(data)
        count += 1
    print('unpacked', count, 'files,', pos, 'bytes')
    return 0

if __name__ == '__main__':
    sys.exit(main())
