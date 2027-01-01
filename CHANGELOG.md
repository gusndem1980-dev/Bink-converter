# CHANGELOG — Bink Converter

Riwayat berdasarkan source repository, README desktop yang dipertahankan, commit Git dan catatan uji pemilik sampai 28 Desember 2026. **BUKAN daftar GitHub Release resmi**. M0/M1/M2 adalah milestone eksperimen; Gradle APK masih 0.4-conversion-preview (versionCode 4). Versi dan release berikutnya hanya diisi jika benar-benar dikerjakan.

- **Verified source**: perubahan tertulis di README baseline atau Git commit.
- **Archive-only / evidence limited**: nama arsip/sampel tercatat pada histori, isi/diff tidak dapat diverifikasi pada sesi handoff. Tidak menebak fitur atau hasil per versi. Beberapa arsip pra-GitHub tidak dapat dibuka kembali karena referensi file tidak cocok; jika dibutuhkan, pemilik dapat menyediakan ZIP/README asli.
- Hasil GTA/Android lengkap, termasuk kegagalan, lihat [TEST_RESULTS.md](TEST_RESULTS.md).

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

## M2.4.3r — Single pass and per-pass diagnostics (preview)

M2.4.3r preview — **Single pass (no retry)** + per-pass diagnostics. Checkbox default OFF, visible only for Video bitrate / Target file size; Auto default unchanged (up to 2 passes, same correction, same 90% saturation heuristic and 8% tolerance). With Single-pass ON, exactly one candidate is attempted, no second encode even if outside tolerance; completed result still exportable, warning explicit `single_pass_limit` unless target already within tolerance. Quality/Lossless unchanged (1 pass). Native C++ encoder/bridge, quant/error bounds, bitrate feedback logic, audio, FPS/resolution and bundle/refine defaults unchanged. No automatic retry heuristic adjustment before first-pass evidence, no strict target cap.

Each completed attempt records an immutable `RateDiagnostics.PassRecord`; only closest complete output and its full frame/plane profile are kept. Failed retry records requested rate, elapsed and reason, no fabricated size or q statistics. UI reports attempts/limit, selected pass and each pass's requested/actual kbps, total MB, deviation, elapsed and q0 count. CSV footer adds `max_passes`, `single_pass_mode`, and `pass_N_*`: status, selected, requested video kbps, elapsed, decision, video/total/mux bytes, native times, target/actual metric bytes, signed deviation, desired video bytes after mux, rate/q/flags statistics and next requested bitrate only when retrying. Quality/Lossless omit target/q diagnostics. Video bitrate deviation uses video-only bytes; size mode uses muxed total. Profile OFF still displays summaries.

Host checks: existing retry and saturation regression and new single-pass/auto/quality, within-tolerance priority, best pass metadata, failed retry, target metric and footer tests PASS (JVM). `tests/check_pass_history.py profile.csv` validates selected rows and per-pass footer, pass limits, selected flag, failure, metrics, flags, next target and closest-error selection. During implementation, five synthetic profiles generated via Java serializer passed (single, second selected, first retained, failed retry, within tolerance); source revalidated after workspace maintenance. Local Android SDK/Kotlin build not available. **Hasil handset M2.4.3r (28 Desember 2026):** [Android CI #43](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52282212668) SUCCESS. Benchmark Full HD 1920×1080, 894 frames/14,9 s, 60 fps, target 20.000 kbps, Bundle/Refine/Actual Feedback/Single pass/CSV ON, Motion OFF, audio Q100 stereo ON. Konversi, ekspor dan GTA V dilaporkan normal; audio/stereo/sync terpisah belum dirinci. Screenshot diambil setelah ekspor (status `Export complete` menggantikan ringkasan); data diambil dari CSV yang diekspor. Video-only 59.365.168 bytes, mux 755.040 bytes, total 60.120.208 bytes (60,12 MB); actual video 31.873,916 kbps (~31.874), deviation +59,37%; elapsed 220.165 ms (3:40), native video 204.479 ms, 1/1 pass, selected 1, stop `single_pass_limit`. Rate q0–56; q0 716/894 frames (80,09%), payload 51.508.604/59.361.544 bytes (86,77%), q99=0, flags=0. `tests/check_pass_history.py` PASS; 2.682 rows, 894 frames, 15 keyframes; frame/plane/bit sums, padded block totals and quant histograms consistent. No exported BIK supplied for independent header/decode/audio verification.

**Evaluasi:** compared with M2.4.3 Auto benchmark (58.876.396 bytes, 378.355 ms, 2 passes), explicit single pass is 158.190 ms faster (−41,81%) at +1.243.812 bytes (+2,11%) and +3,34 percentage points target deviation. Selected 2-pass output was smaller, so retry had a plausible size benefit; previous Auto first-pass CSV was unavailable, and this is a separate run. Current first-pass q0 frame/payload shares are below existing 90% thresholds, so no evidence that saturation skip is broken. M2.4.2 legacy feedback was still faster/smaller at this infeasible benchmark (58,88 MB, 3:13, 1 pass); actual feedback ON remains opt-in for feasible targets (M2.4.3 40 Mbps −0,05369%, one pass). Do not lower automatic saturation threshold based on one source or silently reduce quality/FPS/resolution. BIK-002/004/005 remain OPEN; no strict cap.

## M2.4.3 — Rate-control diagnostics (preview)

M2.4.3 preview — **Rate-control diagnostics + Experimental Actual-size Rate Feedback (test)**. Default experiment OFF; checkbox hanya tampil di mode Video bitrate/Target file size dengan Bundle Compression ON. Legacy rate feedback tetap identik saat OFF. Saat ON, native controller memakai actual frame bytes dan actual cumulative bytes alih-alih legacy bundle estimate; pemilihan quant dapat berubah sehingga bukan representasi lossless dan perlu GTA regression. CLI `actual-refine-bundle-kbps=20000` (prefix actual- sebelum refine-/bundle-, wajib bundle + bitrate). Tidak mengubah quantizer anchors, error bounds, audio pipeline, FPS/resolusi, keyframe policy, motion search, bundle coding, atau target tolerance 8%. Tidak ada strict cap baru.
 
Native snapshot per successful pass via JNI `rateStats()`: frame count, q0/q99 frames, total frame payload bytes, q0/q99 payload bytes, 90% saturation flags, min/max rate q; reset per invocation, publish after output finalize. App memvalidasi snapshot terhadap frame count+BIKi header dan file length, menampilkan statistik selected pass, actual video-only MB serta audio/mux overhead MB, dan menyimpan footer `rate_frames`, `rate_floor_frames`, `rate_ceiling_frames`, `rate_payload_bytes`, `rate_floor_payload_bytes`, `rate_ceiling_payload_bytes`, `rate_flags`, `rate_q_min`, `rate_q_max`, `actual_rate_feedback`, `retry_stop_reason`, `mux_overhead_bytes`, `selected_requested_video_kbps`. `RateDiagnostics.java` pure-JVM policy retains closest completed output, max 2 passes and existing 90% frame+payload saturation heuristic; skip when insufficient measured video budget or corrected bitrate unchanged, reason visible. q0 observed output only for current conversion, not guaranteed theoretical minimum. Advice is explicit; no automatic change of FPS/resolution/quality.

**Benchmark handset M2.4.3 — 28 Desember 2026:** [Android CI #40](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52248955090) SUCCESS; conversion/CSV checks PASS, GTA V dilaporkan normal (audio/stereo/sync terpisah belum dirinci). Source Full HD 894f/14,9 s, 60fps, target 20.000 kbps, Bundle ON, Intra Refinement ON, Actual-size Feedback ON, Motion OFF, CSV ON, stereo Q100. Output 58.876.396 bytes, video-only 58.121.356, mux 755.040, 31.206 kbps (+56,0%), **378.355 ms (6:18), 2 passes**, selected pass 2 (native target 10.000 kbps), stop reason max_passes. Selected pass q0=894/894 frames and 100% payload (flag 1). Relative M2.4.2 (193.507 ms, 1 pass): output/video bytes identical, selected native time 181.510 vs 180.768 ms, wall-time +184.848 ms (+95,52%). No benefit versus M2.4.2 at this requested target. This is a **performance regression / saturation retry watch**, not an in-game failure. Actual feedback remains opt-in OFF. CSV internal checks PASS (2.682 rows, 15 keyframes, exact plane/block/bit/histogram/refinement counts); no output BIK supplied for byte-by-byte verification. First-pass stats and output size unavailable because previous code only exports selected-pass CSV; do not claim first pass was already saturated or that retry was certainly redundant within M2.4.3.

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.

See [TEST_RESULTS.md](TEST_RESULTS.md).

## M2.4.2 — Intra AC Refinement (preview)

M2.4.2 preview — **Experimental Intra AC Refinement (test)**, default OFF, tidak aktif untuk Lossless/Quality 100. Dua langkah terisolasi: seleksi quantizer Intra DCT menggunakan exact integer IDCT (range 1–254, peak/MSE preset tidak dinaikkan) alih-alih floating approximation; lalu pada blok type 5 yang sudah dipilih, ranking AC lemah menurut amplitudo dequantized, uji maksimal enam prefix (1/2/4/8/16/32), zero AC hanya bila hemat minimal 3 bit payload dan exact reconstruction lolos range 0–255, source peak/MSE serta delta peak ≤ min(8, 0,4×maxError), delta MSE ≤ min(16, 0,25×maxMse). DC/quant dijaga pada tahap pruning; gate awal dapat memilih quant berbeda dari M2.4.1. Tidak mengubah audio, mode motion search, rate limit, FPS, resolusi atau baseline bundle. Karena referensi bisa berubah, total ukuran/PSNR tidak dijamin membaik; bukan lossless representation seperti M2.4.1. CLI `refine-bundle-kbps=20000`; CSV tambahan `intra_pruned_blocks`, `intra_removed_ac`, `intra_saved_bit_count` (penghematan lokal estimasi payload, **bukan** penghematan total file). Profil footer `# intra_refine=true/false`.

**Benchmark M2.4.2 (28 Desember 2026):** [Android CI #38](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52246096198) SUCCESS; konversi handset PASS, CSV internal checks PASS, GTA V dilaporkan lancar (audio/stereo/sync terpisah belum dirinci). Full HD 60 fps, 894 frames (14,9 s), 20.000 kbps, Bundle ON, Intra AC Refinement ON, Motion Inter OFF, CSV ON, audio stereo Q100. Output 58,88 MB (58.876.396 byte), aktual 31.206 kbps (+56,0%), 3:13 (193.507 ms), 1 pass. M2.4.1 59,02 MB/31.282 kbps/4:50 (290.840 ms): total size −0,24%, video bytes −0,24%, waktu −33,47%, native video 274.778→180.768 ms (−34,21%). Seluruh 894 frame rate_q=0; target masih saturasi. Intra DC+AC 62,82% payload; 243.213/3.789.558 blok Intra (6,42%) dipruning, 348.027 AC terhapus, penghematan payload lokal 1.692.559 bit (≈211,6 kB), bukan delta file. **Tidak menjadikan eksperimen default**: satu benchmark perangkat, host 75f sebelumnya +1,45% ukuran; perlu A/B lintas source, visual/audio/sync dan device sebelum promosi.

**Rencana awal M2.4.3 (sebelum implementasi):** rate-control feasibility/floor diagnostics. Mengingat seluruh frame rate_q=0, tambah pelaporan minimum terukur untuk jalur/preset yang dipilih, bedakan target video dan total mux, pertahankan stop retry ketika saturasi, rekomendasikan alternatif eksplisit (misalnya 30 fps atau resolusi lebih rendah jika kelak tersedia) tanpa otomatis mengubah FPS/resolusi/quality bounds. Target 20.000 kbps pada source ini berarti ~37,25 MB video, ~35,9% lebih kecil dari 58,12 MB aktual; feedback/rate estimator sendiri tidak dapat menjamin selisih tersebut. Optimasi coding lanjutan hanya setelah profil dan regresi; pertimbangkan memisahkan exact IDCT gate (performa) dari AC pruning (penghematan marginal), uji A/B terisolasi sebelum keputusan default.

Lihat [TEST_RESULTS.md](TEST_RESULTS.md).

## M2.4.1 preview — 28 Desember 2026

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

## M2.4.0 preview — 28 Desember 2026

M2.4.0 Android CI #34 SUCCESS; handset 1080p60 benchmark (894 frame, 14,9 s) 82,22 MB / 43.739 kbps / +118,7% / 5:02 / satu pass. Tester "In game lancar", audio/sync tidak dirinci terpisah. Export CSV PASS, terverifikasi 2.682 row dan ukuran video 81.463.400 byte. Rate q 0 pada semua frame; type+motion 52,62% payload, intra DC+payload 44,97%, native video 290,147 dari 302,373 s. Diagnosis dan rincian [TEST_RESULTS.md](TEST_RESULTS.md).

M2.4.1 berikutnya: bit-cost / rate estimator dan eksperimen isolated compact type/motion bundle yang lossless secara representasi (default OFF; decoder reconstruction exact), tanpa mengubah audio, motion search, quality limits, resolusi atau FPS. Prioritas berdasarkan hasil CSV nyata, bukan mengejar inter residual marginal. Target tetap belum tercapai; metadata saja tidak cukup untuk menjamin 20.000 kbps.

M2.4.0 preview (28 Desember 2026) — Compression Profiling opt-in, default OFF. Tidak ada perubahan pilihan blok, kuantisasi, rate controller, audio, FPS, resolusi, atau default stable. CSV dari pass yang dipertahankan: tiga baris per frame (Y/U/V), key/delta, effective rate q (−1 bila bukan rate control), maxQuant/error/MSE, ukuran frame/plane, histogram tipe blok 0–9 dan quant 0–15 intra/inter, serta bit aktual per bundle (tree, type, color, pattern, motion, DC intra/inter, run, payload DCT intra/inter termasuk quant, run flags, alignment). Frame overhead 4 byte dan header/index kontainer bukan bagian plane. Color bundle mencakup banyak jenis blok; RAW type 9 menyumbang 512 bit per blok pada color payload, bukan total per-blok termasuk bundle overhead. Timing native frame/plane dalam µs; plane paralel sehingga waktu plane tidak dijumlahkan sebagai wall time. Footer komentar # mencatat elapsed Android, decoding video/audio, selected native video/audio-mux, selected/attempted pass, output bytes dan setting; tidak berisi path/nama sumber. CSV diekspor terpisah melalui SAF. Profiling menambah overhead yang perlu diukur.

Host PASS dengan g++ C++17; fixture sintetik 320×240 30 fps 18 frame: Q50, Q100 native lossless, stable 5000 kbps, motion 5000 kbps; baseline M2.3.9, M2.4.0 OFF dan ON byte-identik semua. Fixture noisy 1920×1080 60 fps 6 frame: stable dan motion 20.000 kbps ON byte-identik M2.3.9; FFmpeg decode byte-identik dengan dump rekonstruksi native. CSV validator PASS seluruh fixture dan serial Q50: jumlah bit bidang = plane bytes × 8, jumlah plane + 4 = frame bytes menurut index BIKi, jumlah blok dan histogram quant konsisten. Path collision rejected. Existing temporal tests PASS (10.001 temporal, 1.000 sampled score, moving/DC/AC/edge gates). Android CI dan export CSV telah PASS; laporan in-game normal; audio/sync terpisah dan overhead ARM64 terkontrol belum diverifikasi.

Tes perangkat: APK M2.4.0 preview, MP4 Full HD benchmark yang sama, output 60 fps, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Compression profiling ON, audio Q100 dan stereo ON. Konversi, export BIK dan profil CSV, uji GTA (visual/audio/sync), kirim CSV dan screenshot status. Baseline pembanding stable M2.3.7r 82,22 MB/43.739 kbps/4:44. Belum ada klaim target 20.000 tercapai. Analisis profile nyata sebelum M2.4.1; jangan mengaktifkan pressure spatial lama yang menyebabkan ghosting.

## M2.3.x — Android, urutan terbaru dahulu

### M2.3.9 preview — 27 Desember 2026 checkpoint
[Commit 37a062b3fb35](https://github.com/gusndem1980-dev/Bink-converter/commit/37a062b3fb35befed8ee6c0999b5376c70b5ce35c9b04e6a9ce456bd7a27430c), [CI #31](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51967351157), SUCCESS.
- Experimental Motion Inter DCT opt-in untuk bitrate/size: shortlist legal shifted references ±4, sampled score SIMD, full 64-pixel comparison tiga kandidat, residual transform exact reconstruction gate dan estimated cost margin. Tambahkan motion residual count melalui JNI/UI. Native `motion-kbps=`, pertahankan `inter-kbps=` dan default `kbps=`.
- Native regression + FFmpeg exact PASS, ukuran lokal campuran. Stable mode byte-identik pada fixtures. GTA test 28 Desember: tester menyatakan normal; audio/sync tidak dirinci terpisah. 82,07 MB, 43.660 kbps (+118,3%), 5:04, 1 pass, Inter 16.961/AC 16.798/motion 2.091. Ukuran hanya turun 0,02 MB dari M2.3.8, waktu +8 s: tetap opt-in, bukan stable/final. Next M2.4.0 profiling rate floor.

### M2.3.8 preview
[Commit dbea383f8354](https://github.com/gusndem1980-dev/Bink-converter/commit/dbea383f8354d8d83bbb7db1d6a91c53c718cd07a41352cd2981786fe630d767), [CI #30](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51964615877).
- Opt-in center DC/AC residual hanya setelah stable temporal reject, bounded reconstruction dan cost margin; type 7, count Inter/AC, no change audio/timing/default. Native CLI `inter-kbps=N`.
- GTA visual/audio PASS. 1080p60 20k target → 43.672 kbps, 82,09 MB, 4:56 satu pass, Inter 15.061/AC 14.900. Savings 0,16%, time +12s dibanding recovery; tetap opt-in.

### M2.3.7r recovery preview
[Commit b5053a47fe6b](https://github.com/gusndem1980-dev/Bink-converter/commit/b5053a47fe6bd8cfdfe946f955975181d0c2e493c6d07579ef7d4b61219a2776), [CI #29](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51962094180).
- Restore M2.3.6 block decisions, spatial reconstruction, quality range. Hapus efek pressure/center preference dari jalur stable; pertahankan rate flags dan skip saturated retry, time/pass UI; tambah regression displaced match.
- GTA visual PASS; 82,22 MB, 43.739 kbps, 4:44 satu pass. Stable fallback. Target gagal.

### M2.3.7 preview — visual regression, **do not use as stable**
[Commit 6c7fd801551b](https://github.com/gusndem1980-dev/Bink-converter/commit/6c7fd801551bf534663e7398356abd56b3eeec8bd97ff34232f85aa0f1ef8b08), [CI #22](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51960456789).
- Rate-pressure spatial compression, bounded center-first motion preference, extended rate range; native rate flags, saturation measurement, skip futile retry, conversion time, pass count.
- 78,63 MB, 41.810 kbps, 1:16; GTA **FAIL** shadow/pixel tertinggal. Rate/status/timing yang berguna dipertahankan di recovery, prediksi/rekonstruksi dikembalikan. Jangan reintroduce tanpa isolated test.

### M2.3.6 preview
[Commit 6826ee0dc42f](https://github.com/gusndem1980-dev/Bink-converter/commit/6826ee0dc42ffb8e13e8abba0d0e224f006cc82f253205f71a76097b3622cdfa), [CI #15](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51955697319).
- Prune temporal search tanpa mengubah deterministic raster tie break; bulk-copy YUV rows/stride, toleransi pembulatan microsecond timestamp 60 FPS, regression test.
- 1080p60 target 20k; GTA PASS, 43.739 kbps, 82,22 MB, 9:23; target tidak tercapai. Baseline visual untuk recovery.

### M2.3.5.2 preview
[Commit f887cd80ffed](https://github.com/gusndem1980-dev/Bink-converter/commit/f887cd80ffed73c935909275850426af11d1d3a5f5f73c0dab052c816d485e09).
- Measure video bitrate and final mux size, retry target sekali, retain closest completed output, tampilkan deviation dan actual output; jaga storage Quality/Lossless.
- Sample 30 fps target 5000 → 5000 kbps; 10000 → 9694; size target 7 → 6,88 MB. Quality 50/100 dilaporkan lulus.

### M2.3.5.1 preview
[Commit 8470ba2c80ac](https://github.com/gusndem1980-dev/Bink-converter/commit/8470ba2c80acf34a8d819180ec3aadbfc01dd965cc612de489289caeb58df145).
- Pisahkan Lossless dari maksimum visual quality. Peringatan ukuran sangat besar, q100 exact YUV sebagai mode khusus; Q100 visual menjadi q99.

### M2.3.5 preview
[Commit 3873f9cd853e](https://github.com/gusndem1980-dev/Bink-converter/commit/3873f9cd853e5ebd6df1b7c710596dfbdd80e41b1b8160ce84703550c4ea6b80).
- Mode Quality, Video bitrate dan Target total-size approximate pada Android.

### M2.3.4
[Commit ae61a88b6bbc](https://github.com/gusndem1980-dev/Bink-converter/commit/ae61a88b6bbc24f2e900aeedff94dee89e5791d7dff07218eeb430e1435d77e4).
- Enable bounded temporal prediction pada Android, mempertahankan fast DCT dan parallel planes.

### M2.3.3
[Commit d6829caa32a2](https://github.com/gusndem1980-dev/Bink-converter/commit/d6829caa32a2b760736cde87068b8d28381cdc7b7c4223482a07200a432df63b).
- Enable parallel Y/U/V plane encoding Android, native join per frame.

### M2.3.1
[Commit 492c52f371e8](https://github.com/gusndem1980-dev/Bink-converter/commit/492c52f371e823a4811c1369e079a47447f5675381ef254794fb3d3181484578).
- Enable separable fast DCT pada Android; catat durasi native stage.

Versi M2.3.2 atau M2.1/M2.2 tidak tercatat sebagai milestone di Git history yang diperiksa; tidak mengisi changelog fiktif.

## M2.0.x — Port MP4 Android

### M2.0.6 preview
[Initial source commit fc55d27c04a1](https://github.com/gusndem1980-dev/Bink-converter/commit/fc55d27c04a15bc38e10e58706bdf5d6cfcc6619b5760db7ca941309145f4347).
- Snapshot pertama source Android yang dapat diaudit di repo: Kotlin UI, SAF, MediaExtractor/MediaCodec, video CFR/YUV, PCM timeline/audio, JNI binkbridge C++17, convert/export, cancel/progress, baseline desktop, native/test fixtures, Android workflow.
- Perbaikan CI setelah import: Ubuntu 24.04, SHA-256 Git object format dan exact commit checkout (`6e457ab356d9`, `7a18d0d726d0`), hilangkan obsolete SDK tools installer (`f244d39d1eb6`). Pengguna mengonfirmasi Android CI sukses dan konversi in-game normal. Tidak menyamakan debug artifact dengan release.

Versi awal Android sebelum repo: **M2.0.1**, **M2.0.3**, **M2.0.4-preview**, **M2.0.5-preview** masing-masing tercatat sebagai ZIP pengembangan, **M2.0.6-preview** diimpor ke repo. Detail delta tiap ZIP belum dapat diverifikasi; jangan menganggap fitur tertentu berasal dari versi tertentu hanya karena urutan nama. M2.0.2 tidak tercatat. Target fase ini adalah port desktop ke Android dengan native decode/JNI dan aplikasi converter.

## M1.15.x — Desktop MP4 integration

Referensi [baseline/README.md](baseline/README.md) (isi tersimpan dalam source initial).
| Versi | Perubahan terverifikasi | Catatan |
|---|---|---|
| M1.15.5 | JSON stage/weighted progress, encoder FPS/ETA, SIGINT/SIGTERM cancel group dan temp cleanup | POSIX, test silent/4-pass/cancel |
| M1.15.4r | Gunakan structural dummy BIK untuk estimasi audio overhead, hindari satu full video probe | audio tetap dua encode, hard size refuses overshoot; sample decode PASS |
| M1.15.4 preview | MP4 converter mode bitrate dan target bytes fast/precise/hard; audio overhead Q0 encode + mux | compile/syntax pass, E2E test timed out |
| M1.15.3 | Normalisasi PTS ke video start, CFR, positive audio offset silence dan negative trim | desktop delayed audio test |
| M1.15.2r3 | Optional SSE2/NEON motion score dengan fallback scalar, default tidak berubah | 100k host comparisons, ARM64 runtime belum diuji |
| M1.15.2r2 | Early intra DCT candidate rejection via exact bit cost, cache inter cost | output identik short fixture |
| M1.15.2r | Exact co-located fast path, progress tiap 30 frame | regression identik |
| M1.15.1 | FFmpeg decode MP4 → raw YUV/PCM, encode/mux native, quality/fps/audio options; output publish tanpa overwrite | desktop prototype, synthetic stereo/silent host PASS |

M1.15.4r dan .5 arsip juga tercatat. Tidak ada klaim port Android pada fase desktop.

## M1.14.x — Native Bink audio dan kompatibilitas

Referensi [baseline/audio/README.txt](baseline/audio/README.txt) dan arsip/laporan pengujian.
| Versi | Bukti dan status |
|---|---|
| M1.14.9r | Native streaming audio mux, mempertahankan preload 18 nonempty packet, video index streaming, 44.1kHz mono/stereo input native, pad/truncate, output .partial rename. Q0/Q100 byte-identik hasil GTA-tested M1.14.9; 30/60s host PASS (repeat sample), GTA extended pending. |
| M1.14.9 | Baseline audio yang GTA-tested, Python postprocess preload 18 nonempty packets; Q0/Q50/Q100 output fixture tercatat. Detail tambahan tidak diasumsikan. |
| M1.14.8r2 | ZIP dan sample A/B BIK/reference MP4 tercatat; diagnostic iteration, detail delta belum diverifikasi. |
| M1.14.8r | ZIP diagnostic, fixture preload dan RAD-audio untuk diagnosis; tidak mengasumsikan hasil final tiap fixture. |
| M1.14.8 | Fixture speech/music BIK/reference MP4 tercatat; audio compatibility test. Exact source diff belum tersedia. |
| M1.14.4–M1.14.7 | ZIP gabungan audio M1.14.4-7, sample mono/stereo; detail masing-masing revisi belum diverifikasi. |
| M1.14.3 | ZIP audio tercatat, detail delta belum diverifikasi. |
| M1.14.2 | ZIP audio tercatat, detail delta belum diverifikasi. |
| M1.14.1 | ZIP analysis tercatat, detail delta belum diverifikasi. |

Riwayat tester fase audio: pernah mengalami kontinu tone, menguji mono/stereo, lalu konfirmasi native stereo dua channel normal/tidak patah dan sample A/C normal. Hubungkan per build hanya jika ada screenshot/source evidence; jangan mengaitkan laporan ke versi tanpa kepastian.

## M1.13.x — Quality, rate control dan optimasi encoder

Referensi [baseline/video/README.txt](baseline/video/README.txt).
| Versi | Perubahan terverifikasi / status |
|---|---|
| M1.13.6e | Optional ARM64 NEON residual motion score, scalar fallback, same integer score/order; ARM64 runtime validation pending pada saat itu. |
| M1.13.6d | Optional parallel planes (Y caller, U/V async; stream Y,V,U), atomic stats, satu session. |
| M1.13.6c | Optional coarse-to-fine cross search untuk Inter AC residual motion, tidak menjamin optimal; default exhaustive. |
| M1.13.6b | Optional separable fast forward DCT; floating summation dapat mengubah output; exact reconstruction di 6-frame HD sample. |
| M1.13.6 | Reuse intra DCT candidate, prune temporal by partial error. |
| M1.13.5 | Fixture A–E dan long A tercatat dalam histori; tidak tersedia source changelog yang memastikan perubahan. |
| M1.13.4 | Optional scene detection sampled luma MAD, threshold/gap dan lookahead untuk flash. |
| M1.13.3r | Accelerated correction/bracket midpoint, up to 4 passes; hard size rejects oversized. |
| M1.13.3 | CLI target bytes fast/precise; fast one encode, precise up to four passes, closest result, stop within 2%; bukan per-frame two-pass. |
| M1.13.2r | Initial quality heuristic, remaining budget feedback, smoothing, q step cap; tolerance 5%; sample host pass. |
| M1.13.2 | Experimental single-pass `kbps=` feedback q0–99; tolerance 10%, no guarantee. |
| M1.13.1 | Slider q0–100, piecewise interpolation preset limits; q100 lossless, q99 DCT; no monotonic size guarantee. |

## M1.12.x — DCT dan reconstructed prediction

| Versi | Perubahan terverifikasi |
|---|---|
| M1.12.6r3 | Adaptive Inter AC quantization 0–15, experimental. |
| M1.12.6r2 | Optional ±4 residual motion search, q0, compare center + best candidate. |
| M1.12.6r | AC gate after exact alternatives, cost margin 40 bits, DC path tetap existing; q0 zero vector. |
| M1.12.6 | Experimental full AC residual, q0 zero vector. |
| M1.12.5 | Experimental DC-only INTER_BLOCK q0 zero vector. |
| M1.12.4 | Experimental lossy skip/motion on reconstructed reference, periodic keyframes, per-block error bounds. |
| M1.12.3 | Integer reconstruction, exact YUV reference buffer, recon dump, all-keyframe lossy. |
| M1.12.2 | Adaptive intra quant 0–15, ultra/high/balanced/low/lossless presets; approximate gates. |
| M1.12.1 | Full 63 AC positions dan hierarchical significance/cost fallback; q0. |
| M1.12 | Experimental low-frequency intra DCT dc+3 AC, all-keyframe lossy; fast/quality lossless. |

## M1.0–M1.11 — Container dan lossless encoder

| Versi | Perubahan terverifikasi / status |
|---|---|
| M1.11 | Lossless RUN scan 0 / vertical serpentine, DP literal/repeat, RAW fallback. |
| M1.10 | Sample C/D BIK tercatat; exact delta tidak ada pada baseline README. |
| M1.9 | Explicit terminal EOF index (N+1), shifted frame offsets, strict inspector. |
| M1.8 | Fast radius 2/pattern first, Quality radius 4/motion first, keduanya lossless. |
| M1.7 | Adaptive exact motion before PATTERN untuk changed nonflat, size/speed tradeoff. |
| M1.6 | Fixed-size block/row memcpy, early-exit memcmp, bitstream sama. |
| M1.5 | Exact integer MOTION, signed vector bundle, ±4 inbounds. |
| M1.4 | Lossless two-color PATTERN dan pattern bundle. |
| M1.3 | All-SKIP rows, prefetch nonempty color bundle, per-plane temporary row. |
| M1.2 | Support even heights termasuk 1080, constant uniform type bundle, edge replicate. |
| M1.1 | Experimental silent BIKi streaming + periodic keyframe, seekable YUV. |
| M1.0 | ZIP Bink-M1.0 tercatat; detail perubahan pra-baseline belum diverifikasi. |

## M0.x — Eksplorasi awal

Arsip **M0.3**, **M0.4**, **M0.5**, **M0.6** tercatat sebagai ZIP; prototipe pra-GitHub. Isi perubahan individual belum dapat diaudit pada checkpoint; jangan menandai fitur/kompatibilitas tiap versi tanpa source README/diff. Jika arsip tersedia kembali, lengkapi baris berdasarkan bukti. Tidak ada data terverifikasi M0.1/M0.2.

## Rencana, bukan changelog yang sudah selesai

M2.4.x → compression profiling/R&D; M2.5.x → performance/storage/reliability; M2.6.x → feature completion; M3.0 → UI/UX; M3.1 → QA/beta/RC; standalone final (nomor 1.0.0 usulan); integrasi GTA5 Tools opsional setelah standalone. Lihat checklist [ROADMAP.md](ROADMAP.md). Jangan menambahkan "Fixed" atau "Released" sebelum commit/test/publikasi terbukti.

## Format entry versi berikutnya

- Versi/milestone, tanggal, commit dan build link.
- Added / Changed / Fixed / Disabled atau rollback + alasan.
- Test host, Android CI, Android conversion, GTA visual/audio/sync — pisah status.
- Ukuran, bitrate, durasi/pass, source/settings dan limit/risk; known issues yang ditutup/dibuka.
- Gate selanjutnya. Simpan versi gagal sebagai catatan, bukan menghapusnya.


**Rencana awal M2.4.4 (sebelum implementasi):** pertahankan summary konversi setelah ekspor BIK/CSV, pisahkan status ekspor dari hasil terpilih agar bitrate/ukuran/deviation/waktu/pass tetap terbaca. No native or retry-policy changes; preserve Auto and explicit Single pass. Validate Target file size on same benchmark (75 MB decimal, 60fps, Bundle/Refine/Actual Feedback ON, Motion OFF, Single pass OFF, CSV ON, stereo Q100), 8% tolerance applied to muxed total; compare 40 Mbps regression where needed and report separately visual/audio/sync. Test both exports, cancelled export and subsequent conversion (no stale summary). Feasible-target OFF/ON A/B, other sources/devices and compression work (separate exact-IDCT gate vs AC pruning) remain pending.


## M2.4.5 Preview — 30 Desember 2026

- Added isolated optional Exact IDCT-only mode, distinct from combined Intra AC Refinement.
- Android CI #49 succeeded; handset 1080p60/75 MB target test completed in one pass at 73.10 MB (−2.54%), 2:55. Tester reports GTA V playback normal.
- CSV confirms Exact IDCT-only active and all AC-pruning counters zero. No default changes; broader source and audio/sync QA remain pending.


## M2.4.5 — 20 Mbps floor diagnostic (30 Desember 2026)

- Recorded Exact IDCT-only handset test: 1080p60, 20 Mbps request, final 59.014 MB / 31,280 kbps (+56.40%), 5:07, two passes.
- CSV shows selected pass at q0 on all 894 frames; Exact IDCT-only active and AC pruning counters zero. GTA V playback reported normal.
- No default or quality-limit changes. Further work should improve floor detection/retry policy and test a different source.


## M2.4.6 Preview — Near-Floor early stop (30 Desember 2026)

- Added native near-floor flag (80% frames and 85% payload at q0) and retry-stop reason; UI explains that target was not reached and retry was skipped.
- Added Java policy validation, backward-compatible CSV checker, and CSV policy marker `near80_payload85_v1`.
- Android CI #70 SUCCESS: policy, conversion/export display, isolated intra-mode tests, debug APK build and artifact upload all passed.
- Handset CSV: 1080p60/14.9 s, 20 Mbps request; near-floor triggered at 717/894 q0 frames and 86.81% q0 payload; one pass, 60.28 MB output, 31,996 kbps, +59.79%, 2:43. It avoids an unproductive retry but does not meet the requested bitrate.
- Exact output's GTA V playback, separate audio/sync and alternate-source validation are pending. Experimental feature remains opt-in; no merge or release yet.


## M2.4.7 Preview — Frame accounting diagnostics (30 Desember 2026)

- Added extractor sample, MediaCodec output image, YUV spool frame, source duration/FPS, first/last PTS, and duration-based expected frame estimates.
- Added frame accounting summary to conversion result and metadata to profile CSV.
- Added pure-Java frame estimate tests to Android CI.
- No encoder, rate-control threshold, frame scheduling, or audio behavior changes.
- Android CI #89 SUCCESS; debug artifact uploaded.
- Device validation with the 893-vs-881 source sample is pending.


## Frame accounting correction preview — 31 Desember 2026

- Fixed nearest-frame duration estimation to avoid a phantom frame caused by millisecond-rounded track duration.
- Final-frame padding now stops at the calculated target frame count.
- Added regression tests for 14.667 s at 60 fps (880 frames) and 30 fps (440 frames), plus 14.883333 s at 60 fps (893 frames).
- No encoder, rate-control threshold, or audio behavior changes.
- Android CI #96 SUCCESS; device validation pending.


## M2.4.7 preview — final-frame fix device-validated (31 Desember 2026)

- Corrected duration-based frame rounding and final-frame padding.
- Regression test and Android CI #96 passed.
- Handset CSV confirms exact 880-frame accounting across extractor, MediaCodec, YUV spool, and native encoder.
- GTA V playback confirmed normal/smooth; no reported audio or visual defect.
- Remaining limitation: target bitrate/size precision; two-pass retry improved deviation to +12.60% but did not reach the 20,000 kbps request.


## M2.4.8 Preview — opt-in adaptive early-stop policy (31 Desember 2026)

- Added experimental early-stop checkbox for >=80% q0 frames and >=83% q0 payload.
- New policy is opt-in and OFF by default; existing floor and near-floor thresholds remain unchanged.
- Added native threshold helper, C++ tests, Java policy tests, and CSV metadata.
- No changes to encoder quantization limits, frame handling, audio path, or BIK output format.
- Android CI #107 SUCCESS; debug APK artifact uploaded.
- GTA V validation of the pass-1 early-stop output is still pending.


## M2.4.8 Preview — early-stop handset validation (31 Desember 2026)

- Repeated the 1080p60 / 20,000 kbps benchmark with experimental early-stop enabled.
- CSV confirms 880 extractor, decoded, YUV and native frames; one pass; q0 frame share 81.93%; q0 payload share 84.25%; policy flag 8.
- Output BIK: 43,643,040 bytes; total conversion 154.579 s; audio present.
- User confirms playback normal in GTA V.
- Compared with prior two-pass output, file is +1.03 MB (+2.41%) but skips one retry pass.
- Early-stop is validated for this sample only and remains opt-in / OFF by default. Low-motion and high-motion test cases remain before merge consideration.


## M2.4.8 Preview — low/high source profile diagnostics (1 Jan 2027)

- Recorded low profile: 1082 output frames, one pass, −4.76% target deviation, within tolerance.
- Recorded high profile: 958 output frames, one pass, +16.53% target deviation, standard floor-saturated flag 1.
- Both runs retained correct 30→60 fps frame counts and audio-present metadata.
- Experimental flag-8 early-stop branch did not trigger in either profile; it remains opt-in and unproven for these cases.
- GTA V playback confirmation pending for both newly generated files.


- Confirmed low-profile and high-profile BIK outputs both play normally in GTA V; audio and visuals reported normal.
- These runs validate source-diversity playback but did not trigger the experimental flag-8 early-stop branch. The branch-specific 1080p60 test remains the direct validation case.


## M2.4.8 Preview — final code audit (1 Jan 2027)

- Updated pass-history and rate-stat CSV validators to support near-floor flag 4 and opt-in experimental flag 8.
- Added synthetic profile-validator regression test and wired it into Android CI.
- CI #115 passed all tests, Android debug assembly and artifact upload.
- Audited opt-in UI plumbing, native flag generation, Kotlin retry policy, JNI stats, frame accounting and workflow. No additional blocker found for the experimental feature.
- GTA V playback confirmed normal for the flag-8, low-motion and high-motion device test files.
- Signed release packaging remains outstanding; this is still a preview build.


## M2.4.8 Preview — PR and signed-release pipeline (1 Jan 2027)

- Android CI now runs on pull requests; latest PR CI #121 passed all tests, debug build and artifact upload.
- Gradle now supports environment-backed release signing and Gradle-property version metadata.
- Added manual signed-release workflow restricted to `main`; it validates the keystore, verifies the signed APK, and uploads APK plus SHA-256 checksum.
- Repository Actions secrets have been configured by the owner. Release version selection and manual production workflow dispatch remain pending. No keystore or credentials were added to the repository.
- PR #1 was merged into `main` (merge commit `2f23d087`).


- CI #124 (push) and #125 (pull request) passed the signed release build test using an ephemeral test keystore; apksigner verification, full test suite, debug APK build and artifact upload passed.
- Production signing secrets are configured; the production keystore has not yet been exercised by the manual release workflow.


- Fixed signed-release workflow environment scope: the Gradle release build now receives the existing production keystore path, store password, key alias, and key password. CI #132 and #133 passed after the signing environment-scope fix.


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


## v0.4.8 — production signed build verified

- Production-signed APK built with versionCode 5.
- Production keystore validation and APK signature verification passed.
- SHA-256 checksum generated and uploaded with the APK artifact.
- Owner installed the signed APK and confirmed app identity/version/signature and normal operation.


## Unreleased — brand icon integration

- Added adaptive launcher icon using the supplied red Bink Converter monogram on a graphite background.
- Updated Android manifest icon and roundIcon references.
- No conversion engine, encoding parameter, or UI control behavior changed.


## Unreleased — CI signed artifact packaging

- Android CI now uploads both Debug APK and production-signed Release APK for push/manual runs.
- Release signing reuses the existing GitHub Secrets; no keystore or password is stored in the repository.
- Pull-request runs remain Debug-only.
- CI preview release version set to 0.4.9-ci (versionCode 6); no encoder or conversion behavior changed.


## Unreleased — M2.4.9 Convert screen UI refresh

- Introduced Dark Graphite surfaces and Electric Blue accents.
- Added branded header and selected-MP4 filename display.
- Reorganized core conversion settings into a compact card.
- Moved experimental encoder flags and CSV profiling into expandable Advanced Settings.
- Added distinct Convert and Conversion Result panels while preserving BIK and CSV export actions.
- No intended encoder or output behavior changes; CI and device regression remain pending.
