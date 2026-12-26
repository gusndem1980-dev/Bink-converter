# Bink Converter — Android development preview
Select MP4 using SAF, choose integer FPS and video/audio quality, convert, then export via SAF. Original resolution only (landscape up to 1920x1080), rotation unsupported. Audio optional, stereo 44100. Temporary YUV/PCM in cache; storage preflight is an estimate, not a guarantee. Native progress is polled; decode stages are approximate. Cancellation during native startup is retried by polling. Export cannot be cancelled and a failed provider write may leave a partial destination. Activity-bound job, not a foreground service. No Android SDK/NDK validation performed here. GitHub Actions builds ARM64 debug APK with Gradle 8.9. No Python or FFmpeg in Android runtime. Baseline desktop sources retained separately. LGPL notices retained; review distribution obligations before release.


## M2.3.7r — visual recovery checkpoint

- The M2.3.6 1080p/60 FPS in-game test passed, but a 20,000 kbps request produced 43,739 kbps (82.22 MB, 9m23s).
- M2.3.7 reduced the reported conversion time to 1m16s (41,810 kbps, 78.63 MB), but the tester observed delayed/shadow-like pixels. Do not treat M2.3.7 as a stable release.
- M2.3.7r restores the M2.3.6 block prediction, DCT reconstruction and quality-control range. The experimental pressure-based spatial compression and preference for co-located matches over better displaced matches (suspected contributor to the reported artifact) are disabled. The rate-saturation flags, retry suppression, elapsed time and pass count remain.
- Target bitrate and total file size are best-effort (Android tolerance: 8%). A target below the stable encoder's compression floor may be missed; the app retains a completed result and reports the deviation rather than silently reducing resolution/FPS. Rate saturation skips a retry only when at least 90% of both frames and payload used the relevant quality bound.
- Keep the audio mux, frame clock and YUV decoding/packing paths unchanged for this recovery. Android and GTA V retesting of M2.3.7r is required before treating it as stable.
- Next test: the same Full HD source, 60 FPS, 20,000 kbps video, 100 audio quality, stereo enabled. Compare visual/audio, bitrate, size, time and passes against M2.3.6. If needed, test spatial-only compression independently on that source before enabling it in Android. Do not accept lower bitrate or faster conversion at the expense of visible temporal artifacts.

Host native regression test (not a replacement for GTA V):

```sh
g++ -O2 -std=c++17 -pthread app/src/main/cpp/video/test_temporal.cpp -o /tmp/bink-test-temporal
/tmp/bink-test-temporal
```
