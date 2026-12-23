package com.example.livestreamplayer.sdk

import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val BITS_TO_KBPS = 1000L

data class QoeMetrics(
    val startupTimeMs: Long = 0L,
    val rebufferCount: Int = 0,
    val totalRebufferMs: Long = 0L,
    val currentBitrateKbps: Long = 0L,
    val currentResolution: String = "N/A",
    val estimatedBandwidthKbps: Long = 0L,
    val droppedFrames: Int = 0
)

@UnstableApi
class QoeTracker : AnalyticsListener {
    private val _metrics = MutableStateFlow(QoeMetrics())
    val metrics: StateFlow<QoeMetrics> = _metrics.asStateFlow()

    private var loadStartTimeMs: Long = System.currentTimeMillis()
    private var firstFrameRendered = false
    private var bufferingStartTimeMs: Long = 0L

    fun resetSession() {
        loadStartTimeMs = System.currentTimeMillis()
        firstFrameRendered = false
        _metrics.value = QoeMetrics()
    }

    override fun onVideoSizeChanged(eventTime: AnalyticsListener.EventTime, videoSize: VideoSize) {
        val res = if (videoSize.width > 0 && videoSize.height > 0) "${videoSize.width}x${videoSize.height}" else "N/A"
        _metrics.value = _metrics.value.copy(currentResolution = res)
    }

    override fun onRenderedFirstFrame(eventTime: AnalyticsListener.EventTime, output: Any, renderTimeMs: Long) {
        if (!firstFrameRendered && loadStartTimeMs > 0L) {
            val startupTime = System.currentTimeMillis() - loadStartTimeMs
            firstFrameRendered = true
            _metrics.value = _metrics.value.copy(startupTimeMs = startupTime)
        }
    }

    override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, playbackState: Int) {
        if (playbackState == Player.STATE_BUFFERING) {
            bufferingStartTimeMs = System.currentTimeMillis()
        } else if (playbackState == Player.STATE_READY && bufferingStartTimeMs > 0L) {
            val duration = System.currentTimeMillis() - bufferingStartTimeMs
            bufferingStartTimeMs = 0L
            if (duration > 200L) {
                val current = _metrics.value
                _metrics.value = current.copy(
                    rebufferCount = current.rebufferCount + 1,
                    totalRebufferMs = current.totalRebufferMs + duration
                )
            }
        }
    }

    override fun onBandwidthEstimate(eventTime: AnalyticsListener.EventTime, totalLoadTimeMs: Int, totalBytesLoaded: Long, bitrateEstimate: Long) {
        _metrics.value = _metrics.value.copy(estimatedBandwidthKbps = bitrateEstimate / BITS_TO_KBPS)
    }

    override fun onLoadCompleted(eventTime: AnalyticsListener.EventTime, loadEventInfo: LoadEventInfo, mediaLoadData: MediaLoadData) {
        mediaLoadData.trackFormat?.let { format ->
            if (format.bitrate != Format.NO_VALUE) {
                _metrics.value = _metrics.value.copy(currentBitrateKbps = (format.bitrate / BITS_TO_KBPS))
            }
        }
    }

    override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) {
        val current = _metrics.value
        _metrics.value = current.copy(droppedFrames = current.droppedFrames + droppedFrames)
    }
}
