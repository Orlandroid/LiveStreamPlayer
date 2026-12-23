package com.example.livestreamplayer.sdk

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

enum class VideoQuality(val label: String, val height: Int?) {
    AUTO("Auto", null),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480)
}

enum class LiveLatencyProfile(val label: String, val targetOffsetMs: Long) {
    LOW("Low (1s)", 1000L),
    NORMAL("Normal (3s)", 3000L),
    STABLE("Stable (6s)", 6000L)
}

data class PlayerUiState(
    val isPlaying: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val bufferedPosition: Long = 0L,
    val isLive: Boolean = false,
    val errorMessage: String? = null,
    val currentQuality: VideoQuality = VideoQuality.AUTO,
    val availableQualities: List<VideoQuality> = VideoQuality.entries,
    val liveLatencyProfile: LiveLatencyProfile = LiveLatencyProfile.NORMAL,
    val availableLatencyProfiles: List<LiveLatencyProfile> = LiveLatencyProfile.entries
)

@UnstableApi
@Singleton
class PlayerManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val trackSelector = DefaultTrackSelector(context)
    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            15_000,
            50_000,
            1_500,
            3_000
        )
        .build()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .build()

    val qoeTracker = QoeTracker()
    val qoeMetrics = qoeTracker.metrics

    private var currentLatencyProfile = LiveLatencyProfile.NORMAL

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())
    private var progressJob: Job? = null

    init {
        exoPlayer.addAnalyticsListener(qoeTracker)
        exoPlayer.addListener(createPlayerListener())
        startProgressTracking()
    }

    private fun createPlayerListener(): Player.Listener {
        return object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _uiState.value = _uiState.value.copy(playbackState = playbackState)
                if (playbackState == Player.STATE_READY) {
                    _uiState.value = _uiState.value.copy(
                        duration = exoPlayer.duration.coerceAtLeast(0L),
                        isLive = exoPlayer.isCurrentWindowDynamic
                    )
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "Unknown playback error"
                )
            }
        }
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = coroutineScope.launch {
            while (isActive) {
                if (exoPlayer.isPlaying) {
                    _uiState.value = _uiState.value.copy(
                        currentPosition = exoPlayer.currentPosition,
                        bufferedPosition = exoPlayer.bufferedPosition,
                        duration = exoPlayer.duration.coerceAtLeast(0L),
                        isLive = exoPlayer.isCurrentWindowDynamic
                    )
                }
                delay(500L.milliseconds)
            }
        }
    }

    fun prepareAndPlay(
        url: String,
        isHls: Boolean = true,
        isDash: Boolean = false
    ) {
        qoeTracker.resetSession()
        val mimeType = when {
            isHls -> MimeTypes.APPLICATION_M3U8
            isDash -> MimeTypes.APPLICATION_MPD
            else -> null
        }

        val mediaItemBuilder = MediaItem.Builder().setUri(url)
        if (mimeType != null) {
            mediaItemBuilder.setMimeType(mimeType)
        }

        val liveConfig = MediaItem.LiveConfiguration.Builder()
            .setTargetOffsetMs(currentLatencyProfile.targetOffsetMs)
            .build()
        mediaItemBuilder.setLiveConfiguration(liveConfig)

        val mediaItem = mediaItemBuilder.build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun setQuality(quality: VideoQuality) {
        val builder = trackSelector.buildUponParameters()
        if (quality.height == null) {
            builder.clearVideoSizeConstraints()
        } else {
            builder.setMaxVideoSize(Integer.MAX_VALUE, quality.height)
            builder.setMinVideoSize(0, quality.height)
        }
        trackSelector.setParameters(builder)
        _uiState.value = _uiState.value.copy(currentQuality = quality)
    }

    fun setLiveLatencyProfile(profile: LiveLatencyProfile) {
        currentLatencyProfile = profile
        _uiState.value = _uiState.value.copy(liveLatencyProfile = profile)
        exoPlayer.currentMediaItem?.let { mediaItem ->
            val liveConfig = MediaItem.LiveConfiguration.Builder()
                .setTargetOffsetMs(profile.targetOffsetMs)
                .build()
            val updatedItem = mediaItem.buildUpon().setLiveConfiguration(liveConfig).build()
            exoPlayer.setMediaItem(updatedItem)
            exoPlayer.prepare()
        }
    }

    fun retry() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
        exoPlayer.prepare()
        exoPlayer.play()
    }

    fun play() {
        exoPlayer.play()
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
    }

    fun seekToLiveEdge() {
        if (exoPlayer.isCurrentWindowDynamic) {
            exoPlayer.seekToDefaultPosition()
        }
    }

    fun release() {
        progressJob?.cancel()
        exoPlayer.release()
    }
}
