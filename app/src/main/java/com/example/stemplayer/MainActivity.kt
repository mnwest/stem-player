package com.example.stemplayer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.stemplayer.data.Song
import com.example.stemplayer.data.SongRepository
import com.example.stemplayer.playback.StemPlaybackController
import com.example.stemplayer.ui.LibraryScreen
import com.example.stemplayer.ui.PlayerScreen
import com.example.stemplayer.ui.theme.StemPlayerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var playbackController: StemPlaybackController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playbackController = StemPlaybackController(applicationContext)

        setContent {
            val repository = remember { SongRepository(applicationContext) }
            val scope = rememberCoroutineScope()
            val playbackState by playbackController.state.collectAsState()
            var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
            var isLoading by remember { mutableStateOf(false) }
            var message by remember { mutableStateOf<String?>(null) }
            var showingPlayer by remember { mutableStateOf(false) }

            fun loadSongs(uri: Uri) {
                scope.launch {
                    isLoading = true
                    message = null
                    songs = repository.loadSongs(uri)
                    message = if (songs.isEmpty()) {
                        "metadata.json と音声ファイルが揃った曲フォルダが見つかりませんでした。"
                    } else {
                        null
                    }
                    isLoading = false
                }
            }

            val folderPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree(),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult

                runCatching {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }

                getPreferences(MODE_PRIVATE)
                    .edit()
                    .putString(PREF_LIBRARY_URI, uri.toString())
                    .apply()

                loadSongs(uri)
            }

            LaunchedEffect(Unit) {
                getPreferences(MODE_PRIVATE)
                    .getString(PREF_LIBRARY_URI, null)
                    ?.let(Uri::parse)
                    ?.let { loadSongs(it) }
            }

            DisposableEffect(Unit) {
                onDispose {
                    playbackController.pause()
                }
            }

            StemPlayerTheme {
                BackHandler(enabled = showingPlayer) {
                    showingPlayer = false
                }

                if (showingPlayer) {
                    PlayerScreen(
                        state = playbackState,
                        onBack = { showingPlayer = false },
                        onPlayPause = {
                            if (playbackState.isPlaying) {
                                playbackController.pause()
                            } else {
                                playbackController.play()
                            }
                        },
                        onStop = playbackController::stop,
                        onPrevious = playbackController::previous,
                        onNext = playbackController::next,
                        onSeek = playbackController::seekTo,
                        onModeChange = playbackController::setMode,
                        onToggleStemMute = playbackController::toggleStemMute,
                    )
                } else {
                    LibraryScreen(
                        songs = songs,
                        isLoading = isLoading,
                        message = message,
                        onPickFolder = { folderPicker.launch(null) },
                        onSongClick = { index ->
                            playbackController.setPlaylist(songs, index)
                            showingPlayer = true
                        },
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        playbackController.close()
        super.onDestroy()
    }

    private companion object {
        const val PREF_LIBRARY_URI = "library_uri"
    }
}
