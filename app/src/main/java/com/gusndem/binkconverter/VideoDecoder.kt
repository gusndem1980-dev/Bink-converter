package com.gusndem.binkconverter

import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import java.io.File
import java.util.concurrent.CancellationException

// MediaCodec timestamps are integer microseconds. A rounded 60 fps timestamp
// such as 16667 us must not cause the preceding frame to be emitted twice.
internal fun frameBeforeTimestamp(frame: Int, fps: Int, timestampUs: Long): Boolean =
    frame.toLong()*1000000L + fps < timestampUs*fps

/** Bounded-memory decode to a seekable YUV spool for the existing native encoder. */
class VideoDecoder {
    data class Result(val width: Int, val height: Int, val frames: Int, val fps: Int, val firstPtsUs: Long, val lastPtsUs: Long, val extractorSamples: Int, val decodedImages: Int, val trackDurationUs: Long, val sourceExpectedFrames: Long, val outputExpectedFrames: Long)
    private fun pack(image: Image): ByteArray {
        val r = image.cropRect
        require(r.width() % 2 == 0 && r.height() % 2 == 0 && r.left % 2 == 0 && r.top % 2 == 0) { "Odd YUV crop unsupported" }
        require(image.format == android.graphics.ImageFormat.YUV_420_888)
        val out = ByteArray(r.width() * r.height() * 3 / 2)
        var pos = 0
        for (i in 0..2) {
            val p = image.planes[i]; val b = p.buffer.duplicate(); val s = if (i == 0) 1 else 2
            val w = r.width()/s; val h = r.height()/s
            val base = b.position() + r.top/s*p.rowStride + r.left/s*p.pixelStride
            val pixelStride = p.pixelStride
            val rowStride = p.rowStride
            // Bulk reads avoid millions of individual MediaCodec ByteBuffer reads
            // per 1080p frame. Keep the crop and Y/U/V plane order unchanged.
            if (pixelStride == 1 && rowStride == w) {
                b.position(base)
                b.get(out, pos, w*h)
                pos += w*h
            } else if (pixelStride == 1) {
                for (y in 0 until h) {
                    b.position(base+y*rowStride)
                    b.get(out, pos, w)
                    pos += w
                }
            } else {
                // Interleaved chroma: read only through the last required sample.
                // The final Image plane row need not include trailing padding.
                val row = ByteArray((w-1)*pixelStride+1)
                for (y in 0 until h) {
                    b.position(base+y*rowStride)
                    b.get(row)
                    for (x in 0 until w) out[pos++] = row[x*pixelStride]
                }
            }
        }
        return out
    }
    fun decode(source: Mp4Source, track: Mp4Source.Track, output: File, fps: Int,
               cancelled: () -> Boolean = { false }): Result {
        require(fps in 1..60); require((track.rotation ?: 0) == 0) { "Rotated video not supported yet" }
        require(!output.exists()) { "Output already exists" }
        val ex = source.openTrack(track)
        var codec: MediaCodec? = null; var started = false; var success = false
        try {
            val format = ex.getTrackFormat(track.index)
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            val c = MediaCodec.createDecoderByType(track.mime); codec = c
            c.configure(format, null, null, 0); c.start(); started = true
            var inputDone = false; var done = false; var first = Long.MIN_VALUE
            var previous: ByteArray? = null; var lastPts = 0L; var lastPtsAbsolute = 0L; var count = 0; var extractorSamples = 0; var decodedImages = 0; var w = 0; var h = 0
            var lastActivity = android.os.SystemClock.elapsedRealtime()
            output.outputStream().buffered().use { sink ->
                val info = MediaCodec.BufferInfo()
                while (!done) {
                    if (cancelled() || Thread.currentThread().isInterrupted) throw CancellationException()
                    if (android.os.SystemClock.elapsedRealtime()-lastActivity > 30000) error("Decoder stalled")
                    if (!inputDone) {
                        val idx = c.dequeueInputBuffer(10000)
                        if (idx >= 0) {
                            val b = requireNotNull(c.getInputBuffer(idx)); b.clear()
                            val n = ex.readSampleData(b,0)
                            if (n < 0) { c.queueInputBuffer(idx,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true }
                            else { c.queueInputBuffer(idx,0,n,ex.sampleTime,0); extractorSamples++; ex.advance() }
                            lastActivity = android.os.SystemClock.elapsedRealtime()
                        }
                    }
                    val idx = c.dequeueOutputBuffer(info,10000)
                    if (idx >= 0) {
                        try {
                            if (info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                val image = requireNotNull(c.getOutputImage(idx)) { "Decoder does not expose YUV images" }
                                val frame = image.use {
                                    val cw = it.cropRect.width(); val ch = it.cropRect.height()
                                    require(cw in 2..1920 && ch in 2..1080)
                                    if (previous == null) { w=cw; h=ch } else require(w==cw && h==ch) { "Resolution changed" }
                                    pack(it)
                                }
                                val pts = info.presentationTimeUs
                                decodedImages++
                                lastPtsAbsolute = pts
                                if (first == Long.MIN_VALUE) first = pts
                                val rel = pts-first
                                require(rel >= lastPts && rel <= 3600000000L) { "Unsupported timestamp" }
                                val old = previous
                                if (old != null) while (frameBeforeTimestamp(count, fps, rel)) {
                                    if (cancelled() || Thread.currentThread().isInterrupted) throw CancellationException()
                                    sink.write(old); count++
                                }
                                previous = frame; lastPts = rel
                            }
                            done = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        } finally { c.releaseOutputBuffer(idx,false) }
                        lastActivity = android.os.SystemClock.elapsedRealtime()
                    }
                }
                val finalFrame = requireNotNull(previous) { "No decoded frames" }
                val targetFrames = FrameAccounting.estimateFrames(track.durationUs ?: -1L, fps)
                require(targetFrames in 1..Int.MAX_VALUE.toLong()) { "Invalid output frame count from track duration" }
                require(count <= targetFrames.toInt()) { "Decoded timestamps exceed expected output frame count" }
                // Track duration is commonly rounded to milliseconds. Treat it as an
                // exclusive end and round to the nearest frame, rather than using a
                // strict timestamp comparison that can append a phantom final frame.
                while (count < targetFrames.toInt()) {
                    if (cancelled() || Thread.currentThread().isInterrupted) throw CancellationException()
                    sink.write(finalFrame); count++
                }
            }
            success = true
            return Result(w,h,count,fps,first,lastPtsAbsolute,extractorSamples,decodedImages,track.durationUs ?: -1L,FrameAccounting.estimateFrames(track.durationUs ?: -1L,track.fps ?: fps),FrameAccounting.estimateFrames(track.durationUs ?: -1L,fps))
        } finally {
            if (started) runCatching { codec?.stop() }; runCatching { codec?.release() }; ex.release()
            if (!success) output.delete()
        }
    }
}
