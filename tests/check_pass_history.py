#!/usr/bin/env python3
"""Validate M2.4.3r per-pass footer and selected frame rows (no BIK needed)."""
import csv
import math
import sys
from pathlib import Path

def check(path):
    lines = Path(path).read_text().splitlines()
    rows = list(csv.DictReader(x for x in lines if x and not x.startswith("#")))
    foot = {}
    for line in lines:
        if line.startswith("# "):
            key, value = line[2:].split("=", 1)
            assert key not in foot, key
            foot[key] = value
    if "intra_exact_only" in foot:
        assert foot["intra_exact_only"] in ("true", "false")
        assert foot["intra_refine"] in ("true", "false")
        assert not (foot["intra_exact_only"] == "true" and foot["intra_refine"] == "true")
        if foot["intra_refine"] != "true":
            assert all(int(r[k]) == 0 for r in rows for k in ("intra_pruned_blocks", "intra_removed_ac", "intra_saved_bit_count"))
    num = lambda k: int(foot[k])
    attempts, limit, selected = (num(k) for k in ("attempted_passes", "max_passes", "selected_pass"))
    mode = num("encoding_mode")
    controlled = mode in (1, 2)
    single = foot["single_pass_mode"] == "true"
    assert limit == (2 if controlled and not single else 1)
    assert 1 <= selected <= attempts <= limit
    errors = {}
    for p in range(1, attempts+1):
        pre = f"pass_{p}_"
        n = lambda k: int(foot[pre+k])
        v = lambda k: foot[pre+k]
        assert (v("selected")=="true") == (p==selected)
        assert n("elapsed_ms") >= 0
        assert n("requested_video_kbps") >= 1 if controlled else n("requested_video_kbps") == 0
        if p < attempts:
            assert v("decision") == "retry"
            assert n("next_video_kbps") == num(f"pass_{p+1}_requested_video_kbps")
        else:
            assert v("decision") == foot["retry_stop_reason"] and v("decision") != "retry"
        if v("status") == "failed":
            assert p == 2 and p != selected and v("decision") == "retry_failed"
            assert pre+"video_bytes" not in foot
            continue
        assert v("status") == "completed"
        assert n("output_bytes") - n("video_bytes") == n("mux_overhead_bytes") >= 0
        assert n("native_video_ms") + n("native_audio_mux_ms") <= n("elapsed_ms")
        if p == selected:
            for k in ("video_bytes", "output_bytes", "mux_overhead_bytes"):
                assert n(k) == num(k)
            assert n("native_video_ms") == num("selected_native_video_ms")
            assert n("native_audio_mux_ms") == num("selected_audio_mux_ms")
            assert n("requested_video_kbps") == num("selected_requested_video_kbps")
        if controlled:
            metric = n("video_bytes") if mode == 1 else n("output_bytes")
            assert n("actual_metric_bytes") == metric
            deviation = 100*(metric/float(v("target_metric_bytes"))-1)
            assert math.isclose(deviation,float(v("deviation_pct")),abs_tol=1e-8)
            errors[p] = abs(deviation)
            frames,floor,ceil,payload,fbytes,cbytes = [n(k) for k in ("rate_frames","rate_floor_frames","rate_ceiling_frames","rate_payload_bytes","rate_floor_payload_bytes","rate_ceiling_payload_bytes")]
            assert 0 <= floor+ceil <= frames and 0 <= fbytes+cbytes <= payload
            assert payload+44+4*(frames+1)==n("video_bytes")
            floor_flag = 1 if floor*10>=frames*9 and fbytes*10>=payload*9 else 0
            near_floor_enabled = foot.get("rate_floor_policy", "").startswith("near80_payload85_v1")
            near_floor_flag = 4 if near_floor_enabled and floor_flag == 0 and floor*5>=frames*4 and fbytes*100>=payload*85 else 0
            early_enabled = foot.get("experimental_early_floor83_enabled") == "true"
            early_floor_flag = 8 if early_enabled and floor_flag == 0 and near_floor_flag == 0 and floor*5>=frames*4 and fbytes*100>=payload*83 else 0
            ceiling_flag = 2 if ceil*10>=frames*9 and cbytes*10>=payload*9 else 0
            legacy_flags = floor_flag | ceiling_flag
            current_flags = floor_flag | near_floor_flag | early_floor_flag | ceiling_flag
            if near_floor_enabled or early_enabled:
                assert n("rate_flags") == current_flags
            else:
                # Older profiles predate near-floor and early-stop bits.
                assert n("rate_flags") in (legacy_flags, current_flags)
            if p == selected:
                for k in ("rate_frames","rate_floor_frames","rate_ceiling_frames","rate_payload_bytes","rate_floor_payload_bytes","rate_ceiling_payload_bytes","rate_flags","rate_q_min","rate_q_max"):
                    assert n(k)==num(k)
        else:
            assert pre+"deviation_pct" not in foot
    if controlled:
        assert min(errors,key=errors.get)==selected
        frames={}
        for r in rows:
            i=int(r["frame"]); data=(int(r["rate_q"]),int(r["frame_bytes"]))
            if i in frames: assert frames[i]==data
            frames[i]=data
        assert sorted(frames)==list(range(num("rate_frames")))
        assert len(rows)==3*len(frames)
        assert sum(x[1] for x in frames.values())==num("rate_payload_bytes")
        for q,label in ((0,"floor"),(99,"ceiling")):
            b=[size for rate,size in frames.values() if rate==q]
            assert len(b)==num(f"rate_{label}_frames") and sum(b)==num(f"rate_{label}_payload_bytes")
        assert min(q for q,_ in frames.values())==num("rate_q_min")
        assert max(q for q,_ in frames.values())==num("rate_q_max")
    print(f"PASS: {attempts}/{limit} attempted, selected pass {selected}, policy={foot['retry_stop_reason']}")

if __name__=="__main__":
    if len(sys.argv)!=2: raise SystemExit("usage: check_pass_history.py profile.csv")
    check(sys.argv[1])
