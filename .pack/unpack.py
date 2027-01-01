#!/usr/bin/env python3
"""Unpacks the compressed MinePhone source pack in .pack/part_*.txt into the repository root."""
import base64
import glob
import os
import sys

def lz_decode(raw):
    out = bytearray()
    i = 0
    n = len(raw)
    while i < n:
        tag = raw[i]
        if tag == 0:
            out.append(raw[i + 1])
            i += 2
        else:
            off = (raw[i + 1] << 8) | raw[i + 2]
            ln = raw[i + 3]
            start = len(out) - off
            for k in range(ln):
                out.append(out[start + k])
            i += 4
    return bytes(out)

def main():
    root = sys.argv[1] if len(sys.argv) > 1 else '.'
    parts = sorted(glob.glob(os.path.join(root, '.pack', 'part_*.txt')))
    if not parts:
        print('no pack parts found')
        return 1
    b64 = ''.join(open(p, 'r', encoding='utf-8').read().strip() for p in parts)
    raw = base64.b64decode(b64)
    blob = lz_decode(raw)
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
