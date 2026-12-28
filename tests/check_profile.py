#!/usr/bin/env python3
"""Validate M2.4.0 native CSV against a video-only BIKi. No dependencies."""
import csv
import struct
import sys
from pathlib import Path

def check(profile, video):
    data = Path(video).read_bytes()
    assert data[:4] == b"BIKi"
    size, count, _, _, w, h, num, den, _, tracks = struct.unpack_from("<10I", data, 4)
    assert size + 8 == len(data) and tracks == 0 and count
    offsets = struct.unpack_from(f"<{count + 1}I", data, 44)
    with open(profile, newline="") as f:
        reader = csv.DictReader(line for line in f if line.strip() and not line.startswith("#"))
        rows = iter(reader)
        for i in range(count):
            planes = {}
            for _ in range(3):
                row = next(rows)
                plane = row["plane"]
                assert plane in "YUV" and plane not in planes
                n = lambda k: int(row[k])
                frame_bytes = (offsets[i+1] & ~1) - (offsets[i] & ~1)
                assert (n("frame"), n("keyframe"), n("width"), n("height"), n("fps_num"), n("fps_den"), n("frame_bytes")) == (i, offsets[i]&1, w, h, num, den, frame_bytes)
                assert sum(int(row[k]) for k in row if k.endswith("_bits")) == n("plane_bytes")*8
                pw, ph = (w,h) if plane=="Y" else (w//2,h//2)
                assert sum(n(f"block_{j}") for j in range(10)) == ((pw+7)//8)*((ph+7)//8)
                assert sum(n(f"intra_q{j}") for j in range(16)) == n("block_5")
                assert sum(n(f"inter_q{j}") for j in range(16)) == n("block_7")
                assert all(n(k)>=0 for k in ("plane_bytes","plane_encode_us","frame_encode_us"))
                if "intra_pruned_blocks" in row:
                    blocks, removed, saved = (n(k) for k in ("intra_pruned_blocks", "intra_removed_ac", "intra_saved_bit_count"))
                    assert 0 <= blocks <= n("block_5")
                    assert blocks <= removed <= 32*blocks
                    assert (saved == 0 if blocks == 0 else saved >= 3*blocks)
                planes[plane] = n("plane_bytes")
            assert sum(planes.values()) + 4 == frame_bytes
        assert next(rows, None) is None
    print(f"PASS: {count} frames, {3*count} plane rows, exact bit totals, block counts, quant histograms, BIK frame index")

if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("usage: check_profile.py profile.csv video-only.bik")
    check(sys.argv[1],sys.argv[2])
