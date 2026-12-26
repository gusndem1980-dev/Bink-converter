#!/bin/sh
set -eu
cd "$(dirname "$0")"
c++ -O3 -std=c++17 -pthread video/main.cpp -o binkvideo
c++ -O3 -std=c++17 audio/audio_mux.cpp -o binkaudio
