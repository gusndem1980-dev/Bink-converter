package com.gusndem.binkconverter
object NativeBridge {
 init { System.loadLibrary("binkbridge") }
 external fun run(audio: Boolean, args: Array<String>): Int
 external fun cancel()
 external fun progress(): Int
 // Bit flags: 1 compression floor saturated, 2 quality ceiling saturated, 4 adaptive spatial compression.
 external fun rateFlags(): Int
}
