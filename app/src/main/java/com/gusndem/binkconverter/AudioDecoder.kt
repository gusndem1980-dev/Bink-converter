package com.gusndem.binkconverter

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaFormat
import android.os.SystemClock
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.CancellationException

class AudioDecoder {
    fun decode(source: Mp4Source, track: Mp4Source.Track, video: VideoDecoder.Result,
               output: File, cancelled: () -> Boolean = { false }): Long {
        require(!output.exists())
        val ex = source.openTrack(track)
        var codec: MediaCodec? = null; var started = false; var success = false
        try {
            val format = ex.getTrackFormat(track.index)
            format.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            val c = MediaCodec.createDecoderByType(track.mime); codec = c
            c.configure(format,null,null,0); c.start(); started = true
            val limit = (video.frames.toLong()*44100+video.fps-1)/video.fps
            output.outputStream().buffered().use { sink ->
                val timeline = PcmTimeline(sink,video.firstPtsUs,limit,cancelled)
                var inputDone = false; var done = false; var last = SystemClock.elapsedRealtime()
                val info = MediaCodec.BufferInfo()
                while (!done && timeline.written < limit) {
                    if (cancelled() || Thread.currentThread().isInterrupted) throw CancellationException()
                    if (SystemClock.elapsedRealtime()-last > 30000) error("Audio decoder stalled")
                    if (!inputDone) {
                        val i = c.dequeueInputBuffer(10000)
                        if (i >= 0) {
                            val b = requireNotNull(c.getInputBuffer(i)); b.clear()
                            val n = ex.readSampleData(b,0)
                            if (n < 0) { c.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone=true }
                            else { c.queueInputBuffer(i,0,n,ex.sampleTime,0); ex.advance() }
                            last=SystemClock.elapsedRealtime()
                        }
                    }
                    val i = c.dequeueOutputBuffer(info,10000)
                    if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) last=SystemClock.elapsedRealtime()
                    if (i >= 0) {
                        try {
                            if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                                val f = c.getOutputFormat(i)
                                val rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); val channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                val encoding = if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) f.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
                                require(encoding == AudioFormat.ENCODING_PCM_16BIT) { "Unsupported PCM format" }
                                require(channels in 1..2 && info.size % (channels*2) == 0) { "Unsupported channel layout" }
                                val b = requireNotNull(c.getOutputBuffer(i)).duplicate().order(ByteOrder.LITTLE_ENDIAN)
                                b.limit(info.offset+info.size); b.position(info.offset)
                                val pcm = ShortArray(info.size/2); b.asShortBuffer().get(pcm)
                                timeline.append(pcm,rate,channels,info.presentationTimeUs)
                            }
                            done = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        } finally { c.releaseOutputBuffer(i,false) }
                        last=SystemClock.elapsedRealtime()
                    }
                }
                timeline.finish()
            }
            success=true; return limit
        } finally {
            if (started) runCatching { codec?.stop() }; runCatching { codec?.release() }; ex.release()
            if (!success) output.delete()
        }
    }
}
