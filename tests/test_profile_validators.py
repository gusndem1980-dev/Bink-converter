#!/usr/bin/env python3
"""Synthetic regression fixture for profile validators, including experimental flag 8."""
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from check_pass_history import check as check_history
from check_rate_stats import check as check_rate

def main():
    frames = 100
    frame_sizes = [105] * 80 + [80] * 20
    payload = sum(frame_sizes)
    assert payload == 10000
    video_bytes = payload + 44 + 4 * (frames + 1)
    output_bytes = video_bytes + 1000
    target_bytes = 9000.0
    deviation = 100.0 * (video_bytes / target_bytes - 1.0)
    q_values = [0] * 80 + [50] * 20
    rows = ["frame,rate_q,frame_bytes"]
    for i, (q, size) in enumerate(zip(q_values, frame_sizes)):
        for _plane in ("Y", "U", "V"):
            rows.append(f"{i},{q},{size}")
    footer = {
        "encoding_mode": "1",
        "single_pass_mode": "false",
        "attempted_passes": "1",
        "max_passes": "2",
        "selected_pass": "1",
        "retry_stop_reason": "experimental_near_floor",
        "rate_floor_policy": "near80_payload85_v1+early83_optin_v1",
        "experimental_early_floor83_enabled": "true",
        "video_bytes": str(video_bytes),
        "output_bytes": str(output_bytes),
        "mux_overhead_bytes": "1000",
        "native_video_ms": "1000",
        "native_audio_mux_ms": "100",
        "selected_native_video_ms": "1000",
        "selected_audio_mux_ms": "100",
        "selected_requested_video_kbps": "20000",
        "rate_frames": str(frames),
        "rate_floor_frames": "80",
        "rate_ceiling_frames": "0",
        "rate_payload_bytes": str(payload),
        "rate_floor_payload_bytes": "8400",
        "rate_ceiling_payload_bytes": "0",
        "rate_flags": "8",
        "rate_q_min": "0",
        "rate_q_max": "50",
    }
    p = "pass_1_"
    footer.update({
        p+"status": "completed",
        p+"selected": "true",
        p+"requested_video_kbps": "20000",
        p+"elapsed_ms": "1500",
        p+"decision": "experimental_near_floor",
        p+"video_bytes": str(video_bytes),
        p+"output_bytes": str(output_bytes),
        p+"mux_overhead_bytes": "1000",
        p+"native_video_ms": "1000",
        p+"native_audio_mux_ms": "100",
        p+"target_metric_bytes": str(target_bytes),
        p+"actual_metric_bytes": str(video_bytes),
        p+"deviation_pct": repr(deviation),
        p+"desired_video_bytes_after_mux": str(target_bytes),
        p+"rate_frames": str(frames),
        p+"rate_floor_frames": "80",
        p+"rate_ceiling_frames": "0",
        p+"rate_payload_bytes": str(payload),
        p+"rate_floor_payload_bytes": "8400",
        p+"rate_ceiling_payload_bytes": "0",
        p+"rate_flags": "8",
        p+"rate_q_min": "0",
        p+"rate_q_max": "50",
    })
    csv_text = "\n".join(rows) + "\n" + "".join(f"# {k}={v}\n" for k,v in footer.items())
    log_text = (f"rate_flags=8 floor_frames=80/100 ceiling_frames=0/100 "
                f"payload_bytes=10000 floor_bytes=8400 ceiling_bytes=0 actual_feedback=0\n"
                f"target_kbps=20000 actual_kbps=0 deviation_pct=0 quality_range=0..50\n")
    with tempfile.TemporaryDirectory() as d:
        profile = Path(d) / "profile.csv"
        log = Path(d) / "encoder.log"
        profile.write_text(csv_text)
        log.write_text(log_text)
        check_history(str(profile))
        check_rate(str(profile), str(log))
    print("PASS: experimental flag 8 accepted by both profile validators")

if __name__ == "__main__":
    main()
