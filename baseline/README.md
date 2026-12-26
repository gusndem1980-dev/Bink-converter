# M1.15.1 desktop MP4 integration prototype
Requires Python 3, FFmpeg/ffprobe, C++17 compiler, POSIX filesystem. Run `sh build.sh`, then `python3 convert.py input.mp4 output.bik --video-quality 50 --audio-quality 100` (optional `--no-audio`, `--fps 30`). FFmpeg decodes only; Bink encoding uses the unchanged bundled native engines. Intermediate raw files require substantial disk space. Output published without overwrite using hard link on same filesystem. First video/audio streams selected; audio resampled to 44100 stereo. Dimensions rounded down to multiples of 16 horizontally and 2 vertically; unsupported larger dimensions rejected. CFR conversion; source audio/video start offsets, rotation, HDR, VFR timing fidelity, cancellation and final bitrate/size control not yet supported. Audio padded/truncated by existing mux. Android MediaCodec/JNI not implemented. Tested synthetic 320x240 30fps 5s stereo and silent outputs with FFmpeg -xerror; decoded video hashes identical. GTA test pending. Original engine licenses retained in subdirectories.

## M1.15.2r
Exact co-located block fast path; frame progress every 30 frames. Regression: 12 frames 640x360 Q50, identical 115468-byte output, single timings 1.33/1.31 s. Extended benchmark incomplete.

## M1.15.2r2
Early intra DCT candidate rejection by exact bit cost; cache inter DCT cost. No motion or audio changes. Desktop test: 720p30 Q50, 6 testsrc2 frames, baseline 3.03 s, optimized 2.82 s, identical SHA256 6ce4030b68ad051f08c844ad9d6b6794c56174f5337d4fc8e92bdecb866ba4d2. Single short benchmark, not Android validation.

## M1.15.2r3
Optional SSE2 motion score on x86 (BINK_SIMD=1); same switch also selects existing NEON on ARM64. Default unchanged. Existing BINK_NEON switch retained. 100000 randomized score comparisons and constant extreme passed on x86. Six 320x240 testsrc2 frames Q50: scalar 0.30 s / 2568 KiB RSS, SIMD 0.26 s / 2468 KiB RSS, byte-identical output, FFmpeg decode passed. Single run; 720p benchmark timed out, ARM64 not tested. Audio and converter unchanged.

M1.15.3: normalize input timestamps to video start with copyts/itsoffset, CFR fps filter and audio aresample first_pts=0. Positive audio offsets are padded; negative offsets trimmed. Desktop only. Sync sample tested with delayed audio; other timestamp patterns need validation.

## M1.15.4 preview
`--video-bitrate KBPS` selects video-only bitrate; `--target-bytes N --size-mode fast|precise|hard` targets total BIK size. Audio overhead measured by a Q0 probe encode and mux; this adds a full video pass. Hard mode refuses oversized final output. Quality is overridden by rate/size modes. Native engines unchanged. Compilation and Python syntax passed; end-to-end test timed out during MP4 decode, so final size accuracy remains unverified.

M1.15.4r: target-size audio overhead now measured using a structural dummy BIK (never published or decoded), avoiding a full extra video encode. Audio is still encoded twice in size mode. Test: 64x64, 10 fps, 1 second, stereo; 90000-byte target yielded 66192 bytes in all three modes; FFmpeg decoded all. A target is not a guarantee of exact size. Hard mode rejects oversized output.

## M1.15.5 desktop progress and cancellation
JSON lines report stage and monotonic weighted progress; video frame reports include average encoding FPS and estimated remaining encoding time (maximum planned passes). Decode and mux report stage boundaries only. SIGINT/SIGTERM cancel the active subprocess group and clean the temporary directory; exit 130. POSIX desktop only, not JNI. Tested silent 64x64 10fps one-second conversion, four-pass target size, and cancellation during video encoding. No Android runtime validation.
