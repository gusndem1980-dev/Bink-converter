# ROADMAP — seluruh tahapan sampai final release

Checkpoint 28 Desember 2026 · Bink Converter Android  
Ini adalah rencana penerusan pengembangan, bukan janji bahwa setiap algoritme tertentu pasti berhasil. Prioritas dan gate di bawah mengikat proses pengujian; nomor milestone setelah M2.3.9 adalah **usulan penamaan** dan dapat disesuaikan berdasarkan hasil nyata. Rilis final hanya dengan persetujuan pemilik repo.

## Prinsip urutan

**Kompatibilitas/visual/audio → keselamatan file → efisiensi kompresi → kecepatan/resource → kualitas UX → QA → signed release.** Tidak menunggu angka 20.000 kbps yang terbukti mustahil pada semua konten; profil dulu, lalu tetapkan target realistis dan dokumentasikan jika floor tetap ada. Gunakan checkpoint stabil, perubahan isolated, opt-in untuk eksperimen, dan catat setiap hasil.

## Fase 0 — Fondasi encoder desktop (M0.x–M1.15.x) — selesai sebagai prototipe

- [x] Eksplorasi BIKi header/index, bitstream, streaming, keyframe dan lossless blocks; tests decode host.
- [x] FILL/PATTERN, SKIP/MOTION, RUN/RAW, integer reconstruction dan intra DCT quantization.
- [x] Quality slider, feedback bitrate, estimate file size, scene/temporal/inter-DCT experimental.
- [x] Audio native transform/mux, stereo, preload/timeline, sinkronisasi. Pengujian GTA oleh pemilik (cakupan dan revisi lihat TEST_RESULTS).
- [x] Integrasi MP4 desktop, progress/cancel, size mode, baseline independen tersimpan pada `baseline/`.
- Referensi rinci: [baseline README](baseline/README.md), [video README](baseline/video/README.txt), [audio README](baseline/audio/README.txt). Tidak menginterpretasikan prototipe desktop sebagai build final Android.

## Fase 1 — Port Android dan CI (M2.0.x–M2.3.3)

- [x] MediaExtractor/MediaCodec, SAF input/export, YUV420P dan timestamp CFR, PCM stereo 44,1 kHz.
- [x] Kotlin + JNI + native C++17 encoder/mux tanpa FFmpeg runtime.
- [x] App id, progress, cancel/cache, Android CI SHA-256, APK debug ARM64.
- [x] Fast DCT, parallel plane, optimasi terukur; Android/GTA dasar dilaporkan lulus.

## Fase 2 — Kontrol output dan stabilisasi (M2.3.4–M2.3.9)

- [x] Stable temporal prediction; optimasi exact/deterministic dan bulk-copy YUV; timing 60 fps rounding.
- [x] Mode Quality, bitrate, estimasi total size, lossless terpisah; pengukuran aktual, corrective retry (max 2) dan retain closest.
- [x] M2.3.5.2 target 30 fps pada fixture tester mencapai deviasi kecil (lihat TEST_RESULTS).
- [x] M2.3.6 Full HD60 lulus visual, target rendah belum tercapai.
- [x] M2.3.7 gagal visual; recovery M2.3.7r lulus dan menjadi baseline stabil. Jaga output stable.
- [x] M2.3.8 center residual opt-in: GTA visual/audio PASS, manfaat ukuran kecil.
- [x] M2.3.9 motion residual opt-in: host regression/FFmpeg PASS, Android CI #31 SUCCESS.
- [x] **Gate/resume pertama:** M2.3.9 ON diuji di GTA; tester melaporkan normal (audio/sync tidak dirinci terpisah). 82,07 MB, 43.660 kbps, 5:04, 1 pass. Penghematan marginal, mode tetap opt-in. Lanjut M2.4.0 profiling, bukan promosi eksperimen.

### Prosedur tes M2.3.9 (historis; gunakan kembali untuk regresi)

1. Pakai [Build #31](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51967351157) / commit engine `37a062b3fb35befed8ee6c0999b5376c70b5ce35c9b04e6a9ce456bd7a27430c`. Rebuild jika artifact expired.
2. Pakai source Full HD yang sama; FPS=60; Video bitrate=20000 kbps; centang Experimental Motion Inter DCT; Audio quality=100; Include audio=ON. Jangan ganti source atau setting saat membandingkan. Simpan hash/source metadata jika pemilik menyediakannya, bukan media copyrighted di repo.
3. Rekam actual video kbps, total MB, deviation, time/pass, Inter/AC/Motion counts, visual/audio, apakah selesai di GTA. Banding M2.3.7r (82,22 MB, 43.739 kbps, 4:44 1 pass), M2.3.8 (82,09 MB, 43.672 kbps, 4:56 1 pass). Jika perlu uji M2.3.9 OFF juga.
4. PASS visual/audio hanya bila gambar mulus tanpa shadow/ghost/pixel stale, rusak/crash, dan suara stereo jelas, tidak putus/desync. Jika gagal, kembalikan flag OFF dan isolasi: jangan ubah banyak hal sekaligus. Jika pass tetapi savings/speed tidak layak, catat no practical gain; simpan sebagai eksperimen host atau nonaktifkan pada release.
5. Catat hasil dan keputusan pada TEST_RESULTS/PROJECT_STATE/KNOWN_ISSUES/CHANGELOG/ROADMAP sebelum memilih fase berikut.

## Fase 3 — Compression R&D (usulan M2.4.x; tahap berikutnya)

Tujuan: rate control lebih efektif tanpa cacat visual, bukan memaksa angka ukuran dengan menurunkan kualitas secara tidak terkendali. Kendala BIK-002/004.

- [x] M2.4.0 implementasi instrumentasi opt-in + validasi host (bit-identik, CSV reconciled); Android CI, CSV dan benchmark perangkat telah selesai.
- [x] M2.4.0 **Profiling baseline (benchmark utama; perlu perluasan source/device untuk QA)** — per-frame size, qmin/qmax, floor/ceiling ratio, keyframe vs delta, distribusi type block/plane/quant, estimated vs actual bits, timing per tahap. Ukur source tester, sample repo yang boleh digunakan dan fixture sintetik. Simpan hasil terstruktur CSV/Markdown, metadata input dan commit.
- [x] M2.4.1 **Implementasi compact type/motion bundles + exact representation cost** — host bit-identical reconstruction PASS; default OFF.
- [x] M2.4.1 **Android/CSV/in-game gate (benchmark utama; QA lintas source/device dan audio/sync terpisah tetap pending)** — benchmark 1080p60 pengguna dengan compact ON, Motion Inter OFF; jangan promosi jika gagal.
- [ ] **Bit-cost / rate estimator lanjutan** — perbaiki estimasi actual bundle/vector/DC/AC overhead; bandingkan rate-distortion secara terukur, hindari kandidat yang secara lokal murah tetapi menaikkan ukuran keseluruhan. Uji terhadap center/motion residual existing; buat gate yang jelas, tidak otomatis enable.
- [x] M2.4.2 **Implementasi awal optimasi coding yang terisolasi (host PASS; ukuran mixed)** — teliti distribusi blok yang mendominasi floor (RAW/RUN/INTRA, motion miss, keyframe). Uji peningkatan entropy/bundle, transform/quant selection atau prediksi yang kompatibel BIKi berdasarkan data. Salah satu ide per branch/commit; target visual yang terukur; jangan mengubah error bound/rekonstruksi tanpa regresi. Jika trial tidak memperbaiki, revert/disable dan dokumentasikan.
- [x] M2.4.3 **Implementasi awal rate control dan target practicality (host PASS; CI/GTA/CSV at 20 Mbps PASS, retry performance watch)** — perbaiki feedback/prediksi target, scene/keyframe-aware allocation jika aman, akurasi file size termasuk audio; pengukuran floor, adaptive retry yang terukur. Hard target size (opsional): jika diminta, refuse oversized output atau sarankan setting eksplisit; jangan memasang hard cap palsu. Pertahankan 8% tolerance sebagai baseline, jika diubah catat dan uji.
- [ ] M2.4.x setelah checkpoint M2.4.4 **Profil/preset yang realistis** — evaluasi 30 vs 60, 720p vs 1080p, kualitas vs target. 20.000 kbps pada 1080p60 adalah target eksperimen, bukan requirement mutlak semua source. Tambah pilihan rescale/FPS hanya bila disetujui, tampilkan dimensi/out fps sebelum encode. Jangan silently downgrade.
- [ ] M2.4.5 **Gate compression** — banding visual/no ghost, frame/timing/audio, actual Mbps/MB, quality metrics rekonstruksi (opsional PSNR/SSIM host), elapsed; perbaikan signifikan pada real source (usulan penghematan ≥5% pada setting sama jika layak, bukan syarat historis), atau putuskan plateau dan stabilkan. Untuk target yang feasible, upayakan deviasi ≤8% tanpa tradeoff visual; target infeasible harus warning yang benar. Tidak mempromosikan M2.3.7 yang gagal.

Acceptance: bitstream decode/recon cocok, input yang telah lolos tetap lulus GTA, tidak ada visual/audio regression, target/quality limits transparan, output stable jika flag OFF.

## Fase 4 — Performance, storage dan reliability (usulan M2.5.x)

- [ ] Profil ARM64 nyata: porsi decode/packing, DCT/motion/mux, I/O, elapsed, CPU/thermal, peak RSS, disk. Benchmark minimum 3 repeat jika feasible; catat device/setting dan sumber.
- [ ] Optimasi bit-identik terlebih dahulu (NEON aktual, buffers reuse, pool plane tasks bila terbukti, pruning dan I/O). Jangan menyimulkan speedup dari host x86 atau run yang tumpang tindih.
- [ ] Evaluasi spool/streaming/chunking dengan cache dan lifetime aman; pastikan rate retry tidak rusak dan referensi temporal tetap benar. Cek storage preflight realistis, limit 32-bit/frame/durasi, disk-full dan cleanup orphaned temp. Pertahankan fallback.
- [ ] Cancel setiap tahap, termasuk startup, decode, video/audio, retry, export; jangan kehilangan hasil yang sudah selesai. SAF behavior local/cloud provider, permission revoke, parse malformed MP4, codec stall, output exists; pesan actionable. Jika atomic export tak mungkin, beri status partial.
- [ ] Activity background, screen lock, rotation, app kill, process death, cache eviction: desain foreground conversion job/persistent state dan recovery/cancel, atau batasi dengan jelas pada release. Jangan claim background processing sebelum lulus.
- [ ] Gate reliability: no crash/data loss, cleanup terbukti, cancel/import/export sesuai, memory/storage within documented scope, benchmark tidak regresi tanpa alasan jelas.

## Fase 5 — Feature completeness (usulan M2.6.x)

- [ ] Validasi source info (codec, duration, dimension, input FPS, track/audio). Perjelas output FPS integer & CFR behavior, no interpolasi 60, warning kasus unsupported; source-FPS/auto jika relevan.
- [ ] Evaluasi resize/crop/rotation/HDR handling sebagai fitur terpisah. Jangan mengubah source default; tolak yang belum didukung dengan pesan jelas. 4K/Bink2 bukan scope release awal kecuali pemilik menyepakati target baru.
- [ ] Audio: test stereo L/R, mono→stereo, source 44,1/48 kHz, offset positif/negatif, mute, no track, audio quality. Pertahankan audionya yang sudah diterima; normalisasi/gain optional hanya bila diperlukan dan anti-clipping. Jangan mengubah preload/clock tanpa GTA regression.
- [ ] Output semantics: Quality vs Lossless vs bitrate vs total MB, satuan estimasi, source/output summary, optional GTA loading preset/guide (batas sekitar 25 detik hanya observasi game, jangan hard-code seolah batas BIK).
- [ ] Pastikan mode default bersih; eksperimen boleh dipertahankan sebagai advanced opt-in bila benar-benar layak; jika tidak, hide/drop dari release UI dan simpan di CLI/test history.
- [ ] Gate: semua mode yang dijanjikan berfungsi pada matriks, unsupported inputs gagal aman, tidak ada fitur setengah jadi yang dipasarkan.

## Fase 6 — UI/UX dan identitas aplikasi (usulan M3.0 preview)

- [ ] Desain UI sederhana dan visually distinct, tidak menyalin RAD Tools. Perbaiki status-bar/insets, layout responsif, scroll, keyboard, label mode, button states, feedback error; accessibility text size dan contrast.
- [ ] Tampilkan pilih MP4/source metadata, pengaturan output, audio, estimated limit, progress nyata, elapsed; hasil MB/bitrate/FPS/deviation, export success. Tambah How it works/tips kualitas/durasi/storage dan warning yang relevan. Indonesia/English bila pemilik setuju; jangan duplikasi label.
- [ ] Persetujuan branding, ikon asli, nama app, app id yang dipertahankan (saat ini com.gusndem.binkconverter), versionName/Code final. Keystore permanen dari pemilik bila disepakati; jangan memasukkan keystore, password, key atau credential di repository.
- [ ] Gate UI: semua action teruji, input invalid jelas, no glitch/cancel/overlap status bar, no misleading target achieved, tidak ada akses permission yang tidak diperlukan.

## Fase 7 — Regression, QA, beta dan release candidate (usulan M3.1 RC)

- [ ] Tambah CI otomatis native unit/regression (bitstream, DCT, motion+SIMD, temporal/DC/AC, transform audio, PCM timeline, rate, container index/bounds). Checkout SHA-256 dan artifact debug tetap valid. Test FFmpeg decode/reconstruction dalam host toolchain; tidak ship FFmpeg runtime.
- [ ] Siapkan corpus legal/user-owned/sintetik: static, gradient, fine texture/noise, fast movement, scene cuts, lighting, 720p30, 1080p30/60, source 24/25/30/60, silent/stereo/mono, offset, VFR, short/25s/long. Simpan generator/metadata/hash, bukan aset game/RAD executable.
- [ ] Matriks Android: beberapa perangkat ARM64, API minimal/versi target yang tersedia, vendor MediaCodec berbeda; test 30/60, quality low/high, bitrate achievable/infeasible, size, lossless pendek, no audio, cancellation, storage/error, repeated jobs. Test binary signed/optimized yang sama dengan calon release.
- [ ] Matriks GTA V in-game terhadap fixture yang sah: tidak crash/black frame/shadow/stale pixel, audio jelas stereo/no dropout, A/V sync, logo/load transition; batas loading >25s dicatat sebagai behavior game jika terbukti. Pisahkan test playback FFmpeg/player dari in-game.
- [ ] Profil size APK, performance, memory/thermal; review keamanan storage, dependency/source/license/private data. Distribusi LGPL/notice/source/build instructions sesuai audit sebelum publikasi. Dokumentasikan unsupported format, known issues, how to use, privacy.
- [ ] Gate RC: tidak ada P0 open, P1 yang memengaruhi scope ditutup atau diterima pemilik dengan batas jelas. No untested experiment default. Reproducible build/signed install/update/export dan GTA pass. Update TEST_RESULTS dengan commit/source/settings/device/build/result/evidence. RC minimal satu siklus QA penuh; jika gagal buat RC berikutnya, jangan publish.

## Fase 8 — Final release standalone (usulan 1.0.0)

- [ ] Pemilik menyetujui scope, nama, versionName/code (code > 4 dan monoton terhadap semua versi yang pernah dipasang), lisensi, signed APK dan distribusi. Nomor 1.0.0 usulan, tidak ditetapkan otomatis.
- [ ] Konfigurasi release Gradle/R8 hanya setelah diuji native library loading; signing dengan keystore permanen/secret aman dan backup pemilik. Audit tidak ada secret/aset proprietary. Test clean install dan upgrade sesuai signing key; debug key berbeda bisa butuh reinstall, jelaskan jika berlaku.
- [ ] Siapkan workflow tagged build/release, artifact APK ARM64 signed, SHA-256 checksum, source archive, release notes/changelog, README tutorial, lisensi/notice/source obligation, known limitations. Uji workflow pada candidate terlebih dahulu.
- [ ] Final manual check: CI success, verify APK signature/package/version/checksum, install dan ulang test GTA pada APK **exact release**, ukuran dan audio sesuai, export normal.
- [ ] Dengan persetujuan pemilik, buat tag/release GitHub (mis. v1.0.0), unggah artifact yang telah diuji, verifikasi unduhan. Repository saat ini private; ubah public **hanya atas instruksi eksplisit**. Jangan publish otomatis ketika checkpoint selesai.
- [ ] Simpan rollback plan: last signed stable release/tag serta release notes, source commit, backup key milik pemilik. Jangan mengganti artifact diam-diam; perbaikan melalui patch version resmi. Update PROJECT_STATE menjadi released setelah bukti publication.
- [ ] Post-release: triage issue, reproduce dengan fixture, regression setiap hotfix, patch releases.

## Fase 9 — Setelah standalone final (opsional, jalur proyek GTA5 Tools)

- [ ] Evaluasi integrasi modul Bink Converter dengan GTA5 Tools, bukan syarat release standalone kecuali diminta. Pisahkan UI/orchestration dari engine API, namespace/shared native libs/cache, signing, error/cancel dan action navigation. Pertahankan converter standalone untuk A/B dan rollback.
- [ ] Gabungkan hanya dengan persetujuan pemilik setelah integrasi regression (RPF/OIV/YTD/audio/dll tidak terdampak). Hindari menggandakan engine atau menarik binary closed-source pihak ketiga. Uji semua fitur app induk sebelum release baru.

## Keputusan berdasarkan CSV M2.4.0

M2.4.0 Android CI #34 SUCCESS; handset 1080p60 benchmark (894 frame, 14,9 s) 82,22 MB / 43.739 kbps / +118,7% / 5:02 / satu pass. Tester "In game lancar", audio/sync tidak dirinci terpisah. Export CSV PASS, terverifikasi 2.682 row dan ukuran video 81.463.400 byte. Rate q 0 pada semua frame; type+motion 52,62% payload, intra DC+payload 44,97%, native video 290,147 dari 302,373 s. Diagnosis dan rincian [TEST_RESULTS.md](TEST_RESULTS.md).

M2.4.1 berikutnya: bit-cost / rate estimator dan eksperimen isolated compact type/motion bundle yang lossless secara representasi (default OFF; decoder reconstruction exact), tanpa mengubah audio, motion search, quality limits, resolusi atau FPS. Prioritas berdasarkan hasil CSV nyata, bukan mengejar inter residual marginal. Target tetap belum tercapai; metadata saja tidak cukup untuk menjamin 20.000 kbps.

## M2.4.2 — Intra AC Refinement (preview)

M2.4.2 preview — **Experimental Intra AC Refinement (test)**, default OFF, tidak aktif untuk Lossless/Quality 100. Dua langkah terisolasi: seleksi quantizer Intra DCT menggunakan exact integer IDCT (range 1–254, peak/MSE preset tidak dinaikkan) alih-alih floating approximation; lalu pada blok type 5 yang sudah dipilih, ranking AC lemah menurut amplitudo dequantized, uji maksimal enam prefix (1/2/4/8/16/32), zero AC hanya bila hemat minimal 3 bit payload dan exact reconstruction lolos range 0–255, source peak/MSE serta delta peak ≤ min(8, 0,4×maxError), delta MSE ≤ min(16, 0,25×maxMse). DC/quant dijaga pada tahap pruning; gate awal dapat memilih quant berbeda dari M2.4.1. Tidak mengubah audio, mode motion search, rate limit, FPS, resolusi atau baseline bundle. Karena referensi bisa berubah, total ukuran/PSNR tidak dijamin membaik; bukan lossless representation seperti M2.4.1. CLI `refine-bundle-kbps=20000`; CSV tambahan `intra_pruned_blocks`, `intra_removed_ac`, `intra_saved_bit_count` (penghematan lokal estimasi payload, **bukan** penghematan total file). Profil footer `# intra_refine=true/false`.

**Benchmark M2.4.2 (28 Desember 2026):** [Android CI #38](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52246096198) SUCCESS; konversi handset PASS, CSV internal checks PASS, GTA V dilaporkan lancar (audio/stereo/sync terpisah belum dirinci). Full HD 60 fps, 894 frames (14,9 s), 20.000 kbps, Bundle ON, Intra AC Refinement ON, Motion Inter OFF, CSV ON, audio stereo Q100. Output 58,88 MB (58.876.396 byte), aktual 31.206 kbps (+56,0%), 3:13 (193.507 ms), 1 pass. M2.4.1 59,02 MB/31.282 kbps/4:50 (290.840 ms): total size −0,24%, video bytes −0,24%, waktu −33,47%, native video 274.778→180.768 ms (−34,21%). Seluruh 894 frame rate_q=0; target masih saturasi. Intra DC+AC 62,82% payload; 243.213/3.789.558 blok Intra (6,42%) dipruning, 348.027 AC terhapus, penghematan payload lokal 1.692.559 bit (≈211,6 kB), bukan delta file. **Tidak menjadikan eksperimen default**: satu benchmark perangkat, host 75f sebelumnya +1,45% ukuran; perlu A/B lintas source, visual/audio/sync dan device sebelum promosi.

**Rencana awal M2.4.3 (sebelum implementasi):** rate-control feasibility/floor diagnostics. Mengingat seluruh frame rate_q=0, tambah pelaporan minimum terukur untuk jalur/preset yang dipilih, bedakan target video dan total mux, pertahankan stop retry ketika saturasi, rekomendasikan alternatif eksplisit (misalnya 30 fps atau resolusi lebih rendah jika kelak tersedia) tanpa otomatis mengubah FPS/resolusi/quality bounds. Target 20.000 kbps pada source ini berarti ~37,25 MB video, ~35,9% lebih kecil dari 58,12 MB aktual; feedback/rate estimator sendiri tidak dapat menjamin selisih tersebut. Optimasi coding lanjutan hanya setelah profil dan regresi; pertimbangkan memisahkan exact IDCT gate (performa) dari AC pruning (penghematan marginal), uji A/B terisolasi sebelum keputusan default.

- [x] M2.4.2 Android CI + in-game + CSV gate (benchmark utama); pengurangan waktu signifikan, ukuran marginal, default OFF; QA lintas source/device dan audio/sync terpisah tetap pending.

## M2.4.1 checkpoint

M2.4.1 benchmark utama: [CI #36](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52241904262) SUCCESS, CSV PASS, in-game dilaporkan normal (audio/sync terpisah belum dirinci). 1080p60, 14,9 s, 20.000 kbps target, bundle ON/motion OFF, profile ON/stereo Q100: 59,02 MB, 31.282 kbps, +56,4%, 4:50 satu pass; dibanding M2.4.0 turun 28,22% total, 28,48% video. Legacy estimate 81.463.400 byte persis baseline; seluruh 894 frame q0. Type -71,02%, motion -36,46%; intra DC+payload tak berubah, kini 62,89% payload. Detail [TEST_RESULTS.md](TEST_RESULTS.md).

Rencana awal M2.4.2 (sebelum implementasi di atas): evaluasi optimasi intra DCT berbasis actual coefficient payload cost dan sparse AC pruning/refinement, hanya kandidat yang lolos exact integer reconstruction peak/MSE bound yang sudah ada, tanpa memperlonggar toleransi default dan tanpa perubahan audio, FPS, resolusi, motion search, bundle baseline. Opt-in OFF; pertahankan bundle ON saat uji A/B. Uji PSNR/error/cost, drift temporal, host decoder exact terhadap recon output, key/delta dan GTA ghosting; hasil visual tidak dijamin bit-identik seperti bundle karena koefisien bisa berubah. Jika tidak efektif atau cacat, rollback. Rate control feedback aktual lanjutan tetap terpisah; target 20.000 kbps tidak dijanjikan.

M2.4.1 preview — Experimental Bundle Compression (default OFF). M2.4.0 real source profile: type + motion = 52,62% video plane payload. Tambahkan coding bundle type/RLE dan X/Y motion (constant signed row + BIKi prefix codes), tanpa mengubah pemilihan blok, motion search, DCT, quant, referensi, audio, FPS atau resolusi. Pilih dari 16 predefined tree shapes dengan exact bit-cost termasuk header remapping; type memilih literal atau run token per row, motion magnitude memakai prefix tree dan sign tetap; tree 0 fallback. Kandidat tidak boleh lebih besar daripada legacy syntax pada plane/frame yang sama. Profil CSV menambah legacy_frame_bytes, legacy_plane_bytes, type_tree, x_tree, y_tree. CLI: prefix `bundle-` pada explicit mode, misalnya `bundle-kbps=20000`. Dapat dikombinasikan dengan motion experiment, tetapi tes pertama harus motion OFF untuk isolasi.

Untuk mengisolasi representasi pertama, native rate controller masih mendapat byte feedback legacy yang dihitung persis dari delta bit header/type/motion dan padding 32-bit; output/file size/bitrate report memakai byte aktual. Ini mempertahankan urutan q dan rekonstruksi untuk pass yang sama, tidak menjamin dua konversi Android dengan retry target berbeda identik. Rate estimator kandidat intra/inter dan feedback adaptive memakai compressed rate aktual sengaja ditunda ke tahap terpisah; tidak klaim target 20.000 kbps sudah tercapai.

Tes handset: gunakan MP4 benchmark Full HD 14,9 s yang sama, output 60 FPS, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Experimental Bundle Compression ON, Compression profiling ON, audio Q100 stereo ON. Export BIK dan CSV, test GTA V (visual/audio/sync), kirim screenshot dan CSV. Baseline M2.4.0 82,22 MB, 43.739 kbps, 5:02 (profiling ON), satu pass. Jangan menilai penghematan fixture sintetis sebagai estimasi pasti source tester. Jika ada cacat visual/crash, test ulang bundle OFF dan hentikan promosi.

## Aturan kerja tiap milestone

Buat commit/branch terukur dari baseline tervalidasi; catat implementasi, host checks, CI run, exact Android config, manual GTA result dan known issues. Gunakan flag default OFF untuk eksperimen sampai evidence. Jangan tandai checklist sebelum bukti; jika roadmap berubah, tulis alasan dan persetujuan. Jika akun ChatGPT berganti, repo ini tetap sumber rencana dan checkpoint.


## M2.4.3 checkpoint

M2.4.3 preview — **Rate-control diagnostics + Experimental Actual-size Rate Feedback (test)**. Default experiment OFF; checkbox hanya tampil di mode Video bitrate/Target file size dengan Bundle Compression ON. Legacy rate feedback tetap identik saat OFF. Saat ON, native controller memakai actual frame bytes dan actual cumulative bytes alih-alih legacy bundle estimate; pemilihan quant dapat berubah sehingga bukan representasi lossless dan perlu GTA regression. CLI `actual-refine-bundle-kbps=20000` (prefix actual- sebelum refine-/bundle-, wajib bundle + bitrate). Tidak mengubah quantizer anchors, error bounds, audio pipeline, FPS/resolusi, keyframe policy, motion search, bundle coding, atau target tolerance 8%. Tidak ada strict cap baru.
 
Native snapshot per successful pass via JNI `rateStats()`: frame count, q0/q99 frames, total frame payload bytes, q0/q99 payload bytes, 90% saturation flags, min/max rate q; reset per invocation, publish after output finalize. App memvalidasi snapshot terhadap frame count+BIKi header dan file length, menampilkan statistik selected pass, actual video-only MB serta audio/mux overhead MB, dan menyimpan footer `rate_frames`, `rate_floor_frames`, `rate_ceiling_frames`, `rate_payload_bytes`, `rate_floor_payload_bytes`, `rate_ceiling_payload_bytes`, `rate_flags`, `rate_q_min`, `rate_q_max`, `actual_rate_feedback`, `retry_stop_reason`, `mux_overhead_bytes`, `selected_requested_video_kbps`. `RateDiagnostics.java` pure-JVM policy retains closest completed output, max 2 passes and existing 90% frame+payload saturation heuristic; skip when insufficient measured video budget or corrected bitrate unchanged, reason visible. q0 observed output only for current conversion, not guaranteed theoretical minimum. Advice is explicit; no automatic change of FPS/resolution/quality.

**Benchmark handset M2.4.3 — 28 Desember 2026:** [Android CI #40](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52248955090) SUCCESS; conversion/CSV checks PASS, GTA V dilaporkan normal (audio/stereo/sync terpisah belum dirinci). Source Full HD 894f/14,9 s, 60fps, target 20.000 kbps, Bundle ON, Intra Refinement ON, Actual-size Feedback ON, Motion OFF, CSV ON, stereo Q100. Output 58.876.396 bytes, video-only 58.121.356, mux 755.040, 31.206 kbps (+56,0%), **378.355 ms (6:18), 2 passes**, selected pass 2 (native target 10.000 kbps), stop reason max_passes. Selected pass q0=894/894 frames and 100% payload (flag 1). Relative M2.4.2 (193.507 ms, 1 pass): output/video bytes identical, selected native time 181.510 vs 180.768 ms, wall-time +184.848 ms (+95,52%). No benefit versus M2.4.2 at this requested target. This is a **performance regression / saturation retry watch**, not an in-game failure. Actual feedback remains opt-in OFF. CSV internal checks PASS (2.682 rows, 15 keyframes, exact plane/block/bit/histogram/refinement counts); no output BIK supplied for byte-by-byte verification. First-pass stats and output size unavailable because previous code only exports selected-pass CSV; do not claim first pass was already saturated or that retry was certainly redundant within M2.4.3.

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.

- [x] Android CI/handset/GTA/CSV benchmark 20.000 kbps; 2-pass wall time regression.
- [x] Feasible target 40.000 kbps ON: 39.979 kbps, −0,1%, 1 pass, GTA reported normal.
- [x] M2.4.3r per-pass diagnostics and explicit single-pass policy implemented; JVM PASS.
- [x] M2.4.3r Android CI #43, handset single-pass 20 Mbps vs Auto best, CSV/pass-history and GTA benchmark PASS (target still missed).
- [x] M2.4.4: independent conversion summary and export status implemented; JVM PASS.
- [x] M2.4.4 Android CI #45, handset target MB/CSV and GTA benchmark PASS (73,09 MB / −2,54% / 1 pass).
- [x] M2.4.4 feasible 75 MB ON/OFF A/B, both conversions within tolerance; CSV PASS; ON saves 48,81% wall time.
- [x] M2.4.4: OFF GTA normal + summary after export confirmed by tester.
- [ ] Cancelled export/new conversion on device; 40 Mbps regression, audio/sync and source/device diversity.
- [x] M2.4.5 isolated Exact IDCT candidate gate; native host and FFmpeg verification PASS.
- [ ] M2.4.5 Android/handset/GTA and CSV benchmark gate (75 MB).
- [ ] Optional hard size cap, scene-aware allocation, and separate exact-IDCT speed/pruning A/B remain future work; do not claim target always reachable.


## M2.4.3r checkpoint

M2.4.3r preview — **Single pass (no retry)** + per-pass diagnostics. Checkbox default OFF, visible only for Video bitrate / Target file size; Auto default unchanged (up to 2 passes, same correction, same 90% saturation heuristic and 8% tolerance). With Single-pass ON, exactly one candidate is attempted, no second encode even if outside tolerance; completed result still exportable, warning explicit `single_pass_limit` unless target already within tolerance. Quality/Lossless unchanged (1 pass). Native C++ encoder/bridge, quant/error bounds, bitrate feedback logic, audio, FPS/resolution and bundle/refine defaults unchanged. No automatic retry heuristic adjustment before first-pass evidence, no strict target cap.

Each completed attempt records an immutable `RateDiagnostics.PassRecord`; only closest complete output and its full frame/plane profile are kept. Failed retry records requested rate, elapsed and reason, no fabricated size or q statistics. UI reports attempts/limit, selected pass and each pass's requested/actual kbps, total MB, deviation, elapsed and q0 count. CSV footer adds `max_passes`, `single_pass_mode`, and `pass_N_*`: status, selected, requested video kbps, elapsed, decision, video/total/mux bytes, native times, target/actual metric bytes, signed deviation, desired video bytes after mux, rate/q/flags statistics and next requested bitrate only when retrying. Quality/Lossless omit target/q diagnostics. Video bitrate deviation uses video-only bytes; size mode uses muxed total. Profile OFF still displays summaries.

**Hasil handset M2.4.3r (28 Desember 2026):** [Android CI #43](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52282212668) SUCCESS. Benchmark Full HD 1920×1080, 894 frames/14,9 s, 60 fps, target 20.000 kbps, Bundle/Refine/Actual Feedback/Single pass/CSV ON, Motion OFF, audio Q100 stereo ON. Konversi, ekspor dan GTA V dilaporkan normal; audio/stereo/sync terpisah belum dirinci. Screenshot diambil setelah ekspor (status `Export complete` menggantikan ringkasan); data diambil dari CSV yang diekspor. Video-only 59.365.168 bytes, mux 755.040 bytes, total 60.120.208 bytes (60,12 MB); actual video 31.873,916 kbps (~31.874), deviation +59,37%; elapsed 220.165 ms (3:40), native video 204.479 ms, 1/1 pass, selected 1, stop `single_pass_limit`. Rate q0–56; q0 716/894 frames (80,09%), payload 51.508.604/59.361.544 bytes (86,77%), q99=0, flags=0. `tests/check_pass_history.py` PASS; 2.682 rows, 894 frames, 15 keyframes; frame/plane/bit sums, padded block totals and quant histograms consistent. No exported BIK supplied for independent header/decode/audio verification.

**Evaluasi:** compared with M2.4.3 Auto benchmark (58.876.396 bytes, 378.355 ms, 2 passes), explicit single pass is 158.190 ms faster (−41,81%) at +1.243.812 bytes (+2,11%) and +3,34 percentage points target deviation. Selected 2-pass output was smaller, so retry had a plausible size benefit; previous Auto first-pass CSV was unavailable, and this is a separate run. Current first-pass q0 frame/payload shares are below existing 90% thresholds, so no evidence that saturation skip is broken. M2.4.2 legacy feedback was still faster/smaller at this infeasible benchmark (58,88 MB, 3:13, 1 pass); actual feedback ON remains opt-in for feasible targets (M2.4.3 40 Mbps −0,05369%, one pass). Do not lower automatic saturation threshold based on one source or silently reduce quality/FPS/resolution. BIK-002/004/005 remain OPEN; no strict cap.

**Rencana awal M2.4.4 (sebelum implementasi):** pertahankan summary konversi setelah ekspor BIK/CSV, pisahkan status ekspor dari hasil terpilih agar bitrate/ukuran/deviation/waktu/pass tetap terbaca. No native or retry-policy changes; preserve Auto and explicit Single pass. Validate Target file size on same benchmark (75 MB decimal, 60fps, Bundle/Refine/Actual Feedback ON, Motion OFF, Single pass OFF, CSV ON, stereo Q100), 8% tolerance applied to muxed total; compare 40 Mbps regression where needed and report separately visual/audio/sync. Test both exports, cancelled export and subsequent conversion (no stale summary). Feasible-target OFF/ON A/B, other sources/devices and compression work (separate exact-IDCT gate vs AC pruning) remain pending.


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


## M2.4.5 handset checkpoint — 30 Desember 2026

- [x] Android CI #49 and isolated-mode/rate/display tests passed.
- [x] Primary 1080p60, 75 MB target-size test: one pass, 73.10 MB (−2.54%), 2:55; tester reports GTA V in-game normal; CSV validates Exact IDCT-only ON and zero pruning.
- [ ] Remaining M2.4.5 gate: 20 Mbps bitrate-floor diagnostic with Exact IDCT-only ON; alternate source; explicit audio/stereo/sync check. Keep experimental modes opt-in until these gates are met.
- [ ] After the gate, decide whether M2.4.6 should focus on rate-floor diagnostics/preset guidance or a narrowly scoped compression experiment. Do not promise 20 Mbps if the content/encoder floor prevents it.


## M2.4.5 — 20 Mbps floor diagnostic checkpoint (30 Desember 2026)

- [x] Exact IDCT-only 1080p60 handset test; GTA V playback reported normal.
- [x] CSV confirms 20,000 kbps requested; final 31,280.2 kbps (+56.40%), 59.014 MB, 5:07; selected pass 2 reached q0 on all 894 frames. Exact-only active; zero AC pruning.
- [ ] M2.4.6: improve floor detection/retry policy. Avoid a second pass at a lower nominal target after evidence indicates q0 saturation; expose a measured minimum bitrate/target-infeasible warning rather than claim target success.
- [ ] Validate the revised decision policy with pass-1 floor proportions and a second materially different source; do not alter quantization/error bounds, resolution or FPS implicitly.
- [ ] Continue codec-compatible representation research only with decoder exactness and GTA visual QA. Explicit audio/stereo/sync test remains pending.


## M2.4.6 — Near-Floor early-stop gate (30 Desember 2026)

- [x] Android CI #70: policy tests, conversion/export display tests, isolated intra-mode tests, Android debug build and artifact upload passed.
- [x] Handset CSV confirms near-floor flag=4 at 717/894 q0 frames (80.11%) and 86.81% q0 payload; retry stopped after one pass.
- [x] Observed 2:43 vs prior two-pass 5:07 on this source; output 60.28 MB / 31,996 kbps for 20 Mbps request (+59.79%). Do not claim target achievement.
- [ ] User to verify this exact exported file in GTA V; explicitly check visual artifacts, audio playback, stereo and A/V sync.
- [ ] Repeat with a materially different source (different motion/detail/scene complexity) and compare whether early-stop threshold remains appropriate.
- [ ] Only after these gates, consider merging to main. No default changes, signed release or promotion of experimental modes yet.


### M2.4.6 validation update — 30 Desember 2026

- [x] User tested the exact 60.28 MB output in GTA V: visual playback normal.
- [x] User reports audio playback normal for the same output.
- [ ] Explicit A/V synchronization and stereo-channel integrity check (not separately reported).
- [ ] Repeat with a materially different source (different motion/detail/scene complexity) to validate the near-floor threshold.
- [ ] Only after the above gates, consider merge to main. No default changes or release yet.


### M2.4.6 two-pass sample update — 30 Desember 2026

- [x] User reports selected BIK playback in GTA V is visually normal and audio is normal.
- [x] CSV confirms pass 1 at 81.73% q0 frames and 84.16% q0 payload; current 85% threshold correctly did not stop retry; pass 2 reached 91.83% / 93.12% q0.
- [ ] Investigate frame count: source ffprobe reports 893 frames; CSV reports 881 frames. Capture Android track duration, decoded output frame count, first/last PTS and encoder input frame count before deciding whether there is a real discrepancy.
- [ ] After frame accounting is understood, evaluate whether 83% q0 payload is a safe experimental threshold. Do not change the stable threshold solely from this one boundary sample.
- [ ] Explicit A/V sync and stereo-channel check remain optional additional validation; user reports basic audio normal.
- [ ] Merge/release only after the above diagnostics and alternate-source tests.


## M2.4.7 — Frame accounting diagnostics

- [x] Add extractor sample count, MediaCodec output frame count, YUV output frame count, source track duration/FPS, first/last PTS, and expected frame estimates.
- [x] Display frame accounting after conversion and export the same values in CSV metadata.
- [x] Add Java tests for 893-frame and 881-frame duration estimates and invalid inputs.
- [x] Android CI #89 SUCCESS; debug artifact uploaded.
- [ ] Install M2.4.7 on handset and rerun the same MP4 with identical encoding settings and CSV profiling enabled.
- [ ] Compare extractor samples vs MediaCodec images vs YUV frames vs native encoder frames; explain the 12-frame discrepancy.
- [ ] Only after frame accounting is understood, test a candidate 83% near-floor payload threshold separately; keep current 85% policy unchanged meanwhile.
- [ ] Re-run GTA V visual/audio validation if the output differs.


## Final-frame rounding correction — 31 Desember 2026

- [x] Analyze M2.4.7 profile: extractor 880, MediaCodec 880, YUV 881, native encoder 881.
- [x] Isolate one extra frame to final-frame padding, caused by ceil-based estimate and inclusive duration comparison.
- [x] Change duration frame estimate to nearest frame and final padding to target count.
- [x] Add tests for 14.667 s / 60 fps = 880 frames, 14.883333 s / 60 fps = 893 frames, and 14.667 s / 30 fps = 440 frames.
- [x] Android CI #96 SUCCESS; debug artifact uploaded.
- [ ] Install #96 debug APK and rerun same MP4 with identical settings and profiling enabled.
- [ ] Confirm extractor 880 / MediaCodec 880 / YUV 880 / native 880.
- [ ] Test visual and audio playback in GTA V.
- [ ] Only after device validation, decide whether to merge the correction branch.


## Final-frame padding correction — completed (31 Desember 2026)

- [x] Diagnose phantom final frame in M2.4.7 profile.
- [x] Round duration estimates to nearest frame and pad only to target count.
- [x] Add regression tests and pass Android CI #96.
- [x] Rerun same source MP4 on handset: extractor 880 / MediaCodec 880 / YUV 880 / native encoder 880.
- [x] Confirm frame indices 0–879 and all Y/U/V planes are present.
- [x] User confirms GTA V playback smooth/normal, audio/visual normal.
- [x] Mark one-frame final-padding issue resolved.
- [ ] Continue rate-control precision work separately; current second pass improves deviation +15.40% to +12.60% but still does not meet the 20,000 kbps target.


## M2.4.8 — Adaptive rate policy experiment

- [x] Add opt-in early-stop candidate at >=80% q0 frames and >=83% q0 payload.
- [x] Keep existing 90/90 floor and 80/85 near-floor policies unchanged.
- [x] Keep experimental option OFF by default; standard retry policy remains unchanged.
- [x] Add native threshold tests and Java decision/flag validation tests.
- [x] Add checkbox and CSV metadata to identify whether policy was enabled.
- [x] Android CI #107 SUCCESS; debug APK artifact uploaded.
- [x] Install #107 APK and repeat same 1080p60 source with experimental early-stop ON.
- [x] CSV confirms one pass, flag bit 8, `experimental_near_floor`, 880/880 frame accounting.
- [x] User confirms resulting BIK plays normally in GTA V.
- [x] Record measured output 43.64 MB and +15.40% target deviation; +1.03 MB versus prior two-pass output.
- [x] Keep OFF by default: the feature trades a larger file for skipping one retry pass.
- [ ] Test at least one low-motion and one high-motion source before considering merge or threshold changes.

The 83% threshold is experimental. It does not mathematically prove that the requested bitrate is impossible. Do not change q limits or lower visual quality to force a target without a separate quality acceptance test.


## M2.4.8 source-diversity testing — 1 Jan 2027

- [x] Low profile CSV: one pass, −4.76% deviation, 1,082/1,082 output frame accounting, within tolerance.
- [x] High profile CSV: one pass, +16.53% deviation, 958/958 output frame accounting, standard floor-saturated flag 1.
- [x] Confirm audio present in both CSV metadata.
- [x] Confirm neither profile has frame-accounting mismatch.
- [x] Confirm experimental flag 8 did not trigger: low stopped within tolerance; high stopped by standard floor flag 1.
- [ ] Confirm both newly generated BIK files play normally in GTA V, including audio.
- [ ] Find a source/target combination that reaches the experimental 80% q0-frame / 83% q0-payload candidate without triggering standard floor flags, then validate flag 8 and one-pass behavior.
- [ ] Keep experimental policy opt-in and OFF by default until branch-specific trigger and multiple source profiles are validated.


- [x] Confirm both low-profile and high-profile BIK outputs play normally in GTA V (user confirmation, 1 Jan 2027).
- [x] Record source-diversity playback regression coverage; low profile stayed within tolerance, high profile stopped at standard compression floor.
- [x] Confirm one direct experimental flag-8 trigger-case had already passed GTA V playback in the 1080p60 benchmark.
- [ ] Keep early-stop opt-in and OFF by default; do not merge until the feature scope and release decision are reviewed.


## Final M2.4.8 code audit — 1 Jan 2027

- [x] Audit Kotlin UI option plumbing and ensure opt-in state is passed to native encoder.
- [x] Audit native prefix parsing, per-run reset, flag 8 threshold and existing floor/near-floor precedence.
- [x] Audit Kotlin Stats validation and retry decision ordering.
- [x] Audit frame-accounting patch and existing regression tests.
- [x] Fix stale CSV validators to understand flags 4 and 8.
- [x] Add synthetic flag-8 profile validator regression test and run it in CI.
- [x] Android CI #115 SUCCESS, including debug APK build and artifact upload.
- [x] Confirm low-motion, high-motion and flag-8 outputs play normally in GTA V (user testing).
- [x] Merge M2.4.8 feature branch into `main` after CI validation.
- [ ] Prepare signed release build separately: confirm keystore/signing workflow, update app version metadata, inspect release packaging/minification, and upload signed release artifact.


## PR and signed-release pipeline setup — 1 Jan 2027

- [x] Create PR #1 and merge it into `main` after CI validation.
- [x] Trigger Android CI on `pull_request` events.
- [x] Verify latest PR CI #121 passed all tests, debug assembly and artifact upload.
- [x] Add environment-backed release signing configuration to Gradle.
- [x] Add manual signed-release workflow restricted to `main`, with APK signature verification and SHA-256 checksum.
- [x] Configure repository Actions secrets for the signing keystore and passwords.
- [ ] Select release versionName/versionCode and execute signed release workflow after merge to `main`.
- [ ] Install and test the signed release APK before publishing a GitHub Release.


- [x] Validate signed release build configuration in CI using an ephemeral test keystore; APK signature verification passed in PR CI #125 and push CI #124.
- [x] Configure production signing secrets; manual signed-release workflow dispatch remains pending version selection.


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


- [x] Build production-signed APK v0.4.8 (versionCode 5), verify signature and checksum.
- [x] Install production-signed APK on device and confirm app identity/version/signature and normal operation.
- [ ] Publish GitHub Release v0.4.8 with signed APK and SHA-256 checksum.
- [ ] Continue UI/theme refresh on `feat/ui-theme-refresh`, keeping engine behavior unchanged.


- [x] Integrate supplied Bink Converter red monogram as adaptive launcher icon on graphite background.
- [ ] Verify launcher icon appearance on device (launcher mask, light/dark wallpaper, app info).
- [ ] Continue Dark Graphite + Electric Blue UI theme refresh.
- [ ] Simplify Convert screen into main settings plus expandable Advanced Settings without removing experimental controls.
- [ ] Keep all engine defaults, conversion behavior, audio path, export, cancellation, and diagnostics unchanged during UI work.


- [x] Update Android CI to upload both Debug APK and production-signed Release APK on push/manual dispatch.
- [x] Keep production keystore/passwords in GitHub Secrets and limit signed artifact generation to non-PR events.
- [ ] Verify the next CI run uploads both artifacts and the Release APK passes production signature verification.
- [ ] Install the signed CI APK on-device (versionCode 6) and verify launcher icon, app identity, conversion, audio, export, and GTA V playback.


## M2.4.9 UI refresh
- [x] Apply Dark Graphite + Electric Blue visual theme to Convert screen.
- [x] Use supplied Bink monogram in app header.
- [x] Group core conversion settings into a clear main card.
- [x] Move experimental options and CSV profiling into collapsed Advanced Settings.
- [x] Keep audio control, quality sliders, output FPS/mode, target controls, progress, summary and export actions.
- [ ] Confirm Android CI build and both artifact outputs after UI changes.
- [ ] Device-test scrolling, keyboard/input, spinner, sliders, advanced expand/collapse, lossless warning, cancel, BIK/CSV export and result-summary persistence.
- [ ] Re-run a representative MP4 → BIK conversion and confirm visual/audio playback in GTA V before merge.
