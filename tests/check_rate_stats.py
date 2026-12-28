#!/usr/bin/env python3
"""Cross-check native rate diagnostics log against selected CSV rows."""
import csv
import re
import sys
from pathlib import Path

def check(profile, log):
    rows = list(csv.DictReader(x for x in Path(profile).read_text().splitlines()
                               if x and not x.startswith("#")))
    frames = {}
    for row in rows:
        i = int(row["frame"])
        values = int(row["rate_q"]), int(row["frame_bytes"])
        if i in frames:
            assert frames[i] == values
        frames[i] = values
    assert sorted(frames) == list(range(len(frames)))
    assert len(rows) == 3 * len(frames)
    count = len(frames)
    assert count and all(0 <= q <= 99 for q, _ in frames.values())
    payload = sum(b for _, b in frames.values())
    floor = [b for q, b in frames.values() if q == 0]
    ceil = [b for q, b in frames.values() if q == 99]
    flags = ((1 if len(floor)*10 >= count*9 and sum(floor)*10 >= payload*9 else 0)
             | (2 if len(ceil)*10 >= count*9 and sum(ceil)*10 >= payload*9 else 0))
    match = re.search(r"rate_flags=(\d+) floor_frames=(\d+)/(\d+) ceiling_frames=(\d+)/(\d+) "
                      r"payload_bytes=(\d+) floor_bytes=(\d+) ceiling_bytes=(\d+) actual_feedback=([01])",
                      Path(log).read_text())
    assert match, "Missing rate statistics"
    got = list(map(int, match.groups()))
    assert got[:8] == [flags,len(floor),count,len(ceil),count,payload,sum(floor),sum(ceil)]
    qrange = re.search(r"quality_range=(\d+)\.\.(\d+)", Path(log).read_text())
    assert qrange and list(map(int,qrange.groups())) == [
        min(q for q,_ in frames.values()), max(q for q,_ in frames.values())]
    print(f"PASS: {count} frames, flags={flags}, q0={len(floor)}, q99={len(ceil)}, feedback={got[8]}")

if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("usage: check_rate_stats.py profile.csv encoder.log")
    check(*sys.argv[1:])
