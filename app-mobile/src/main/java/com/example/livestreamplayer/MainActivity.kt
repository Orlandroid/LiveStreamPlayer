package com.example.livestreamplayer

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.example.livestreamplayer.sdk.PlayerManager
import com.example.livestreamplayer.sdk.StreamItem
import com.example.livestreamplayer.sdk.StreamRepository
import com.example.livestreamplayer.sdk.StreamType
import com.example.livestreamplayer.ui.theme.LiveStreamPlayerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var playerManager: PlayerManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LiveStreamPlayerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        playerManager = playerManager,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        playerManager.release()
    }
}

@Composable
fun MainScreen(playerManager: PlayerManager, modifier: Modifier = Modifier) {
    val context = LocalContext.current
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLandscape) LocalConfiguration.current.screenHeightDp.dp else 240.dp)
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

            if (uiState.isLive) {
                Badge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text("LIVE")
                }
            }
        }

        if (!isLandscape) {
            selectedStream?.let { stream ->
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = stream.title, style = MaterialTheme.typography.titleLarge)
                    Text(text = stream.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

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

                HorizontalDivider()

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
                    items(StreamRepository.sampleStreams) { stream ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedStream = stream }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(text = stream.title, style = MaterialTheme.typography.bodyLarge)
                                Text(text = stream.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
