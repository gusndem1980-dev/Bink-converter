# PROJECT STATE — Bink Converter

**Checkpoint penghentian sementara:** 27 Desember 2026  
**Repository:** [gusndem1980-dev/Bink-converter](https://github.com/gusndem1980-dev/Bink-converter)  
**Branch:** `main` (private pada saat checkpoint; jangan ubah visibilitas tanpa persetujuan pemilik).  
**Status:** development preview, belum final release.

## Tujuan

Membangun converter MP4 → BIK (BIKi/Bink 1) native untuk Android, dengan audio stereo, pengaturan FPS/kualitas/bitrate/estimasi ukuran, hasil yang kompatibel dengan video loading/logo GTA V, dan tanpa memerlukan RAD Video Tools, Python atau FFmpeg di runtime Android. Setelah standalone benar-benar stabil, integrasi sebagai modul GTA5 Tools merupakan rencana lanjutan, bukan fitur yang sudah selesai.

## Checkpoint teknis terakhir

| Item | Nilai / status |
|---|---|
| Versi judul UI | M2.3.9 preview |
| Commit engine aplikasi | [37a062b3fb35befed8ee6c0999b5376c70b5ce35c9b04e6a9ce456bd7a27430c](https://github.com/gusndem1980-dev/Bink-converter/commit/37a062b3fb35befed8ee6c0999b5376c70b5ce35c9b04e6a9ce456bd7a27430c) |
| Android CI | [Build #31](https://github.com/gusndem1980-dev/Bink-converter/actions/runs/51967351157): SUCCESS, artifact `bink-converter-debug` tersedia saat checkpoint. Artifact dapat kedaluwarsa, rebuild jika diperlukan. |
| Package | `com.gusndem.binkconverter` |
| Gradle versionCode/versionName | 4 / 0.4-conversion-preview; label milestone UI berbeda dari versi APK |
| Platform | API 26 minimum, compile/target SDK 35, ARM64; APK debug |
| Jalur stabil | M2.3.7r, commit [b5053a47fe6b](https://github.com/gusndem1980-dev/Bink-converter/commit/b5053a47fe6bd8cfdfe946f955975181d0c2e493c6d07579ef7d4b61219a2776), Build #29; output default M2.3.9 dipertahankan byte-identik pada fixture regresi. |
| Eksperimen terdahulu yang lolos in-game | M2.3.8, Build #30: visual dan audio normal, tetapi penghematan ukuran hanya 0,16% relatif M2.3.7r. |
| Eksperimen terbaru | M2.3.9, Motion-Compensated Inter DCT, mode opt-in. Native tests PASS, Android CI PASS, uji in-game belum dilaporkan saat checkpoint. |
| Target paling sulit | 1920×1080, 60 fps, target video 20.000 kbps; hasil stabil aktual 43.739 kbps. Belum tercapai. |

Commit dokumentasi handoff dapat menjadi HEAD terbaru setelah checkpoint engine di atas; ini tidak berarti engine berubah. Gunakan commit/hash serta build yang sesuai ketika membandingkan hasil.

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

## Tepat di sini mulai sesi berikutnya

1. Baca [ROADMAP.md](ROADMAP.md), [KNOWN_ISSUES.md](KNOWN_ISSUES.md), [ARCHITECTURE.md](ARCHITECTURE.md), [TEST_RESULTS.md](TEST_RESULTS.md) dan [CHANGELOG.md](CHANGELOG.md).
2. Unduh APK debug Build #31 (atau rebuild commit engine yang sama). Jangan menganggap sudah diuji hanya karena CI hijau.
3. Pakai **MP4 Full HD yang sama dengan tes M2.3.7r/M2.3.8** (sekitar 14 MB menurut tester; file source/hash asli belum tersedia di repo untuk eksperimen terakhir). Atur FPS 60, Video bitrate 20000 kbps, Audio quality 100, Include audio aktif, Experimental Motion Inter DCT aktif. Ekspor BIK, uji GTA V; laporkan screenshot, size, actual kbps, deviation, elapsed, passes, Inter/AC/motion blocks, visual dan audio.
4. Bandingkan dengan M2.3.7r (82,22 MB; 43.739 kbps; 4:44; 1 pass) dan M2.3.8 (82,09 MB; 43.672 kbps; 4:56; 1 pass). Uji switch OFF sebagai kontrol apabila hasil aneh. Prioritas: tidak ada ghosting/pixel stale, crash, putus audio, atau desync.
5. Jika gagal visual, hentikan jalur eksperimen dan gunakan default. Jika lolos tetapi ukuran/speed tidak ekonomis, **jangan otomatis mengejar eksperimen marginal berikutnya**. Lanjut profiling rate floor dan desain kompresi yang terukur sesuai roadmap.
6. Catat hasil baru ke TEST_RESULTS, update PROJECT_STATE, CHANGELOG, KNOWN_ISSUES dan checklist ROADMAP pada setiap milestone. Simpan baseline yang sudah lulus sebelum perubahan.

## Scope checkpoint

Source di GitHub adalah rujukan utama; scratch lokal tidak dijadikan ketergantungan. Tidak ada bukti final signed APK, release tag, audit lisensi lengkap atau kompatibilitas lintas device. Histori pra-GitHub diringkas dari README baseline dan laporan tester; rincian yang tidak dapat diverifikasi ditandai, bukan direka.

Lanjutkan secara incremental, satu perubahan besar per milestone. Jika menggunakan akun/asisten lain, berikan URL repository dan akses sah ke repo private; tidak perlu menyalin semua riwayat percakapan.
