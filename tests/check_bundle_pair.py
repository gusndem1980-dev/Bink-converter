#!/usr/bin/env python3
"""Compare native M2.4.1 compact syntax against the legacy pass, video-only."""
import csv
import sys
from itertools import zip_longest
from pathlib import Path
from check_profile import check


def rows(path):
    with open(path, newline="") as f:
        yield from csv.DictReader(line for line in f if line.strip() and not line.startswith("#"))


def compare(base_csv, base_bik, compact_csv, compact_bik):
    check(base_csv, base_bik)
    check(compact_csv, compact_bik)
    unchanged = {"frame", "keyframe", "width", "height", "fps_num", "fps_den",
                 "target_kbps", "rate_q", "max_quant", "max_error", "max_mse", "plane",
                 "color_bits", "pattern_bits", "intra_dc_bits", "inter_dc_bits",
                 "run_bits", "intra_payload_bits", "inter_payload_bits", "run_flag_bits"}
    unchanged.update(f"block_{i}" for i in range(10))
    unchanged.update(f"{kind}_q{i}" for kind in ("intra", "inter") for i in range(16))
    before = after = 0
    for a, b in zip_longest(rows(base_csv), rows(compact_csv)):
        assert a is not None and b is not None
        assert all(a[k] == b[k] for k in unchanged), (a["frame"], a["plane"])
        assert int(b["legacy_frame_bytes"]) == int(a["frame_bytes"])
        assert int(b["legacy_plane_bytes"]) == int(a["plane_bytes"])
        assert int(a["legacy_plane_bytes"]) == int(a["plane_bytes"])
        assert int(b["plane_bytes"]) <= int(a["plane_bytes"])
        assert all(0 <= int(b[k]) < 16 for k in ("type_tree", "x_tree", "y_tree"))
        before += int(a["plane_bytes"])
        after += int(b["plane_bytes"])
    assert before - after == Path(base_bik).stat().st_size - Path(compact_bik).stat().st_size
    print(f"PASS: legacy feedback and block/quant decisions exact, plane bytes saved={before-after}")


if __name__ == "__main__":
    if len(sys.argv) != 5:
        raise SystemExit("usage: check_bundle_pair.py legacy.csv legacy.bik compact.csv compact.bik")
    compare(*sys.argv[1:])
