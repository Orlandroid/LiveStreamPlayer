package com.example.livestreamplayer

import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.media3.common.util.UnstableApi
import com.example.livestreamplayer.sdk.LiveLatencyProfile
import com.example.livestreamplayer.sdk.PlayerManager
import com.example.livestreamplayer.sdk.StreamItem
import com.example.livestreamplayer.sdk.StreamRepository
import com.example.livestreamplayer.sdk.StreamType
import com.example.livestreamplayer.sdk.VideoQuality
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@OptIn(UnstableApi::class)
@HiltViewModel
class MainViewModel
@Inject constructor(
    val playerManager: PlayerManager
) : ViewModel() {

    var selectedStream by mutableStateOf<StreamItem?>(StreamRepository.sampleStreams.first())
        private set

    val uiState = playerManager.uiState
    val qoeMetrics = playerManager.qoeMetrics

    var showQoePanel by mutableStateOf(false)
        private set

    init {
        selectedStream?.let { stream ->
            playStream(stream)
        }
    }

    fun selectStream(stream: StreamItem) {
        selectedStream = stream
        playStream(stream)
    }

    private fun playStream(stream: StreamItem) {
        val isHls = stream.type == StreamType.HLS_LIVE || stream.type == StreamType.HLS_VOD
        val isDash = stream.type == StreamType.DASH_LIVE || stream.type == StreamType.DASH_VOD
        playerManager.prepareAndPlay(stream.url, isHls = isHls, isDash = isDash, adTagUri = stream.adTagUri)
    }

    fun togglePlayPause() {
        if (uiState.value.isPlaying) {
            playerManager.pause()
        } else {
            playerManager.play()
        }
    }

    fun pause() {
        playerManager.pause()
    }

    fun seekToLiveEdge() {
        playerManager.seekToLiveEdge()
    }

    fun setQuality(quality: VideoQuality) {
        playerManager.setQuality(quality)
    }

    fun setLiveLatencyProfile(profile: LiveLatencyProfile) {
        playerManager.setLiveLatencyProfile(profile)
    }

    fun retry() {
        playerManager.retry()
    }

    fun toggleQoePanel() {
        showQoePanel = !showQoePanel
    }

    override fun onCleared() {
        super.onCleared()
        playerManager.release()
    }
}
