# Bink Converter — Android development preview
Select MP4 using SAF, choose integer FPS and video/audio quality, convert, then export via SAF. Original resolution only (landscape up to 1920x1080), rotation unsupported. Audio optional, stereo 44100. Temporary YUV/PCM in cache; storage preflight is an estimate, not a guarantee. Native progress is polled; decode stages are approximate. Cancellation during native startup is retried by polling. Export cannot be cancelled and a failed provider write may leave a partial destination. Activity-bound job, not a foreground service. No Android SDK/NDK validation performed here. GitHub Actions builds ARM64 debug APK with Gradle 8.9. No Python or FFmpeg in Android runtime. Baseline desktop sources retained separately. LGPL notices retained; review distribution obligations before release.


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
