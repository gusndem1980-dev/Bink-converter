# Bink Converter — Android development preview

## Mulai di sini — checkpoint pengembangan 28 Desember 2026

**Versi aktif: M2.4.3 preview** — Rate-control diagnostics + Actual-size Rate Feedback (test), opt-in OFF; host PASS, Android CI/GTA pending.

**Tes perangkat M2.4.3:** Pertama, MP4 Full HD benchmark 14,9 s yang sama, output 60 fps, target 20.000 kbps, Bundle ON, Intra AC Refinement ON, Actual-size Rate Feedback ON, Motion Inter OFF, CSV ON, Q100 audio stereo ON. Expected rate floor q0, satu pass jika saturasi, no visual/audio regression; tidak menjanjikan 20.000. Pembanding M2.4.2: 58,88 MB / 31.206 kbps / 3:13. Kirim screenshot + CSV; uji GTA visual, audio, sync. Berikutnya uji target lebih memungkinkan (misalnya 40.000 kbps untuk source sama) OFF/ON aktual feedback; bandingkan deviation, pass count, time dan in-game. Untuk mode total MB, uji target dengan overhead audio dan pastikan label sesuai (bukan hard cap). Jangan promosikan default sebelum evidence.

**Baseline M2.4.2 preview** — Experimental Intra AC Refinement (default OFF), host PASS; Android CI #38 SUCCESS, GTA dilaporkan lancar. **Benchmark M2.4.2 (28 Desember 2026):** [Android CI #38](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52246096198) SUCCESS; konversi handset PASS, CSV internal checks PASS, GTA V dilaporkan lancar (audio/stereo/sync terpisah belum dirinci). Full HD 60 fps, 894 frames (14,9 s), 20.000 kbps, Bundle ON, Intra AC Refinement ON, Motion Inter OFF, CSV ON, audio stereo Q100. Output 58,88 MB (58.876.396 byte), aktual 31.206 kbps (+56,0%), 3:13 (193.507 ms), 1 pass. M2.4.1 59,02 MB/31.282 kbps/4:50 (290.840 ms): total size −0,24%, video bytes −0,24%, waktu −33,47%, native video 274.778→180.768 ms (−34,21%). Seluruh 894 frame rate_q=0; target masih saturasi. Intra DC+AC 62,82% payload; 243.213/3.789.558 blok Intra (6,42%) dipruning, 348.027 AC terhapus, penghematan payload lokal 1.692.559 bit (≈211,6 kB), bukan delta file. **Tidak menjadikan eksperimen default**: satu benchmark perangkat, host 75f sebelumnya +1,45% ukuran; perlu A/B lintas source, visual/audio/sync dan device sebelum promosi.

**Rencana awal M2.4.3 (sebelum implementasi):** rate-control feasibility/floor diagnostics. Mengingat seluruh frame rate_q=0, tambah pelaporan minimum terukur untuk jalur/preset yang dipilih, bedakan target video dan total mux, pertahankan stop retry ketika saturasi, rekomendasikan alternatif eksplisit (misalnya 30 fps atau resolusi lebih rendah jika kelak tersedia) tanpa otomatis mengubah FPS/resolusi/quality bounds. Target 20.000 kbps pada source ini berarti ~37,25 MB video, ~35,9% lebih kecil dari 58,12 MB aktual; feedback/rate estimator sendiri tidak dapat menjamin selisih tersebut. Optimasi coding lanjutan hanya setelah profil dan regresi; pertimbangkan memisahkan exact IDCT gate (performa) dari AC pruning (penghematan marginal), uji A/B terisolasi sebelum keputusan default.

**Baseline M2.4.1 preview** — Experimental Bundle Compression (default OFF), host PASS; Android CI #36 PASS, CSV PASS dan in-game dilaporkan normal. Baseline **M2.4.0 preview** — fitur Compression profiling (CSV), default OFF; host checks PASS, Android CI #34 PASS, CSV PASS, GTA dilaporkan lancar. Pengembangan dilanjutkan dari M2.3.9 preview. [Android CI Build #31](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51967351157) berhasil; uji GTA V M2.3.9 dilaporkan normal pada 28 Desember (audio/sync tidak dirinci terpisah). Hasil 82,07 MB, 43.660 kbps (+118,3%), 5:04, 1 pass; penghematan hanya 0,02 MB dari M2.3.8. Encoder stabil recovery M2.3.7r tetap menjadi default. M2.3.8 lulus visual/audio tetapi peningkatan kompresi marginal.

| Dokumen | Isi |
|---|---|
| [PROJECT_STATE.md](PROJECT_STATE.md) | Status terkini, checkpoint commit/build, keputusan dan instruksi resume |
| [ROADMAP.md](ROADMAP.md) | Tahapan dari fondasi hingga final signed release, checklist dan acceptance gates |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Alur aplikasi, native video/audio engine, mode, rate control, build/test |
| [TEST_RESULTS.md](TEST_RESULTS.md) | Hasil native, Android CI, konversi, GTA V, kegagalan dan protokol tes |
| [CHANGELOG.md](CHANGELOG.md) | Riwayat versi, perubahan terverifikasi dan bagian arsip yang belum dapat diaudit |
| [KNOWN_ISSUES.md](KNOWN_ISSUES.md) | Keterbatasan/bug, prioritas dan syarat penyelesaian |

**Melanjutkan proyek:** baca PROJECT_STATE → ROADMAP → KNOWN_ISSUES → ARCHITECTURE → TEST_RESULTS → CHANGELOG. Uji in-game Build #31 sudah dilaporkan normal; uji M2.4.0 Compression Profiling tanpa mengubah engine stable, bukan mengulang pengembangan dari nol. Jangan mengubah encoder/audio stable atau merilis APK final sebelum gate tercapai. Repo tetap private kecuali pemilik menyetujui publikasi.

Bagian di bawah adalah catatan historis technical preview; instruksi "next test" yang lama tidak menggantikan checkpoint PROJECT_STATE/ROADMAP.

Select MP4 using SAF, choose integer FPS and video/audio quality, convert, then export via SAF. Original resolution only (landscape up to 1920x1080), rotation unsupported. Audio optional, stereo 44100. Temporary YUV/PCM in cache; storage preflight is an estimate, not a guarantee. Native progress is polled; decode stages are approximate. Cancellation during native startup is retried by polling. Export cannot be cancelled and a failed provider write may leave a partial destination. Activity-bound job, not a foreground service. Local technical checks are host-based; Android GitHub Actions builds ARM64 debug APK with Gradle 8.9. See TEST_RESULTS.md for separate handset/in-game evidence. No Python or FFmpeg in Android runtime. Baseline desktop sources retained separately. LGPL notices retained; review distribution obligations before release.


## M2.3.7r — visual recovery checkpoint

- The M2.3.6 1080p/60 FPS in-game test passed, but a 20,000 kbps request produced 43,739 kbps (82.22 MB, 9m23s).
- M2.3.7 reduced the reported conversion time to 1m16s (41,810 kbps, 78.63 MB), but the tester observed delayed/shadow-like pixels. Do not treat M2.3.7 as a stable release.
- M2.3.7r restores the M2.3.6 block prediction, DCT reconstruction and quality-control range. The experimental pressure-based spatial compression and preference for co-located matches over better displaced matches (suspected contributor to the reported artifact) are disabled. The rate-saturation flags, retry suppression, elapsed time and pass count remain.
- Target bitrate and total file size are best-effort (Android tolerance: 8%). A target below the stable encoder's compression floor may be missed; the app retains a completed result and reports the deviation rather than silently reducing resolution/FPS. Rate saturation skips a retry only when at least 90% of both frames and payload used the relevant quality bound.
- Keep the audio mux, frame clock and YUV decoding/packing paths unchanged for this recovery. GTA V retest on the same source passed visually (normal, smooth, no visual artifacts): 43,739 kbps, 82.22 MB, 4m44s, one pass. The requested 20,000 kbps target was not reached.
- Next test: the same Full HD source, 60 FPS, 20,000 kbps video, 100 audio quality, stereo enabled. Compare visual/audio, bitrate, size, time and passes against M2.3.6. If needed, test spatial-only compression independently on that source before enabling it in Android. Do not accept lower bitrate or faster conversion at the expense of visible temporal artifacts.

Host native regression test (not a replacement for GTA V):

```sh
g++ -O2 -std=c++17 -pthread app/src/main/cpp/video/test_temporal.cpp -o /tmp/bink-test-temporal
/tmp/bink-test-temporal
```


## M2.3.8 — opt-in residual Inter DCT experiment

- The M2.3.7r encoder remains the default. Enable **Experimental Inter DCT (test)** only in Video bitrate or Target file size mode. Quality and Lossless paths are unchanged.
- After the stable temporal decision has rejected all acceptable motion matches, try a corrected co-located prediction (DC or AC transform residual) rather than allowing a stale match. Limit peak reconstruction error to 20 and MSE to 64, or the current stricter quality setting. Only use the residual if estimated cost is at least 40 bits below the existing coding candidate. No change to displaced motion-search ranking, YUV decoder, audio, or timestamps.
- Show selected output's Inter block and AC counts. The target is still approximate, and the saturation warning is retained. These counters are not a quality guarantee.
- Native checks: 10,001 temporal comparisons, DC/AC/cost/reconstruction gates, and byte-identical stable 720p30 Q50 and 5,000 kbps outputs. FFmpeg matched the encoder reconstruction byte-for-byte on a 320x240 changing-light fixture and a 12-frame 1080p60 noisy fixture with AC blocks. On 60-frame 1080p60 local samples, output changed from 7,236,604 to 7,167,620 bytes (noisy fixture), and 2,464,040 to 2,463,880 bytes (upscaled sample). The synthetic brightness fixture changed from 545,408 to 509,812 bytes. These are local video-only measurements, not Android or GTA V results; they do not establish that 20,000 kbps is attainable on the user's Full HD source.
- Next: use the same Full HD MP4, 60 FPS, 20,000 kbps, audio quality 100, stereo enabled, and enable Experimental Inter DCT. Compare visually with M2.3.7r, report actual bitrate/size, elapsed time, pass count, Inter/AC counts, and audio. If artifacts occur, turn the experiment off and retain the stable path.


## M2.3.9 — opt-in motion-compensated residual Inter DCT

- M2.3.8 Android/GTA V test on the same Full HD source at 60 FPS, requested 20,000 kbps: visual and audio both normal. Actual 43,672 kbps, 82.09 MB, +118.4% deviation, 4m56s, one pass, 15,061 Inter blocks (14,900 AC). Compared with M2.3.7r (82.22 MB, 4m44s), improvement was only 0.16% in size, so the experiment stays opt-in.
- With **Experimental Motion Inter DCT (test)** checked in bitrate/file-size modes, try the same co-located residual as M2.3.8, then (only for a sufficiently expensive block not matched by the stable temporal path) shortlist legal displaced predictions within +/-4 pixels using four rows. Compare the three best candidates using all 64 pixels and only attempt a residual transform when the complete residual variance improves materially. The displaced candidate must pass the same reconstruction error and MSE gates (peak <= 20, MSE <= 64, or stricter current quality bounds), an 80-bit estimated savings margin over intra/run/raw, and at least eight additional estimated bits versus a selected co-located residual. Estimated cost is not a guarantee of total file size; it does not fully account for bundle overhead or later prediction decisions.
- Use the existing Bink type-7 motion-vector/residual encoding; no change to audio, frame timing, input resolution, stable temporal search, quality range, or default mode. Android shows the number of actual displaced residual blocks in the retained result. Native CLI `motion-kbps=N`; `inter-kbps=N` remains the M2.3.8 co-located experiment; `kbps=N` remains stable.
- Local 720p30 Q50 and 5,000 kbps outputs and the previous co-located residual fixture were byte-identical. Tests: 10,001 temporal comparisons, corrected positive/negative motion vectors, frame edges, DC/AC/bounds/cost gates, 1,000 sampled scalar/SIMD comparisons. FFmpeg exact reconstruction compared byte-for-byte on two moving 320x240 fixtures and a 12-frame 1080p60 noisy fixture with 484 displaced residuals. This is not an Android or GTA V compatibility certification.
- Video-only native results, same source and target per pair (M2.3.8 -> M2.3.9): 60-frame noisy 1080p60 7,167,620 -> 7,134,840 bytes (2,524 displaced residual blocks); upscaled 1080p60 sample 2,463,880 -> 2,463,880 bytes (0 displaced residual blocks); moving DC fixture 614,312 -> 606,456 bytes (1,674 displaced blocks); moving AC fixture 641,192 -> 644,008 bytes (274 displaced blocks). Motion search adds CPU work; file size can increase. These local samples do not demonstrate attainment of the user's 20,000 kbps target.
- Android test 28 Dec 2026: same configured Full HD 60 FPS / 20,000 kbps / stereo audio quality 100 / motion enabled. Tester reported in-game normal (audio/sync not separately detailed). 82.07 MB, actual 43,660 kbps, +118.3%, 5:04, one pass, saturated retry skipped; 16,961 Inter / 16,798 AC / 2,091 motion blocks. Only 0.02 MB smaller than M2.3.8, eight seconds slower. Keep opt-in. Next: M2.4.0 profiling of the compression floor.

## M2.4.0 — Compression profiling

M2.4.0 preview (28 Desember 2026) — Compression Profiling opt-in, default OFF. Tidak ada perubahan pilihan blok, kuantisasi, rate controller, audio, FPS, resolusi, atau default stable. CSV dari pass yang dipertahankan: tiga baris per frame (Y/U/V), key/delta, effective rate q (−1 bila bukan rate control), maxQuant/error/MSE, ukuran frame/plane, histogram tipe blok 0–9 dan quant 0–15 intra/inter, serta bit aktual per bundle (tree, type, color, pattern, motion, DC intra/inter, run, payload DCT intra/inter termasuk quant, run flags, alignment). Frame overhead 4 byte dan header/index kontainer bukan bagian plane. Color bundle mencakup banyak jenis blok; RAW type 9 menyumbang 512 bit per blok pada color payload, bukan total per-blok termasuk bundle overhead. Timing native frame/plane dalam µs; plane paralel sehingga waktu plane tidak dijumlahkan sebagai wall time. Footer komentar # mencatat elapsed Android, decoding video/audio, selected native video/audio-mux, selected/attempted pass, output bytes dan setting; tidak berisi path/nama sumber. CSV diekspor terpisah melalui SAF. Profiling menambah overhead yang perlu diukur.

Host PASS dengan g++ C++17; fixture sintetik 320×240 30 fps 18 frame: Q50, Q100 native lossless, stable 5000 kbps, motion 5000 kbps; baseline M2.3.9, M2.4.0 OFF dan ON byte-identik semua. Fixture noisy 1920×1080 60 fps 6 frame: stable dan motion 20.000 kbps ON byte-identik M2.3.9; FFmpeg decode byte-identik dengan dump rekonstruksi native. CSV validator PASS seluruh fixture dan serial Q50: jumlah bit bidang = plane bytes × 8, jumlah plane + 4 = frame bytes menurut index BIKi, jumlah blok dan histogram quant konsisten. Path collision rejected. Existing temporal tests PASS (10.001 temporal, 1.000 sampled score, moving/DC/AC/edge gates). Android CI dan export CSV telah PASS; laporan in-game normal; audio/sync terpisah dan overhead ARM64 terkontrol belum diverifikasi.

Tes perangkat: APK M2.4.0 preview, MP4 Full HD benchmark yang sama, output 60 fps, Video bitrate 20000 kbps, Experimental Motion Inter DCT OFF, Compression profiling ON, audio Q100 dan stereo ON. Konversi, export BIK dan profil CSV, uji GTA (visual/audio/sync), kirim CSV dan screenshot status. Baseline pembanding stable M2.3.7r 82,22 MB/43.739 kbps/4:44. Belum ada klaim target 20.000 tercapai. Analisis profile nyata sebelum M2.4.1; jangan mengaktifkan pressure spatial lama yang menyebabkan ghosting.

Native: tambah argumen path CSV setelah mode, misalnya `binktool encode input.yuv output.bik 1920 1080 60 1 60 kbps=20000 report.csv`. Validator host: `python3 tests/check_profile.py report.csv output.bik` (untuk BIK video-only; profil Android video sebelum mux, bukan file final audio+video).


M2.4.0 Android CI #34 SUCCESS; handset 1080p60 benchmark (894 frame, 14,9 s) 82,22 MB / 43.739 kbps / +118,7% / 5:02 / satu pass. Tester "In game lancar", audio/sync tidak dirinci terpisah. Export CSV PASS, terverifikasi 2.682 row dan ukuran video 81.463.400 byte. Rate q 0 pada semua frame; type+motion 52,62% payload, intra DC+payload 44,97%, native video 290,147 dari 302,373 s. Diagnosis dan rincian [TEST_RESULTS.md](TEST_RESULTS.md).

M2.4.1 berikutnya: bit-cost / rate estimator dan eksperimen isolated compact type/motion bundle yang lossless secara representasi (default OFF; decoder reconstruction exact), tanpa mengubah audio, motion search, quality limits, resolusi atau FPS. Prioritas berdasarkan hasil CSV nyata, bukan mengejar inter residual marginal. Target tetap belum tercapai; metadata saja tidak cukup untuk menjamin 20.000 kbps.

## M2.4.1 — Bundle Compression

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

Format reference for BIKi leaf-count shapes, explicit symbol permutation, run-repeat and signed vector uniform coding: [FFmpeg binkdata.h](https://ffmpeg.org/doxygen/4.4/binkdata_8h_source.html), [bink.c](https://ffmpeg.org/doxygen/4.4/libavcodec_2bink_8c_source.html). New encoder logic independently implements syntax/cost selection; no FFmpeg runtime dependency.


M2.4.1 benchmark utama: [CI #36](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/52241904262) SUCCESS, CSV PASS, in-game dilaporkan normal (audio/sync terpisah belum dirinci). 1080p60, 14,9 s, 20.000 kbps target, bundle ON/motion OFF, profile ON/stereo Q100: 59,02 MB, 31.282 kbps, +56,4%, 4:50 satu pass; dibanding M2.4.0 turun 28,22% total, 28,48% video. Legacy estimate 81.463.400 byte persis baseline; seluruh 894 frame q0. Type -71,02%, motion -36,46%; intra DC+payload tak berubah, kini 62,89% payload. Detail [TEST_RESULTS.md](TEST_RESULTS.md).

Rencana awal M2.4.2 (sebelum implementasi di atas): evaluasi optimasi intra DCT berbasis actual coefficient payload cost dan sparse AC pruning/refinement, hanya kandidat yang lolos exact integer reconstruction peak/MSE bound yang sudah ada, tanpa memperlonggar toleransi default dan tanpa perubahan audio, FPS, resolusi, motion search, bundle baseline. Opt-in OFF; pertahankan bundle ON saat uji A/B. Uji PSNR/error/cost, drift temporal, host decoder exact terhadap recon output, key/delta dan GTA ghosting; hasil visual tidak dijamin bit-identik seperti bundle karena koefisien bisa berubah. Jika tidak efektif atau cacat, rollback. Rate control feedback aktual lanjutan tetap terpisah; target 20.000 kbps tidak dijanjikan.


## M2.4.2 — Intra AC Refinement (preview)

M2.4.2 preview — **Experimental Intra AC Refinement (test)**, default OFF, tidak aktif untuk Lossless/Quality 100. Dua langkah terisolasi: seleksi quantizer Intra DCT menggunakan exact integer IDCT (range 1–254, peak/MSE preset tidak dinaikkan) alih-alih floating approximation; lalu pada blok type 5 yang sudah dipilih, ranking AC lemah menurut amplitudo dequantized, uji maksimal enam prefix (1/2/4/8/16/32), zero AC hanya bila hemat minimal 3 bit payload dan exact reconstruction lolos range 0–255, source peak/MSE serta delta peak ≤ min(8, 0,4×maxError), delta MSE ≤ min(16, 0,25×maxMse). DC/quant dijaga pada tahap pruning; gate awal dapat memilih quant berbeda dari M2.4.1. Tidak mengubah audio, mode motion search, rate limit, FPS, resolusi atau baseline bundle. Karena referensi bisa berubah, total ukuran/PSNR tidak dijamin membaik; bukan lossless representation seperti M2.4.1. CLI `refine-bundle-kbps=20000`; CSV tambahan `intra_pruned_blocks`, `intra_removed_ac`, `intra_saved_bit_count` (penghematan lokal estimasi payload, **bukan** penghematan total file). Profil footer `# intra_refine=true/false`.



## M2.4.3 — Rate-control diagnostics

M2.4.3 preview — **Rate-control diagnostics + Experimental Actual-size Rate Feedback (test)**. Default experiment OFF; checkbox hanya tampil di mode Video bitrate/Target file size dengan Bundle Compression ON. Legacy rate feedback tetap identik saat OFF. Saat ON, native controller memakai actual frame bytes dan actual cumulative bytes alih-alih legacy bundle estimate; pemilihan quant dapat berubah sehingga bukan representasi lossless dan perlu GTA regression. CLI `actual-refine-bundle-kbps=20000` (prefix actual- sebelum refine-/bundle-, wajib bundle + bitrate). Tidak mengubah quantizer anchors, error bounds, audio pipeline, FPS/resolusi, keyframe policy, motion search, bundle coding, atau target tolerance 8%. Tidak ada strict cap baru.
 
Native snapshot per successful pass via JNI `rateStats()`: frame count, q0/q99 frames, total frame payload bytes, q0/q99 payload bytes, 90% saturation flags, min/max rate q; reset per invocation, publish after output finalize. App memvalidasi snapshot terhadap frame count+BIKi header dan file length, menampilkan statistik selected pass, actual video-only MB serta audio/mux overhead MB, dan menyimpan footer `rate_frames`, `rate_floor_frames`, `rate_ceiling_frames`, `rate_payload_bytes`, `rate_floor_payload_bytes`, `rate_ceiling_payload_bytes`, `rate_flags`, `rate_q_min`, `rate_q_max`, `actual_rate_feedback`, `retry_stop_reason`, `mux_overhead_bytes`, `selected_requested_video_kbps`. `RateDiagnostics.java` pure-JVM policy retains closest completed output, max 2 passes and existing 90% frame+payload saturation heuristic; skip when insufficient measured video budget or corrected bitrate unchanged, reason visible. q0 observed output only for current conversion, not guaranteed theoretical minimum. Advice is explicit; no automatic change of FPS/resolution/quality.
