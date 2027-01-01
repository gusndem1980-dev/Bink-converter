# TEST RESULTS — Bink Converter

Updated 28 Desember 2026. Pisahkan **PASS host decode/reconstruction**, **PASS Android build**, **PASS konversi handset**, dan **PASS GTA V in-game**. Satu jenis PASS tidak membuktikan jenis lainnya. Data user di bawah adalah laporan pengujian manual dalam percakapan; tidak dilakukan pengukuran ulang pada perangkat saat penulisan dokumen. Sumber benchmark Full HD asli tidak disimpan di repo ini; exact hash, PTS, durasi/device/GTA build belum diketahui. MB mengikuti tampilan/angka tester; kbps desimal.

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

## 1. Checkpoint utama Android/GTA (source Full HD yang sama, target 20.000 kbps, 60 fps)

| Versi | Build | BIK total | Video aktual | Deviasi | Waktu | Pass | Visual GTA | Audio GTA |
|---|---|---:|---:|---:|---|---|---|---|
| M2.3.6 | [#15](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51955697319) | 82,22 MB | 43.739 kbps | +118,7% | 9:23 | jumlah pass tidak tercatat | PASS, normal | In-game lolos menurut user, audio terpisah tidak dirinci |
| M2.3.7 | [#22](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51960456789) | 78,63 MB | 41.810 kbps | +109,1% | 1:16 | 1 | **FAIL**: shadow/pixel terlambat dirender | tidak dirinci |
| M2.3.7r | [#29](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51962094180) | 82,22 MB | 43.739 kbps | +118,7% | 4:44 | 1 | **PASS** normal mulus, tanpa cacat visual | tidak dirinci pada laporan recovery |
| M2.3.8 ON | [#30](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51964615877) | 82,09 MB | 43.672 kbps | +118,4% | 4:56 | 1 | **PASS** normal | **PASS** normal |
| M2.3.9 ON | [#31](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51967351157) | 82,07 MB | 43.660 kbps | +118,3% | 5:04 | 1 | **PASS** in-game normal menurut tester | tidak dirinci terpisah; stereo aktif pada screenshot |

Semua build yang ditautkan di tabel di atas CI SUCCESS saat dicek 27 Desember 2026. #31 artifact `bink-converter-debug` tersedia saat dicek (debug, bukan signed final).

- M2.3.7 FAIL sekalipun waktu dan size turun. Recovery M2.3.7r restores stable behavior; tetap best-effort target. Tidak ada alasan memakai M2.3.7 sebagai baseline.
- M2.3.8: Inter blocks 15.061; AC 14.900. Penghematan total 0,13 MB (0,16%), bitrate -67 kbps (0,15%), waktu +12 s dibanding recovery. Penurunan size sangat kecil, bukan pencapaian target. 
- M2.3.9 test 28 Desember 2026: screenshot menunjukkan Inter 16.961, AC 16.798, Motion residual 2.091 blocks, audio quality 100/stereo aktif, rate limit saturated, retry skipped. Tester: "In game normal". Penghematan relatif M2.3.8 hanya 0,02 MB (~0,024%; bitrate -12 kbps), waktu +8 s; terhadap M2.3.7r 0,15 MB (~0,18%), waktu +20 s. Bukti tidak mendukung menjadikannya default. Audio/sync tidak dirinci terpisah, sumber/hash/device belum diukur ulang. Lanjut profiling tanpa perubahan encoder.
- Source benchmark ini disebut Full HD input sekitar 14 MB dalam histori. Tiap perbandingan wajib pakai source/setting sama. Jangan menyamakan ukuran input terkompresi MP4 dengan expected output BIK.

## 2. Pengujian Quality/target mode — M2.3.5.2

Setting screenshot: output 30 fps, Audio quality 100, Include audio stereo aktif. Input sama menurut rangkaian tes (hash belum tercatat).

| Mode | Target / setting | Hasil total | Video aktual | Deviasi target | Keterangan |
|---|---|---:|---:|---:|---|
| Quality | 50 | 7,41 MB | 5.230 kbps | n/a | user melaporkan Quality 50 lolos |
| Quality | 100 (visual, bukan lossless) | 17,38 MB | 13.209 kbps | n/a | user melaporkan Quality 100 lolos |
| Video bitrate | 5.000 kbps | 7,12 MB | 5.000 kbps | -0,0% | konversi berhasil pada screenshot |
| Video bitrate | 10.000 kbps | 12,99 MB | 9.694 kbps | -3,1% | konversi berhasil pada screenshot |
| Target total size | 7,00 MB | 6,88 MB | 4.812 kbps | -1,7% | konversi berhasil pada screenshot |

Untuk tiga mode controlled, screenshot membuktikan output selesai/akurat untuk sample; uji in-game terpisah tiap baris belum dikonfirmasi. Waktu tidak ditulis dalam screenshot. Target 30 fps ini bukan bukti semua Full HD60 target feasible.

## 3. Riwayat laporan tester terdahulu (versi tidak pasti atau tidak dapat dipetakan tanpa bukti)

Terpisah dari tabel versi-referensi di atas agar tidak menebak asosiasi build:

- Uji perbandingan RAD Tools vs native: stereo dua channel terdengar, suara jelas normal kemudian tidak patah; sample A/C normal. Pada eksperimen audio terdahulu sempat terdengar bunyi kontinu sampai akhir animasi. Uji berikutnya audio terdengar dan normal; tidak dianggap bug aktif tanpa muncul ulang.
- GTA V loading video sekitar ±25 detik dapat dibaca; video lebih panjang masuk game sebelum selesai. Ini observasi loading di perangkat/game tester, bukan batas container atau encoder.
- Konversi input MP4 3,9 MB → BIK 25,4 MB sekitar 4 menit; GTA normal dengan audio mulus. Uji berikutnya 3:27 dan 2:47 dengan ukuran tetap, visual/audio PASS. Volume MP4 terdengar lebih keras di pemutar dan GTA; RAD Tools juga kurang lebih demikian, tester menerima audio sebagai PASS.
- Tes selanjutnya 1:01, output 7,1 MB, lulus visual/audio tanpa kerusakan; retest ukuran dan waktu tetap.
- Uji tambahan 1920×1080 input 14 MB, 60 fps, kualitas 100: ~5 menit dan output 1,44 GB. Berikutnya hasil export 265 MB; pada uji lain 30 s/199 MB, kelancaran dipertanyakan oleh tester dari rekaman (tidak ada kesimpulan PASS/FAIL pasti). Lossless diberi peringatan. Output lain 16,5 MB dalam 55 s, visual lebih lancar dari sebelumnya. Jangan jadikan angka dari setting tidak lengkap sebagai perbandingan apples-to-apples.
- Pengguna mengulang bahwa dua hasil stereo jelas/tidak terputus, beberapa sampel, test in-game normal. Catatan arsip pra-GitHub tidak selalu menyimpan metadata tiap pengujian.

## 4. Desktop/native awal — bukti tersimpan di baseline

Rincian per versi ada di [baseline/video/README.txt](baseline/video/README.txt), [baseline/audio/README.txt](baseline/audio/README.txt), [baseline/README.md](baseline/README.md). Ini ringkasan checkpoint yang benar-benar tercatat, bukan hasil dijalankan ulang.

| Milestone | Bukti host yang tercatat | Scope |
|---|---|---|
| M1.1–M1.4 | sample 30 frame, keyframe interval, raw exact; 1080p 3 frame, mixed rows, PATTERN exact | FFmpeg, silent |
| M1.5–M1.8 | shifted 64×64 37676→16956 byte; sample 925556 byte; M1.6 byte-identik dan 1080p30 30 frame 0,48→0,18s single run; M1.7 150 frame ukuran turun sedikit/waktu naik; M1.8 fast/quality exact | Linux host, bukan Android |
| M1.12.1–M1.12.4 | full AC, adaptive q; M1.12.3 all 7 modes reconstruction exact; M1.12.4 sample dan 150-frame interval 30/60/120 exact | FFmpeg decode dan reconstruction |
| M1.12.5–M1.12.6r3 | residual DC/AC, motion dan adaptive inter quant; M1.12.6r sample 120504 byte; r2 32 inter/1 AC, FFmpeg exact | experimental host |
| M1.13.2r | 320×24030 sample target 700/900/1200/1600 kbps, repeated sample 5/15s, dalam 5%; reconstruction exact | bukan hard cap |
| M1.13.6b–e | 6 frame 720p/1080p fast DCT reconstruction exact; parallel planes, NEON optional | ARM64 actual harus tes |
| M1.14.9r | Q0/Q100 audio mux byte-identik dari GTA-tested M1.14.9; 30/60s pengulangan sample FFmpeg decode/video hash PASS; tail padding ~40,8/38,1 ms | 44,1kHz, GTA extended pending |
| M1.15.1 | MP4 synthetic 320×24030 5s stereo & silent: FFmpeg -xerror, video hashes sama | desktop integration |
| M1.15.2r/r2/r3 | 12 frame 640×360 Q50 exact 115468 byte; 6 frame 720p30 Q50 SHA sama, 3,03→2,82s; SSE2 100.000 randomized score + extreme, short sample identical | single short benchmarks |
| M1.15.3 | delayed audio timestamp sync sample | positive offset test, lainnya perlu validasi |
| M1.15.4/r | preview syntax/build PASS, end-to-end timed out; r 64×64 10fps 1s target 90000 byte → 66192 byte fast/precise/hard, all FFmpeg decode | target approximate |
| M1.15.5 | silent 64×64 10fps 1s, 4-pass target size, cancel native encode | desktop only |

## 5. Native Android-path regression terbaru

M2.3.7r recovery: source block decisions kembali M2.3.6; regression center vs better displaced match dan 10.001 temporal matches, byte-identik baseline pada fixture yang dibandingkan. Evidence in README/commit dan user GTA test.

M2.3.8:
- Host native regression 10.001 temporal comparisons, DC/AC, max error/MSE/cost/lossless gates PASS. Stable 720p30 Q50 dan 5.000 kbps byte-identik.
- FFmpeg exact internal reconstruction pada 320×240 changing-light fixture dan 12 frame 1080p60 noise (AC). Native video-only pairs: 60-frame synthetic 1080p60 noise 7.236.604 → 7.167.620 bytes; upscaled sample 2.464.040 → 2.463.880 bytes; brightness fixture 545.408 → 509.812 bytes. Bukan hasil user 14 MB MP4.
- GTA result di tabel bagian 1.

M2.3.9 (commit 37a062b3fb35):
- [x] 10.001 temporal comparisons plus moving-block regression; corrected motion dx/dy +/- dan edge bounds; residual DC, AC, cost, peak/MSE, exact lossless gate.
- [x] 1.000 scalar vs sampled SIMD motion score comparisons pada host. Ini tidak membuktikan NEON device; CI melakukan compile ARM64 saja.
- [x] Byte-identical stable 720p30 Q50 dan 5000 kbps output, serta M2.3.8 center-only fixture. 
- [x] FFmpeg decode raw vs encoder reconstruction `cmp` exact pada kedua fixture bergerak 320×240 dan 12-frame 1080p60 noisy (982 inter/982 AC/484 motion). Native host test.
- [x] Android CI Build #31 SUCCESS (assembleDebug).
- [x] GTA test 28 Desember: tester melaporkan normal, konfigurasi ON; lihat tabel bagian 1. Audio/sync terpisah belum dirinci.

| Fixture video-only | M2.3.8 bytes | M2.3.9 bytes | Motion blocks M2.3.9 | Kesimpulan |
|---|---:|---:|---:|---|
| 1080p60 noise, 60 frame, 20000 kbps | 7.167.620 | 7.134.840 | 2.524 | -0,46%, target masih jauh |
| 1080p60 upscaled sample, 60 frame, 20000 kbps | 2.463.880 | 2.463.880 | 0 | sama |
| 320×24030 moving brightness/DC, 24 frame, target 300 kbps | 614.312 | 606.456 | 1.674 | -1,28% |
| 320×24030 moving brightness/AC, 24 frame, target 300 kbps | 641.192 | 644.008 | 274 | +0,44% |

Kandidat lokal menunjukkan manfaat campuran. Jangan claim universal savings/speed; pencarian motion menambah CPU. Waktu benchmark yang berjalan bersamaan tidak dijadikan perbandingan handset. Target 20 Mbps tidak terbukti attainable pada source user dengan engine ini.

## 6. Reproduksi native host — tanpa Android SDK

Jalankan dari root repo pada Linux/host yang memiliki C++17 compiler dan FFmpeg. Simpan semua output di direktori sementara unik. Jangan overwrite file input.

```sh
g++ -O2 -std=c++17 -pthread app/src/main/cpp/video/test_temporal.cpp -o /tmp/bink-test-temporal
/tmp/bink-test-temporal

# CLI wrapper untuk source Android (jangan tambahkan ke APK):
tmp=$(mktemp -d)
cat > "$tmp/host.cpp" <<'EOF'
void bink_checkpoint(unsigned,unsigned) {}
int bink_video_main(int,char**);
int main(int argc,char** argv){return bink_video_main(argc,argv);}
EOF
g++ -O3 -std=c++17 -pthread "$tmp/host.cpp" app/src/main/cpp/video/main.cpp -o "$tmp/binkvideo"
ffmpeg -v error -f lavfi -i testsrc2=size=1920x1080:rate=60 -frames:v 12 -pix_fmt yuv420p -f rawvideo "$tmp/input.yuv"
export BINK_FAST_DCT=1 BINK_PARALLEL_PLANES=1 BINK_TEMPORAL=1
BINK_RECON_DUMP="$tmp/recon.yuv" "$tmp/binkvideo" encode "$tmp/input.yuv" "$tmp/out.bik" 1920 1080 60 1 60 motion-kbps=20000
ffmpeg -v error -i "$tmp/out.bik" -pix_fmt yuv420p -f rawvideo "$tmp/decoded.yuv"
cmp "$tmp/recon.yuv" "$tmp/decoded.yuv"
```

Fixture testsrc2 contoh reproduksi ini **bukan** fixture noise dengan byte count historis (itu dibuat di scratch). Bandingkan internal reconstruction, jangan mengharapkan byte count sama dari footage berbeda. Mode stable `kbps=20000`, center-only `inter-kbps=20000`, motion `motion-kbps=20000`, Quality `q=50`; output path selalu berbeda. Baseline desktop dapat diuji via `cd baseline; sh build.sh`, lalu `python3 convert.py input.mp4 output.bik --video-quality 50 --audio-quality 100`.

## 7. Form hasil test berikutnya

Isi untuk setiap source dan setting; tandai NOT RUN jika belum diuji.

| Field | Value |
|---|---|
| Milestone / commit / CI run / APK hash | |
| Device / Android / GTA version / test location (logo/loading) | |
| Source basename, own/authorized source hash, size, codec, dimensions, duration, input FPS, audio | |
| Output mode / FPS / Q / target / flag / audio quality / include audio | |
| Video actual kbps / total MB / deviation / elapsed / passes | |
| Inter / AC / Motion blocks / saturation flags | |
| Conversion / export / playback host/player / GTA visual / GTA audio / A-V sync | |
| Ghosting/frozen pixels/crash/cutoff/audio clipping/dropout | |
| PASS / FAIL / PENDING; evidence screenshot/log; follow-up | |

Tahap M2.4.0 profiling selesai pada benchmark utama; gunakan protokol [ROADMAP.md](ROADMAP.md) untuk regresi. Jangan mengunggah aset game/source copyrighted ke repositori. Perluasan QA wajib mencakup test matrix di fase release candidate.

## M2.4.0 Compression Profiling — host validation (28 Desember 2026)

Host PASS dengan g++ C++17; fixture sintetik 320×240 30 fps 18 frame: Q50, Q100 native lossless, stable 5000 kbps, motion 5000 kbps; baseline M2.3.9, M2.4.0 OFF dan ON byte-identik semua. Fixture noisy 1920×1080 60 fps 6 frame: stable dan motion 20.000 kbps ON byte-identik M2.3.9; FFmpeg decode byte-identik dengan dump rekonstruksi native. CSV validator PASS seluruh fixture dan serial Q50: jumlah bit bidang = plane bytes × 8, jumlah plane + 4 = frame bytes menurut index BIKi, jumlah blok dan histogram quant konsisten. Path collision rejected. Existing temporal tests PASS (10.001 temporal, 1.000 sampled score, moving/DC/AC/edge gates). Android CI dan export CSV telah PASS; laporan in-game normal; audio/sync terpisah dan overhead ARM64 terkontrol belum diverifikasi.

Tes perangkat: APK M2.4.0 preview, MP4 Full HD benchmark yang sama, output 60 fps, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Compression profiling ON, audio Q100 dan stereo ON. Konversi, export BIK dan profil CSV, uji GTA (visual/audio/sync), kirim CSV dan screenshot status. Baseline pembanding stable M2.3.7r 82,22 MB/43.739 kbps/4:44. Belum ada klaim target 20.000 tercapai. Analisis profile nyata sebelum M2.4.1; jangan mengaktifkan pressure spatial lama yang menyebabkan ghosting.


## Benchmark perangkat M2.4.0 — 28 Desember 2026

Android CI [#34](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52238489733) SUCCESS. Tester: "In game lancar" (visual/playback PASS; audio/sync tidak dirinci terpisah). Screenshot dan CSV: 1920×1080, 60/1 fps, 894 frame/14,9 s, target video 20.000 kbps, motion experimental OFF, profiling ON, audio Q100 stereo ON; 82.218.440 byte total (82,22 MB), 81.463.400 byte video (43.739 kbps), +118,7%, pass 1, retry saturation skipped, 5:02. Identik dalam ukuran/bitrate dengan recovery M2.3.7r; identitas biner pada perangkat belum diperiksa. Selisih waktu +18 s dibanding 4:44 sebelumnya bukan pengukuran overhead profiling terkontrol.

Validasi CSV: 2.682 row Y/U/V, tiap frame tiga plane unik, jumlah bit kategori sama dengan ukuran plane × 8; jumlah plane + 4 byte sama dengan frame; histogram block dan quant konsisten; total frame + header/index = 81.463.400 byte, sesuai footer. 894/894 rate_q=0, maxQuant=15, max_error=35, max_mse=196. 15 keyframe, 879 delta; keyframe hanya 4,44% dari payload bytes. CSV mentah tidak dimasukkan ke repo; simpan ringkasan teragregasi.

| Komponen bit aktual | Byte (desimal) | % payload plane |
|---|---:|---:|
| Intra payload (AC + quant) | 33.017.356,75 ekuivalen | 40,53% |
| Block type bundle | 21.962.317,25 ekuivalen | 26,96% |
| Motion vectors bundle | 20.900.990,25 ekuivalen | 25,66% |
| Intra DC | 3.617.950,50 ekuivalen | 4,44% |
| Pattern | 1.396.027 | 1,71% |
| Color | 517.560,875 ekuivalen | 0,64% |

Total 43.555.680 blok: 51,81% SKIP (22.566.644), 38,85% MOTION (16.920.495), 8,63% INTRA (3.759.235), sisanya FILL/PATTERN/RUN/RAW; hanya 219 RAW (~0,017% payload). Y 65.907.560 byte (80,91%), U 7.917.344 (9,72%), V 7.631.296 (9,37%). Quant intra index 15 dipakai 692.292 blok (18,42% intra); rate_q=0 bukan berarti semua blok quant=15. Waktu decode video 10,602 s, decode audio 0,903 s, native video 290,147 s (~95,96% total), audio mux 0,261 s, total 302,373 s.

Diagnosis: type dan motion menyumbang 52,62% payload (~42,86 MB); engine saat ini fixed tree zero, row types uniform shortcut atau nibble 4 bit/block, vectors nonuniform selalu magnitude nibble 4 bit plus sign bila nonzero. Fokus M2.4.1 pada bit-cost/rate estimator + compact bundle entropy/constant-vector coding yang valid BIKi, opt-in dan reconstruction-identical. Jangan mengubah pilihan blok, motion search, kuantisasi, resolusi, fps, audio atau default pada eksperimen representasi pertama. Verifikasi decoder exact, bit accounting, GTA regression, dan ukur baseline vs eksperimen. Target 20.000 kbps berarti 37,25 MB video; diperlukan pengurangan 44,21 MB (~54,3%). Bahkan jika seluruh 42,86 MB type/motion dihapus (tidak mungkin), sisa masih ~38,60 MB; jadi metadata coding saja tidak dijamin mencapai target. Evaluasi DCT/rate secara terpisah jika perlu. Tidak ada janji target/hard-cap.

## M2.4.1 — host bundle compression tests (28 Desember 2026)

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

Untuk mengisolasi representasi pertama, native rate controller masih mendapat byte feedback legacy yang dihitung persis dari delta bit header/type/motion dan padding 32-bit; output/file size/bitrate report memakai byte aktual. Ini mempertahankan urutan q dan rekonstruksi untuk pass yang sama, tidak menjamin dua konversi Android dengan retry target berbeda identik. Rate estimator kandidat intra/inter dan feedback adaptive memakai compressed rate aktual sengaja ditunda ke tahap terpisah; tidak klaim target 20.000 kbps sudah tercapai.

Tes handset: gunakan MP4 benchmark Full HD 14,9 s yang sama, output 60 FPS, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Experimental Bundle Compression ON, Compression profiling ON, audio Q100 stereo ON. Export BIK dan CSV, test GTA V (visual/audio/sync), kirim screenshot dan CSV. Baseline M2.4.0 82,22 MB, 43.739 kbps, 5:02 (profiling ON), satu pass. Jangan menilai penghematan fixture sintetis sebagai estimasi pasti source tester. Jika ada cacat visual/crash, test ulang bundle OFF dan hentikan promosi.


## Benchmark perangkat M2.4.1 — 28 Desember 2026

Android CI [#36](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52241904262) SUCCESS. Tester: "In game normal"; playback/visual dilaporkan PASS, audio/sync tidak dirinci terpisah. Setting sama benchmark M2.4.0: 1920×1080, 60 fps, 894 frame/14,9 s, target 20.000 kbps video, motion residual OFF, bundle compression ON, profile ON, stereo 44,1 kHz Q100 ON. Output 59.016.996 byte (59,02 MB), video 58.261.956 byte (31.282 kbps), +56,4%, 4:50, 1 pass, retry saturation skipped. Dari M2.4.0 total 82.218.440 byte, turun 23.201.444 byte/28,22% total; video turun 28,48%. Waktu turun 12 s (observasi satu run, bukan benchmark timing terkontrol). Audio mux overhead sama 755.040 byte (bukan verifikasi audio bit-identik).

CSV 2.682 baris PASS: jumlah bit kategori = plane bytes ×8, jumlah plane + 4 = frame bytes, legacy plane +4 = legacy frame, semua plane compact <= legacy; histogram block dan quant konsisten. Jumlah video aktual + header/index cocok footer. Estimasi legacy total, termasuk header/index, 81.463.400 byte persis ukuran baseline M2.4.0; 894/894 rate_q=0, 15 keyframe/879 delta. Semua total histogram jenis blok, intra quant 0–15, intra DC/payload bit counts sama dengan profile M2.4.0 sebelumnya; ini konsisten dengan representasi-only, bukan bukti decode bit-identik pada GTA/perangkat.

| Komponen | M2.4.0 bits | M2.4.1 bits | Penghematan | % payload baru |
|---|---:|---:|---:|---:|
| Type | 175.698.538 | 50.910.340 | 71,02% | 10,92% |
| Motion | 167.207.922 | 106.247.401 | 36,46% | 22,80% |
| Intra payload (AC + quant) | 264.138.854 | 264.138.854 | 0% | 56,68% |
| Intra DC | 28.943.604 | 28.943.604 | 0% | 6,21% |
| Patterns | 11.168.216 | 11.168.216 | 0% | 2,40% |
| Colors | 4.140.487 | 4.140.487 | 0% | 0,89% |

Tree headers 383.696 bit vs 246.744 baseline; tambahan header sudah tercakup. Y 50.365.632 byte vs 65.907.560 (-23,58%); U 4.052.872 vs 7.917.344 (-48,81%); V 3.836.252 vs 7.631.296 (-49,73%). Y kini 86,46% payload. Blok: 22.566.644 SKIP (51,81%), 16.920.495 MOTION (38,85%), 3.759.235 INTRA (8,63%), 219 RAW; q15 692.292 blok intra (18,42%). Keyframe 5,75% payload. Total native video 274,778 s (94,48% dari total 290,840 s); decode video 11,150 s, audio decode 4,191 s, audio mux 0,241 s. CSV mentah tidak diunggah ke repo.

Diagnosis: bundle compact efektif; pertahankan opsi ON untuk benchmark lanjutan, default tetap OFF sampai regression matrix lebih luas. Intra DC+payload kini 62,89% (~36,64 MB) payload, X/Y motion 22,80% (~13,28 MB). Target 20.000 kbps pada 14,9 s = 37,25 MB video; selisih aktual masih 21.011.956 byte (~36,06% video aktual). Jika komponen lain tetap, perlu pengurangan DCT sekitar 57,35%, bukan target yang dijamin. Rate floor q0 pada semua frame, jadi mengubah feedback saja tidak menyelesaikan source ini. Jangan buru-buru memperlonggar error bound atau memakai kembali spatial pressure yang pernah menyebabkan ghosting.

Rencana awal M2.4.2 (sebelum implementasi di atas): evaluasi optimasi intra DCT berbasis actual coefficient payload cost dan sparse AC pruning/refinement, hanya kandidat yang lolos exact integer reconstruction peak/MSE bound yang sudah ada, tanpa memperlonggar toleransi default dan tanpa perubahan audio, FPS, resolusi, motion search, bundle baseline. Opt-in OFF; pertahankan bundle ON saat uji A/B. Uji PSNR/error/cost, drift temporal, host decoder exact terhadap recon output, key/delta dan GTA ghosting; hasil visual tidak dijamin bit-identik seperti bundle karena koefisien bisa berubah. Jika tidak efektif atau cacat, rollback. Rate control feedback aktual lanjutan tetap terpisah; target 20.000 kbps tidak dijanjikan.


### M2.4.2 — host tests (28 Desember 2026)

M2.4.1 Bundle ON vs M2.4.2 Bundle ON + Intra AC Refinement ON, host synthetic YUV (video-only BIK, bukan source handset). FFmpeg decoded YUV sama byte-per-byte dengan native reconstruction untuk setiap hasil, termasuk 75 frame/second keyframe; bukan jaminan kualitas identik dengan M2.4.1.

| Fixture | Baseline bytes | Experiment bytes | Delta | PSNR baseline → experiment (all YUV samples) |
|---|---:|---:|---:|---:|
| 320×240, 18f, 5.000 kbps | 101.744 | 101.216 | −0,52% | 55,989 → 55,732 dB |
| 1920×1080, 6f, 20.000 kbps | 404.728 | 402.764 | −0,49% | 35,333 → 35,309 dB |
| 640×360, 75f 60fps, 7.000 kbps | 912.536 | 925.736 | +1,45% | 41,752 → 42,040 dB |

Q50 62.104→61.048 byte, motion 5k 99.296→98.764, Q100 unchanged 144.088 bytes. Max absolute pixel error small 7→7, HD 35→35, long 26→23. Intra-pruned blocks small 578, HD 912, long 29.604. Original pruning-only trial (float candidate gate) long +1,46% and HD −0,16%; not selected. Single host timing HD 2,912→2,078 s, long 1,798→1,722 s; indicative only, not a controlled benchmark or Android prediction.

M2.4.2 OFF verified byte-identical to M2.4.1 on plain, bundle, 18f quality/bitrate/motion, HD and 75f multi-keyframe fixtures. ON profile CSV bit accounting/frame index/histograms/refinement counter checks PASS; profiling OFF file identical. Host unit test 1.121 exact candidates, 304 bounded refinements each fast/legacy forward path; bundle 16 trees/400 rows, 10.001 temporal comparisons, motion-score 1.000 all PASS. Android CI and in-game M2.4.2 subsequently passed on the user's benchmark (see below). Target bitrate still best effort. Actual handset A/B needed, and do not promote if size/time benefit insignificant or visual regresses.

Tes perangkat M2.4.2 selesai (lihat benchmark berikut).


## Benchmark perangkat M2.4.2 — 28 Desember 2026

**Benchmark M2.4.2 (28 Desember 2026):** [Android CI #38](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52246096198) SUCCESS; konversi handset PASS, CSV internal checks PASS, GTA V dilaporkan lancar (audio/stereo/sync terpisah belum dirinci). Full HD 60 fps, 894 frames (14,9 s), 20.000 kbps, Bundle ON, Intra AC Refinement ON, Motion Inter OFF, CSV ON, audio stereo Q100. Output 58,88 MB (58.876.396 byte), aktual 31.206 kbps (+56,0%), 3:13 (193.507 ms), 1 pass. M2.4.1 59,02 MB/31.282 kbps/4:50 (290.840 ms): total size −0,24%, video bytes −0,24%, waktu −33,47%, native video 274.778→180.768 ms (−34,21%). Seluruh 894 frame rate_q=0; target masih saturasi. Intra DC+AC 62,82% payload; 243.213/3.789.558 blok Intra (6,42%) dipruning, 348.027 AC terhapus, penghematan payload lokal 1.692.559 bit (≈211,6 kB), bukan delta file. **Tidak menjadikan eksperimen default**: satu benchmark perangkat, host 75f sebelumnya +1,45% ukuran; perlu A/B lintas source, visual/audio/sync dan device sebelum promosi.

| Metrik (CSV/footer) | M2.4.1 | M2.4.2 |
|---|---:|---:|
| Frames / keyframes / plane rows | 894 / 15 / 2682 | 894 / 15 / 2682 |
| Video-only bytes | 58.261.956 | 58.121.356 |
| Output total bytes | 59.016.996 | 58.876.396 |
| Total elapsed (ms) | 290.840 | 193.507 |
| Native video (ms) | 274.778 | 180.768 |
| Video decode (ms) | 11.150 | 10.646 |
| Audio decode (ms) | 4.191 | 1.350 |
| Audio mux (ms) | 241 | 227 |
| Intra DC bits | 28.943.604 | 29.045.314 |
| Intra AC payload bits | 264.138.854 | 263.027.702 |
| Type bits | 50.910.340 | 50.986.703 |
| Motion bits | 106.247.401 | 106.119.220 |
| Rate q floor frames | 894 | 894 |

CSV internal checks verified: 3 planes for each consecutive frame, bit sums exactly equal plane bytes, plane sums +4 = frame bytes, padded block counts and intra/inter quant histograms, AC refinement counter constraints. File overhead 3.624 bytes on both video-only files; mux incremental bytes 755.040 both. No output BIK provided for independent header/frame-index or decoded pixel verification in this handset run. User screenshot and CSV match (decimal MB; 31.206 kbps); source/device details as in same benchmark, not controlled timing study. CI / handset / in-game PASS as separate gates; visual/audio/sync details and multi-source tests pending.

**Rencana awal M2.4.3 (sebelum implementasi):** rate-control feasibility/floor diagnostics. Mengingat seluruh frame rate_q=0, tambah pelaporan minimum terukur untuk jalur/preset yang dipilih, bedakan target video dan total mux, pertahankan stop retry ketika saturasi, rekomendasikan alternatif eksplisit (misalnya 30 fps atau resolusi lebih rendah jika kelak tersedia) tanpa otomatis mengubah FPS/resolusi/quality bounds. Target 20.000 kbps pada source ini berarti ~37,25 MB video, ~35,9% lebih kecil dari 58,12 MB aktual; feedback/rate estimator sendiri tidak dapat menjamin selisih tersebut. Optimasi coding lanjutan hanya setelah profil dan regresi; pertimbangkan memisahkan exact IDCT gate (performa) dari AC pruning (penghematan marginal), uji A/B terisolasi sebelum keputusan default.


## M2.4.3 — Rate-control diagnostics

### Host verification — 28 Desember 2026

75-frame 640×360 60fps synthetic video, Bundle ON + Intra Refinement ON, Motion OFF, one native pass; actual-size feedback OFF vs ON:

| Target kbps | Legacy feedback kbps (dev.) | Actual feedback kbps (dev.) | PSNR OFF→ON (dB, aggregate YUV) |
|---:|---:|---:|---:|
| 4.500 | 3.366,4 (−25,19%) | 4.516,17 (+0,36%) | 38,374→40,272 |
| 7.000 | 5.924,71 (−15,36%) | 6.998,43 (−0,02%) | 42,040→42,311 |
| 10.000 | 8.440,65 (−15,59%) | 9.840,41 (−1,60%) | 41,956→42,467 |

Output grows to better match feasible target and changes quant trajectory; no claim guaranteed quality/size improvement. Saturated HD 6f 20.000 target both 32.221,1 kbps (6/6 q0), byte-identical OFF/ON; saturated 18f 5.000 both 1.349,55 kbps (18/18 q99), byte-identical. Native OFF BIK byte-identical M2.4.2 for 18f/6f/75f fixtures and plain quality 50/100, plain rate and bundle-motion. ON FFmpeg exact vs native recon for all 10 A/B outputs plus 18f motion experimental ON; CSV index/plane/bit/block/quant and native rate counts/flags exact PASS; profiling OFF output unchanged. Snapshot/flag reset across multiple native invocations + invalid actual prefix combinations PASS. JVM retry-policy/snapshot validation tests PASS (host Java 21 compiler module; CI runs Java17). Android SDK/NDK unavailable locally; Android build, device test and GTA are pending.

**Benchmark handset M2.4.3 — 28 Desember 2026:** [Android CI #40](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52248955090) SUCCESS; conversion/CSV checks PASS, GTA V dilaporkan normal (audio/stereo/sync terpisah belum dirinci). Source Full HD 894f/14,9 s, 60fps, target 20.000 kbps, Bundle ON, Intra Refinement ON, Actual-size Feedback ON, Motion OFF, CSV ON, stereo Q100. Output 58.876.396 bytes, video-only 58.121.356, mux 755.040, 31.206 kbps (+56,0%), **378.355 ms (6:18), 2 passes**, selected pass 2 (native target 10.000 kbps), stop reason max_passes. Selected pass q0=894/894 frames and 100% payload (flag 1). Relative M2.4.2 (193.507 ms, 1 pass): output/video bytes identical, selected native time 181.510 vs 180.768 ms, wall-time +184.848 ms (+95,52%). No benefit versus M2.4.2 at this requested target. This is a **performance regression / saturation retry watch**, not an in-game failure. Actual feedback remains opt-in OFF. CSV internal checks PASS (2.682 rows, 15 keyframes, exact plane/block/bit/histogram/refinement counts); no output BIK supplied for byte-by-byte verification. First-pass stats and output size unavailable because previous code only exports selected-pass CSV; do not claim first pass was already saturated or that retry was certainly redundant within M2.4.3.

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.


### Device benchmark: actual feedback, 20.000 kbps

**Benchmark handset M2.4.3 — 28 Desember 2026:** [Android CI #40](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52248955090) SUCCESS; conversion/CSV checks PASS, GTA V dilaporkan normal (audio/stereo/sync terpisah belum dirinci). Source Full HD 894f/14,9 s, 60fps, target 20.000 kbps, Bundle ON, Intra Refinement ON, Actual-size Feedback ON, Motion OFF, CSV ON, stereo Q100. Output 58.876.396 bytes, video-only 58.121.356, mux 755.040, 31.206 kbps (+56,0%), **378.355 ms (6:18), 2 passes**, selected pass 2 (native target 10.000 kbps), stop reason max_passes. Selected pass q0=894/894 frames and 100% payload (flag 1). Relative M2.4.2 (193.507 ms, 1 pass): output/video bytes identical, selected native time 181.510 vs 180.768 ms, wall-time +184.848 ms (+95,52%). No benefit versus M2.4.2 at this requested target. This is a **performance regression / saturation retry watch**, not an in-game failure. Actual feedback remains opt-in OFF. CSV internal checks PASS (2.682 rows, 15 keyframes, exact plane/block/bit/histogram/refinement counts); no output BIK supplied for byte-by-byte verification. First-pass stats and output size unavailable because previous code only exports selected-pass CSV; do not claim first pass was already saturated or that retry was certainly redundant within M2.4.3.

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.


### Device benchmark: actual feedback, 40.000 kbps

**M2.4.3 feasible-target handset benchmark (28 Desember 2026):** source Full HD sama, 894 frames/14,9 s, 60 fps, request 40.000 kbps, Bundle/Refine/Actual Feedback/CSV ON, Motion OFF, audio stereo Q100. Android CI #40 SUCCESS; conversion and in-game reported normal, audio/stereo/sync not reported separately. CSV internal validation PASS. Video-only 74.460.000 bytes; mux increment 755.040 bytes; total 75.215.040 bytes (75,22 MB). Actual video 39.978,523 kbps, displayed 39.979 kbps, deviation −0,05369% (display −0,1%); 206.724 ms (3:26), native video 194.356 ms; 1 pass selected; stop within_tolerance. Rate q0–94; floor 329/894 frames (36,80%) and 32.076.492/74.456.376 frame payload bytes (43,08%); ceiling 0; saturation flags 0. CSV 2682 rows, 15 keyframes; frame payload sums + header/index match footer video bytes, per-plane bit totals/blocks/quant histograms/refinement counts consistent. 1.045.974 refined blocks, 2.677.041 removed AC, estimated local savings 8.011.225 bits (not whole-file savings). No actual exported .bik supplied for independent decode. This establishes a feasible target on the tested source but **not** a handset A/B versus actual-feedback OFF at 40 Mbps.

**Rencana awal M2.4.3r (sebelum implementasi):** pertahankan actual feedback opt-in karena 40.000 kbps berhasil, dan **atasi regresi retry 20.000 kbps** secara terukur. Simpan ringkasan tiap pass (target, actual video bytes/total, deviation, rate q range/q0/q99 counts/payload, flags, time, selected/stop reason) walaupun output best pass saja yang diekspor. Tambahkan pilihan single-pass eksplisit untuk controlled modes (default existing auto up to 2), sehingga first-pass benchmark 20.000 kbps bisa diobservasi tanpa biaya retry; pastikan tidak mengubah quant/error bounds/audio/FPS/resolusi. Evaluasi first-pass 20 Mbps vs existing best result dan pertahankan 40 Mbps one-pass accuracy. Jangan mengklaim retry pasti mubazir karena data pass pertama versi #40 tidak tersedia; jangan memasang threshold skip otomatis sebelum data A/B. Actual feedback tetap OFF default; tes multi-source, mode target MB, audio/sync terpisah tetap pending.


## M2.4.3r host / handset benchmark

Host checks: existing retry and saturation regression and new single-pass/auto/quality, within-tolerance priority, best pass metadata, failed retry, target metric and footer tests PASS (JVM). `tests/check_pass_history.py profile.csv` validates selected rows and per-pass footer, pass limits, selected flag, failure, metrics, flags, next target and closest-error selection. During implementation, five synthetic profiles generated via Java serializer passed (single, second selected, first retained, failed retry, within tolerance); source revalidated after workspace maintenance. Local Android SDK/Kotlin build not available; subsequent Android CI #43, handset CSV and GTA benchmark PASS (scope below).

**Hasil handset M2.4.3r (28 Desember 2026):** [Android CI #43](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52282212668) SUCCESS. Benchmark Full HD 1920×1080, 894 frames/14,9 s, 60 fps, target 20.000 kbps, Bundle/Refine/Actual Feedback/Single pass/CSV ON, Motion OFF, audio Q100 stereo ON. Konversi, ekspor dan GTA V dilaporkan normal; audio/stereo/sync terpisah belum dirinci. Screenshot diambil setelah ekspor (status `Export complete` menggantikan ringkasan); data diambil dari CSV yang diekspor. Video-only 59.365.168 bytes, mux 755.040 bytes, total 60.120.208 bytes (60,12 MB); actual video 31.873,916 kbps (~31.874), deviation +59,37%; elapsed 220.165 ms (3:40), native video 204.479 ms, 1/1 pass, selected 1, stop `single_pass_limit`. Rate q0–56; q0 716/894 frames (80,09%), payload 51.508.604/59.361.544 bytes (86,77%), q99=0, flags=0. `tests/check_pass_history.py` PASS; 2.682 rows, 894 frames, 15 keyframes; frame/plane/bit sums, padded block totals and quant histograms consistent. No exported BIK supplied for independent header/decode/audio verification.

**Evaluasi:** compared with M2.4.3 Auto benchmark (58.876.396 bytes, 378.355 ms, 2 passes), explicit single pass is 158.190 ms faster (−41,81%) at +1.243.812 bytes (+2,11%) and +3,34 percentage points target deviation. Selected 2-pass output was smaller, so retry had a plausible size benefit; previous Auto first-pass CSV was unavailable, and this is a separate run. Current first-pass q0 frame/payload shares are below existing 90% thresholds, so no evidence that saturation skip is broken. M2.4.2 legacy feedback was still faster/smaller at this infeasible benchmark (58,88 MB, 3:13, 1 pass); actual feedback ON remains opt-in for feasible targets (M2.4.3 40 Mbps −0,05369%, one pass). Do not lower automatic saturation threshold based on one source or silently reduce quality/FPS/resolution. BIK-002/004/005 remain OPEN; no strict cap.

**Rencana awal M2.4.4 (sebelum implementasi):** pertahankan summary konversi setelah ekspor BIK/CSV, pisahkan status ekspor dari hasil terpilih agar bitrate/ukuran/deviation/waktu/pass tetap terbaca. No native or retry-policy changes; preserve Auto and explicit Single pass. Validate Target file size on same benchmark (75 MB decimal, 60fps, Bundle/Refine/Actual Feedback ON, Motion OFF, Single pass OFF, CSV ON, stereo Q100), 8% tolerance applied to muxed total; compare 40 Mbps regression where needed and report separately visual/audio/sync. Test both exports, cancelled export and subsequent conversion (no stale summary). Feasible-target OFF/ON A/B, other sources/devices and compression work (separate exact-IDCT gate vs AC pruning) remain pending.


## M2.4.5 — Handset Exact IDCT-only benchmark (30 Desember 2026)

**Android CI #49:** SUCCESS ([run](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52735083104)); CI #48 also SUCCESS. Host isolated-intra-mode tests, rate diagnostics, conversion/export display tests and Android assemble passed. Tester reports **GTA V in-game normal**. This confirms playback for this sample only; separate listening/stereo-channel/sync observations were not explicitly reported.

Handset CSV: 1920×1080, 60 fps, 894 frames/14.9 s; Target file size 75,000,000 decimal bytes; Motion OFF, Bundle ON, Intra AC Refinement OFF, Exact IDCT only ON, Actual-size Rate Feedback ON, Auto (max 2 passes; Single-pass OFF), CSV ON, audio present Q100 stereo configuration. **One pass selected/attempted**, decision `within_tolerance`. Output **73,097,768 bytes (73.10 MB decimal)**, deviation **−2.53631%**; video-only 72,342,728 bytes, rate payload 72,339,104 bytes, requested video 38,857 kbps, mux overhead 755,040 bytes. Total elapsed **175,213 ms (2:55)**; native video 162,496 ms, video decode 10,559 ms, audio decode 1,497 ms, audio/mux 241 ms. 397/894 frames (44.41%) at rate floor q0; 0 ceiling frames; q range 0–93; rate flags 0. CSV confirms `intra_exact_only=true`, `intra_refine=false`, and all three pruning counters zero. 2,682 frame/plane records plus pass footer; 15 keyframes. No claim of quality improvement over M2.4.4 from playback alone.

**Comparison to M2.4.4 combined refinement benchmark:** M2.4.4 output 73,092,412 bytes (73.09 MB), −2.54345%, 199,618 ms (3:19), one attempted pass. M2.4.5 exact-only output is 5,356 bytes (+0.0073%) larger, with elapsed time 24,405 ms (12.23%) lower on this single handset run. This is an observed result on one source/device, not a general performance guarantee. Keep both modes selectable; no default promotion based on one sample.

**Next controlled test:** same source and 60 fps, Video bitrate mode target 20,000 kbps, Bundle ON, Motion OFF, Intra AC Refinement OFF, Exact IDCT only ON, Actual-size Feedback ON, Auto, profiling ON, Q100 audio ON. Compare actual bitrate/size, q0 floor proportion, elapsed, CSV and GTA playback against the previous 20 Mbps benchmark. This is a floor diagnostic, not a promise that 20 Mbps is achievable. Then test at least one materially different source before changing defaults.


## M2.4.5 — Exact IDCT-only 20 Mbps floor diagnostic (30 Desember 2026)

Android CI #49 SUCCESS (see [run](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52735083104)); tester reports GTA V in-game normal. Uploaded handset CSV parsed and reconciled: 2,682 frame/plane rows, 894 frames × Y/U/V. Configuration: 1920×1080, 60 fps, 14.9 s, requested target 20,000 kbps, Motion Inter OFF, Bundle Compression ON, Intra AC Refinement OFF, Exact IDCT-only ON, Actual-size Feedback ON, Auto max 2 passes, audio present Q100 configuration, profiling ON. CSV confirms `intra_exact_only=true`, `intra_refine=false`, zero AC pruning counters.

**Selected pass 2:** video bytes 58,259,400; total BIK 59,014,440 bytes (59.014 MB decimal); mux overhead 755,040 bytes; video bitrate **31,280.2 kbps** over 14.9 s; target deviation **+56.4011%**; total elapsed **307,348 ms (5:07)**. Pass 1 requested 20,000 kbps, output 60,277,868 bytes, video 59,522,828 bytes, 31,996.1 kbps, +59.7928%, elapsed 148,921 ms, q0 on 717/894 frames, q range 0–56, retry selected next requested 10,000 kbps. Pass 2 requested 10,000 kbps, output 59,014,440 bytes, q0 on **894/894 frames (100%)**, q range 0–0, rate_flags=1, decision max_passes. Exact-only had zero pruning and zero removed AC. Selected pass output is marginally larger than prior M2.4.2 20 Mbps baseline (58,876,396 bytes; 31,206 kbps); this does not demonstrate a lower floor. User reports GTA V playback normal; explicit separate stereo listening/sync observation not provided.

**Interpretation:** actual feedback's second pass hit the encoder's minimum quantizer on every frame and still missed target. The CSV's per-row target_kbps=10,000 describes selected pass 2; top-level requested_target=20,000 and pass history show the original 20 Mbps target. This is not evidence that the user selected 10 Mbps as the overall target. No default change or compression quality relaxation justified. Next work should inspect why rate control retries to 10 Mbps when q0 floor still yields ~31.3 Mbps, improve floor feasibility/retry diagnostics, and evaluate codec-compatible representation efficiency only with exact decode/visual QA. Do not promise 20 Mbps or reduce visual quality silently.


## M2.4.6 — Near-Floor early-stop handset CSV (30 Desember 2026)

**CI:** Android CI #70 SUCCESS on branch `feat/m2.4.6-rate-floor-detection`: rate diagnostics policy, conversion/export display state, isolated intra modes, `:app:assembleDebug`, artifact upload all PASS. [Actions #70](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52752804883).

**Configuration from CSV:** 1920×1080, 60/1 fps, 894 frames (14.9 s); video bitrate mode target 20,000 kbps; Motion Inter OFF; Bundle Compression ON; Intra AC Refinement OFF; Exact IDCT-only ON; Actual-size Rate Feedback ON; Auto retry (Single Pass OFF), max 2 passes; profiling ON; audio present, quality 100. `rate_floor_policy=near80_payload85_v1`.

**Observed result:** 1 pass selected/attempted; `retry_stop_reason=near_floor_saturated`; pass 1 decision `near_floor_saturated`. 717/894 frames at q0 (**80.11%**); q0 payload 51,668,260 / 59,519,204 bytes (**86.81%**); no ceiling frames; q range 0–56; rate flags=4. Output video 59,522,828 bytes; mux overhead 755,040 bytes; total BIK **60,277,868 bytes (60.28 MB decimal)**. Actual video bitrate **31,996.1 kbps**, deviation **+59.7928%** against 20 Mbps target. Total elapsed **162,932 ms (2:43)**; native video 149,816 ms, decode 11,020 ms, audio decode 1,412 ms, audio/mux 216 ms.

**Interpretation:** near-floor detection works on this sample and avoids a second pass. Against the prior M2.4.5 two-pass 20 Mbps test (59,014,440 bytes; 307,348 ms / 5:07), this one-pass output is 1,263,428 bytes (~2.14%) larger but 144,416 ms (~47.0%) faster. Against the prior M2.4.5 pass-1 output, the selected file size is effectively identical. Target bitrate is still not achieved; do not report this as a 20 Mbps encode. The heuristic is only validated on one source/device. User has not yet reported GTA V playback for this exact output; `audio_present=true` is not a listening or A/V-sync test. GTA in-game, explicit audio/sync and alternate-source validation remain PENDING.


### M2.4.6 GTA V playback addendum (30 Desember 2026)

For the exact handset output described above (60.28 MB; 1080p60; near-floor stop after one pass), user reports **GTA V visual playback normal and audio normal**. Mark basic in-game visual and audio playback PASS for this sample. Explicit A/V synchronization and stereo-channel integrity were not separately reported and remain unverified. This result does not establish general compatibility across sources/devices. Alternate-source heuristic validation remains pending.


### M2.4.6 two-pass sample — GTA V playback and near-floor boundary (30 Desember 2026)

User reports the selected BIK from this CSV run plays normally in GTA V: visual normal and audio normal. Profile metadata: selected pass 2; attempted passes 2; total 317,604 ms (5:17); output 42,616,804 bytes (42.62 MB); video 41,287,148 bytes; target 20,000 kbps; actual deviation +12.4735%; requested video bitrate on selected pass 16,155 kbps. Pass 1: 720/881 q0 frames (81.73%), q0 payload 35,617,724/42,319,484 bytes (84.16%), rate flags 0, decision retry. Pass 2: 809/881 q0 frames (91.83%), q0 payload 38,445,164/41,283,576 bytes (93.12%), rate flags 1, decision max_passes. Current 85% near-floor payload threshold narrowly misses pass 1; this run does not trigger early stop.

**Frame-count discrepancy to investigate:** ffprobe on the uploaded source MP4 reports 893 decoded frames, 1920×1080, 60 fps, 14.883333 s. The app profile reports 881 frames passed to native encoding. This is not yet proof of frame loss because Android MediaExtractor duration/timestamps and decoder output count have not been captured in the profile. Add diagnostics before changing decode behavior. User's normal in-game playback is a visual/audio pass but does not establish exact frame-count preservation or A/V sync.


## M2.4.7 CI — Frame accounting diagnostics (30 Desember 2026)

Android CI #89 SUCCESS: FrameAccounting duration estimate tests, RateDiagnostics policy tests, conversion/export display tests, isolated intra mode tests, Android debug assemble, and artifact upload all passed. [Workflow #89](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52762715917). Artifact: `bink-converter-debug`.

The build adds diagnostics only: extractor sample count, MediaCodec decoded-image count, YUV frames written, source track duration, source FPS metadata, first/last PTS, and duration-based expected source/output frame estimates. No encoder or frame scheduling behavior was changed. Device CSV validation is pending. Use the same 1080p60 MP4 and unchanged M2.4.6 encoding settings; share the new profile CSV. Previous M2.4.6 BIK outputs were reported normal in GTA V (visual and audio).


## Frame accounting diagnosis and final-frame fix — 31 Desember 2026

M2.4.7 CSV confirms: track duration 14,667,000 us; 60 fps; extractor samples 880; MediaCodec output images 880; YUV frames 881; native encoder frames 881; first PTS 0; last PTS 14,650,000 us. This isolates the discrepancy to the final-frame padding stage. The previous ceil-based estimate produced 881 from a rounded duration of 14.667 s, while the actual decoded frame count was 880. The decoder's end-time comparison then added one extra copy of the last frame.

Fix: estimate nearest frame count and pad only until that target. Tests cover 14.667 s at 60 fps => 880 frames, 14.883333 s at 60 fps => 893 frames, and 14.667 s at 30 fps => 440 frames. CI #96 SUCCESS (frame accounting, rate policy, display state, intra mode, Android assemble and artifact upload). [Workflow #96](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52949467903). Device retest pending.


## M2.4.7 final-frame fix — handset validation passed (31 Desember 2026)

Same MP4 rerun after patch. CSV metadata: duration 14,667,000 us; source FPS 60; requested output FPS 60; source expected estimate 880; output expected estimate 880; extractor samples 880; MediaCodec output frames 880; YUV frames written 880; native encoder frames 880; first PTS 0; last PTS 14,650,000 us. Distinct encoded frame indices are 0 through 879 and each frame has Y, U, and V plane records. No phantom final frame remains.

User-reported GTA V playback: normal/smooth; no reported visual or audio defect.

Rate profile: 2 passes. Pass 1: requested 20,000 kbps, deviation +15.4012%, decision retry. Pass 2: adjusted requested video bitrate 16,132 kbps, video bytes 41,285,488, output bytes 42,614,748, deviation +12.5968%, decision max_passes; best completed output retained. Audio present; mux/audio overhead 1,329,260 bytes. Requested target remains unmet, but this is a separate rate-control precision limitation, not a frame-count or playback failure.


## M2.4.8 — Opt-in early-floor policy CI (31 Desember 2026)

Android CI #107 SUCCESS: frame accounting estimates, C++ early-floor policy threshold tests, Java rate-diagnostics policy tests, conversion/export display tests, isolated intra-mode tests, Android `:app:assembleDebug`, and artifact upload all passed. [Workflow #107](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52953574113). Artifact: `bink-converter-debug`.

The new option is OFF by default. When enabled, native diagnostics set bit 8 if q0 frames are at least 80% and q0 payload at least 83%, excluding existing 90/90 floor and 80/85 near-floor flags. Kotlin policy stops after pass 1 only when this candidate is present and the target is still exceeded. Standard thresholds and retry behavior are unchanged when the option is OFF. No encoder quality limits, frame handling, audio, or mux behavior changed.

### Replay estimate from prior M2.4.7 profile (not a new experimental run)

The prior pass-1 CSV would qualify: 721/880 q0 frames (81.93%) and 35,646,280/42,310,212 q0 payload bytes (84.26%). Pass 1 output was 43,643,040 bytes in 122,370 ms; pass 2 output was 42,614,748 bytes in 144,849 ms with +12.60% deviation. Thus the opt-in policy would likely save about 144.8 seconds while accepting approximately 1,028,292 bytes more output than pass 2. This is a replay of the existing profile, not an observed run with the new code. Pass-1 BIK has not yet passed GTA V validation. User previously confirmed the pass-2 output played normally in GTA V.

Device test pending: same source and settings, experimental checkbox ON, export CSV, verify one pass and `retry_stop_reason=experimental_near_floor`; test the resulting BIK in GTA V. Do not enable by default or merge before that gate.


## M2.4.8 — handset and GTA V validation (31 Desember 2026)

**Result: PASS for the tested 1080p60 source.** The uploaded compression-profile (3).csv confirms:

- 1920×1080, 60 fps, requested target 20,000 kbps.
- Extractor samples 880; MediaCodec output 880; YUV frames 880; native encoder frames 880. Frame indices 0–879; Y/U/V planes each contain 880 records.
- Exactly one pass: attempted_passes=1, selected_pass=1, pass_1_decision=experimental_near_floor.
- Early-stop candidate: 721/880 q0 frames = 81.93%; 35,646,280/42,310,212 q0 payload bytes = 84.25%; rate_flags=8.
- Final BIK size 43,643,040 bytes (43.64 MB); video payload 42,313,780 bytes; deviation from requested target +15.4012%.
- Native video encode 140,133 ms; total elapsed 154,579 ms. Audio present; audio decode 1,234 ms; audio mux 243 ms.
- User confirms the resulting BIK plays normally in GTA V.

Compared with the prior M2.4.7 two-pass output (42,614,748 bytes), this one-pass output is 1,028,292 bytes (+2.413%) larger. The prior second pass took 144,849 ms, giving an estimated retry time avoided of about 2m25s; this is a cross-run estimate, not a controlled same-run comparison. The target remains unmet (+15.40%), so this feature is a speed/size trade-off rather than an improvement in bitrate precision.

**Decision:** mark the experimental early-stop feature device-validated for this source. Keep it opt-in and OFF by default. More source diversity testing (low-motion and high-motion) is required before changing defaults or merging to main.


## M2.4.8 low-motion and high-motion CSV profiles — 1 Jan 2027

Both runs used 1920×1080, 30 fps source to 60 fps output, 20,000 kbps target, audio quality 100, actual-size feedback ON, exact IDCT ON, compact bundles ON, early-floor option enabled, max passes 2.

| Metric | Low profile | High profile |
|---|---:|---:|
| Duration | 18.033333 s | 15.966666 s |
| Extractor / MediaCodec | 541 / 541 | 479 / 479 |
| YUV / native output frames | 1,082 / 1,082 | 958 / 958 |
| Video bytes | 42,936,992 | 46,514,328 |
| Final output bytes | 44,628,436 | 47,504,820 |
| Total elapsed | 88,469 ms | 194,031 ms |
| Target deviation | −4.7608% | +16.5286% |
| q0 frames | 9/1,082 (0.83%) | 888/958 (92.69%) |
| q0 payload | 262,964/42,932,616 (0.61%) | 43,771,756/46,510,448 (94.11%) |
| rate flags | 0 | 1 |
| stop reason | within_tolerance | floor_saturated |
| Audio present | yes | yes |

Low profile: target within tolerance; one pass is expected. High profile: standard floor-saturated flag (1) triggered at 92.69% q0 frames and 94.11% q0 payload. The new experimental flag 8 did not trigger because standard floor policy took precedence. Thus neither run directly exercised the experimental 80%/83% branch. Both runs have correct frame accounting for 30→60 fps (input decoded frames 541/479; output frames 1,082/958). GTA V playback confirmation for these two files pending.


## Low/high profile GTA V playback confirmation — 1 Jan 2027

User confirmed both BIK outputs (low profile and high profile) play normally in GTA V. This completes the in-game playback check for the two source-diversity tests. Their rate-control stop reasons remain distinct: low profile `within_tolerance` (flags 0), high profile `floor_saturated` (flags 1). Neither directly exercised the experimental flag-8 branch. The separate earlier 1080p60 run directly exercised flag 8 and also passed GTA V playback.


## Final code audit and CSV validator regression — 1 Jan 2027

Audit found stale auxiliary validators: pass-history validation accepted only legacy/near-floor flags and rate-stat validation only counted floor/ceiling flags. Both could reject valid experimental flag-8 profiles. Fixed them to read `rate_floor_policy` and `experimental_early_floor83_enabled`, calculate flags 1/2/4/8 consistently with native code, and added `tests/test_profile_validators.py` with a synthetic 100-frame case (80 q0 frames, 84% q0 payload) that must resolve to flag 8. CI now runs this regression.

**Android CI #115 SUCCESS:** frame accounting; C++ early-floor thresholds; profile validator fixture including flag 8; Java rate diagnostics; conversion/export display; isolated intra modes; `:app:assembleDebug`; artifact upload. [Workflow #115](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/53071669259).

Code audit checked the Kotlin option plumbing, native prefix parsing and flag generation, JNI stats bridge, retry decision ordering, frame-count handling, workflow and build config. No additional code blocker found for the opt-in early-stop feature. The option remains OFF by default. Device playback evidence: flag-8 1080p60 test, low-motion test and high-motion test all reported normal in GTA V.

Release packaging is not audited as complete: CI produces debug APK only; versionName remains `0.4-conversion-preview` (versionCode 4), no release signing config/workflow exists. Signed release is a separate remaining gate.


## PR-triggered CI and release configuration — 1 Jan 2027

Added `pull_request` trigger to `.github/workflows/android.yml`. Latest PR CI #121 for commit `3d39aec7` passed all checks: frame accounting, native early-floor policy, flag-8 profile validator fixture, Java rate diagnostics, conversion/export display, isolated intra modes, Android debug APK assembly and artifact upload. [Workflow #121](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/53072973234).

Added Gradle release signing configuration that reads keystore path/password/alias from environment variables and version metadata from Gradle properties. Added manual `.github/workflows/release.yml` restricted to `main`; it validates and temporarily installs the base64 keystore, assembles a signed APK, verifies signature using apksigner, calculates SHA-256, and uploads APK plus checksum. Release workflow execution is pending secure repository-secret setup and version selection. No signing secrets or keystore bytes are committed.


## Signed-release build configuration validation — 1 Jan 2027

Latest PR CI #125 on commit `bb92795e` passed. [Workflow #125](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/53073310044). It generated an ephemeral CI-only RSA keystore, built `:app:assembleRelease` with version metadata supplied via Gradle properties, verified the APK signature with `apksigner`, then passed the full test suite, debug APK assembly and artifact upload. Push CI #124 also passed. [Workflow #124](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/53073303896). This validates the release signing/build configuration, not the production keystore or production signing identity. Production signing secrets have been configured by the repository owner. A production-signed build remains pending release version selection and manual workflow dispatch. PR #1 was merged into `main` on 1 Jan 2027 (merge commit `2f23d087`).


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


## Production-signed APK device test — 1 Jan 2027

- Artifact: `Bink-Converter-0.4.8-signed` from workflow run #1.
- Version: `0.4.8`; versionCode: `5`.
- Owner installed the production-signed APK and confirmed app identity/version/signature and app operation are normal.
- Result: **PASS**. Device validation completed. GTA V playback/conversion validation was part of the preceding in-game test history; no new regression was reported for this production APK.


## CI signed artifact packaging — implementation committed, test pending (1 Jan 2027)

- Workflow change: `.github/workflows/android.yml`.
- Expected push/manual artifacts: `bink-converter-debug` and `bink-converter-signed-release` (APK plus SHA-256 checksum).
- Signed build uses the configured production keystore secrets and is verified with `apksigner --print-certs`.
- Pull requests deliberately upload Debug only.
- This entry records workflow configuration only. Build success, artifact presence, signature identity, installation, and in-game playback must be confirmed from the next run and device test; none are claimed yet.


## M2.4.9 UI refresh — test status (1 Jan 2027)

Implementation is committed to `feat/ui-theme-refresh`. CI runs #144, #145 and #146 were triggered by the sequential source commits and were in progress at the time of this entry. No build pass is claimed yet.

Device validation required:
- Layout/scrolling and status/navigation bar contrast.
- MP4 selection and filename display.
- FPS and mode input, target visibility, quality slider values.
- Audio toggle and audio quality.
- Advanced Settings expand/collapse and all experimental flags.
- Convert/cancel lifecycle, progress and result summary.
- BIK export, CSV export, export cancellation and summary persistence.
- Representative GTA V visual/audio playback.


## M2.4.9 UI refresh — CI and owner verification (1 Jan 2027)

- Android CI [#149](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/53086431809): **PASS** at commit `3bd53949`. Both Debug and production-signed Release artifacts were confirmed present; signing verification and automated tests passed.
- Owner reports APK and UI match expectations, with no bugs encountered. Launcher icon had already been confirmed on device. **PASS for reported device/UI verification.**
- No independent per-control checklist or new GTA V visual/audio/sync result for this exact UI build was supplied in this report. A representative conversion/export/playback regression remains the final pre-merge gate; prior encoder playback tests remain valid historical evidence.
- No engine changes or release publication are made by this documentation update.

## M2.4.9 final representative regression — 1 Jan 2027

Owner confirms that the latest APK was tested again and operates normally; the converted BIK has normal visual and audio playback in GTA V. **PASS — representative handset conversion/export and GTA V playback.** No additional bug was reported. This closes the representative playback gate for the UI branch. Detailed per-control edge cases, separately measured A/V sync, and multi-device coverage are not established by this report. Do not alter native encoder defaults for the upcoming release. Remaining: PR CI, merge, final documentation, signed release version/build and publication.
