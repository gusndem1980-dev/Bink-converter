# ARCHITECTURE — Bink Converter

Checkpoint M2.4.4 preview (28 Desember 2026). Dokumen ini menjelaskan **implementasi yang ada**, bukan desain ideal. Perubahan rencana ada di [ROADMAP.md](ROADMAP.md).

## 1. Sistem dan alur utama

```mermaid
flowchart TD
 A[MP4 via SAF] --> B[Mp4Source: MediaExtractor]
 B --> C[VideoDecoder: MediaCodec]
 B --> D[AudioDecoder: MediaCodec]
 C --> E[YUV420P spool + CFR frame clock]
 C --> D
 D --> F[PcmTimeline: stereo PCM16LE 44.1 kHz]
 E --> G[NativeBridge JNI]
 G --> H[C++ BIKi video encoder]
 H --> I[Silent BIK]
 F --> J[C++ audio mux via JNI]
 I --> J
 J --> K[BIK final kandidat]
 I --> K
 K --> L[Rate and size measurement; optional retry]
 L --> M[Retain best completed output]
 M --> N[Export via SAF]
```

MainActivity mengoordinasi seluruh tahap; audio cabang opsional. Jika audio tidak ada/tidak dipilih, silent BIK menjadi hasil. Tidak menggunakan FFmpeg, Python atau RAD Tools untuk encoding Android. FFmpeg dipakai di desktop baseline/test interoperability, bukan Android runtime.

## 2. Peta source

| Path | Tanggung jawab |
|---|---|
| [MainActivity.kt](app/src/main/java/com/gusndem/binkconverter/MainActivity.kt) | UI, validasi, worker tunggal, input/output SAF, cache per job, mode/target, koordinasi pass, progress/cancel, error/hasil |
| [Mp4Source.kt](app/src/main/java/com/gusndem/binkconverter/Mp4Source.kt) | Track pertama, metadata durasi/dimensi/FPS/rotation/rate/channel dan extractor terpisah tiap decoder |
| [VideoDecoder.kt](app/src/main/java/com/gusndem/binkconverter/VideoDecoder.kt) | MediaCodec flexible YUV, crop/stride, packing Y/U/V, output CFR, timestamp dan spool file |
| [AudioDecoder.kt](app/src/main/java/com/gusndem/binkconverter/AudioDecoder.kt) | PCM 16-bit, mono/stereo input, metadata dan decoding audio; panggil PcmTimeline |
| [PcmTimeline.kt](app/src/main/java/com/gusndem/binkconverter/PcmTimeline.kt) | Align origin PTS video, trim/pad, mono → stereo, resampling linear, durasi tepat menurut frame output |
| [NativeBridge.kt](app/src/main/java/com/gusndem/binkconverter/NativeBridge.kt), [bridge.cpp](app/src/main/cpp/bridge.cpp), [control.hpp](app/src/main/cpp/control.hpp) | JNI ke satu shared library `binkbridge`, run/cancel/progress/statistik, mutex untuk satu native encode |
| [video/main.cpp](app/src/main/cpp/video/main.cpp) | BIKi container/index, raw-YUV stream, keyframe/delta, quality/rate feedback, mode CLI, flags, atomic counters, optional reconstruction dump |
| [video/blocks.hpp](app/src/main/cpp/video/blocks.hpp) | Blok 8×8, lossless/run/pattern, temporal motion, intra/inter candidate selection, bundle packing, per-plane encode |
| [video/bitstream.hpp](app/src/main/cpp/video/bitstream.hpp) | Penulis bit, alignment |
| [video/dct.hpp](app/src/main/cpp/video/dct.hpp), [quant.hpp](app/src/main/cpp/video/quant.hpp), [reconstruct.hpp](app/src/main/cpp/video/reconstruct.hpp) | Forward DCT, coefficient/quantization/cost, integer inverse dan referensi rekonstruksi |
| [video/inter.hpp](app/src/main/cpp/video/inter.hpp), [motion_simd.hpp](app/src/main/cpp/video/motion_simd.hpp) | Residual DC/AC, inter quantization, bounds/cost gate; scalar/SSE2/NEON motion scoring |
| [audio/audio_mux.cpp](app/src/main/cpp/audio/audio_mux.cpp), [audio_transform.hpp](app/src/main/cpp/audio/audio_transform.hpp) | Bink audio transform dan mux streaming silent BIK + PCM; packet schedule/preload, index/size baru |
| [CMakeLists.txt](app/src/main/cpp/CMakeLists.txt), [app/build.gradle.kts](app/build.gradle.kts) | Build native C++17 shared library, APK Kotlin |
| [baseline/](baseline/README.md) | Snapshot desktop independen sebelum Android; build/convert.py, native sources dan sample. Tidak otomatis sinkron dengan engine Android. |
| [tests/PcmTest.kt](tests/PcmTest.kt), `app/src/main/cpp/video/test_*.cpp`, `app/src/main/cpp/audio/test_transform.cpp` | Regression fixtures dan test executable host. |
| [.github/workflows/android.yml](.github/workflows/android.yml) | CI push/manual: checkout SHA-256, Java/SDK/NDK, Gradle assembleDebug, upload APK. |

## 3. Input, timeline, spool

- MainActivity menerima MP4 (URI), mengecek durasi diketahui >0 hingga satu jam, lebar 16–1920 kelipatan 16, tinggi genap 2–1080. Rotasi nonzero ditolak. Resolusi tidak diubah otomatis. Ukuran/crop yang berubah dan crop YUV ganjil ditolak. Tidak mengklaim dukungan 4K/HDR/semua codec/perangkat.
- MediaCodec decode ke YUV_420_888; pack planar Y,U,V dari rowStride/pixelStride, crop genap, jalur bulk-copy. Pada CFR, frame sebelumnya digunakan sesuai target timestamp; frame bisa diduplikasi/dilewati, bukan interpolasi optik. PTS mikrodetik nondecreasing, toleransi pembulatan 1 µs untuk 60 fps, origin PTS video pertama.
- Spool `video.yuv` seekable dibaca native per frame. Estimasi raw = width × height × 1,5 × jumlah frame (sekitar 3,11 MB/frame atau 186,6 MB/detik untuk 1080p60), belum termasuk PCM/output. Cek ruang sementara konservatif lebih besar dari dua kali raw + 64 MiB; bukan jaminan jika disk berubah.
- PCM input mono/stereo, format 16-bit, resample ke 44.100 Hz stereo interleaved little-endian secara linear. Timeline mencocokkan origin video dan panjang ceil(frames × 44100/fps); audio offset positif diisi silence, negatif/overlap dipangkas, akhir dipad/truncate. Resampler bukan bandlimited. Audio tanpa track → tidak dimux.
- Job cache privat per konversi, hasil siap diekspor/disalin via SAF. Hasil sementara sebelumnya dibersihkan saat memulai konversi baru. Native output `.partial` → rename; kegagalan/cancel dibersihkan sebisa mungkin. SAF export bukan atomic transaction yang bisa dijamin semua provider.

## 4. Video engine / container

Bink 1 varian signature **BIKi**; bukan Bink 2. Header 32-bit ukuran/offset, dimensi, jumlah frame, rate rasional, flag, track audio dan tabel N+1 offset (terminal EOF). Frame offset membawa flag keyframe; payload/alignment sesuai bitstream. Batas container 32-bit (~4,29 GB) dan native raw video maksimal satu juta frame. Mux audio membaca silent BIKi dan menulis header/index/paket baru dengan batas data per frame. Buka format lain hanya setelah implementasi/validasi khusus.

Native Android mengaktifkan `BINK_FAST_DCT=1`, `BINK_PARALLEL_PLANES=1`, `BINK_TEMPORAL=1`. Encode Y pada caller, V/U secara async dan join tiap frame; urutan bitstream Y,V,U dengan plane independen 32-bit aligned. Satu job native via mutex karena mode/flags/stats global. Native `bink_checkpoint(done,total)` mengatur cancel/progress antar-frame.

### Kandidat blok

- SKIP exact/lossy (type 0), MOTION (2), RUN (3), INTRA DCT (5), FILL (6), INTER residual (7; eksperimen), PATTERN (8), RAW (9). Pilih sesuai ukuran/error. RUN menggunakan scan serpentine dan dynamic programming. Edge padding internal untuk baris tidak genap blok.
- Stable temporal: referensi selalu **frame hasil rekonstruksi encoder**, bukan sumber asli sebelumnya; cari center/displaced +/-4 secara deterministik dengan penalti dan raster-order tie break. Tidak boleh asal menerima center yang valid.
- Intra DCT 63 AC, indeks quant 0–15; batas peak dan MSE menurut quality. Inverse integer mengikuti interoperabilitas decoder. Tabel kualitas CLI:

| q | max quantizer | peak abs | MSE |
|---:|---:|---:|---:|
| 0 | 15 | 35 | 196 |
| 50 | 11 | 20 | 64 |
| 75 | 7 | 12 | 25 |
| 90 | 3 | 7 | 9 |
| 99 | 0 | 7 | 9 |
| 100 | lossless | 0 | 0 |

Angka antar-anchor diinterpolasi; q=0 adalah floor kompresi jalur saat ini, bukan kompresi maksimum Bink. Lossless berarti terhadap YUV yang sudah didecode/dikonversi CFR, bukan bit-identik MP4 asli. Android Quality slider 100 dipetakan ke q99, lossless dipilih terpisah. Android mengirim interval keyframe 60 frame ke native. Scene detection CLI ada sebagai opsi lama, tidak diaktifkan otomatis pada Android.

### Eksperimen residual

`inter-kbps=N` (M2.3.8): setelah stable temporal menolak, pertimbangkan residual center DC/AC; peak <= min(current,20) dan MSE <= min(current,64). Cost margin minimal 40 bit terhadap baseline intra/run/raw. Coarse-first quant trial. Type 7, rekonstruksi diperbarui dan stats dicatat.

`motion-kbps=N` (M2.3.9): center yang sama, lalu jika baseline cost >120 dan center gagal/lebih mahal, evaluasi legal offset +/-4. Rank variance dari empat baris menggunakan SIMD/scalar, tiga kandidat terbaik dihitung ulang seluruh 64 piksel, butuh perbaikan variance >10%. Coba satu residual terbaik; margin estimated 80 bit terhadap baseline dan >8 bit vs center yang sudah dipilih, dengan batas rekonstruksi yang sama. Jangan emit sampled-only/uncorrected match. Nilai ini heuristik, bukan jaminan file size; perubahan referensi bisa mempengaruhi frame berikut.

M2.3.9 checkbox hanya tersedia pada bitrate dan target total size, default OFF. CLI `kbps=N` tetap stable; `inter-kbps=N` masih bisa digunakan untuk A/B host. Counter Inter total, AC subset dan Motion subset pada **hasil yang dipertahankan** tidak selalu berarti penghematan total atau kualitas.

## 5. Rate control dan output mode

| Mode | Perilaku aplikasi |
|---|---|
| Quality | `q=0..99`, satu pass |
| Video bitrate | `kbps=N` (atau experimental); target video-only file sebelum mux, termasuk overhead container video, bukan ukuran total dengan audio |
| Target file size | Angka MB desimal × 1.000.000 byte; target total termasuk audio. Estimasi audio pertama lalu gunakan overhead hasil mux terukur bila retry |
| Lossless | `q=100`, satu pass, dialog peringatan ukuran besar |

Native per-frame feedback: initial quality dari budget/byte raw, rata-rata frame size dihaluskan dan remaining budget dihitung; q dibatasi 0–99, perubahan maksimal 8 poin/frame. Native mencetak target/actual/deviation, quality range; warning >5% native. Android toleransi **8%**, maksimal 2 complete pass; retry disesuaikan dari measured bytes dan simpan output terdekat. Bitrate = bytes video × 8 / durasi output / 1000. Deviation = (actual/target − 1) × 100%. Rate flags floor/ceiling hanya jika ≥90% frame **dan** payload berada di batas; retry arah jenuh di-skip. Target tidak menjamin tercapai dan bukan hard cap.

## 6. Audio engine / mux

Audio mux native memakai PCM16LE 44.100 Hz, 1/2 channel native; Android selalu 2 channel jika diikutkan. Baca streaming satu video frame/raw audio block, menggunakan scheduling menurut clock video dan preload 18 packet pada frame awal (checkpoint berdasarkan uji GTA; jangan ubah sembarang). Header/index final di-patch, frame bounds diperiksa (video packet max 64 MiB), output limit 32-bit. Quality audio 0–100 mengontrol quant/coeff cap, bukan slider volume. Audio di Android tidak diubah oleh eksperimen rate/video.

## 7. Lifecycle, build dan test

- UI programmatic Kotlin, activity-bound single worker, handler polling stage/percent; setting dibekukan saat busy. Decode/mux progress kasar; cancel decode dan native, export tidak bisa cancel. Jika process death/activity destroy belum ada durable background job/recovery. Tidak ada server upload di kode pipeline ini; tetap audit sebelum membuat klaim privasi final.
- Namespace/applicationId `com.gusndem.binkconverter`, minSdk26, compile/target35, ARM64 only. AGP 8.7.3, Kotlin 2.0.21, Java 17, Gradle 8.9, NDK 27.2.12479018, CMake 3.22.1. Gunakan `gradle :app:assembleDebug`; repo tidak memiliki wrapper Gradle yang tercatat. Checkout CI SHA-256 khusus (jangan ganti tanpa test).
- Host test independent: `g++ -O2 -std=c++17 -pthread app/src/main/cpp/video/test_temporal.cpp -o /tmp/bink-test-temporal && /tmp/bink-test-temporal`. Untuk test CLI Android source di host, buat wrapper sementara yang mendefinisikan `bink_checkpoint(unsigned,unsigned)` noop dan `main()` memanggil `bink_video_main(argc,argv)`; lihat [TEST_RESULTS.md](TEST_RESULTS.md). Baseline desktop: `cd baseline && sh build.sh` jika dependencies lengkap.
- FFmpeg hanya sebagai pembanding interoperabilitas host: `BINK_RECON_DUMP=... ` lalu decode BIK ke raw YUV420P dan `cmp`. Game test terpisah, referensi [TEST_RESULTS.md](TEST_RESULTS.md).
- Sumber format/reconstruction constants berlisensi LGPL dalam subdirektori video/audio. Audit copyright dan pemenuhan lisensi wajib sebelum binary publik. Jangan menganggap akses format berarti izin mendistribusikan software/aset pihak ketiga.

## Compression profiling (M2.4.0)

M2.4.0 preview (28 Desember 2026) — Compression Profiling opt-in, default OFF. Tidak ada perubahan pilihan blok, kuantisasi, rate controller, audio, FPS, resolusi, atau default stable. CSV dari pass yang dipertahankan: tiga baris per frame (Y/U/V), key/delta, effective rate q (−1 bila bukan rate control), maxQuant/error/MSE, ukuran frame/plane, histogram tipe blok 0–9 dan quant 0–15 intra/inter, serta bit aktual per bundle (tree, type, color, pattern, motion, DC intra/inter, run, payload DCT intra/inter termasuk quant, run flags, alignment). Frame overhead 4 byte dan header/index kontainer bukan bagian plane. Color bundle mencakup banyak jenis blok; RAW type 9 menyumbang 512 bit per blok pada color payload, bukan total per-blok termasuk bundle overhead. Timing native frame/plane dalam µs; plane paralel sehingga waktu plane tidak dijumlahkan sebagai wall time. Footer komentar # mencatat elapsed Android, decoding video/audio, selected native video/audio-mux, selected/attempted pass, output bytes dan setting; tidak berisi path/nama sumber. CSV diekspor terpisah melalui SAF. Profiling menambah overhead yang perlu diukur.

`video/profile.hpp` menyimpan statistik lokal per plane; worker Y/U/V menulis slot terpisah. `blocks.hpp` mengambil delta `BitWriter.size_bits()` tepat pada kategori emit, tanpa mengubah bit writer atau keputusan blok; `main.cpp` menulis CSV secara streaming, dengan `.partial` dan publish setelah sukses. App mengekspor CSV pass terpilih; percobaan yang ditolak dibersihkan. Report terdiri dari header CSV, data rows, footer komentar `#`; parser dapat mengabaikan baris kosong/komentar. Native CLI opsi terakhir adalah path CSV baru setelah explicit mode. `tests/check_profile.py` memvalidasi byte/frame/index dan histogram atas BIK video-only.

## M2.4.1 — isolated metadata representation

M2.4.1 preview — Experimental Bundle Compression (default OFF). M2.4.0 real source profile: type + motion = 52,62% video plane payload. Tambahkan coding bundle type/RLE dan X/Y motion (constant signed row + BIKi prefix codes), tanpa mengubah pemilihan blok, motion search, DCT, quant, referensi, audio, FPS atau resolusi. Pilih dari 16 predefined tree shapes dengan exact bit-cost termasuk header remapping; type memilih literal atau run token per row, motion magnitude memakai prefix tree dan sign tetap; tree 0 fallback. Kandidat tidak boleh lebih besar daripada legacy syntax pada plane/frame yang sama. Profil CSV menambah legacy_frame_bytes, legacy_plane_bytes, type_tree, x_tree, y_tree. CLI: prefix `bundle-` pada explicit mode, misalnya `bundle-kbps=20000`. Dapat dikombinasikan dengan motion experiment, tetapi tes pertama harus motion OFF untuk isolasi.

Untuk mengisolasi representasi pertama, native rate controller masih mendapat byte feedback legacy yang dihitung persis dari delta bit header/type/motion dan padding 32-bit; output/file size/bitrate report memakai byte aktual. Ini mempertahankan urutan q dan rekonstruksi untuk pass yang sama, tidak menjamin dua konversi Android dengan retry target berbeda identik. Rate estimator kandidat intra/inter dan feedback adaptive memakai compressed rate aktual sengaja ditunda ke tahap terpisah; tidak klaim target 20.000 kbps sudah tercapai.

`video/bundle.hpp` menyusun canonical prefix shapes, permutation prefix 1..8 (sisa ascending), memilih exact cost, dan menulis type/motion. `blocks.hpp` mengumpulkan row decisions sebelum header, memilih plan type/X/Y per plane, mengakumulasi delta bit dibanding legacy. Tree order tetap (block type slot 0, X/Y slot 20/21, sisa tree zero). Row counts dan sign tetap; type 12–15 hanya repeat syntax. Fixed tree 0 pada OFF tetap identity. `main.cpp` menghitung actual vs legacy total, native profile optional; UI pass selection/retry memakai output actual. Host test `g++ -std=c++17 -O2 app/src/main/cpp/video/test_bundle.cpp -o test_bundle && ./test_bundle`; `python3 tests/check_bundle_pair.py legacy.csv legacy.bik compact.csv compact.bik` (video-only); external FFmpeg exact decode comparison dilakukan di host.

Format reference for BIKi leaf-count shapes, explicit symbol permutation, run-repeat and signed vector uniform coding: [FFmpeg binkdata.h](https://ffmpeg.org/doxygen/4.4/binkdata_8h_source.html), [bink.c](https://ffmpeg.org/doxygen/4.4/libavcodec_2bink_8c_source.html). New encoder logic independently implements syntax/cost selection; no FFmpeg runtime dependency.


## M2.4.2 — Intra AC Refinement (preview)

M2.4.2 preview — **Experimental Intra AC Refinement (test)**, default OFF, tidak aktif untuk Lossless/Quality 100. Dua langkah terisolasi: seleksi quantizer Intra DCT menggunakan exact integer IDCT (range 1–254, peak/MSE preset tidak dinaikkan) alih-alih floating approximation; lalu pada blok type 5 yang sudah dipilih, ranking AC lemah menurut amplitudo dequantized, uji maksimal enam prefix (1/2/4/8/16/32), zero AC hanya bila hemat minimal 3 bit payload dan exact reconstruction lolos range 0–255, source peak/MSE serta delta peak ≤ min(8, 0,4×maxError), delta MSE ≤ min(16, 0,25×maxMse). DC/quant dijaga pada tahap pruning; gate awal dapat memilih quant berbeda dari M2.4.1. Tidak mengubah audio, mode motion search, rate limit, FPS, resolusi atau baseline bundle. Karena referensi bisa berubah, total ukuran/PSNR tidak dijamin membaik; bukan lossless representation seperti M2.4.1. CLI `refine-bundle-kbps=20000`; CSV tambahan `intra_pruned_blocks`, `intra_removed_ac`, `intra_saved_bit_count` (penghematan lokal estimasi payload, **bukan** penghematan total file). Profil footer `# intra_refine=true/false`.

`video/intra_refine.hpp`, `video/dct.hpp`, `video/reconstruct.hpp` and `video/blocks.hpp`: exact candidate gate and bounded refinement before native recon storage. `reconstructIntra()` shares the existing integer IDCT with byte output and emits raw signed values for gating. No per-plane shared writes except existing stats; feature flag is set/reset per native job. Run `g++ -std=c++17 -O2 app/src/main/cpp/video/test_intra_refine.cpp -o test_intra_refine && ./test_intra_refine` host. `tests/check_profile.py` also checks refinement counters when present.


### Benchmark evidence (M2.4.2)

**Benchmark M2.4.2 (28 Desember 2026):** [Android CI #38](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52246096198) SUCCESS; konversi handset PASS, CSV internal checks PASS, GTA V dilaporkan lancar (audio/stereo/sync terpisah belum dirinci). Full HD 60 fps, 894 frames (14,9 s), 20.000 kbps, Bundle ON, Intra AC Refinement ON, Motion Inter OFF, CSV ON, audio stereo Q100. Output 58,88 MB (58.876.396 byte), aktual 31.206 kbps (+56,0%), 3:13 (193.507 ms), 1 pass. M2.4.1 59,02 MB/31.282 kbps/4:50 (290.840 ms): total size −0,24%, video bytes −0,24%, waktu −33,47%, native video 274.778→180.768 ms (−34,21%). Seluruh 894 frame rate_q=0; target masih saturasi. Intra DC+AC 62,82% payload; 243.213/3.789.558 blok Intra (6,42%) dipruning, 348.027 AC terhapus, penghematan payload lokal 1.692.559 bit (≈211,6 kB), bukan delta file. **Tidak menjadikan eksperimen default**: satu benchmark perangkat, host 75f sebelumnya +1,45% ukuran; perlu A/B lintas source, visual/audio/sync dan device sebelum promosi.


## M2.4.3 — Rate-control diagnostics

M2.4.3 preview — **Rate-control diagnostics + Experimental Actual-size Rate Feedback (test)**. Default experiment OFF; checkbox hanya tampil di mode Video bitrate/Target file size dengan Bundle Compression ON. Legacy rate feedback tetap identik saat OFF. Saat ON, native controller memakai actual frame bytes dan actual cumulative bytes alih-alih legacy bundle estimate; pemilihan quant dapat berubah sehingga bukan representasi lossless dan perlu GTA regression. CLI `actual-refine-bundle-kbps=20000` (prefix actual- sebelum refine-/bundle-, wajib bundle + bitrate). Tidak mengubah quantizer anchors, error bounds, audio pipeline, FPS/resolusi, keyframe policy, motion search, bundle coding, atau target tolerance 8%. Tidak ada strict cap baru.
 
Native snapshot per successful pass via JNI `rateStats()`: frame count, q0/q99 frames, total frame payload bytes, q0/q99 payload bytes, 90% saturation flags, min/max rate q; reset per invocation, publish after output finalize. App memvalidasi snapshot terhadap frame count+BIKi header dan file length, menampilkan statistik selected pass, actual video-only MB serta audio/mux overhead MB, dan menyimpan footer `rate_frames`, `rate_floor_frames`, `rate_ceiling_frames`, `rate_payload_bytes`, `rate_floor_payload_bytes`, `rate_ceiling_payload_bytes`, `rate_flags`, `rate_q_min`, `rate_q_max`, `actual_rate_feedback`, `retry_stop_reason`, `mux_overhead_bytes`, `selected_requested_video_kbps`. `RateDiagnostics.java` pure-JVM policy retains closest completed output, max 2 passes and existing 90% frame+payload saturation heuristic; skip when insufficient measured video budget or corrected bitrate unchanged, reason visible. q0 observed output only for current conversion, not guaranteed theoretical minimum. Advice is explicit; no automatic change of FPS/resolution/quality.

Actual feedback uses actual payload/frame bytes plus container header in cumulative budget; legacy bundle estimate and compact syntax preserved for reporting. New Java helper tested independently by CI before assembleDebug.


### M2.4.3 device observation

**Benchmark handset M2.4.3 — 28 Desember 2026:** [Android CI #40](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52248955090) SUCCESS; conversion/CSV checks PASS, GTA V dilaporkan normal (audio/stereo/sync terpisah belum dirinci). Source Full HD 894f/14,9 s, 60fps, target 20.000 kbps, Bundle ON, Intra Refinement ON, Actual-size Feedback ON, Motion OFF, CSV ON, stereo Q100. Output 58.876.396 bytes, video-only 58.121.356, mux 755.040, 31.206 kbps (+56,0%), **378.355 ms (6:18), 2 passes**, selected pass 2 (native target 10.000 kbps), stop reason max_passes. Selected pass q0=894/894 frames and 100% payload (flag 1). Relative M2.4.2 (193.507 ms, 1 pass): output/video bytes identical, selected native time 181.510 vs 180.768 ms, wall-time +184.848 ms (+95,52%). No benefit versus M2.4.2 at this requested target. This is a **performance regression / saturation retry watch**, not an in-game failure. Actual feedback remains opt-in OFF. CSV internal checks PASS (2.682 rows, 15 keyframes, exact plane/block/bit/histogram/refinement counts); no output BIK supplied for byte-by-byte verification. First-pass stats and output size unavailable because previous code only exports selected-pass CSV; do not claim first pass was already saturated or that retry was certainly redundant within M2.4.3.

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.


## M2.4.3r — Pass budget and history

M2.4.3r preview — **Single pass (no retry)** + per-pass diagnostics. Checkbox default OFF, visible only for Video bitrate / Target file size; Auto default unchanged (up to 2 passes, same correction, same 90% saturation heuristic and 8% tolerance). With Single-pass ON, exactly one candidate is attempted, no second encode even if outside tolerance; completed result still exportable, warning explicit `single_pass_limit` unless target already within tolerance. Quality/Lossless unchanged (1 pass). Native C++ encoder/bridge, quant/error bounds, bitrate feedback logic, audio, FPS/resolution and bundle/refine defaults unchanged. No automatic retry heuristic adjustment before first-pass evidence, no strict target cap.

Each completed attempt records an immutable `RateDiagnostics.PassRecord`; only closest complete output and its full frame/plane profile are kept. Failed retry records requested rate, elapsed and reason, no fabricated size or q statistics. UI reports attempts/limit, selected pass and each pass's requested/actual kbps, total MB, deviation, elapsed and q0 count. CSV footer adds `max_passes`, `single_pass_mode`, and `pass_N_*`: status, selected, requested video kbps, elapsed, decision, video/total/mux bytes, native times, target/actual metric bytes, signed deviation, desired video bytes after mux, rate/q/flags statistics and next requested bitrate only when retrying. Quality/Lossless omit target/q diagnostics. Video bitrate deviation uses video-only bytes; size mode uses muxed total. Profile OFF still displays summaries.


**Hasil handset M2.4.3r (28 Desember 2026):** [Android CI #43](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52282212668) SUCCESS. Benchmark Full HD 1920×1080, 894 frames/14,9 s, 60 fps, target 20.000 kbps, Bundle/Refine/Actual Feedback/Single pass/CSV ON, Motion OFF, audio Q100 stereo ON. Konversi, ekspor dan GTA V dilaporkan normal; audio/stereo/sync terpisah belum dirinci. Screenshot diambil setelah ekspor (status `Export complete` menggantikan ringkasan); data diambil dari CSV yang diekspor. Video-only 59.365.168 bytes, mux 755.040 bytes, total 60.120.208 bytes (60,12 MB); actual video 31.873,916 kbps (~31.874), deviation +59,37%; elapsed 220.165 ms (3:40), native video 204.479 ms, 1/1 pass, selected 1, stop `single_pass_limit`. Rate q0–56; q0 716/894 frames (80,09%), payload 51.508.604/59.361.544 bytes (86,77%), q99=0, flags=0. `tests/check_pass_history.py` PASS; 2.682 rows, 894 frames, 15 keyframes; frame/plane/bit sums, padded block totals and quant histograms consistent. No exported BIK supplied for independent header/decode/audio verification.

**Evaluasi:** compared with M2.4.3 Auto benchmark (58.876.396 bytes, 378.355 ms, 2 passes), explicit single pass is 158.190 ms faster (−41,81%) at +1.243.812 bytes (+2,11%) and +3,34 percentage points target deviation. Selected 2-pass output was smaller, so retry had a plausible size benefit; previous Auto first-pass CSV was unavailable, and this is a separate run. Current first-pass q0 frame/payload shares are below existing 90% thresholds, so no evidence that saturation skip is broken. M2.4.2 legacy feedback was still faster/smaller at this infeasible benchmark (58,88 MB, 3:13, 1 pass); actual feedback ON remains opt-in for feasible targets (M2.4.3 40 Mbps −0,05369%, one pass). Do not lower automatic saturation threshold based on one source or silently reduce quality/FPS/resolution. BIK-002/004/005 remain OPEN; no strict cap.

**Rencana awal M2.4.4 (sebelum implementasi):** pertahankan summary konversi setelah ekspor BIK/CSV, pisahkan status ekspor dari hasil terpilih agar bitrate/ukuran/deviation/waktu/pass tetap terbaca. No native or retry-policy changes; preserve Auto and explicit Single pass. Validate Target file size on same benchmark (75 MB decimal, 60fps, Bundle/Refine/Actual Feedback ON, Motion OFF, Single pass OFF, CSV ON, stereo Q100), 8% tolerance applied to muxed total; compare 40 Mbps regression where needed and report separately visual/audio/sync. Test both exports, cancelled export and subsequent conversion (no stale summary). Feasible-target OFF/ON A/B, other sources/devices and compression work (separate exact-IDCT gate vs AC pruning) remain pending.


## M2.4.4 — Persistent conversion summary (preview)

M2.4.4 preview (28 Desember 2026): UI-only fix. `ConversionDisplay.java` keeps the selected-result summary (size, video kbps, FPS, target/deviation, rate stats, timing, pass history and experiment flags) separate from operation/export status. `MainActivity` shows two labels after the progress bar; export BIK and profile CSV success, cancellation, unavailable source and write failure never overwrite the completed summary. Selecting another MP4 keeps the previous result exportable until a valid new conversion starts (explicit status explains this); cancelling input selection or rejecting invalid settings does not discard the previous result. Starting a conversion clears the summary and deletes the previous temporary output as before; failed/cancelled conversion cannot show stale results. Session-only: no persistence across activity destruction/process death; existing lifecycle/cache scope unchanged. No native C++, JNI, mux, target math, quantization, rate thresholds, resolution/FPS, defaults or Auto/Single pass behavior changed.

**Host verification:** `ConversionDisplayTest.java` PASS (initial/selection, successful result, BIK/CSV export success/cancel/failure/unavailable, invalid target status, new conversion reset, failed/cancelled conversion, profile OFF). Existing `RateDiagnosticsTest.java` PASS. Tested using local Java 21 compiler module with source/target 17; Android SDK/NDK/Kotlin/Gradle not installed locally. CI now runs display tests with JDK 17 before APK build. Android build and device/GTA regression were pending at implementation; benchmark results below.

**Rencana tes awal M2.4.4:** use same Full HD 1920×1080/60 fps benchmark, `Target file size (MB, approximate)` = **75 decimal MB** (75,000,000 bytes), Bundle ON, Intra AC Refinement ON, Actual-size Rate Feedback ON, Motion OFF, Single pass OFF (Auto), CSV ON, audio stereo Q100 ON. Tolerance is ±8% of muxed total (69–81 MB inclusive), not video-only size; output outside tolerance must retain explicit warning and actual size. Export BIK, verify summary remains visible; export profile CSV and verify same summary; cancel a subsequent export chooser and verify summary still visible and buttons usable. Send screenshot after export, CSV, report GTA visuals/audio/sync separately. Start another conversion when convenient to confirm summary clears and new result replaces it. Verify invalid settings/cancelled conversion and failed export during QA. 40 Mbps regression, feasible-target OFF/ON A/B, source/device diversity and further compression research remain pending; don't infer final release readiness.

**Hasil handset M2.4.4 (28 Desember 2026):** [Android CI #45](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52286067831) SUCCESS; user reports `In game normal` and supplied exported compression-profile CSV. Benchmark 1920×1080, 894 frames/14,9 s, 60fps, size mode target 75 decimal MB, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, Single pass OFF (Auto), audio present Q100 stereo configuration. Muxed total **73.092.412 bytes (73,09 MB), −2,54345%**, video-only 72.337.372 bytes (38.838,857 kbps), mux overhead 755.040 bytes. Requested video 38.857 kbps; target metric is total 75.000.000 bytes, measured actual 73.092.412 bytes. Selected pass 1 of 2 allowed, exactly one attempted, `within_tolerance`, total elapsed 199.618 ms (3:19), native video 186.804 ms, video decode 10.791 ms, audio decode 1.082 ms, audio/mux 296 ms. q0–92; floor 382/894 frames (42,73%), payload 34.915.016/72.333.748 bytes (48,27%); no q99 frames, flags 0. `tests/check_pass_history.py` PASS; 2.682 rows, 15 keyframes, exact frame/plane/bit sums, block counts, intra/inter q histograms, q0 payload and refinement-counter consistency. 941.731 refined blocks, 2.350.848 removed AC, estimated local payload savings 7.213.887 bits (not whole-file savings). Size target and single-attempt Auto policy PASS on this source. No independent BIK decode/source hash or separate audio/stereo/sync observation. CSV export proven by supplied file; BIK playback reported, but post-export summary visibility, canceled export and reset not explicitly confirmed on handset; UI issue remains WATCH (host unit tests PASS).

**Rencana awal controlled A/B:** use M2.4.4 and identical source/settings, 75 MB total, 60 fps, Auto (Single pass OFF), Bundle/Refine/CSV ON, Motion OFF, Q100 stereo ON; change only **Actual-size Rate Feedback OFF**. Compare actual total size/error, pass count, elapsed/native time, visual/audio/sync and exported CSV against 73,09 MB / −2,54% / 199.618 ms / 1 pass above. Confirm summary is visible after BIK/CSV export and after canceling export chooser with the same result. This isolates practical effect of feedback in feasible target mode; do not promote defaults, claim quality gain, or adjust encoder based on a single source. 40 Mbps regression/multi-source QA and separate exact-IDCT-vs-pruning A/B compression R&D remain pending.

**M2.4.4 feasible-target A/B (28 Desember 2026):** same test configuration per CSV (75 MB decimal total, 1920×1080, 894 frames/14,9 s, 60fps, Auto, Bundle/Refine/CSV ON, Motion OFF, audio present Q100, only Actual-size Rate Feedback changed; source identity not independently hashed). ON: 73.092.412 bytes, −2,54345%, 199.618 ms (3:19), 1 attempted pass, 38.838,857 video kbps. OFF: 72.461.576 bytes, −3,38457%, 389.984 ms (6:29), 2 attempted passes/selected pass 2, 38.500,154 video kbps. OFF first pass at requested 38.857 kbps = 62.867.952 total bytes (−16,176064%, decision `retry`, elapsed 187.289 ms, native video 187.080 ms); second at corrected 50.780 kbps = 72.461.576 bytes (within tolerance, elapsed 189.996 ms, native video 189.782 ms), video-only 71.706.536 bytes, mux 755.040 bytes; overall video/audio decode 10.948/1.301 ms. Selected OFF q0–92, floor 398/894 frames (44,52%), 35.729.708/71.702.912 payload bytes (49,83%), q99 0, flags 0. Both CSVs pass `tests/check_pass_history.py` and selected-frame/plane/bit/block/quant/refinement checks (2.682 rows each, 15 keyframes); OFF refined 895.782 blocks, 2.238.614 removed AC and 6.825.006 estimated local payload bits saved, not total-output savings. ON saves 190.366 ms (48,81%) at +630.836 bytes (+0,87% compared with OFF); absolute target deviation improves by 0,8411 percentage points. Benefit largely from avoiding retry at feasible target, not per-pass encoder speed or proven perceptual quality. ON GTA normal reported previously; OFF only CSV received, separate in-game playback/visual/audio/sync and UI summary retention not reported yet. Target 20 Mbps remains infeasible on this source with tested settings; both feedback options retain experimental status.

**Keputusan / rencana M2.4.5 (belum diimplementasikan):** prefer Actual Feedback ON for this feasible benchmark and retain both selectable paths/default OFF until regression across source/device/quality. Do not change rate limits, quality, FPS or resolution silently. Next compression R&D: isolate exact-integer-IDCT intra candidate selection from AC pruning (current Intra AC Refinement combines both); keep legacy and current tested paths unchanged, optional isolated mode only. Compare legacy/combined/exact-only on host fixtures (decoder/native reconstruction consistency, bytes, runtime, q/quality metrics; no claims until measured) and handset Full HD existing source with CSV and GTA playback. If marginal or visual regression, retain tested baseline. 40 Mbps regression and broad QA, including explicit post-export UI confirmation and OFF in-game, still pending.
