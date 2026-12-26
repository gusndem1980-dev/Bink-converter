package com.gusndem.binkconverter
object NativeBridge {
 init { System.loadLibrary("binkbridge") }
 external fun run(audio: Boolean, args: Array<String>): Int
 external fun cancel()
 external fun progress(): Int
}
