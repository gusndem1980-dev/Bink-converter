#!/usr/bin/env python3
"""Verify three encoder profiles from test_intra_modes, including pruning isolation."""
import csv
from pathlib import Path
import sys
from check_profile import check

root = Path(sys.argv[1])
for mode in ("legacy", "combined", "exact", "legacy-reset", "combined-reset", "exact-reset", "exact-quality", "legacy-quality"):
    profile, stream = root / f"{mode}.csv", root / f"{mode}.bik"
    check(profile, stream)
    with profile.open() as handle:
        rows = list(csv.DictReader(line for line in handle if line.strip() and not line.startswith("#")))
    intra_blocks = sum(int(r["block_5"]) for r in rows)
    pruned = sum(int(r["intra_pruned_blocks"]) for r in rows)
    removed = sum(int(r["intra_removed_ac"]) for r in rows)
    saved = sum(int(r["intra_saved_bit_count"]) for r in rows)
    assert intra_blocks > 0, mode
    if mode.startswith("combined"):
        assert pruned > 0 and removed >= pruned and saved >= 3 * pruned, mode
    else:
        assert (pruned, removed, saved) == (0, 0, 0), mode
    print(f"{mode}: {stream.stat().st_size} bytes, {intra_blocks} intra blocks, {pruned} pruned blocks")
print("PASS: pruning is restricted to the combined mode")
