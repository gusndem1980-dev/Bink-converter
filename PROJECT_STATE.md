# M2.4.6 CURRENT CHECKPOINT — 30 Desember 2026

**CI #70 SUCCESS** on `feat/m2.4.6-rate-floor-detection`; rate diagnostics, conversion/export display, isolated intra-mode tests, Android debug assemble and artifact upload all passed. [Workflow run](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52752804883).

**Handset CSV result:** 1920×1080, 60 fps, 14.9 s, 894 frames; 20,000 kbps target; Exact IDCT-only ON, AC refinement OFF, Bundle ON, Motion OFF, Actual-size Feedback ON, Auto retry, profiling ON, audio present Q100. Near-floor policy triggered on pass 1: 717/894 frames at q0 (80.11%) and 51,668,260/59,519,204 payload bytes (86.81%). Retry stopped as `near_floor_saturated`; one pass. BIK 60,277,868 bytes (60.28 MB decimal), video 59,522,828 bytes, 31,996.1 kbps, +59.79% vs 20 Mbps request; elapsed 162.932 s (2:43). This validates early-stop behavior, **not** bitrate-target achievement. User has not yet reported GTA V playback for this exact output; audio presence in CSV does not prove listening/sync.

**Next gate:** user must test this exact exported BIK in GTA V for visual playback and separately check audio/sync. If pass, test a materially different source to validate the 80%/85% heuristic. Keep feature opt-in; do not merge/release or change defaults yet.


## M2.4.5 — 20 Mbps floor diagnostic (30 Desember 2026)

Latest handset test with Exact IDCT-only ON: Android CI #49 SUCCESS; user reports GTA V in-game normal. CSV confirms target request 20,000 kbps, selected pass 2 requested 10,000 kbps after retry, 1920×1080/60 fps/14.9 s/894 frames. Final BIK 59.014 MB, video 31,280.2 kbps, +56.40%, 5:07 total. Pass 2 reached q0 on all 894 frames (100%) and rate_flags=1. Exact-only was active; AC pruning counters zero. This confirms the tested encoder quantizer floor is still far above 20 Mbps for this source; Exact IDCT-only did not lower it. GTA playback reported normal. Separate stereo listening/A-V sync verification remains unconfirmed. See TEST_RESULTS.md.

**Next engineering gate:** inspect rate-control floor detection and retry policy (avoid spending a second pass at a lower nominal bitrate when pass 1 already indicates most/all frames are at q0); make a clear infeasible-target warning with measured minimum/floor estimate. Do not change quantization bounds, silently lower resolution/FPS, or promote experimental flags. Then test an alternative source with materially different motion/detail before any codec syntax/representation optimization.
# CURRENT CHECKPOINT — 30 Desember 2026

**M2.4.5 Exact IDCT-only handset test:** Android CI #49 SUCCESS; tester reports GTA V playback normal. Uploaded CSV validates Exact IDCT-only ON, AC refinement OFF, zero pruning counters, one pass within target-size tolerance. Output 73.097768 MB (decimal) for 75 MB target (−2.53631%), 175.213 s total. See TEST_RESULTS.md for full metrics and comparison. Dedicated audio listening/stereo/synchronization observations remain unconfirmed; do not infer them solely from `audio_present=true`.

**Next action:** run the controlled 20,000 kbps video-bitrate floor diagnostic using Exact IDCT-only ON and the same Full HD source/settings otherwise. Keep both Exact IDCT-only and combined AC refinement optional; do not change defaults until alternate-source and audio/sync QA.

---

# PROJECT STATE — Bink Converter

**Checkpoint pengembangan:** 28 Desember 2026 (resume setelah handoff 27 Desember)  
**Repository:** [gusndem1980-dev/Bink-converter](https://github.com/gusndem1980-dev/Bink-converter)  
**Branch:** `main` (private pada saat checkpoint; jangan ubah visibilitas tanpa persetujuan pemilik).  
**Status:** development preview, belum final release.

## Tujuan

Membangun converter MP4 → BIK (BIKi/Bink 1) native untuk Android, dengan audio stereo, pengaturan FPS/kualitas/bitrate/estimasi ukuran, hasil yang kompatibel dengan video loading/logo GTA V, dan tanpa memerlukan RAD Video Tools, Python atau FFmpeg di runtime Android. Setelah standalone benar-benar stabil, integrasi sebagai modul GTA5 Tools merupakan rencana lanjutan, bukan fitur yang sudah selesai.

## M2.4.5 — Isolated Exact IDCT candidate gate (preview)

M2.4.5 (28 Desember 2026): opt-in Exact IDCT-only mode isolates the already existing exact integer intra candidate gate from AC pruning. Native `intraExactOnlyMode` resets on every `bink_video_main` invocation; CLI `exact-` (e.g. `actual-exact-bundle-kbps=40000`, `exact-q=50`) uses the exact gate but skips refinement. `refine-` keeps combined exact gate + pruning unchanged; no prefix preserves legacy floating candidate gate. Prefixes mutually exclusive, exact-only requires DCT mode. Android has mutually exclusive optional checkboxes (both default OFF); combined retains former behavior; Exact IDCT-only disabled for Lossless and not applied at Quality 100. Existing result summary/export behavior, audio/mux, JNI, FPS/resolution, quality bounds, rate thresholds, actual feedback default OFF and Auto/Single pass unchanged. Android CSV adds `intra_exact_only` boolean; `intra_refine` remains combined mode only, original frame/plane schema unchanged. Exact-only must have zero pruning counters. No claim of general size/quality/speed gain or lower bitrate floor.

**Host tests:** existing `test_intra_refine` 1.121 accepted exact candidates, 304 bounded refinements PASS; `test_rate_reset` PASS. New `tests/test_intra_modes.cpp` and `tests/check_intra_modes.py` PASS: 6-frame seed-generated 64×48 fixture, all three mode flags and reset/repeat byte-equality, invalid combined prefixes and exact-lossless rejected; 8 profiles structurally valid, exact-only/legacy zero pruning, combined 431 pruned blocks. Updated `check_pass_history.py` compatible with old CSV and rejects conflicting mode footer. New tests run in Android CI before assemble. Local 320×240 45f synthetic testsrc2, actual feedback+bundle at 1.600 kbps: legacy 360.968 bytes/1,147 s/37,125 dB; combined 358.756/0,670 s/37,028 dB, exact-only 360.008/0,583 s/37,058 dB (1.433 pruned blocks combined, 0 exact-only). Both old-modes BIKs byte-identical to M2.4.4 reference executable with same source/options. Full HD synthetic 6f 60fps at 40 Mbps: legacy 537.680 bytes/1,357 s; combined 533.844/0,799 s; exact-only 536.156/0,690 s, 4.420 pruned blocks combined and zero exact-only. All six CSVs/BIKi checks and FFmpeg decoded YUV match native reconstruction exactly. Measurements single-run host, synthetic, not handset timing or general quality proof; no bitrate floor guarantee. Local Android SDK/NDK/Kotlin/Gradle unavailable; CI and handset regression pending.

**Next handset test M2.4.5:** same Full HD benchmark, 60fps, Target file size 75 MB decimal, Motion OFF, Bundle ON, **Intra AC Refinement OFF, Experimental Exact IDCT only ON**, Actual-size Rate Feedback ON, Single pass OFF (Auto), CSV ON, Q100 stereo audio ON. Compare to M2.4.4 combined benchmark: 73,09 MB/−2,54%/199.618 ms/one pass, GTA normal. Check CSV `intra_exact_only=true`, `intra_refine=false`, zero pruning counters; summary visible after export; report visual/audio/sync separately. If acceptable, follow with 20 Mbps floor benchmark and alternate sources; preserve tested combined/legacy modes. 40 Mbps regression, lifecycle, audio/sync and broad QA pending.

## M2.4.4 — Persistent conversion summary (preview)

M2.4.4 preview (28 Desember 2026): UI-only fix. `ConversionDisplay.java` keeps the selected-result summary (size, video kbps, FPS, target/deviation, rate stats, timing, pass history and experiment flags) separate from operation/export status. `MainActivity` shows two labels after the progress bar; export BIK and profile CSV success, cancellation, unavailable source and write failure never overwrite the completed summary. Selecting another MP4 keeps the previous result exportable until a valid new conversion starts (explicit status explains this); cancelling input selection or rejecting invalid settings does not discard the previous result. Starting a conversion clears the summary and deletes the previous temporary output as before; failed/cancelled conversion cannot show stale results. Session-only: no persistence across activity destruction/process death; existing lifecycle/cache scope unchanged. No native C++, JNI, mux, target math, quantization, rate thresholds, resolution/FPS, defaults or Auto/Single pass behavior changed.

**Host verification:** `ConversionDisplayTest.java` PASS (initial/selection, successful result, BIK/CSV export success/cancel/failure/unavailable, invalid target status, new conversion reset, failed/cancelled conversion, profile OFF). Existing `RateDiagnosticsTest.java` PASS. Tested using local Java 21 compiler module with source/target 17; Android SDK/NDK/Kotlin/Gradle not installed locally. CI now runs display tests with JDK 17 before APK build. Android build and device/GTA regression were pending at implementation; benchmark results below.

**Rencana tes awal M2.4.4:** use same Full HD 1920×1080/60 fps benchmark, `Target file size (MB, approximate)` = **75 decimal MB** (75,000,000 bytes), Bundle ON, Intra AC Refinement ON, Actual-size Rate Feedback ON, Motion OFF, Single pass OFF (Auto), CSV ON, audio stereo Q100 ON. Tolerance is ±8% of muxed total (69–81 MB inclusive), not video-only size; output outside tolerance must retain explicit warning and actual size. Export BIK, verify summary remains visible; export profile CSV and verify same summary; cancel a subsequent export chooser and verify summary still visible and buttons usable. Send screenshot after export, CSV, report GTA visuals/audio/sync separately. Start another conversion when convenient to confirm summary clears and new result replaces it. Verify invalid settings/cancelled conversion and failed export during QA. 40 Mbps regression, feasible-target OFF/ON A/B, source/device diversity and further compression research remain pending; don't infer final release readiness.

**Hasil handset M2.4.4 (28 Desember 2026):** [Android CI #45](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52286067831) SUCCESS; user reports `In game normal` and supplied exported compression-profile CSV. Benchmark 1920×1080, 894 frames/14,9 s, 60fps, size mode target 75 decimal MB, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, Single pass OFF (Auto), audio present Q100 stereo configuration. Muxed total **73.092.412 bytes (73,09 MB), −2,54345%**, video-only 72.337.372 bytes (38.838,857 kbps), mux overhead 755.040 bytes. Requested video 38.857 kbps; target metric is total 75.000.000 bytes, measured actual 73.092.412 bytes. Selected pass 1 of 2 allowed, exactly one attempted, `within_tolerance`, total elapsed 199.618 ms (3:19), native video 186.804 ms, video decode 10.791 ms, audio decode 1.082 ms, audio/mux 296 ms. q0–92; floor 382/894 frames (42,73%), payload 34.915.016/72.333.748 bytes (48,27%); no q99 frames, flags 0. `tests/check_pass_history.py` PASS; 2.682 rows, 15 keyframes, exact frame/plane/bit sums, block counts, intra/inter q histograms, q0 payload and refinement-counter consistency. 941.731 refined blocks, 2.350.848 removed AC, estimated local payload savings 7.213.887 bits (not whole-file savings). Size target and single-attempt Auto policy PASS on this source. No independent BIK decode/source hash or separate audio/stereo/sync observation. CSV export proven by supplied file; BIK playback reported, but post-export summary visibility subsequently confirmed by tester; cancelled export/reset on handset remain pending. UI issue remains WATCH (host unit tests PASS).

**Rencana awal controlled A/B:** use M2.4.4 and identical source/settings, 75 MB total, 60 fps, Auto (Single pass OFF), Bundle/Refine/CSV ON, Motion OFF, Q100 stereo ON; change only **Actual-size Rate Feedback OFF**. Compare actual total size/error, pass count, elapsed/native time, visual/audio/sync and exported CSV against 73,09 MB / −2,54% / 199.618 ms / 1 pass above. Confirm summary is visible after BIK/CSV export and after canceling export chooser with the same result. This isolates practical effect of feedback in feasible target mode; do not promote defaults, claim quality gain, or adjust encoder based on a single source. 40 Mbps regression/multi-source QA and separate exact-IDCT-vs-pruning A/B compression R&D remain pending.

**M2.4.4 feasible-target A/B (28 Desember 2026):** same test configuration per CSV (75 MB decimal total, 1920×1080, 894 frames/14,9 s, 60fps, Auto, Bundle/Refine/CSV ON, Motion OFF, audio present Q100, only Actual-size Rate Feedback changed; source identity not independently hashed). ON: 73.092.412 bytes, −2,54345%, 199.618 ms (3:19), 1 attempted pass, 38.838,857 video kbps. OFF: 72.461.576 bytes, −3,38457%, 389.984 ms (6:29), 2 attempted passes/selected pass 2, 38.500,154 video kbps. OFF first pass at requested 38.857 kbps = 62.867.952 total bytes (−16,176064%, decision `retry`, elapsed 187.289 ms, native video 187.080 ms); second at corrected 50.780 kbps = 72.461.576 bytes (within tolerance, elapsed 189.996 ms, native video 189.782 ms), video-only 71.706.536 bytes, mux 755.040 bytes; overall video/audio decode 10.948/1.301 ms. Selected OFF q0–92, floor 398/894 frames (44,52%), 35.729.708/71.702.912 payload bytes (49,83%), q99 0, flags 0. Both CSVs pass `tests/check_pass_history.py` and selected-frame/plane/bit/block/quant/refinement checks (2.682 rows each, 15 keyframes); OFF refined 895.782 blocks, 2.238.614 removed AC and 6.825.006 estimated local payload bits saved, not total-output savings. ON saves 190.366 ms (48,81%) at +630.836 bytes (+0,87% compared with OFF); absolute target deviation improves by 0,8411 percentage points. Benefit largely from avoiding retry at feasible target, not per-pass encoder speed or proven perceptual quality. ON and OFF GTA reported normal; tester subsequently confirmed conversion summary remains visible after export (28 Dec). Separate visual/audio/sync and cancelled export/reset details remain pending. Target 20 Mbps remains infeasible on this source with tested settings; both feedback options retain experimental status.

**Rencana awal M2.4.5 (sebelum implementasi):** prefer Actual Feedback ON for this feasible benchmark and retain both selectable paths/default OFF until regression across source/device/quality. Do not change rate limits, quality, FPS or resolution silently. Next compression R&D: isolate exact-integer-IDCT intra candidate selection from AC pruning (current Intra AC Refinement combines both); keep legacy and current tested paths unchanged, optional isolated mode only. Compare legacy/combined/exact-only on host fixtures (decoder/native reconstruction consistency, bytes, runtime, q/quality metrics; no claims until measured) and handset Full HD existing source with CSV and GTA playback. If marginal or visual regression, retain tested baseline. 40 Mbps regression and broad QA, including explicit post-export UI confirmation and OFF in-game, still pending.

## M2.4.3r — Single pass & per-pass diagnostics (preview)

M2.4.3r preview — **Single pass (no retry)** + per-pass diagnostics. Checkbox default OFF, visible only for Video bitrate / Target file size; Auto default unchanged (up to 2 passes, same correction, same 90% saturation heuristic and 8% tolerance). With Single-pass ON, exactly one candidate is attempted, no second encode even if outside tolerance; completed result still exportable, warning explicit `single_pass_limit` unless target already within tolerance. Quality/Lossless unchanged (1 pass). Native C++ encoder/bridge, quant/error bounds, bitrate feedback logic, audio, FPS/resolution and bundle/refine defaults unchanged. No automatic retry heuristic adjustment before first-pass evidence, no strict target cap.

Each completed attempt records an immutable `RateDiagnostics.PassRecord`; only closest complete output and its full frame/plane profile are kept. Failed retry records requested rate, elapsed and reason, no fabricated size or q statistics. UI reports attempts/limit, selected pass and each pass's requested/actual kbps, total MB, deviation, elapsed and q0 count. CSV footer adds `max_passes`, `single_pass_mode`, and `pass_N_*`: status, selected, requested video kbps, elapsed, decision, video/total/mux bytes, native times, target/actual metric bytes, signed deviation, desired video bytes after mux, rate/q/flags statistics and next requested bitrate only when retrying. Quality/Lossless omit target/q diagnostics. Video bitrate deviation uses video-only bytes; size mode uses muxed total. Profile OFF still displays summaries.

**Hasil handset M2.4.3r (28 Desember 2026):** [Android CI #43](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52282212668) SUCCESS. Benchmark Full HD 1920×1080, 894 frames/14,9 s, 60 fps, target 20.000 kbps, Bundle/Refine/Actual Feedback/Single pass/CSV ON, Motion OFF, audio Q100 stereo ON. Konversi, ekspor dan GTA V dilaporkan normal; audio/stereo/sync terpisah belum dirinci. Screenshot diambil setelah ekspor (status `Export complete` menggantikan ringkasan); data diambil dari CSV yang diekspor. Video-only 59.365.168 bytes, mux 755.040 bytes, total 60.120.208 bytes (60,12 MB); actual video 31.873,916 kbps (~31.874), deviation +59,37%; elapsed 220.165 ms (3:40), native video 204.479 ms, 1/1 pass, selected 1, stop `single_pass_limit`. Rate q0–56; q0 716/894 frames (80,09%), payload 51.508.604/59.361.544 bytes (86,77%), q99=0, flags=0. `tests/check_pass_history.py` PASS; 2.682 rows, 894 frames, 15 keyframes; frame/plane/bit sums, padded block totals and quant histograms consistent. No exported BIK supplied for independent header/decode/audio verification.

**Evaluasi:** compared with M2.4.3 Auto benchmark (58.876.396 bytes, 378.355 ms, 2 passes), explicit single pass is 158.190 ms faster (−41,81%) at +1.243.812 bytes (+2,11%) and +3,34 percentage points target deviation. Selected 2-pass output was smaller, so retry had a plausible size benefit; previous Auto first-pass CSV was unavailable, and this is a separate run. Current first-pass q0 frame/payload shares are below existing 90% thresholds, so no evidence that saturation skip is broken. M2.4.2 legacy feedback was still faster/smaller at this infeasible benchmark (58,88 MB, 3:13, 1 pass); actual feedback ON remains opt-in for feasible targets (M2.4.3 40 Mbps −0,05369%, one pass). Do not lower automatic saturation threshold based on one source or silently reduce quality/FPS/resolution. BIK-002/004/005 remain OPEN; no strict cap.

**Rencana awal M2.4.4 (sebelum implementasi):** pertahankan summary konversi setelah ekspor BIK/CSV, pisahkan status ekspor dari hasil terpilih agar bitrate/ukuran/deviation/waktu/pass tetap terbaca. No native or retry-policy changes; preserve Auto and explicit Single pass. Validate Target file size on same benchmark (75 MB decimal, 60fps, Bundle/Refine/Actual Feedback ON, Motion OFF, Single pass OFF, CSV ON, stereo Q100), 8% tolerance applied to muxed total; compare 40 Mbps regression where needed and report separately visual/audio/sync. Test both exports, cancelled export and subsequent conversion (no stale summary). Feasible-target OFF/ON A/B, other sources/devices and compression work (separate exact-IDCT gate vs AC pruning) remain pending.

JVM tests PASS; Android CI #43, handset CSV and GTA benchmark PASS (scope above).

## M2.4.3 — Rate-control diagnostics (preview)

M2.4.3 preview — **Rate-control diagnostics + Experimental Actual-size Rate Feedback (test)**. Default experiment OFF; checkbox hanya tampil di mode Video bitrate/Target file size dengan Bundle Compression ON. Legacy rate feedback tetap identik saat OFF. Saat ON, native controller memakai actual frame bytes dan actual cumulative bytes alih-alih legacy bundle estimate; pemilihan quant dapat berubah sehingga bukan representasi lossless dan perlu GTA regression. CLI `actual-refine-bundle-kbps=20000` (prefix actual- sebelum refine-/bundle-, wajib bundle + bitrate). Tidak mengubah quantizer anchors, error bounds, audio pipeline, FPS/resolusi, keyframe policy, motion search, bundle coding, atau target tolerance 8%. Tidak ada strict cap baru.
 
Native snapshot per successful pass via JNI `rateStats()`: frame count, q0/q99 frames, total frame payload bytes, q0/q99 payload bytes, 90% saturation flags, min/max rate q; reset per invocation, publish after output finalize. App memvalidasi snapshot terhadap frame count+BIKi header dan file length, menampilkan statistik selected pass, actual video-only MB serta audio/mux overhead MB, dan menyimpan footer `rate_frames`, `rate_floor_frames`, `rate_ceiling_frames`, `rate_payload_bytes`, `rate_floor_payload_bytes`, `rate_ceiling_payload_bytes`, `rate_flags`, `rate_q_min`, `rate_q_max`, `actual_rate_feedback`, `retry_stop_reason`, `mux_overhead_bytes`, `selected_requested_video_kbps`. `RateDiagnostics.java` pure-JVM policy retains closest completed output, max 2 passes and existing 90% frame+payload saturation heuristic; skip when insufficient measured video budget or corrected bitrate unchanged, reason visible. q0 observed output only for current conversion, not guaranteed theoretical minimum. Advice is explicit; no automatic change of FPS/resolution/quality.

**Benchmark handset M2.4.3 — 28 Desember 2026:** [Android CI #40](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52248955090) SUCCESS; conversion/CSV checks PASS, GTA V dilaporkan normal (audio/stereo/sync terpisah belum dirinci). Source Full HD 894f/14,9 s, 60fps, target 20.000 kbps, Bundle ON, Intra Refinement ON, Actual-size Feedback ON, Motion OFF, CSV ON, stereo Q100. Output 58.876.396 bytes, video-only 58.121.356, mux 755.040, 31.206 kbps (+56,0%), **378.355 ms (6:18), 2 passes**, selected pass 2 (native target 10.000 kbps), stop reason max_passes. Selected pass q0=894/894 frames and 100% payload (flag 1). Relative M2.4.2 (193.507 ms, 1 pass): output/video bytes identical, selected native time 181.510 vs 180.768 ms, wall-time +184.848 ms (+95,52%). No benefit versus M2.4.2 at this requested target. This is a **performance regression / saturation retry watch**, not an in-game failure. Actual feedback remains opt-in OFF. CSV internal checks PASS (2.682 rows, 15 keyframes, exact plane/block/bit/histogram/refinement counts); no output BIK supplied for byte-by-byte verification. First-pass stats and output size unavailable because previous code only exports selected-pass CSV; do not claim first pass was already saturated or that retry was certainly redundant within M2.4.3.

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.

Host PASS; perbaikan target sample 4.500–10.000 kbps (<2% deviation), floor/ceiling tetap. [TEST_RESULTS.md](TEST_RESULTS.md). Android/GTA benchmark at 20 Mbps passed; feasible target A/B and retry watch pending.

## M2.4.2 — Intra AC Refinement (preview)

M2.4.2 preview — **Experimental Intra AC Refinement (test)**, default OFF, tidak aktif untuk Lossless/Quality 100. Dua langkah terisolasi: seleksi quantizer Intra DCT menggunakan exact integer IDCT (range 1–254, peak/MSE preset tidak dinaikkan) alih-alih floating approximation; lalu pada blok type 5 yang sudah dipilih, ranking AC lemah menurut amplitudo dequantized, uji maksimal enam prefix (1/2/4/8/16/32), zero AC hanya bila hemat minimal 3 bit payload dan exact reconstruction lolos range 0–255, source peak/MSE serta delta peak ≤ min(8, 0,4×maxError), delta MSE ≤ min(16, 0,25×maxMse). DC/quant dijaga pada tahap pruning; gate awal dapat memilih quant berbeda dari M2.4.1. Tidak mengubah audio, mode motion search, rate limit, FPS, resolusi atau baseline bundle. Karena referensi bisa berubah, total ukuran/PSNR tidak dijamin membaik; bukan lossless representation seperti M2.4.1. CLI `refine-bundle-kbps=20000`; CSV tambahan `intra_pruned_blocks`, `intra_removed_ac`, `intra_saved_bit_count` (penghematan lokal estimasi payload, **bukan** penghematan total file). Profil footer `# intra_refine=true/false`.

**Benchmark M2.4.2 (28 Desember 2026):** [Android CI #38](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52246096198) SUCCESS; konversi handset PASS, CSV internal checks PASS, GTA V dilaporkan lancar (audio/stereo/sync terpisah belum dirinci). Full HD 60 fps, 894 frames (14,9 s), 20.000 kbps, Bundle ON, Intra AC Refinement ON, Motion Inter OFF, CSV ON, audio stereo Q100. Output 58,88 MB (58.876.396 byte), aktual 31.206 kbps (+56,0%), 3:13 (193.507 ms), 1 pass. M2.4.1 59,02 MB/31.282 kbps/4:50 (290.840 ms): total size −0,24%, video bytes −0,24%, waktu −33,47%, native video 274.778→180.768 ms (−34,21%). Seluruh 894 frame rate_q=0; target masih saturasi. Intra DC+AC 62,82% payload; 243.213/3.789.558 blok Intra (6,42%) dipruning, 348.027 AC terhapus, penghematan payload lokal 1.692.559 bit (≈211,6 kB), bukan delta file. **Tidak menjadikan eksperimen default**: satu benchmark perangkat, host 75f sebelumnya +1,45% ukuran; perlu A/B lintas source, visual/audio/sync dan device sebelum promosi.

**Rencana awal M2.4.3 (sebelum implementasi):** rate-control feasibility/floor diagnostics. Mengingat seluruh frame rate_q=0, tambah pelaporan minimum terukur untuk jalur/preset yang dipilih, bedakan target video dan total mux, pertahankan stop retry ketika saturasi, rekomendasikan alternatif eksplisit (misalnya 30 fps atau resolusi lebih rendah jika kelak tersedia) tanpa otomatis mengubah FPS/resolusi/quality bounds. Target 20.000 kbps pada source ini berarti ~37,25 MB video, ~35,9% lebih kecil dari 58,12 MB aktual; feedback/rate estimator sendiri tidak dapat menjamin selisih tersebut. Optimasi coding lanjutan hanya setelah profil dan regresi; pertimbangkan memisahkan exact IDCT gate (performa) dari AC pruning (penghematan marginal), uji A/B terisolasi sebelum keputusan default.

Host: size delta kecil/mixed (−0,52%, −0,49%, +1,45%); jangan promosi default. [TEST_RESULTS.md](TEST_RESULTS.md).

## Checkpoint teknis terakhir

| Item | Nilai / status |
|---|---|
| Versi judul UI | M2.4.5 preview (isolated Exact IDCT; host PASS; Android CI/GTA pending) |
| Commit engine aplikasi sebelum profiling | [37a062b3fb35befed8ee6c0999b5376c70b5ce35c9b04e6a9ce456bd7a27430c](https://github.com/gusndem1980-dev/Bink-converter/commit/37a062b3fb35befed8ee6c0999b5376c70b5ce35c9b04e6a9ce456bd7a27430c) |
| Android CI baseline (M2.3.9) | [Build #31](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51967351157): SUCCESS, artifact `bink-converter-debug` tersedia saat checkpoint. Artifact dapat kedaluwarsa, rebuild jika diperlukan. |
| Package | `com.gusndem.binkconverter` |
| Gradle versionCode/versionName | 4 / 0.4-conversion-preview; label milestone UI berbeda dari versi APK |
| Platform | API 26 minimum, compile/target SDK 35, ARM64; APK debug |
| Jalur stabil | M2.3.7r, commit [b5053a47fe6b](https://github.com/gusndem1980-dev/Bink-converter/commit/b5053a47fe6bd8cfdfe946f955975181d0c2e493c6d07579ef7d4b61219a2776), Build #29; output default M2.3.9 dipertahankan byte-identik pada fixture regresi. |
| Eksperimen terdahulu yang lolos in-game | M2.3.8, Build #30: visual dan audio normal, tetapi penghematan ukuran hanya 0,16% relatif M2.3.7r. |
| Eksperimen terbaru | M2.3.9, Motion-Compensated Inter DCT, mode opt-in. Native tests PASS, Android CI PASS, tester melaporkan "In game normal" pada 28 Desember. 82,07 MB, 43.660 kbps (+118,3%), 5:04, satu pass. Manfaat ukuran marginal; tetap opt-in. |
| Target paling sulit | 1920×1080, 60 fps, target video 20.000 kbps; hasil stabil aktual 43.739 kbps. Belum tercapai. |

Commit profiling mengubah instrumentasi, bukan keputusan encoding. Gunakan commit/hash serta build yang sesuai ketika membandingkan hasil; lihat GitHub Actions untuk CI terbaru.

## Yang sudah berfungsi

- Input MP4 lewat Storage Access Framework (SAF); pemilihan track video/audio pertama.
- Decode MediaCodec, spool YUV420P dan PCM16LE; normalisasi timeline ke video, output FPS integer 1–60.
- Encoder BIKi native C++ (bitstream, keyframe, blok lossless, intra DCT adaptif, prediksi temporal), mux audio native 44,1 kHz stereo opsional.
- Quality 0–100 di UI (100 adalah kualitas visual maksimum, internal q99); Lossless mode terpisah dengan peringatan output besar.
- Video bitrate dan estimasi total ukuran BIK, kontrol kualitas variabel, pengukuran aktual, toleransi 8% Android, maksimum dua pass, simpan hasil terdekat dan beri peringatan bila meleset.
- Optimasi fast DCT, paralel plane, bulk read YUV, temporal search deterministik, toleransi pembulatan timestamp 60 fps; retry yang jelas-jelas jenuh tidak diulang.
- Progress/cancel, ekspor via SAF, elapsed time dan pass count; statistik Inter/AC/motion residual eksperimen.
- Bukti in-game: berbagai pengujian 30 fps dan 60 fps telah lulus pada sumber/perangkat tester. Bukan sertifikasi semua file/device.

## Keputusan yang tidak boleh dibalik tanpa regresi

1. **Visual dan audio lebih penting daripada angka ukuran/speed.** M2.3.7 gagal visual (shadow/ghosting/piksel terlambat). M2.3.7r mengembalikan keputusan prediksi dan rekonstruksi M2.3.6 sambil mempertahankan diagnostik.
2. Jangan mengaktifkan kembali rate-pressure spatial compression atau mengutamakan blok center yang valid tetapi kalah dari displaced match tanpa uji terisolasi. Jangan mengendurkan batas error semata demi mengejar bitrate.
3. Default M2.3.9 tetap `kbps=N`; eksperimen hanya jika user mencentang opsi. M2.3.8 tetap tersedia di CLI `inter-kbps=N`; M2.3.9 `motion-kbps=N`.
4. Jangan menurunkan resolusi/FPS secara diam-diam. Jika target tidak tercapai, beri actual output dan deviation; tawarkan alternatif eksplisit.
5. Jangan mengubah volume audio default, audio mux, frame clock atau YUV packing bersamaan dengan eksperimen video. Level audio lebih rendah daripada MP4 tetapi diterima tester karena mirip hasil RAD Tools.
6. Lolos CI atau FFmpeg bukan berarti lolos GTA V. Stabilitas hanya dinyatakan untuk kombinasi yang sudah diuji.
7. Jangan menyertakan executable RAD Tools, aset game, materi media tanpa hak distribusi, keystore atau token di release. Tinjau lisensi sumber/format sebelum publikasi.

## Checkpoint — M2.4.1 Bundle Compression (benchmark utama PASS)

M2.4.1 benchmark utama: [CI #36](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52241904262) SUCCESS, CSV PASS, in-game dilaporkan normal (audio/sync terpisah belum dirinci). 1080p60, 14,9 s, 20.000 kbps target, bundle ON/motion OFF, profile ON/stereo Q100: 59,02 MB, 31.282 kbps, +56,4%, 4:50 satu pass; dibanding M2.4.0 turun 28,22% total, 28,48% video. Legacy estimate 81.463.400 byte persis baseline; seluruh 894 frame q0. Type -71,02%, motion -36,46%; intra DC+payload tak berubah, kini 62,89% payload. Detail [TEST_RESULTS.md](TEST_RESULTS.md).

Rencana awal M2.4.2 (sebelum implementasi di atas): evaluasi optimasi intra DCT berbasis actual coefficient payload cost dan sparse AC pruning/refinement, hanya kandidat yang lolos exact integer reconstruction peak/MSE bound yang sudah ada, tanpa memperlonggar toleransi default dan tanpa perubahan audio, FPS, resolusi, motion search, bundle baseline. Opt-in OFF; pertahankan bundle ON saat uji A/B. Uji PSNR/error/cost, drift temporal, host decoder exact terhadap recon output, key/delta dan GTA ghosting; hasil visual tidak dijamin bit-identik seperti bundle karena koefisien bisa berubah. Jika tidak efektif atau cacat, rollback. Rate control feedback aktual lanjutan tetap terpisah; target 20.000 kbps tidak dijanjikan.

M2.4.1 preview — Experimental Bundle Compression (default OFF). M2.4.0 real source profile: type + motion = 52,62% video plane payload. Tambahkan coding bundle type/RLE dan X/Y motion (constant signed row + BIKi prefix codes), tanpa mengubah pemilihan blok, motion search, DCT, quant, referensi, audio, FPS atau resolusi. Pilih dari 16 predefined tree shapes dengan exact bit-cost termasuk header remapping; type memilih literal atau run token per row, motion magnitude memakai prefix tree dan sign tetap; tree 0 fallback. Kandidat tidak boleh lebih besar daripada legacy syntax pada plane/frame yang sama. Profil CSV menambah legacy_frame_bytes, legacy_plane_bytes, type_tree, x_tree, y_tree. CLI: prefix `bundle-` pada explicit mode, misalnya `bundle-kbps=20000`. Dapat dikombinasikan dengan motion experiment, tetapi tes pertama harus motion OFF untuk isolasi.

Untuk mengisolasi representasi pertama, native rate controller masih mendapat byte feedback legacy yang dihitung persis dari delta bit header/type/motion dan padding 32-bit; output/file size/bitrate report memakai byte aktual. Ini mempertahankan urutan q dan rekonstruksi untuk pass yang sama, tidak menjamin dua konversi Android dengan retry target berbeda identik. Rate estimator kandidat intra/inter dan feedback adaptive memakai compressed rate aktual sengaja ditunda ke tahap terpisah; tidak klaim target 20.000 kbps sudah tercapai.

Host regression (video-only, synthetic, bukan source tester): 
| Fixture / mode | Legacy byte | Compact byte | Penghematan |
|---|---:|---:|---:|
| 320×240 30 FPS 18 frame Q50 | 73.976 | 62.104 | 16,05% |
| 320×240 30 FPS 18 frame 5.000 kbps | 113.280 | 101.744 | 10,18% |
| 320×240 30 FPS 18 frame motion 5.000 kbps | 110.900 | 99.296 | 10,46% |
| 320×240 30 FPS 18 frame Q100 native | 153.968 | 144.088 | 6,42% |
| 1920×1080 60 FPS 6 frame noisy, 20.000 kbps stable | 550.900 | 404.728 | 26,53% |
| 1920×1080 60 FPS 6 frame noisy, motion 20.000 kbps | 550.800 | 404.640 | 26,54% |
| 640×360 60 FPS 75 frame noisy, 7.000 kbps (2 GOP) | 1.093.960 | 912.536 | 16,58% |

Host PASS: M2.4.1 OFF byte-identik M2.4.0; ON dan OFF decoded FFmpeg YUV byte-identik terhadap dump native dan terhadap satu sama lain; q/block/quant/nonbundle bit counts sama, legacy estimate exact untuk setiap frame/plane; serial, profiling OFF, 16 tree shapes + 400 type/RLE/motion rows, existing temporal 10.001 dan sampled motion 1.000 PASS. Host validation tidak membuktikan kompatibilitas GTA; Android #36 dan CSV PASS; in-game dilaporkan normal, audio/sync terpisah belum dirinci.

Tes handset: gunakan MP4 benchmark Full HD 14,9 s yang sama, output 60 FPS, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Experimental Bundle Compression ON, Compression profiling ON, audio Q100 stereo ON. Export BIK dan CSV, test GTA V (visual/audio/sync), kirim screenshot dan CSV. Baseline M2.4.0 82,22 MB, 43.739 kbps, 5:02 (profiling ON), satu pass. Jangan menilai penghematan fixture sintetis sebagai estimasi pasti source tester. Jika ada cacat visual/crash, test ulang bundle OFF dan hentikan promosi.

## Checkpoint — M2.4.0 Compression Profiling (benchmark utama selesai)

M2.4.0 Android CI #34 SUCCESS; handset 1080p60 benchmark (894 frame, 14,9 s) 82,22 MB / 43.739 kbps / +118,7% / 5:02 / satu pass. Tester "In game lancar", audio/sync tidak dirinci terpisah. Export CSV PASS, terverifikasi 2.682 row dan ukuran video 81.463.400 byte. Rate q 0 pada semua frame; type+motion 52,62% payload, intra DC+payload 44,97%, native video 290,147 dari 302,373 s. Diagnosis dan rincian [TEST_RESULTS.md](TEST_RESULTS.md).

M2.4.1 berikutnya: bit-cost / rate estimator dan eksperimen isolated compact type/motion bundle yang lossless secara representasi (default OFF; decoder reconstruction exact), tanpa mengubah audio, motion search, quality limits, resolusi atau FPS. Prioritas berdasarkan hasil CSV nyata, bukan mengejar inter residual marginal. Target tetap belum tercapai; metadata saja tidak cukup untuk menjamin 20.000 kbps.

M2.4.0 preview (28 Desember 2026) — Compression Profiling opt-in, default OFF. Tidak ada perubahan pilihan blok, kuantisasi, rate controller, audio, FPS, resolusi, atau default stable. CSV dari pass yang dipertahankan: tiga baris per frame (Y/U/V), key/delta, effective rate q (−1 bila bukan rate control), maxQuant/error/MSE, ukuran frame/plane, histogram tipe blok 0–9 dan quant 0–15 intra/inter, serta bit aktual per bundle (tree, type, color, pattern, motion, DC intra/inter, run, payload DCT intra/inter termasuk quant, run flags, alignment). Frame overhead 4 byte dan header/index kontainer bukan bagian plane. Color bundle mencakup banyak jenis blok; RAW type 9 menyumbang 512 bit per blok pada color payload, bukan total per-blok termasuk bundle overhead. Timing native frame/plane dalam µs; plane paralel sehingga waktu plane tidak dijumlahkan sebagai wall time. Footer komentar # mencatat elapsed Android, decoding video/audio, selected native video/audio-mux, selected/attempted pass, output bytes dan setting; tidak berisi path/nama sumber. CSV diekspor terpisah melalui SAF. Profiling menambah overhead yang perlu diukur.

Host PASS dengan g++ C++17; fixture sintetik 320×240 30 fps 18 frame: Q50, Q100 native lossless, stable 5000 kbps, motion 5000 kbps; baseline M2.3.9, M2.4.0 OFF dan ON byte-identik semua. Fixture noisy 1920×1080 60 fps 6 frame: stable dan motion 20.000 kbps ON byte-identik M2.3.9; FFmpeg decode byte-identik dengan dump rekonstruksi native. CSV validator PASS seluruh fixture dan serial Q50: jumlah bit bidang = plane bytes × 8, jumlah plane + 4 = frame bytes menurut index BIKi, jumlah blok dan histogram quant konsisten. Path collision rejected. Existing temporal tests PASS (10.001 temporal, 1.000 sampled score, moving/DC/AC/edge gates). Android CI dan export CSV telah PASS; laporan in-game normal; audio/sync terpisah dan overhead ARM64 terkontrol belum diverifikasi.

Tes perangkat: APK M2.4.0 preview, MP4 Full HD benchmark yang sama, output 60 fps, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Compression profiling ON, audio Q100 dan stereo ON. Konversi, export BIK dan profil CSV, uji GTA (visual/audio/sync), kirim CSV dan screenshot status. Baseline pembanding stable M2.3.7r 82,22 MB/43.739 kbps/4:44. Belum ada klaim target 20.000 tercapai. Analisis profile nyata sebelum M2.4.1; jangan mengaktifkan pressure spatial lama yang menyebabkan ghosting.

### Alasan dan riwayat keputusan

1. Baca [ROADMAP.md](ROADMAP.md), [KNOWN_ISSUES.md](KNOWN_ISSUES.md), [ARCHITECTURE.md](ARCHITECTURE.md), [TEST_RESULTS.md](TEST_RESULTS.md) dan [CHANGELOG.md](CHANGELOG.md).
2. Uji M2.3.9 ON Build #31 telah dilaporkan normal di GTA. Screenshot menunjukkan FPS 60, video bitrate 20000 kbps, audio quality 100, stereo aktif dan motion eksperimen aktif; 82,07 MB, 43.660 kbps, +118,3%, 5:04, 1 pass, Inter 16.961, AC 16.798, Motion 2.091. Audio/sync tidak dilaporkan terpisah; konfirmasi saat regression berikut.
3. Dibanding M2.3.8: size turun 0,02 MB (~0,024%), bitrate turun 12 kbps, waktu bertambah 8 detik. Dibanding M2.3.7r: size turun 0,15 MB (~0,18%), waktu bertambah 20 detik. Target tetap gagal dan rate floor jenuh.
4. Keputusan: pertahankan M2.3.7r encoder default, jangan promosikan M2.3.9 atau mengejar motion residual tambahan sebelum profiling. M2.4.0 adalah instrumentasi diagnostik tanpa mengubah pilihan blok/bitstream: catat frame/plane/block/quant/rate floor serta timing per tahap, bandingkan kontrol bit-identik; kumpulkan profil source tester.
5. Catat perubahan dan hasil baru ke TEST_RESULTS, PROJECT_STATE, CHANGELOG, KNOWN_ISSUES dan ROADMAP. Jangan ubah audio, resolution, FPS, atau quality limits dalam tahap profiling.

## Scope checkpoint

Source di GitHub adalah rujukan utama; scratch lokal tidak dijadikan ketergantungan. Tidak ada bukti final signed APK, release tag, audit lisensi lengkap atau kompatibilitas lintas device. Histori pra-GitHub diringkas dari README baseline dan laporan tester; rincian yang tidak dapat diverifikasi ditandai, bukan direka.

Lanjutkan secara incremental, satu perubahan besar per milestone. Jika menggunakan akun/asisten lain, berikan URL repository dan akses sah ke repo private; tidak perlu menyalin semua riwayat percakapan.


## M2.4.6 GTA V playback confirmation — 30 Desember 2026

User tested the exact 60.28 MB near-floor output in GTA V and reports **visual playback normal and audio normal**. This closes the basic in-game visual/audio playback gate for this sample. Explicit A/V synchronization and stereo-channel integrity were not separately described, so retain those as not independently verified. Next required validation remains a materially different source (motion/detail complexity) to check the 80% frame / 85% q0-payload heuristic before merge or release. Experimental policy remains opt-in.


## M2.4.6 two-pass sample playback confirmation — 30 Desember 2026

For the 1080p60 run represented by the uploaded compression-profile.csv, user reports the selected BIK plays normally in GTA V: **visual normal and audio normal**. The CSV records 881 encoded frames, selected pass 2, 42,616,804-byte output, 317,604 ms elapsed, 20,000 kbps target and +12.47% deviation. Pass 1 had 720/881 q0 frames (81.73%) and 35,617,724/42,319,484 q0 payload bytes (84.16%); this misses the current 85% payload threshold, so a retry occurred. Pass 2 reached 809/881 q0 frames (91.83%) and 93.12% q0 payload; max passes was reached. User reports basic visual/audio playback normal. Separate A/V sync and stereo integrity were not explicitly checked.

**Important investigation before further rate-policy tuning:** uploaded MP4 metadata reports 893 decoded video frames at 60 fps over 14.883333 s, while the profile reports 881 encoded frames. This 12-frame discrepancy must be explained; do not infer a confirmed dropped-frame defect yet. M2.4.7 should add source-duration/frame-count diagnostics and compare MediaExtractor/MediaCodec counts before changing the near-floor threshold.


## M2.4.7 — Frame accounting diagnostics (30 Desember 2026)

Branch: `feat/m2.4.7-frame-accounting-diagnostics`. No encoder quantization, rate policy, audio path, or frame scheduling behavior was changed. Added counters for MP4 extractor samples, MediaCodec output images, YUV frames written, first/last decoded PTS, source track duration, source FPS metadata, and duration-based expected source/output frame estimates. These values are displayed after conversion and recorded in profile CSV. Added pure-Java duration estimate helper and CI tests. Android CI #89 SUCCESS; debug artifact `bink-converter-debug` is available from [Actions #89](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52762715917).

**Next handset test:** install this debug APK, convert the same 1920×1080/60 fps MP4 with the same settings and CSV profiling enabled, then share the new profile CSV and the displayed frame-accounting line. The purpose is to determine whether the 893-frame ffprobe count differs at MediaExtractor input, MediaCodec output, or YUV output. Do not alter the 85% near-floor threshold until this is understood. Previous BIK outputs from M2.4.6 were reported visually and audibly normal in GTA V.


## Frame-accounting finding and final-frame fix — 31 Desember 2026

User's M2.4.7 CSV shows source track duration 14,667,000 us, source FPS 60, output FPS 60; MediaExtractor samples=880, MediaCodec images=880, YUV frames=881, native encoder frames=881. First PTS=0, last PTS=14,650,000 us. The previous duration estimate used ceil(14.667 × 60)=881, although the actual decoded sample count is 880. The decoder's final-frame padding then emitted one extra frame because it treated the rounded track duration as an inclusive timestamp. No frame loss occurred in extractor or decoder; one extra frame was added during final padding.

Correction branch `fix/m2.4.7-final-frame-rounding`: frame count estimate now rounds to nearest frame, and final padding writes only until the computed target frame count. The decoder also rejects timestamps that already exceed the expected count instead of silently appending more. Encoder, rate-control policy, and audio path remain unchanged. CI #96 SUCCESS; debug artifact available at [Actions #96](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52949467903).

**Next test:** install the #96 debug APK and repeat the same MP4 at 60 fps with profiling enabled. Expected frame accounting for this file: extractor 880, MediaCodec 880, YUV 880, native encoder 880. Check GTA V playback visual/audio afterward. Do not merge until device confirmation.


## Device validation passed — final-frame fix confirmed (31 Desember 2026)

The same source MP4 was rerun with the M2.4.7 frame-rounding correction. CSV confirms source track duration 14,667,000 us; source/output 60 fps; expected output 880; extractor samples 880; MediaCodec output images 880; YUV frames written 880; native encoder frames 880; first PTS 0; last PTS 14,650,000 us. Frame indices are 0–879 with all three Y/U/V planes present. User confirmed GTA V playback is smooth/normal. The one-frame padding issue is now fixed and device-validated.

Rate-control result: two passes; pass 1 deviation +15.40%; pass 2 selected at adjusted 16,132 kbps, deviation +12.60% against 20,000 kbps request. Target was not reached within configured max passes; best completed output retained. Output 42,614,748 bytes (video 41,285,488 bytes; mux/audio overhead 1,329,260 bytes). Audio present. This is not a playback failure; target-size precision remains a separate optimization item.

Frame-accounting issue: RESOLVED and validated on device. Do not change decoder final-frame logic further without a new regression case.


## M2.4.8 — Opt-in early near-floor retry policy (31 Desember 2026)

Branch: `feat/m2.4.8-adaptive-rate-policy`. Added an opt-in checkbox: **Experimental early stop (80% q0 frames / 83% payload)**. It marks a candidate when at least 80% of frames and at least 83% of video payload are encoded at q0. When enabled, a candidate after pass 1 skips the retry and retains the completed pass. The existing standard 90% floor and 80%/85% near-floor policies are unchanged; the new option is OFF by default. Encoder quantization, frame scheduling, audio, and output format are unchanged. This is a heuristic for reducing wasted retry time, not a guaranteed minimum bitrate or proof that a target is infeasible.

**M2.4.8 handset validation — PASS (31 Desember 2026):** Same 1920×1080/60 fps source and 20,000 kbps target, one pass. CSV confirms 880 extractor samples, 880 MediaCodec frames, 880 YUV frames and 880 native frames; frames 0–879 and Y/U/V planes are present. The policy triggered exactly as intended: 721/880 q0 frames (81.93%), q0 payload 35,646,280/42,310,212 bytes (84.25%), `rate_flags=8`, `retry_stop_reason=experimental_near_floor`, `attempted_passes=1`. Video payload 42,313,780 bytes; final BIK 43,643,040 bytes; target deviation +15.40%. Native video encoding 140,133 ms; total conversion 154,579 ms. Audio was present and user reports GTA V playback normal.

Compared with the prior M2.4.7 two-pass result (42,614,748-byte BIK), the early-stop output is 1,028,292 bytes (+2.41%) larger, while avoiding the second retry pass. The previous second pass took 144,849 ms, so roughly 2m25s is a historical estimate of the avoided retry cost, not a directly measured same-run time saving. This validates early-stop as a useful optional faster mode for this source, not as a better compression result. Keep it OFF by default; standard retry remains the default.

Android CI #107 SUCCESS, including C++ early-floor threshold tests, Java retry-policy tests, frame accounting tests, display tests, isolated intra tests, Android debug build and artifact upload. [Actions #107](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52953574113). Debug artifact: `bink-converter-debug`.

**Next:** repeat on at least two different source profiles (low-motion and high-motion) before considering broader policy changes. Keep the experimental option opt-in. Do not merge into `main` until these follow-up cases and regression checks pass.


## M2.4.8 source-diversity CSV tests — 1 Jan 2027

Two additional profiles were supplied with experimental early-floor option enabled. Both are 1920×1080, source 30 fps, output 60 fps, target 20,000 kbps, audio quality 100, audio present, actual-size feedback ON, exact IDCT ON, compact bundles ON, maximum two passes.

**Low profile:** duration 18,033,333 us; 541 extractor samples and 541 MediaCodec outputs expanded to 1,082 YUV/native output frames. One pass, video 42,936,992 bytes, final output 44,628,436 bytes, total 88,469 ms, deviation −4.7608%. q0 frames 9/1,082 (0.83%); ceiling frames 755/1,082 (69.78%); q0 payload 262,964/42,932,616 (0.61%); flags=0; stop reason `within_tolerance`. This is a valid normal one-pass result, not an activation test of the experimental early-stop condition.

**High profile:** duration 15,966,666 us; 479 extractor samples and 479 MediaCodec outputs expanded to 958 YUV/native output frames. One pass, video 46,514,328 bytes, final output 47,504,820 bytes, total 194,031 ms, deviation +16.5286%. q0 frames 888/958 (92.69%); q0 payload 43,771,756/46,510,448 (94.11%); flags=1; stop reason `floor_saturated`. The existing standard floor flag took precedence; the new experimental flag 8 did not fire. This is not a direct test of the experimental early-stop branch, although it confirms the encoder reached the existing floor policy on this source.

Both CSVs show extractor samples and MediaCodec frames matching the source estimate, with output frames exactly doubled for 30→60 fps conversion. No frame-accounting mismatch is present. Both report audio present. GTA V playback confirmation for these two new files is still pending.

**Interpretation:** the low profile meets target tolerance without retry. The high profile exceeds target by 16.53% and is floor-saturated; do not lower quantization or force additional retries without a separate visual-quality assessment. The 80%/83% experimental branch has not yet been triggered by either of these two cases. Keep it opt-in and OFF by default. Need one additional test whose profile is between standard near-floor and floor-saturated thresholds, or an equivalent source/target combination, to exercise the new flag-8 branch. Do not alter thresholds based on these two files.


**GTA V validation update — 1 Jan 2027:** User confirmed both new low-profile and high-profile BIK files play normally in GTA V. Audio/visual playback was reported normal for both. This closes the playback validation gate for these two source-diversity runs. The low/high runs still did not trigger experimental flag 8; the feature-specific branch remains validated by the earlier 1080p60 test (flag 8, one pass, 43,643,040-byte output, normal GTA V playback). Overall, early-stop has one direct trigger-case validation plus two non-triggering source-diversity playback checks. Keep opt-in and OFF by default.


## M2.4.8 final code audit — CI and validator correction (1 Jan 2027)

Audit reviewed the branch diff against main, the Android UI integration, Kotlin retry policy, native flag generation, frame accounting, JNI stats bridge, test coverage and CI workflow. Found one audit defect in auxiliary CSV validators: `check_pass_history.py` and `check_rate_stats.py` did not understand near-floor flag 4 or experimental early-stop flag 8, so valid profiles could be rejected. Corrected both validators to derive expected flags from the CSV policy metadata and added a synthetic 80% q0-frame / 84% q0-payload regression fixture. The new validator test is now part of Android CI.

**Latest CI #115 SUCCESS:** frame accounting tests, native early-floor threshold tests, synthetic CSV validator test (flag 8), Java retry policy tests, conversion/export display tests, isolated intra mode tests, Android debug build and artifact upload all passed. [Actions #115](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/53071669259).

Audit conclusion: no code-level blocker found in the opt-in early-stop path. The option is OFF by default; the original 90/90 floor and 80/85 near-floor policy are retained; flag 8 is generated natively only when opted in and checked again by Kotlin. Audio path and encoder quantization thresholds were not changed by M2.4.8. User device tests confirm the flag-8 1080p60 output, low-motion output and high-motion output play normally in GTA V.

**Release preparation now implemented, but not yet executed:** Android CI runs on push and pull_request. `app/build.gradle.kts` supports release signing from environment variables and Gradle version properties. `.github/workflows/release.yml` provides a manual signed-APK build on `main`, validates the keystore, verifies the APK signature, and uploads the APK plus SHA-256 checksum. Required GitHub Actions secrets still need to be configured by the repository owner; versionCode/versionName must be chosen at dispatch. Do not put keystore material in the repository.

Branch remains separate from `main`; no merge performed.


## PR validation and signed-release pipeline setup (1 Jan 2027)

Draft PR #1 is open against `main`: https://github.com/gusndem1980-dev/Bink-converter/pull/1. Added `pull_request` to the Android CI triggers; the latest PR run #121 on commit `3d39aec7` succeeded, including all tests, `:app:assembleDebug`, and artifact upload. App Gradle now supports protected release signing via environment variables and version metadata via Gradle properties. Added manual `.github/workflows/release.yml` for signed APK assembly on `main`, signature verification, and APK SHA-256 checksum artifact. The release workflow has not yet been executed because repository secrets have not been configured. Required secret names: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. No keystore file is present in the repository.


## Signed-release build configuration validation — 1 Jan 2027

Latest PR CI #125 on commit `bb92795e` passed. It generated an ephemeral CI-only RSA keystore, built `:app:assembleRelease` with version metadata supplied via Gradle properties, verified the APK signature with `apksigner`, then passed the full test suite, debug APK assembly and artifact upload. Push CI #124 also passed. This validates the release signing/build configuration, not the production keystore or production signing identity. Production signing secrets have been configured by the repository owner. A production-signed build remains pending release version selection and manual workflow dispatch. PR #1 was merged into `main` on 1 Jan 2027 (merge commit `2f23d087`).


## Production signing workflow follow-up — 1 Jan 2027

Review identified that the production signing secrets were validated in one workflow step but the Gradle assemble step did not receive the password, alias, and key-password environment variables required by `app/build.gradle.kts`. The release workflow now explicitly supplies `BINK_KEYSTORE_PATH`, `BINK_KEYSTORE_PASSWORD`, `BINK_KEY_ALIAS`, and `BINK_KEY_PASSWORD` to the signed APK build step, using the existing repository secrets. The fix was merged into `main`; CI #132 and #133 passed the updated release-build configuration. Main-branch CI #134 also passed. Production workflow dispatch remains pending release version selection.


## Final merge and main CI status — 1 Jan 2027

- PR #1 M2.4.8 merged into `main` as merge commit `2f23d087` after the production signing environment-scope fix.
- Push CI #132 and PR CI #133 passed on the final feature-branch head. Main push CI #134 passed after merge, including signed-release build configuration verification with an ephemeral test key, all native/Kotlin regression tests, debug APK assembly, and artifact upload.
- The repository owner configured the four production signing secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
- Production-signed APK version 0.4.8 (versionCode 5) has been generated, signature-verified, and tested on-device.
- Created the next isolated development branch `feat/ui-theme-refresh` from the merged `main` baseline.


## Production-signed APK build — 1 Jan 2027

- Manual workflow run #1 completed successfully on `main` at commit `6704e7ce1680f7b007f37bc5bdf8e990b3c1613b38a39f7c46ac194f3529f144` using versionName `0.4.8` and versionCode `5`.
- Production keystore validation, signed Release APK assembly, `apksigner` signature verification, and SHA-256 checksum generation all passed.
- Artifact `Bink-Converter-0.4.8-signed` uploaded successfully (1,083,405 bytes; expires 31 Jan 2027).
- The owner installed and tested the production-signed APK on-device on 1 Jan 2027. App identity/version/signature continuity and normal app operation were confirmed. The signed artifact is validated and ready for GitHub Release publication.
- Workflow run: https://github.com/gusndem1980-dev/Bink-converter/actions/runs/53078563276


## Production APK device verification — 1 Jan 2027

The owner confirmed the signed production APK was installed successfully and the app remains normal. App identity, version, signature continuity, and overall operation matched expectations. Device validation is complete; next development work is UI/theme refresh on `feat/ui-theme-refresh`. The signed Actions artifact has been validated; publishing the GitHub Release is a separate remaining publication step.


## Brand icon integration — in progress

- Owner supplied the official Bink Converter logo artwork (red Gothic monogram with the `bink converter` wordmark).
- For launcher legibility, the red monogram is extracted as an Android VectorDrawable foreground on a graphite adaptive-icon background. The full wordmark is retained as the source brand artwork for future splash/About placement; the tiny wordmark is intentionally not forced into the launcher icon.
- Manifest now references the adaptive launcher icon. UI theme and Convert screen layout remain separate follow-up work; conversion engine/defaults are unchanged.


## CI artifact packaging update — 1 Jan 2027

- Updated `.github/workflows/android.yml` to upload two APK artifacts on push/workflow_dispatch: `bink-converter-debug` and `bink-converter-signed-release`.
- The signed artifact uses the already configured production secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`; keystore bytes remain runner-local and are never committed.
- Pull-request runs intentionally build/upload Debug only, so fork PRs do not require production signing secrets.
- CI signed preview is versionName `0.4.9-ci`, versionCode `6` (following installed production v0.4.8 / code 5). The workflow change is committed; its first run and device verification are pending.


## M2.4.9 UI refresh — implementation committed, CI/device validation pending (1 Jan 2027)

- Rebuilt the Android Convert screen in native views using Dark Graphite surfaces, Electric Blue accents, slate cards, and the supplied launcher monogram.
- Main screen now groups source selection, FPS, encoding mode, target, quality sliders, and audio toggle into a compact settings card.
- Experimental encoder options and CSV profiling are grouped under a collapsed Advanced Settings section. Controls remain present and retain their existing default OFF states; audio remains ON.
- Added dedicated Convert and Conversion Result cards, progress display, result summary, and separate BIK/CSV export actions.
- Added selected MP4 display name and live quality slider labels. Target-mode visibility and mutually exclusive Exact IDCT/refinement logic remain.
- Switched app theme to native dark Material for dialogs; status/navigation bars match the dark shell.
- No encoder, JNI, audio, mux, rate-control, conversion, or export logic was intentionally changed. CI build and physical-device regression are pending; do not merge until verified.
