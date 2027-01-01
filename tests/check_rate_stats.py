#!/usr/bin/env python3
"""Cross-check native rate diagnostics log against selected CSV rows and policy metadata."""
import csv
import re
import sys
from pathlib import Path

def footer(path):
    result = {}
    for line in Path(path).read_text().splitlines():
        if line.startswith("# "):
            key, value = line[2:].split("=", 1)
            assert key not in result, key
            result[key] = value
    return result

def check(profile, log):
    meta = footer(profile)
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
    floor_flag = 1 if len(floor)*10 >= count*9 and sum(floor)*10 >= payload*9 else 0
    near_enabled = meta.get("rate_floor_policy", "").startswith("near80_payload85_v1")
    near_flag = 4 if near_enabled and floor_flag == 0 and len(floor)*5 >= count*4 and sum(floor)*100 >= payload*85 else 0
    early_enabled = meta.get("experimental_early_floor83_enabled") == "true"
    early_flag = 8 if early_enabled and floor_flag == 0 and near_flag == 0 and len(floor)*5 >= count*4 and sum(floor)*100 >= payload*83 else 0
    ceiling_flag = 2 if len(ceil)*10 >= count*9 and sum(ceil)*10 >= payload*9 else 0
    flags = floor_flag | near_flag | early_flag | ceiling_flag
    log_text = Path(log).read_text()
    match = re.search(r"rate_flags=(\d+) floor_frames=(\d+)/(\d+) ceiling_frames=(\d+)/(\d+) "
                      r"payload_bytes=(\d+) floor_bytes=(\d+) ceiling_bytes=(\d+) actual_feedback=([01])",
                      log_text)
    assert match, "Missing rate statistics"
    got = list(map(int, match.groups()))
    assert got[:8] == [flags,len(floor),count,len(ceil),count,payload,sum(floor),sum(ceil)]
    qrange = re.search(r"quality_range=(\d+)\.\.(\d+)", log_text)
    assert qrange and list(map(int,qrange.groups())) == [
        min(q for q,_ in frames.values()), max(q for q,_ in frames.values())]
    print(f"PASS: {count} frames, flags={flags}, q0={len(floor)}, q99={len(ceil)}, feedback={got[8]}")

if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("usage: check_rate_stats.py profile.csv encoder.log")
    check(*sys.argv[1:])
