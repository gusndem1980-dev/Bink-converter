# KNOWN ISSUES — M2.4.5 preview

Updated 28 Desember 2026. **Status:** OPEN = belum diselesaikan; WATCH = sudah dipulihkan/diterima pada cakupan tes tetapi perlu regresi; PENDING = butuh bukti. Severity P0 blocker release/risiko kompatibilitas atau data, P1 penting, P2 peningkatan. Tidak semua keterbatasan memblokir release jika scope dinyatakan jelas.

| ID | Prioritas / status | Gejala/keterbatasan | Tindakan / kriteria penutupan |
|---|---|---|---|
| BIK-001 | P1 WATCH | Uji GTA M2.3.9 ON normal menurut tester 28 Desember; audio/sync tidak dirinci terpisah. Belum sertifikasi lintas source/device. | Regression Full HD 60 fps, confirm audio/sync terpisah, export/launch berulang. Jika gagal, disable eksperimen; jangan promosikan default. |
| BIK-002 | P1 OPEN | 1080p60 target 20.000 kbps menghasilkan 43.739 kbps/82,22 MB (M2.3.7r), +118,7%; M2.3.8 43.672 kbps/82,09 MB +118,4%; M2.3.9 43.660 kbps/82,07 MB +118,3%. Floor kompresi jenuh. | Profil bit budget per plane/frame/block; pilih desain rate/codec yang benar-benar berguna. Jika target infeasible untuk konten, laporkan minimum/approximation; tidak boleh silent downscale. Target hard-cap belum tersedia pada Android. |
| BIK-003 | P1 WATCH | M2.3.7 rate-pressure spatial + center preference memperlihatkan shadow/pixel terlambat; M2.3.7r pulih. Penyebab tepat perubahan mana belum diisolasi sepenuhnya. | Pertahankan regression temporal moving block; jangan re-enable jalur tersebut tanpa eksperimen terisolasi dan GTA pass. |
| BIK-004 | P1 OPEN | Inter DCT M2.3.8 hanya menghemat 0,16% di source tester, tambah 12 s; M2.3.9 pada source tester hanya turun 0,02 MB (~0,024%) dari 2.3.8, tambah 8 s; dibanding recovery turun 0,15 MB, tambah 20 s. Hasil lokal campuran. | Lanjut M2.4.0 profiling rate floor; default tetap stable. Jangan mengejar motion residual marginal tanpa data. Opsi eksperimen bisa disembunyikan dari release jika manfaat tidak cukup. |
| BIK-005 | P1 OPEN | Konversi Full HD60 masih menit; 2.3.6 9:23 dengan retry, recovery 4:44 satu pass; motion search memberi tambahan CPU. | Instrument decode/YUV/native/audio/mux/export, profil ARM64 pada perangkat nyata, ukur waktu/thermal/memory. Optimasi bit-identik dahulu. |
| BIK-006 | P1 OPEN | Spool raw YUV sangat besar: 1080p60 sekitar 186,6 MB/detik (±2,8 GB untuk 15 s raw); preflight konservatif sekitar 2× raw +64 MiB; output lossless bisa melebihi GB. Disk penuh/cancel/process kill dapat menyisakan file. | Stress disk penuh, cleanup cache lama, estimasi berdasarkan resolusi/durasi/FPS dan output/pass; jangan menghapus media user. Pertimbangkan streaming/bounded spool jika aman. |
| BIK-007 | P0 OPEN | Activity-bound, bukan foreground service; app kill/background lama tidak punya durable recovery/resume. Cancel native di checkpoint, export tidak bisa dicancel; SAF provider gagal dapat meninggalkan tujuan incomplete. | Uji lifecycle dan file safety; desain foreground job/recovery/cancel export atau dokumentasikan batas yang jelas serta fallback aman. Tidak overwrite input. |
| BIK-008 | P2 WATCH | Audio output terdengar lebih pelan daripada MP4 di GTA/pemutar; tester menganggap PASS karena mirip RAD Tools. Audio awal pernah berupa bunyi kontinu dalam eksperimen lama; stereo native kemudian dilaporkan mulus. | Pertahankan gain/mux default. Uji silence/speech/music stereo user-owned dan pengukuran level/sinkron. Jika tambah gain, opt-in, anti-clipping; jangan ubah default tanpa persetujuan. |
| BIK-009 | P1 OPEN | Resampling linear (bukan bandlimited), PCM 16-bit mono/stereo saja, output 44,1 kHz stereo; variasi sample rate, VFR, delay/negative PTS/lama belum diuji luas pada Android/GTA. | Matriks audio + sync, tone/test signal buatan sendiri; validasi durasi dan no clipping/desync. |
| BIK-010 | P1 OPEN | Resolusi asli saja; lebar kelipatan 16, tinggi genap, sampai 1920×1080, rotasi/odd crop/resolution change ditolak. Tidak dijamin input portrait, HDR, 10-bit, codec vendor tertentu, atau decoder tanpa YUV output. | Deteksi/error yang ramah, test matrix. Optional resize/rotation/tone mapping hanya bila dirancang dan disetujui, tidak diam-diam. |
| BIK-011 | P2 OPEN | FPS output integer 1–60 CFR; 60 bukan interpolasi. Sumber 24/30 ke 60 dapat menjadi duplikasi, VFR/timestamp ekstrem berpotensi masalah; timing 60 µs round telah diperbaiki. | Uji CFR 24/25/30/50/60, VFR, timestamp rounding, jumlah frame aktual; optional auto/source FPS dengan definisi jelas. |
| BIK-012 | P1 WATCH | GTA V dari laporan tester menampilkan loading video sampai sekitar 25 detik; lebih panjang dapat masuk game sebelum logo selesai. Bukan bukti batas encoder/container universal. | Uji 5/15/25/>25 detik, bedakan decode/export dari game loading cutoff. Tampilkan saran durasi khusus GTA jika tervalidasi; jangan batasi semua video tanpa bukti. |
| BIK-013 | P1 OPEN | BIKi 32-bit container, native frame count maksimal 1 juta, audio mux video frame max 64 MiB. Target/hasil di sekitar 4 GB tidak cocok dengan format/semua FS. | Boundary/oversize test dan preflight lega; error jelas; jangan menghasilkan file rusak/truncated. |
| BIK-014 | P1 OPEN | Target MB hanya approximate, tidak ada Android strict size cap; target bitrate bukan total mux. User dapat salah membaca bitrate dan Lossless. | Perjelas estimasi, unit MB desimal, video vs total, floor warning. Evaluasi mode hard size bila dibutuhkan dan aman. |
| BIK-015 | P1 OPEN | Build ARM64/debug saja, hanya perangkat tester dan fixture host terbatas. CI hanya assembleDebug, tidak menjalankan seluruh QA native/JNI otomatis. | Tambah CI host tests + Android test/device matrix (NEON aktual), regression corpus dengan hak distribusi; test API min/target. No claim all device. |
| BIK-016 | P0 OPEN | Belum release signed permanent; versionCode4/versionName0.4 masih preview; lisensi format/tabel/transform LGPL dan aset baseline/sample perlu audit. | Persetujuan nama/app id/versi/license, legal review yang sesuai, release keystore terverifikasi (secret CI, backup privat), signed/optimized APK tested; no credentials/binaries pihak ketiga. |
| BIK-017 | P2 OPEN | Tampilan prototype, title/header dekat status bar, input settings/error/results dasar; tidak ada preset matang atau panduan lengkap. | UI edge-to-edge/insets, mode-aware controls, ringkasan source/output, tutorial, accessibility dan English/Indonesian jika disepakati. Jangan menyalin proprietary UI. |
| BIK-018 | P2 PENDING | Integrasi ke GTA5 Tools belum dikerjakan di repo ini. | Release standalone dahulu; setelah persetujuan desain modular, integrasi dan test regresi app induk tanpa benturan JNI/cache/signing. |

## Stop conditions

- Visual corrupt, ghosting, decoder fail, game crash, audio kontinu/putus/desync, output silently truncated, atau data/media user berisiko hilang → hentikan eksperimen/release.
- Build hijau saja bukan alasan close BIK-001/016. Artifact preview tidak boleh diberi label Final.
- Jangan hapus catatan kegagalan; ubah status WATCH/FIXED dengan bukti commit, fixture, build, tester, dan cakupan. Ukuran/waktu target bukan alasan melonggarkan visual acceptance.

## M2.4.0 status

BIK-002/004/005 masih OPEN. Instrumentasi bit aktual, kuantisasi dan timing native/app sudah diimplementasikan, host PASS. Data benchmark Full HD tester dan CSV SAF PASS; overhead profiling ARM64 terkontrol serta audio/sync terpisah masih pending. Tidak ada perubahan algoritme yang diklaim menurunkan bitrate. Profiling default OFF; jangan promosi eksperimen sebelum analisis CSV. Android lifecycle/cancel/low-storage tetap butuh QA.


M2.4.0 Android CI #34 SUCCESS; handset 1080p60 benchmark (894 frame, 14,9 s) 82,22 MB / 43.739 kbps / +118,7% / 5:02 / satu pass. Tester "In game lancar", audio/sync tidak dirinci terpisah. Export CSV PASS, terverifikasi 2.682 row dan ukuran video 81.463.400 byte. Rate q 0 pada semua frame; type+motion 52,62% payload, intra DC+payload 44,97%, native video 290,147 dari 302,373 s. Diagnosis dan rincian [TEST_RESULTS.md](TEST_RESULTS.md).

BIK-002/004/005 tetap OPEN; M2.4.1 berikutnya: bit-cost / rate estimator dan eksperimen isolated compact type/motion bundle yang lossless secara representasi (default OFF; decoder reconstruction exact), tanpa mengubah audio, motion search, quality limits, resolusi atau FPS. Prioritas berdasarkan hasil CSV nyata, bukan mengejar inter residual marginal. Target tetap belum tercapai; metadata saja tidak cukup untuk menjamin 20.000 kbps.

## M2.4.1 status

BIK-002/004/005 tetap OPEN. Host compact bundle syntax valid dengan FFmpeg exact decode dan penghematan 6,42–26,54% pada fixture sintetis; uji GTA benchmark utama dilaporkan normal, audio/sync terpisah belum dirinci. Preset dan rate feedback legacy dipertahankan; rate estimate aktual, target/hard-cap, performa Android dan QA on-device belum diselesaikan. Tes handset: gunakan MP4 benchmark Full HD 14,9 s yang sama, output 60 FPS, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Experimental Bundle Compression ON, Compression profiling ON, audio Q100 stereo ON. Export BIK dan CSV, test GTA V (visual/audio/sync), kirim screenshot dan CSV. Baseline M2.4.0 82,22 MB, 43.739 kbps, 5:02 (profiling ON), satu pass. Jangan menilai penghematan fixture sintetis sebagai estimasi pasti source tester. Jika ada cacat visual/crash, test ulang bundle OFF dan hentikan promosi.


M2.4.1 benchmark utama: [CI #36](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52241904262) SUCCESS, CSV PASS, in-game dilaporkan normal (audio/sync terpisah belum dirinci). 1080p60, 14,9 s, 20.000 kbps target, bundle ON/motion OFF, profile ON/stereo Q100: 59,02 MB, 31.282 kbps, +56,4%, 4:50 satu pass; dibanding M2.4.0 turun 28,22% total, 28,48% video. Legacy estimate 81.463.400 byte persis baseline; seluruh 894 frame q0. Type -71,02%, motion -36,46%; intra DC+payload tak berubah, kini 62,89% payload. Detail [TEST_RESULTS.md](TEST_RESULTS.md).

BIK-002/004/005 tetap OPEN: bitrate belum mencapai target, DCT kini dominan, konversi M2.4.1 4:50, M2.4.2 3:13, default eksperimen OFF. Rencana awal M2.4.2 (sebelum implementasi di atas): evaluasi optimasi intra DCT berbasis actual coefficient payload cost dan sparse AC pruning/refinement, hanya kandidat yang lolos exact integer reconstruction peak/MSE bound yang sudah ada, tanpa memperlonggar toleransi default dan tanpa perubahan audio, FPS, resolusi, motion search, bundle baseline. Opt-in OFF; pertahankan bundle ON saat uji A/B. Uji PSNR/error/cost, drift temporal, host decoder exact terhadap recon output, key/delta dan GTA ghosting; hasil visual tidak dijamin bit-identik seperti bundle karena koefisien bisa berubah. Jika tidak efektif atau cacat, rollback. Rate control feedback aktual lanjutan tetap terpisah; target 20.000 kbps tidak dijanjikan.


## M2.4.2 watch

BIK-002/004/005 **OPEN**. Intra experiment default OFF: exact local gates cannot guarantee globally lower file size/PSNR; host 75f +1,45% size despite +0,288 dB PSNR. Android CI #38 and user in-game benchmark PASS; audio/sync separately pending. Jika artifact ghosting/temporal atau benefit tidak ada, disable/revert. Target 20.000 kbps belum tercapai pada benchmark nyata M2.4.1 (+56,4%).


**Benchmark M2.4.2 (28 Desember 2026):** [Android CI #38](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52246096198) SUCCESS; konversi handset PASS, CSV internal checks PASS, GTA V dilaporkan lancar (audio/stereo/sync terpisah belum dirinci). Full HD 60 fps, 894 frames (14,9 s), 20.000 kbps, Bundle ON, Intra AC Refinement ON, Motion Inter OFF, CSV ON, audio stereo Q100. Output 58,88 MB (58.876.396 byte), aktual 31.206 kbps (+56,0%), 3:13 (193.507 ms), 1 pass. M2.4.1 59,02 MB/31.282 kbps/4:50 (290.840 ms): total size −0,24%, video bytes −0,24%, waktu −33,47%, native video 274.778→180.768 ms (−34,21%). Seluruh 894 frame rate_q=0; target masih saturasi. Intra DC+AC 62,82% payload; 243.213/3.789.558 blok Intra (6,42%) dipruning, 348.027 AC terhapus, penghematan payload lokal 1.692.559 bit (≈211,6 kB), bukan delta file. **Tidak menjadikan eksperimen default**: satu benchmark perangkat, host 75f sebelumnya +1,45% ukuran; perlu A/B lintas source, visual/audio/sync dan device sebelum promosi.

**Rencana awal M2.4.3 (sebelum implementasi):** rate-control feasibility/floor diagnostics. Mengingat seluruh frame rate_q=0, tambah pelaporan minimum terukur untuk jalur/preset yang dipilih, bedakan target video dan total mux, pertahankan stop retry ketika saturasi, rekomendasikan alternatif eksplisit (misalnya 30 fps atau resolusi lebih rendah jika kelak tersedia) tanpa otomatis mengubah FPS/resolusi/quality bounds. Target 20.000 kbps pada source ini berarti ~37,25 MB video, ~35,9% lebih kecil dari 58,12 MB aktual; feedback/rate estimator sendiri tidak dapat menjamin selisih tersebut. Optimasi coding lanjutan hanya setelah profil dan regresi; pertimbangkan memisahkan exact IDCT gate (performa) dari AC pruning (penghematan marginal), uji A/B terisolasi sebelum keputusan default.


## M2.4.3 watch

BIK-002/004/005 remain OPEN. Actual-size feedback experiment improves feasible target adherence on synthetic sample; it does not remove saturated floor, nor guarantee output size, and can increase file size to match target. Q0 full-HD benchmark prior remained +56%; actual-feedback Android CI/GTA PASS at 20 Mbps, but 2-pass time regression. 90% saturation heuristic not a proof of minimum. Separate exact-gate/pruning A/B and hard-cap mode remain later work.


### BIK-005 / M2.4.3 retry regression WATCH

**Benchmark handset M2.4.3 — 28 Desember 2026:** [Android CI #40](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52248955090) SUCCESS; conversion/CSV checks PASS, GTA V dilaporkan normal (audio/stereo/sync terpisah belum dirinci). Source Full HD 894f/14,9 s, 60fps, target 20.000 kbps, Bundle ON, Intra Refinement ON, Actual-size Feedback ON, Motion OFF, CSV ON, stereo Q100. Output 58.876.396 bytes, video-only 58.121.356, mux 755.040, 31.206 kbps (+56,0%), **378.355 ms (6:18), 2 passes**, selected pass 2 (native target 10.000 kbps), stop reason max_passes. Selected pass q0=894/894 frames and 100% payload (flag 1). Relative M2.4.2 (193.507 ms, 1 pass): output/video bytes identical, selected native time 181.510 vs 180.768 ms, wall-time +184.848 ms (+95,52%). No benefit versus M2.4.2 at this requested target. This is a **performance regression / saturation retry watch**, not an in-game failure. Actual feedback remains opt-in OFF. CSV internal checks PASS (2.682 rows, 15 keyframes, exact plane/block/bit/histogram/refinement counts); no output BIK supplied for byte-by-byte verification. First-pass stats and output size unavailable because previous code only exports selected-pass CSV; do not claim first pass was already saturated or that retry was certainly redundant within M2.4.3.

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.


## M2.4.3r watch

BIK-005 retry performance remains OPEN. Explicit Single-pass mode verified on benchmark; Auto unchanged, user can trade target accuracy for less time. Native unchanged. 

**Hasil handset M2.4.3r (28 Desember 2026):** [Android CI #43](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52282212668) SUCCESS. Benchmark Full HD 1920×1080, 894 frames/14,9 s, 60 fps, target 20.000 kbps, Bundle/Refine/Actual Feedback/Single pass/CSV ON, Motion OFF, audio Q100 stereo ON. Konversi, ekspor dan GTA V dilaporkan normal; audio/stereo/sync terpisah belum dirinci. Screenshot diambil setelah ekspor (status `Export complete` menggantikan ringkasan); data diambil dari CSV yang diekspor. Video-only 59.365.168 bytes, mux 755.040 bytes, total 60.120.208 bytes (60,12 MB); actual video 31.873,916 kbps (~31.874), deviation +59,37%; elapsed 220.165 ms (3:40), native video 204.479 ms, 1/1 pass, selected 1, stop `single_pass_limit`. Rate q0–56; q0 716/894 frames (80,09%), payload 51.508.604/59.361.544 bytes (86,77%), q99=0, flags=0. `tests/check_pass_history.py` PASS; 2.682 rows, 894 frames, 15 keyframes; frame/plane/bit sums, padded block totals and quant histograms consistent. No exported BIK supplied for independent header/decode/audio verification.

**Evaluasi:** compared with M2.4.3 Auto benchmark (58.876.396 bytes, 378.355 ms, 2 passes), explicit single pass is 158.190 ms faster (−41,81%) at +1.243.812 bytes (+2,11%) and +3,34 percentage points target deviation. Selected 2-pass output was smaller, so retry had a plausible size benefit; previous Auto first-pass CSV was unavailable, and this is a separate run. Current first-pass q0 frame/payload shares are below existing 90% thresholds, so no evidence that saturation skip is broken. M2.4.2 legacy feedback was still faster/smaller at this infeasible benchmark (58,88 MB, 3:13, 1 pass); actual feedback ON remains opt-in for feasible targets (M2.4.3 40 Mbps −0,05369%, one pass). Do not lower automatic saturation threshold based on one source or silently reduce quality/FPS/resolution. BIK-002/004/005 remain OPEN; no strict cap.

**Rencana awal M2.4.4 (sebelum implementasi):** pertahankan summary konversi setelah ekspor BIK/CSV, pisahkan status ekspor dari hasil terpilih agar bitrate/ukuran/deviation/waktu/pass tetap terbaca. No native or retry-policy changes; preserve Auto and explicit Single pass. Validate Target file size on same benchmark (75 MB decimal, 60fps, Bundle/Refine/Actual Feedback ON, Motion OFF, Single pass OFF, CSV ON, stereo Q100), 8% tolerance applied to muxed total; compare 40 Mbps regression where needed and report separately visual/audio/sync. Test both exports, cancelled export and subsequent conversion (no stale summary). Feasible-target OFF/ON A/B, other sources/devices and compression work (separate exact-IDCT gate vs AC pruning) remain pending.


**Export result visibility — WATCH (UI; host PASS, handset post-export summary PASS; cancellation/reset QA pending):** M2.4.3r export replaced conversion metrics; M2.4.4 now preserves the selected-result summary separately from transient status. Tester confirms summary visible after export; confirm cancellation/reset on device before closing. Previous output survives source selection until a valid new conversion; session-only, not activity/process persistence.

## M2.4.4 — Persistent conversion summary (preview)

M2.4.4 preview (28 Desember 2026): UI-only fix. `ConversionDisplay.java` keeps the selected-result summary (size, video kbps, FPS, target/deviation, rate stats, timing, pass history and experiment flags) separate from operation/export status. `MainActivity` shows two labels after the progress bar; export BIK and profile CSV success, cancellation, unavailable source and write failure never overwrite the completed summary. Selecting another MP4 keeps the previous result exportable until a valid new conversion starts (explicit status explains this); cancelling input selection or rejecting invalid settings does not discard the previous result. Starting a conversion clears the summary and deletes the previous temporary output as before; failed/cancelled conversion cannot show stale results. Session-only: no persistence across activity destruction/process death; existing lifecycle/cache scope unchanged. No native C++, JNI, mux, target math, quantization, rate thresholds, resolution/FPS, defaults or Auto/Single pass behavior changed.

**Host verification:** `ConversionDisplayTest.java` PASS (initial/selection, successful result, BIK/CSV export success/cancel/failure/unavailable, invalid target status, new conversion reset, failed/cancelled conversion, profile OFF). Existing `RateDiagnosticsTest.java` PASS. Tested using local Java 21 compiler module with source/target 17; Android SDK/NDK/Kotlin/Gradle not installed locally. CI now runs display tests with JDK 17 before APK build. Android build and device/GTA regression were pending at implementation; benchmark results below.

**Rencana tes awal M2.4.4:** use same Full HD 1920×1080/60 fps benchmark, `Target file size (MB, approximate)` = **75 decimal MB** (75,000,000 bytes), Bundle ON, Intra AC Refinement ON, Actual-size Rate Feedback ON, Motion OFF, Single pass OFF (Auto), CSV ON, audio stereo Q100 ON. Tolerance is ±8% of muxed total (69–81 MB inclusive), not video-only size; output outside tolerance must retain explicit warning and actual size. Export BIK, verify summary remains visible; export profile CSV and verify same summary; cancel a subsequent export chooser and verify summary still visible and buttons usable. Send screenshot after export, CSV, report GTA visuals/audio/sync separately. Start another conversion when convenient to confirm summary clears and new result replaces it. Verify invalid settings/cancelled conversion and failed export during QA. 40 Mbps regression, feasible-target OFF/ON A/B, source/device diversity and further compression research remain pending; don't infer final release readiness.

**Hasil handset M2.4.4 (28 Desember 2026):** [Android CI #45](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52286067831) SUCCESS; user reports `In game normal` and supplied exported compression-profile CSV. Benchmark 1920×1080, 894 frames/14,9 s, 60fps, size mode target 75 decimal MB, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, Single pass OFF (Auto), audio present Q100 stereo configuration. Muxed total **73.092.412 bytes (73,09 MB), −2,54345%**, video-only 72.337.372 bytes (38.838,857 kbps), mux overhead 755.040 bytes. Requested video 38.857 kbps; target metric is total 75.000.000 bytes, measured actual 73.092.412 bytes. Selected pass 1 of 2 allowed, exactly one attempted, `within_tolerance`, total elapsed 199.618 ms (3:19), native video 186.804 ms, video decode 10.791 ms, audio decode 1.082 ms, audio/mux 296 ms. q0–92; floor 382/894 frames (42,73%), payload 34.915.016/72.333.748 bytes (48,27%); no q99 frames, flags 0. `tests/check_pass_history.py` PASS; 2.682 rows, 15 keyframes, exact frame/plane/bit sums, block counts, intra/inter q histograms, q0 payload and refinement-counter consistency. 941.731 refined blocks, 2.350.848 removed AC, estimated local payload savings 7.213.887 bits (not whole-file savings). Size target and single-attempt Auto policy PASS on this source. No independent BIK decode/source hash or separate audio/stereo/sync observation. CSV export proven by supplied file; BIK playback reported, but post-export summary visibility subsequently confirmed by tester; cancelled export/reset on handset remain pending. UI issue remains WATCH (host unit tests PASS).

**Rencana awal controlled A/B:** use M2.4.4 and identical source/settings, 75 MB total, 60 fps, Auto (Single pass OFF), Bundle/Refine/CSV ON, Motion OFF, Q100 stereo ON; change only **Actual-size Rate Feedback OFF**. Compare actual total size/error, pass count, elapsed/native time, visual/audio/sync and exported CSV against 73,09 MB / −2,54% / 199.618 ms / 1 pass above. Confirm summary is visible after BIK/CSV export and after canceling export chooser with the same result. This isolates practical effect of feedback in feasible target mode; do not promote defaults, claim quality gain, or adjust encoder based on a single source. 40 Mbps regression/multi-source QA and separate exact-IDCT-vs-pruning A/B compression R&D remain pending.

**M2.4.4 feasible-target A/B (28 Desember 2026):** same test configuration per CSV (75 MB decimal total, 1920×1080, 894 frames/14,9 s, 60fps, Auto, Bundle/Refine/CSV ON, Motion OFF, audio present Q100, only Actual-size Rate Feedback changed; source identity not independently hashed). ON: 73.092.412 bytes, −2,54345%, 199.618 ms (3:19), 1 attempted pass, 38.838,857 video kbps. OFF: 72.461.576 bytes, −3,38457%, 389.984 ms (6:29), 2 attempted passes/selected pass 2, 38.500,154 video kbps. OFF first pass at requested 38.857 kbps = 62.867.952 total bytes (−16,176064%, decision `retry`, elapsed 187.289 ms, native video 187.080 ms); second at corrected 50.780 kbps = 72.461.576 bytes (within tolerance, elapsed 189.996 ms, native video 189.782 ms), video-only 71.706.536 bytes, mux 755.040 bytes; overall video/audio decode 10.948/1.301 ms. Selected OFF q0–92, floor 398/894 frames (44,52%), 35.729.708/71.702.912 payload bytes (49,83%), q99 0, flags 0. Both CSVs pass `tests/check_pass_history.py` and selected-frame/plane/bit/block/quant/refinement checks (2.682 rows each, 15 keyframes); OFF refined 895.782 blocks, 2.238.614 removed AC and 6.825.006 estimated local payload bits saved, not total-output savings. ON saves 190.366 ms (48,81%) at +630.836 bytes (+0,87% compared with OFF); absolute target deviation improves by 0,8411 percentage points. Benefit largely from avoiding retry at feasible target, not per-pass encoder speed or proven perceptual quality. ON and OFF GTA reported normal; tester subsequently confirmed conversion summary remains visible after export (28 Dec). Separate visual/audio/sync and cancelled export/reset details remain pending. Target 20 Mbps remains infeasible on this source with tested settings; both feedback options retain experimental status.

**Rencana awal M2.4.5 (sebelum implementasi):** prefer Actual Feedback ON for this feasible benchmark and retain both selectable paths/default OFF until regression across source/device/quality. Do not change rate limits, quality, FPS or resolution silently. Next compression R&D: isolate exact-integer-IDCT intra candidate selection from AC pruning (current Intra AC Refinement combines both); keep legacy and current tested paths unchanged, optional isolated mode only. Compare legacy/combined/exact-only on host fixtures (decoder/native reconstruction consistency, bytes, runtime, q/quality metrics; no claims until measured) and handset Full HD existing source with CSV and GTA playback. If marginal or visual regression, retain tested baseline. 40 Mbps regression and broad QA, including explicit post-export UI confirmation and OFF in-game, still pending.


## M2.4.5 — Isolated Exact IDCT candidate gate (preview)

M2.4.5 (28 Desember 2026): opt-in Exact IDCT-only mode isolates the already existing exact integer intra candidate gate from AC pruning. Native `intraExactOnlyMode` resets on every `bink_video_main` invocation; CLI `exact-` (e.g. `actual-exact-bundle-kbps=40000`, `exact-q=50`) uses the exact gate but skips refinement. `refine-` keeps combined exact gate + pruning unchanged; no prefix preserves legacy floating candidate gate. Prefixes mutually exclusive, exact-only requires DCT mode. Android has mutually exclusive optional checkboxes (both default OFF); combined retains former behavior; Exact IDCT-only disabled for Lossless and not applied at Quality 100. Existing result summary/export behavior, audio/mux, JNI, FPS/resolution, quality bounds, rate thresholds, actual feedback default OFF and Auto/Single pass unchanged. Android CSV adds `intra_exact_only` boolean; `intra_refine` remains combined mode only, original frame/plane schema unchanged. Exact-only must have zero pruning counters. No claim of general size/quality/speed gain or lower bitrate floor.

**Host tests:** existing `test_intra_refine` 1.121 accepted exact candidates, 304 bounded refinements PASS; `test_rate_reset` PASS. New `tests/test_intra_modes.cpp` and `tests/check_intra_modes.py` PASS: 6-frame seed-generated 64×48 fixture, all three mode flags and reset/repeat byte-equality, invalid combined prefixes and exact-lossless rejected; 8 profiles structurally valid, exact-only/legacy zero pruning, combined 431 pruned blocks. Updated `check_pass_history.py` compatible with old CSV and rejects conflicting mode footer. New tests run in Android CI before assemble. Local 320×240 45f synthetic testsrc2, actual feedback+bundle at 1.600 kbps: legacy 360.968 bytes/1,147 s/37,125 dB; combined 358.756/0,670 s/37,028 dB, exact-only 360.008/0,583 s/37,058 dB (1.433 pruned blocks combined, 0 exact-only). Both old-modes BIKs byte-identical to M2.4.4 reference executable with same source/options. Full HD synthetic 6f 60fps at 40 Mbps: legacy 537.680 bytes/1,357 s; combined 533.844/0,799 s; exact-only 536.156/0,690 s, 4.420 pruned blocks combined and zero exact-only. All six CSVs/BIKi checks and FFmpeg decoded YUV match native reconstruction exactly. Measurements single-run host, synthetic, not handset timing or general quality proof; no bitrate floor guarantee. Local Android SDK/NDK/Kotlin/Gradle unavailable; CI and handset regression pending.

**Next handset test M2.4.5:** same Full HD benchmark, 60fps, Target file size 75 MB decimal, Motion OFF, Bundle ON, **Intra AC Refinement OFF, Experimental Exact IDCT only ON**, Actual-size Rate Feedback ON, Single pass OFF (Auto), CSV ON, Q100 stereo audio ON. Compare to M2.4.4 combined benchmark: 73,09 MB/−2,54%/199.618 ms/one pass, GTA normal. Check CSV `intra_exact_only=true`, `intra_refine=false`, zero pruning counters; summary visible after export; report visual/audio/sync separately. If acceptable, follow with 20 Mbps floor benchmark and alternate sources; preserve tested combined/legacy modes. 40 Mbps regression, lifecycle, audio/sync and broad QA pending.


## M2.4.5 checkpoint note — 30 Desember 2026

The primary 1080p60, 75 MB handset sample passed GTA V playback per tester report and met target-size tolerance. This does not close the broader compatibility/quality issues: audio listening, stereo channel integrity and A/V sync were not separately reported; source/device coverage remains limited; target bitrate floor behavior needs the planned 20 Mbps Exact IDCT-only diagnostic. Keep Exact IDCT-only opt-in and retain legacy/combined paths. No new confirmed defect was identified from this CSV.


## M2.4.5 — Confirmed bitrate-floor observation (30 Desember 2026)

For the tested 1080p60, 14.9 s source, a 20,000 kbps request with Bundle ON and Exact IDCT-only ON ended at 31,280.2 kbps (+56.40%). Selected pass 2 had q0 for all 894 frames and rate_flags=1; pass 1 had 717/894 q0 frames and retry chose 10,000 kbps, which did not help. This is a source/configuration-specific encoder floor observation, not a universal BIK limit. Avoid futile retry when floor is established; show measured infeasibility. Do not lower quality bounds or silently alter FPS/resolution. GTA V playback reported normal; explicit stereo/audio-sync test remains outstanding.


## M2.4.6 — Near-floor heuristic validation (30 Desember 2026)

**Observed on one handset/source:** 80.11% of frames and 86.81% of rate payload were at q0; policy `near80_payload85_v1` stopped after one pass. Output 60.28 MB / 31,996 kbps against 20,000 kbps target (+59.79%). This is an early-stop efficiency improvement, not a compression-ratio or target-bitrate improvement. A second materially different source is required before treating the 80%/85% heuristic as broadly reliable. The exact output's GTA V playback and explicit audio/synchronization checks are still pending. Keep opt-in and retain the previous retry behavior as fallback if regression appears.


### M2.4.6 playback status update (30 Desember 2026)

The exact 60.28 MB near-floor handset output has now been tested in GTA V; user reports normal visuals and normal audio. Basic playback issue is not observed on this sample. Explicit A/V sync and stereo-channel integrity remain unverified; broader source/device coverage and alternate-source validation of the 80%/85% heuristic are still open. Keep experimental policy opt-in.


### M2.4.6 near-floor boundary and frame accounting — 30 Desember 2026

A second CSV run narrowly missed the 85% near-floor payload threshold on pass 1 (84.16%, with 81.73% q0 frames), causing a retry; pass 2 reached the confirmed floor. User reports the selected BIK plays normally in GTA V, visual and audio. Do not lower the threshold yet; collect more evidence and evaluate false early-stop risk.

The uploaded MP4 reports 893 frames via ffprobe (60 fps, 14.883333 s), while this run's profile records 881 encoded frames. Android MediaExtractor track duration, decoder output timestamps/count and native encoder frame count are not all captured together, so the cause is unknown. This is a diagnostic gap, not a confirmed defect. M2.4.7 should add frame-accounting metadata before altering decode behavior.


## M2.4.7 — Frame accounting diagnostic pending device validation (30 Desember 2026)

The source MP4's ffprobe result reports 893 frames at 60 fps over 14.883333 s, while the earlier M2.4.6 profile recorded 881 frames. Cause remains unknown. M2.4.7 records extractor samples, MediaCodec output frames, YUV output frames, source track duration/FPS, and PTS boundaries to isolate the stage. This release does not change frame scheduling or encoding behavior. Wait for device CSV before treating this as a frame-loss defect or changing the near-floor 85% threshold.


## One-frame final-padding issue — fix built, device test pending (31 Desember 2026)

M2.4.7 profile showed 880 samples read and 880 decoded images, but 881 YUV/native frames. Root cause was duration estimate rounding upward from 14.667 s × 60 fps = 880.02 and final padding treating duration as an inclusive timestamp. Correction rounds to nearest frame and pads to that count. CI #96 passes. Await same-source handset CSV and GTA V visual/audio test before declaring resolved.


## Resolved: phantom final frame from rounded track duration — 31 Desember 2026

The previous 14,667,000 us / 60 fps case wrote 881 YUV/native frames from 880 decoded images. The fix now writes exactly 880 frames. Follow-up handset CSV confirms extractor 880, MediaCodec 880, YUV 880, native encoder 880, frame indices 0–879, all Y/U/V planes present; user confirms GTA V playback is normal. No known remaining issue for this specific frame-padding defect.

## Still open: target bitrate/size precision

The tested 20,000 kbps request required two passes. Pass 2 used 16,132 kbps and improved deviation from +15.40% to +12.60%, but max passes was reached and the requested target remained unmet. Best completed output was retained. Continue as a separate rate-control investigation; do not conflate it with frame accounting.


## M2.4.8 early-stop policy — validated with limited source coverage (31 Desember 2026)

The 80% q0-frame / 83% q0-payload early-stop option passed a same-source handset test and GTA V playback check. CSV confirms one pass, flag bit 8, 880/880 frame accounting, audio present, final output 43.64 MB and +15.40% target deviation. The file is 1.03 MB larger than the prior two-pass result but avoids the retry. This is a speed/size trade-off, not better rate accuracy. Keep the option OFF by default until additional low-motion and high-motion source tests are completed. No known playback or frame-accounting issue in the tested case.


## M2.4.8 source-diversity test status — 1 Jan 2027

Low profile meets target tolerance (−4.76%), so early retry is unnecessary. High profile is standard floor-saturated (92.69% q0 frames, 94.11% q0 payload, flag 1) and target deviation remains +16.53%. Neither test exercised the experimental flag-8 branch. Need a profile that falls between standard near-floor/floor-saturated policy and the experimental 80%/83% candidate. GTA V playback confirmation for both files is pending. Do not change thresholds or quantization limits based on these two samples.


**Playback status update — 1 Jan 2027:** Both low-profile and high-profile BIK outputs are now confirmed normal in GTA V. No playback issue was reported. The flag-8 early-stop branch was not triggered by those two profiles, but was directly exercised and passed GTA V playback in the earlier 1080p60 benchmark. Current limitation is source coverage for the experimental trigger itself, not general playback compatibility. Keep feature opt-in.


## Release packaging gate — still open (1 Jan 2027)

The signed-release build pipeline is now present but has not yet been executed. It is restricted to manual dispatch on `main`. The repository owner must configure Actions secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`, then choose a monotonically increasing versionCode and versionName at dispatch. Current app defaults remain preview (`0.4-conversion-preview`, versionCode 4). Public release is still blocked until a signed APK is built, signature-verified, installed, and tested. Never commit keystore bytes or passwords.

## Resolved in final code audit — stale CSV validators (1 Jan 2027)

`check_pass_history.py` and `check_rate_stats.py` now validate the near-floor flag 4 and experimental flag 8 using policy metadata. Synthetic flag-8 regression test is part of CI #115 and passed.


## Resolved — pull request CI trigger (1 Jan 2027)

Android CI now runs on `pull_request` in addition to push and manual dispatch. PR #1 was merged into `main` after CI #132/#133 passed. Signed release workflow setup is complete, but its execution is pending repository secret configuration and a version choice.


## Update — signed-release configuration CI validation (1 Jan 2027)

The release Gradle configuration and signing workflow were successfully exercised in CI with an ephemeral, non-production keystore. PR CI #125 and push CI #124 both passed release APK assembly and apksigner verification, plus the full test suite and debug build. Production signing secrets are configured. The production signing identity still needs to be validated by a manually dispatched signed-release build; CI uses only an ephemeral test key.


## Resolved in feature branch; validation pending

The signed-release workflow previously validated the production keystore in one step but did not re-expose all signing variables to the Gradle build step. This is corrected by explicitly passing the signing environment variables to `Assemble signed release APK`. CI #132 and #133 passed after this fix, and the merge to `main` is complete.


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


## Production APK verification — 1 Jan 2027

No app-level issue was reported during installation and device verification of the production-signed v0.4.8 APK. GitHub Release publication remains a separate pending step; the Actions artifact has a 30-day retention period.


## Brand icon integration

- Launcher icon vector has been added but has not yet been verified on a physical Android launcher. Check adaptive mask clipping and icon size on-device before merging.
- The complete logo wordmark is not part of the launcher glyph because it would be unreadable at launcher size; reserve the full artwork for splash/About/README placement.


## CI signed artifact packaging — verification pending

- The Android CI workflow has been changed to upload both Debug and production-signed Release APK artifacts on push/manual dispatch.
- The first run after this change has not yet verified artifact upload or production signing. If the signed step fails, check that the existing secret names exactly match `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`; do not expose secret values in logs or commit them.
- Pull-request workflows intentionally omit the signed artifact.


## M2.4.9 UI refresh — validation pending

- New native programmatic layout has not yet been confirmed on a physical device.
- Watch for long labels wrapping on narrow screens, spinner text contrast, Android keyboard overlap, and scroll position when opening Advanced Settings.
- Verify that disabled/hidden target controls follow the selected encoding mode and that the Advanced Settings section remains collapsed on launch.
- No encoder regression is known; preserve the existing tested defaults and do not merge until CI and device checks pass.
