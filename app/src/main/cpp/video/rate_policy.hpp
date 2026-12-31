#pragma once
#include <cstdint>
namespace bink_rate_policy {
// Opt-in only: identifies a candidate early stop, not a guaranteed minimum bitrate.
// Requires at least 80% q0 frames and at least 83% of payload bytes at q0.
inline bool earlyFloor83Candidate(uint64_t frames,uint64_t floorFrames,uint64_t payloadBytes,uint64_t floorBytes) {
    return frames>0 && payloadBytes>0
        && floorFrames*5ull>=frames*4ull
        && floorBytes*100ull>=payloadBytes*83ull;
}
}
