package com.gusndem.binkconverter

import java.io.OutputStream
import java.util.concurrent.CancellationException
import kotlin.math.roundToInt

/** Timestamp-aligned stereo PCM16LE, bounded memory. Linear interpolation, not bandlimited. */
class PcmTimeline(private val sink: OutputStream, private val originUs: Long,
                  private val limit: Long, private val cancelled: () -> Boolean = { false }) {
    var written = 0L; private set
    private val zeros = ByteArray(8192)
    private fun check() { if (cancelled() || Thread.currentThread().isInterrupted) throw CancellationException() }
    private fun silence(end: Long) {
        while (written < minOf(end, limit)) { check(); val n = minOf(2048L, minOf(end,limit)-written).toInt(); sink.write(zeros,0,n*4); written += n }
    }
    fun append(pcm: ShortArray, rate: Int, channels: Int, ptsUs: Long) {
        require(rate in 8000..192000 && channels in 1..2 && pcm.size % channels == 0)
        require(ptsUs-originUs in -3600000000L..3600000000L)
        val frames = pcm.size/channels; if (frames == 0) return
        val start = (ptsUs-originUs)*44100.0/1000000.0
        val end = kotlin.math.ceil(start+frames*44100.0/rate).toLong()
        silence(kotlin.math.ceil(start).toLong())
        val out = ByteArray(8192); var pos = 0
        while (written < minOf(end,limit)) {
            if (pos == 0) check()
            val x = ((written-start)*rate/44100.0).coerceIn(0.0,(frames-1).toDouble())
            val i = x.toInt(); val j = minOf(i+1,frames-1); val f = x-i
            for (c in 0..1) { val k = minOf(c,channels-1); val v = (pcm[i*channels+k]*(1-f)+pcm[j*channels+k]*f).roundToInt().coerceIn(-32768,32767); out[pos++]=v.toByte(); out[pos++]=(v shr 8).toByte() }
            written++; if (pos == out.size) { sink.write(out); pos=0 }
        }
        if (pos > 0) sink.write(out,0,pos)
    }
    fun finish() { silence(limit) }
}
