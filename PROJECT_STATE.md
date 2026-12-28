# PROJECT STATE — Bink Converter

**Checkpoint pengembangan:** 28 Desember 2026 (resume setelah handoff 27 Desember)  
**Repository:** [gusndem1980-dev/Bink-converter](https://github.com/gusndem1980-dev/Bink-converter)  
**Branch:** `main` (private pada saat checkpoint; jangan ubah visibilitas tanpa persetujuan pemilik).  
**Status:** development preview, belum final release.

## Tujuan

Membangun converter MP4 → BIK (BIKi/Bink 1) native untuk Android, dengan audio stereo, pengaturan FPS/kualitas/bitrate/estimasi ukuran, hasil yang kompatibel dengan video loading/logo GTA V, dan tanpa memerlukan RAD Video Tools, Python atau FFmpeg di runtime Android. Setelah standalone benar-benar stabil, integrasi sebagai modul GTA5 Tools merupakan rencana lanjutan, bukan fitur yang sudah selesai.

## M2.4.3r — Single pass & per-pass diagnostics (preview)

M2.4.3r preview — **Single pass (no retry)** + per-pass diagnostics. Checkbox default OFF, visible only for Video bitrate / Target file size; Auto default unchanged (up to 2 passes, same correction, same 90% saturation heuristic and 8% tolerance). With Single-pass ON, exactly one candidate is attempted, no second encode even if outside tolerance; completed result still exportable, warning explicit `single_pass_limit` unless target already within tolerance. Quality/Lossless unchanged (1 pass). Native C++ encoder/bridge, quant/error bounds, bitrate feedback logic, audio, FPS/resolution and bundle/refine defaults unchanged. No automatic retry heuristic adjustment before first-pass evidence, no strict target cap.

Each completed attempt records an immutable `RateDiagnostics.PassRecord`; only closest complete output and its full frame/plane profile are kept. Failed retry records requested rate, elapsed and reason, no fabricated size or q statistics. UI reports attempts/limit, selected pass and each pass's requested/actual kbps, total MB, deviation, elapsed and q0 count. CSV footer adds `max_passes`, `single_pass_mode`, and `pass_N_*`: status, selected, requested video kbps, elapsed, decision, video/total/mux bytes, native times, target/actual metric bytes, signed deviation, desired video bytes after mux, rate/q/flags statistics and next requested bitrate only when retrying. Quality/Lossless omit target/q diagnostics. Video bitrate deviation uses video-only bytes; size mode uses muxed total. Profile OFF still displays summaries.

**Tes M2.4.3r:** source benchmark Full HD sama, 60fps, 20.000 kbps, Bundle ON, Intra AC Refinement ON, Actual-size Rate Feedback ON, Motion OFF, **Single pass (no retry) ON**, CSV ON, audio Q100 stereo ON. Kirim screenshot, CSV dan GTA visual/audio/sync. Expected 1/1 pass, first-pass size/bitrate belum diketahui. Pembanding M2.4.3 Auto 58,88 MB / 31.206 kbps / 6:18 (2 passes), M2.4.2 58,88 MB / 31.206 kbps / 3:13 (1 pass). Jika first-pass output lebih jauh dari target, Auto tetap berguna; jangan mengklaim retry otomatis mubazir. Regression 40.000 kbps and target MB/audio pending.

JVM tests PASS; Android/GTA pending.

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
| Versi judul UI | M2.4.3r preview (single pass OFF default; JVM PASS; Android CI/GTA pending) |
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
