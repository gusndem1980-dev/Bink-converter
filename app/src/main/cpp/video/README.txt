M1.1 experimental BIKi silent encoder. Streaming output and periodic keyframes.
Build: cmake -S . -B build && cmake --build build
ffmpeg -i sample.mp4 -pix_fmt yuv420p -f rawvideo input.yuv
./build/binktool encode input.yuv output.bik 320 240 30 1 10
Last argument is keyframe interval in frames (default 60). Output must not exist.
Input must be a seekable raw YUV420P file. Width multiple of 16, even height, max 1920x1088.
Output streamed to .partial then renamed; 32-bit file size limit, max 1 million frames.
Inspect command still reads whole file into RAM. No PATTERN, audio, Android or GTA testing.
Test: sample 30 frames, interval 10, keyframes 0/10/20, 1146184 bytes, exact decoded pixels.

M1.2: even heights supported, including 1920x1080; edge rows replicated internally. Uniform block-type bundles use constant coding. Width still multiple of 16. PATTERN/RUN and all-SKIP row optimization deferred. Tests: 1080p 3 frames, 320x240 30 and 450 frames, exact FFmpeg decoded YUV. No audio or game testing.

M1.3: all-SKIP rows retained by prefetching next nonempty color bundle; trailing empty rows terminate color bundle once. Temporary per-plane row buffers added. Sample 30 frames interval 10: 1114364 bytes, exact FFmpeg decoded pixels. Five-frame static/mixed-row random test also exact. PATTERN/RUN/motion remain unimplemented. No Android or GTA testing.

M1.4: lossless two-color PATTERN blocks (type 8), with separate pattern bundle prefetch and termination. Motion, RUN and DCT remain unimplemented. Tested with FFmpeg raw YUV round-trip on sample.mp4, a 64x64 two-color pattern, and 12 mixed frames with keyframe interval 4. Android/GTA compatibility untested.

M1.5: exact-match MOTION blocks (type 2), signed X/Y bundles, bounded integer search +/-4 pixels per plane. Only complete 8x8 blocks with in-bounds source are searched; SKIP/FILL/PATTERN take precedence. No lossy matching. Tests: 6 translated random frames 64x64 (37676 -> 16956 bytes), sample MP4 30 frames (984144 -> 925556 bytes), 12 mixed frames interval 4; all decoded YUV byte-identical. Sample encoder only: 0.05 s, 2176 KiB peak RSS on local Linux, not Android benchmark. RUN/DCT/audio and game compatibility remain untested/unimplemented.

M1.6: fixed-size stack block buffer, row memcpy and early-exit memcmp for SKIP and motion matching. Same search order and bitstream as M1.5. GCC -O2 C++17 strict warnings and bitstream tests passed. Sample 320x240 30 frames interval 10: 925556 bytes, identical to M1.5 and decoded YUV identical to input. Synthetic testsrc2 1920x1080 30 frames interval 10: 7155352 bytes, binary identical between versions, decoded YUV identical to input. Single local Linux encoder-only benchmark: M1.5 0.48 s / 8976 KiB RSS; M1.6 0.18 s / 8968 KiB RSS. RUN/DCT/audio not implemented; Android and GTA untested.
Reproduce HD test: ffmpeg -f lavfi -i testsrc2=size=1920x1080:rate=30 -frames:v 30 -pix_fmt yuv420p -f rawvideo hd.yuv
./build/binktool encode hd.yuv hd.bik 1920 1080 30 1 10
ffmpeg -v error -i hd.bik -pix_fmt yuv420p -f rawvideo decoded.yuv
cmp hd.yuv decoded.yuv

M1.7: adaptive exact-match MOTION selection before PATTERN for non-flat changed blocks. RUN remains unimplemented. Sample 30 frames interval 10: 925556 -> 920960 bytes. Synthetic testsrc2 1920x1080 150 frames at 30 fps, interval 60: 35374968 -> 35237496 bytes; encoder-only Linux timings 0.89 -> 1.10 s, peak RSS 9024 KiB both. Both new outputs decoded byte-identically to input YUV with FFmpeg. Strict GCC warnings and bitstream tests passed. Tradeoff: extra motion searches for two-color blocks can slow encoding; no claim of universal size reduction. Android/GTA untested. Reproduce HD test using previous instructions with 150 frames and interval 60.

M1.8: optional mode after keyframe interval: fast (radius 2, pattern first) or quality (radius 4, motion first; default). Both lossless. RUN and DCT not implemented.
Example: binktool encode input.yuv output.bik 320 240 30 1 60 fast
Test: sample.mp4 decoded to YUV420P, both modes decoded byte-identically. Fast 957448 bytes, quality 895788 bytes.

M1.9: explicit terminal EOF index (N+1 entries), shifted frame offsets, strict inspector. All existing sample payloads preserved. GTA V retest pending.

M1.11: lossless RUN blocks, scan 0 (vertical serpentine), dynamic programming for literal/repeated spans, RAW fallback. Existing container unchanged. Reference for interoperability: FFmpeg libavcodec/bink.c and binkdata.h (LGPL); encoder logic implemented independently. GTA V testing pending. Existing pattern/motion demos are baseline fixtures.

M1.12 experimental low-frequency INTRA DCT: opt-in mode dct, quantizer 0,
DC and first three AC positions only. Approximate error gate, fallback to
existing lossless blocks. All frames are keyframes in dct mode to avoid
prediction drift. Fast and quality modes remain lossless. Full AC tree,
inter DCT, adaptive quantization and reconstructed references are pending.
Example: binktool encode input.yuv output.bik 320 240 30 1 60 dct
Format reference: https://github.com/FFmpeg/FFmpeg/blob/master/libavcodec/bink.c
Quantizer reference: https://github.com/FFmpeg/FFmpeg/blob/master/libavcodec/binkdata.h

M1.12.1: full 63 AC positions, quantizer 0, hierarchical significance writer, cost-based fallback. DCT remains all-keyframe. Reference: https://github.com/FFmpeg/FFmpeg/blob/master/libavcodec/bink.c and binkdata.h (format constants). Sample 621052 bytes, gradient 1355028 bytes. Quality regression byte-identical. GTA test pending.

M1.12.2: adaptive intra quantization, indices 0..15. CLI modes lossless (alias quality), ultra (0..3), high (0..7), balanced (0..11), low (0..15). Existing dct remains q0. Candidate selection minimizes estimated coded bits subject to approximate reconstruction error bounds (max absolute / MSE: ultra 7/9, high 12/25, balanced 20/64, low 35/196). These are not exact decoder error guarantees. All lossy modes remain all-keyframe. Quantization constants from Bink format as documented in FFmpeg libavcodec/binkdata.h, LGPL-2.1-or-later; verified against installed libavcodec 61. No FFmpeg runtime dependency in encoder. Quantizer histogram printed after encoding. GTA V testing pending.

M1.12.3: integer reconstruction of selected intra DCT blocks, exact YUV reference buffer. BINK_RECON_DUMP=/path/output.yuv enables optional raw reconstruction dump (overwrites destination; use a separate path). Lossy frames remain all-keyframe; no inter DCT yet. Integer butterfly adapted from FFmpeg libavcodec/binkdsp.c (Konstantin Shishkov, 2009), LGPL-2.1-or-later, see LICENSE.LGPL-2.1. Source: https://github.com/FFmpeg/FFmpeg/blob/master/libavcodec/binkdsp.c .
Validation: sample.mp4 decoded to yuv420p, 320x240, 30 frames. All seven modes (fast, quality, dct, ultra, high, balanced, low) reconstruction dump byte-identical to FFmpeg decoded YUV and encoded BIK byte-identical to M1.12.2 on same input. No Android or GTA test performed for this revision.

M1.12.4 experimental temporal prediction (not residual Inter DCT):
Set BINK_TEMPORAL=1 to enable lossy SKIP/MOTION against reconstructed frames, with periodic keyframes and bounded per-block error. Unset to preserve all-keyframe DCT behavior. BINK_RECON_DUMP remains supported. Example: BINK_TEMPORAL=1 binktool encode input.yuv output.bik 320 240 30 1 60 balanced
Validated with FFmpeg byte-identical reconstruction for sample balanced/low and 150-frame testsrc2 balanced intervals 30/60/120. No Android or GTA testing yet. Residual Inter DCT remains pending.

M1.12.5 experimental DC-only INTER_BLOCK, quantizer 0, zero motion vector. Enable BINK_INTER=1 together with BINK_TEMPORAL=1. AC residual and adaptive inter quantization not implemented.

M1.12.6: experimental full residual AC, quantizer 0 and zero vector only. Enable BINK_TEMPORAL=1 BINK_INTER=1 BINK_INTER_AC=1. AC candidate compared with intra estimated cost.
M1.12.6r: AC candidate evaluated only after exact skip/fill/pattern/motion alternatives; estimated cost must beat RUN/RAW/intra by 40 bits. DC-only path unchanged. Enable BINK_TEMPORAL=1 BINK_INTER=1 BINK_INTER_AC=1. Inter quantizer remains zero and residual vector remains zero. Balanced sample: 120504 bytes, 1 AC block, reconstruction matches FFmpeg. AC-disabled regression matches M1.12.5. Experimental, not stable.

M1.12.6r2: optional BINK_INTER_MOTION=1 searches +/-4 for minimum residual variance, compares zero and best candidate. Inter quantizer remains 0. Balanced test: 120504 bytes, 32 inter blocks, 1 AC block, reconstruction byte-identical to FFmpeg. Experimental; no GTA test.

M1.12.6r3: adaptive inter AC quantization, table extracted from installed FFmpeg libavcodec.so.61 by exact Q0 match. BINK_INTER_AC=1 enables experimental AC. Balanced and Low tested against FFmpeg reconstruction.

M1.13.1: CLI quality slider q=0..100; piecewise linear interpolation of existing preset error limits and rounded maximum quantizer. Anchors 0=low, 50=balanced, 75=high, 90=ultra, 99=q0 DCT, 100=lossless. 0 is the existing low preset, not maximum possible compression. No bitrate guarantee or monotonic size guarantee. Temporal/inter flags unchanged. Example: BINK_TEMPORAL=1 BINK_INTER=1 BINK_INTER_AC=1 BINK_INTER_MOTION=1 binktool encode input.yuv output.bik 320 240 30 1 60 q=65

M1.13.2 experimental: encode ... 60 kbps=900 selects single-pass feedback rate control, initial quality 50, bounded 0..99 and changes at most 8 points per frame. Enable BINK_TEMPORAL, BINK_INTER, BINK_INTER_AC, BINK_INTER_MOTION as before. Reports actual container bitrate and warns outside 10% tolerance. Short clips may undershoot or overshoot; no hard VBV or multipass guarantee.

M1.13.2r: initial quality heuristic based on target bytes per frame relative to raw frame size; feedback uses remaining total container budget and exponentially smoothed frame size, with quality changes bounded to 8 points per frame. Warning tolerance 5%. Single-pass, no hard VBV, no guarantee for arbitrary content. Tested 320x240 30fps sample at 700/900/1200/1600 kbps and repeated sample at 900 kbps for 5/15 seconds; all within 5%, all reconstruction dumps identical to FFmpeg decoding. GTA test pending.

M1.13.3: size input.yuv output.bik width height fpsnum fpsden interval target_bytes fast|precise. Fast one encode; precise up to four complete encodes, keeps closest output, stops within 2%. Not per-frame two-pass analysis or hard size cap. BINK_RECON_DUMP unsupported in size mode.

M1.13.3r: size mode hard rejects outputs above target; precise uses accelerated correction and bracket midpoint, maximum four passes. Reconstruction dump remains unsupported in size mode.

M1.13.4: BINK_SCENE=1 with BINK_TEMPORAL enables sampled luma MAD cut detection, default threshold 35 (BINK_SCENE_THRESHOLD=1..255), minimum gap about 0.25s capped by interval, maximum gap interval. One-frame lookahead suppresses flash and return. Disabled by default. Not a full scene classifier.

M1.13.6: reuse intra DCT candidate and prune temporal search when partial error cannot beat best score. No container changes.

M1.13.6b experimental: BINK_FAST_DCT=1 enables separable forward DCT for intra and inter AC. Floating-point summation order changes output; default retains baseline. Six-frame 720p and 1080p tests decoded identically to internal reconstruction. No general speed or quality guarantee.

M1.13.6c experimental: BINK_FAST_MOTION=1 enables coarse-to-fine cross search (steps 4,2,1 and final local neighborhood) for Inter AC residual motion only. Default exhaustive search retained. Requires BINK_INTER_MOTION for nonzero radius. Not a guaranteed speedup; may miss optimal candidates. Other motion paths unchanged.
M1.13.6d: optional BINK_PARALLEL_PLANES=1 encodes Y on caller and U/V on two async workers per frame. Plane payloads are concatenated Y,V,U, preserving alignment. Statistics counters are atomic; frame configuration remains unchanged until workers join. No persistent pool or concurrent independent encoder sessions. Build with -pthread or CMake Threads. Default serial.

M1.13.6e: optional ARM64 NEON residual motion score (BINK_NEON=1). Scalar fallback on other architectures. Integer score and candidate order unchanged. Native ARM64 runtime validation required; desktop fallback does not validate NEON execution.

M2.4.5 (experimental): `exact-` prefix selects the exact integer intra candidate gate already used by `refine-`, but does not run AC pruning. Use `exact-q=50`, `exact-bundle-kbps=20000` or `actual-exact-bundle-kbps=20000`. `refine-` retains its existing combined exact gate + pruning behavior; no prefix retains legacy floating candidate gate. Prefixes `exact-` and `refine-` are mutually exclusive, exact-only requires DCT mode (not lossless/fast). Existing frame/plane CSV schema unchanged; pruning counters are zero in exact-only mode. Android CSV footer adds `intra_exact_only`, with `intra_refine` true only for combined mode. Explicitly opt in; no bitrate, source quality or playback guarantees. Test mode isolation/reset and profiles with tests/test_intra_modes.cpp and tests/check_intra_modes.py.
