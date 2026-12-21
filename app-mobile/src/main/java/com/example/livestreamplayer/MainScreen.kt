package com.example.livestreamplayer

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.example.livestreamplayer.sdk.PlayerManager
import com.example.livestreamplayer.sdk.PlayerUiState
import com.example.livestreamplayer.sdk.StreamItem
import com.example.livestreamplayer.sdk.StreamRepository
import com.example.livestreamplayer.sdk.StreamType

@Composable
fun MainScreen(
    playerManager: PlayerManager,
    modifier: Modifier = Modifier
) {
    val uiState by playerManager.uiState.collectAsState()
    var selectedStream by remember { mutableStateOf<StreamItem?>(StreamRepository.sampleStreams.first()) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    LaunchedEffect(selectedStream) {
        selectedStream?.let { stream ->
            val isHls = stream.type == StreamType.HLS_LIVE || stream.type == StreamType.HLS_VOD
            val isDash = stream.type == StreamType.DASH_LIVE || stream.type == StreamType.DASH_VOD
            playerManager.prepareAndPlay(stream.url, isHls = isHls, isDash = isDash)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        VideoPlayerSection(
            playerManager = playerManager,
            isLandscape = isLandscape,
            isLive = uiState.isLive
        )

        if (!isLandscape) {
            selectedStream?.let { stream ->
                PlayerControlsSection(
                    stream = stream,
                    uiState = uiState,
                    playerManager = playerManager
                )

                HorizontalDivider()

                StreamListSection(
                    streams = StreamRepository.sampleStreams,
                    onStreamSelected = { selectedStream = it }
                )
            }
        }
    }
}

@Composable
private fun VideoPlayerSection(
    playerManager: PlayerManager,
    isLandscape: Boolean,
    isLive: Boolean
) {
    val configuration = LocalConfiguration.current
    val height = if (isLandscape) configuration.screenHeightDp.dp else 240.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = playerManager.exoPlayer
                    useController = true
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isLive) {
            Badge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Text("LIVE")
            }
        }
    }
}

@Composable
private fun PlayerControlsSection(
    stream: StreamItem,
    uiState: PlayerUiState,
    playerManager: PlayerManager
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = stream.title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = stream.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.errorMessage != null) {
            Text(
                text = "Error: ${uiState.errorMessage}",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = {
                if (uiState.isPlaying) playerManager.pause() else playerManager.play()
            }) {
                Text(if (uiState.isPlaying) "Pause" else "Play")
            }

            if (uiState.isLive) {
                OutlinedButton(onClick = { playerManager.seekToLiveEdge() }) {
                    Text("Go Live")
                }
            }

            Text(text = if (uiState.isPlaying) "Playing" else "Paused")
        }
    }
}

@Composable
private fun StreamListSection(
    streams: List<StreamItem>,
    onStreamSelected: (StreamItem) -> Unit
) {
    Text(
        text = "Streams",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(streams) { stream ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStreamSelected(stream) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = stream.title, style = MaterialTheme.typography.bodyLarge)
                    Text(text = stream.description, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
