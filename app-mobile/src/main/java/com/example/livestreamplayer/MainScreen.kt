package com.example.livestreamplayer

import android.content.res.Configuration
import androidx.annotation.OptIn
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.example.livestreamplayer.sdk.PlayerManager
import com.example.livestreamplayer.sdk.PlayerUiState
import com.example.livestreamplayer.sdk.StreamItem
import com.example.livestreamplayer.sdk.StreamRepository
import com.example.livestreamplayer.sdk.VideoQuality
import com.example.livestreamplayer.ui.theme.LiveStreamPlayerTheme

@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedStream = viewModel.selectedStream
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        VideoPlayerSection(
            playerManager = viewModel.playerManager,
            isLandscape = isLandscape,
            isLive = uiState.isLive
        )

        if (!isLandscape) {
            selectedStream?.let { stream ->
                PlayerControlsSection(
                    stream = stream,
                    uiState = uiState,
                    onPlayPauseClick = { viewModel.togglePlayPause() },
                    onGoLiveClick = { viewModel.seekToLiveEdge() },
                    onRetryClick = { viewModel.retry() },
                    onQualitySelected = { viewModel.setQuality(it) }
                )

                HorizontalDivider()

                StreamListSection(
                    streams = StreamRepository.sampleStreams,
                    onStreamSelected = { viewModel.selectStream(it) }
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerSection(
    playerManager: PlayerManager,
    isLandscape: Boolean,
    isLive: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.height(256.dp))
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
    onPlayPauseClick: () -> Unit,
    onGoLiveClick: () -> Unit,
    onRetryClick: () -> Unit,
    onQualitySelected: (VideoQuality) -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Error: ${uiState.errorMessage}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onRetryClick) {
                    Text("Retry")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Quality:", style = MaterialTheme.typography.bodyMedium)
            uiState.availableQualities.forEach { quality ->
                FilterChip(
                    selected = uiState.currentQuality == quality,
                    onClick = { onQualitySelected(quality) },
                    label = { Text(quality.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = onPlayPauseClick) {
                Text(if (uiState.isPlaying) "Pause" else "Play")
            }

            if (uiState.isLive) {
                OutlinedButton(onClick = onGoLiveClick) {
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

@Preview(name = "Player Controls Preview", showBackground = true)
@Composable
fun PlayerControlsSectionPreview() {
    LiveStreamPlayerTheme {
        PlayerControlsSection(
            stream = StreamRepository.sampleStreams.first(),
            uiState = PlayerUiState(isPlaying = false, isLive = true),
            onPlayPauseClick = {},
            onGoLiveClick = {},
            onRetryClick = {},
            onQualitySelected = {}
        )
    }
}

@Preview(name = "Stream List Preview", showBackground = true)
@Composable
fun StreamListSectionPreview() {
    LiveStreamPlayerTheme {
        StreamListSection(
            streams = StreamRepository.sampleStreams,
            onStreamSelected = {}
        )
    }
}
