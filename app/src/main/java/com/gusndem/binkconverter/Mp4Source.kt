package com.gusndem.binkconverter

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri

/** Each decoder owns an independent extractor; no shared seek position. */
class Mp4Source(private val context: Context, private val uri: Uri) {
    data class Track(val index: Int, val mime: String, val durationUs: Long?,
        val width: Int?, val height: Int?, val fps: Int?, val rotation: Int?,
        val sampleRate: Int?, val channels: Int?)
    data class Info(val video: Track, val audio: Track?)
    private fun open(): MediaExtractor {
        val extractor = MediaExtractor()
        try { extractor.setDataSource(context, uri, null); return extractor }
        catch (e: Throwable) { extractor.release(); throw e }
    }
    private fun MediaFormat.intOrNull(key: String): Int? =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrNull() else null
    private fun MediaFormat.longOrNull(key: String): Long? =
        if (containsKey(key)) runCatching { getLong(key) }.getOrNull() else null
    fun inspect(): Info {
        val ex = open()
        try {
            var video: Track? = null
            var audio: Track? = null
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                val t = Track(i, mime, f.longOrNull(MediaFormat.KEY_DURATION),
                    f.intOrNull(MediaFormat.KEY_WIDTH), f.intOrNull(MediaFormat.KEY_HEIGHT),
                    f.intOrNull(MediaFormat.KEY_FRAME_RATE), f.intOrNull(MediaFormat.KEY_ROTATION),
                    f.intOrNull(MediaFormat.KEY_SAMPLE_RATE), f.intOrNull(MediaFormat.KEY_CHANNEL_COUNT))
                if (mime.startsWith("video/") && video == null) video = t
                if (mime.startsWith("audio/") && audio == null) audio = t
            }
            return Info(requireNotNull(video) { "No video track found" }, audio)
        } finally { ex.release() }
    }
    /** Caller must release the returned extractor. Original sampleTime is in microseconds. */
    fun openTrack(track: Track): MediaExtractor {
        val ex = open()
        try {
            require(track.index in 0 until ex.trackCount)
            require(ex.getTrackFormat(track.index).getString(MediaFormat.KEY_MIME) == track.mime)
            ex.selectTrack(track.index)
            return ex
        } catch (e: Throwable) { ex.release(); throw e }
    }
}
