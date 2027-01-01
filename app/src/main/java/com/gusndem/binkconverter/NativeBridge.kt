package com.gusndem.binkconverter
object NativeBridge {
 init { System.loadLibrary("binkbridge") }
 external fun run(audio: Boolean, args: Array<String>): Int
 external fun cancel()
 external fun progress(): Int
 // Bit flags: 1 compression floor, 2 quality ceiling, 4 standard near-floor, 8 opt-in 83% early-stop candidate.
 external fun rateFlags(): Int
 // Completed pass: frame counts, payload bytes at bounds, flags and q range.
 external fun rateStats(): LongArray
 external fun interBlocks(): Long
 external fun interAcBlocks(): Long
 external fun interMotionBlocks(): Long
}
