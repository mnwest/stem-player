package com.example.stemplayer.playback

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.stemplayer.data.Song
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StemPlaybackController(
    private val context: Context,
) : Closeable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var fullmixPlayer: ExoPlayer? = null
    private val stemPlayers = mutableMapOf<String, ExoPlayer>()
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    private val primaryListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                publishPosition()
            }
            if (playbackState == Player.STATE_ENDED) {
                scope.launch { next() }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }
    }

    init {
        scope.launch {
            while (isActive) {
                publishPosition()
                delay(400)
            }
        }
    }

    fun setPlaylist(songs: List<Song>, startIndex: Int) {
        if (songs.isEmpty() || startIndex !in songs.indices) {
            stop()
            _state.update { it.copy(playlist = songs, currentIndex = -1, song = null) }
            return
        }

        prepareIndex(
            songs = songs,
            index = startIndex,
            mode = state.value.mode,
            startPositionMs = 0L,
            autoPlay = false,
        )
    }

    fun setMode(mode: PlaybackMode) {
        val current = state.value
        if (current.mode == mode) return
        val song = current.song ?: run {
            _state.update { it.copy(mode = mode) }
            return
        }

        prepareSong(
            song = song,
            index = current.currentIndex,
            playlist = current.playlist,
            mode = mode,
            startPositionMs = current.positionMs,
            muted = current.stemMuted,
            autoPlay = current.isPlaying,
        )
    }

    fun play() {
        runCatching {
            activePlayers().forEach { it.play() }
            _state.update { it.copy(isPlaying = true, errorMessage = null) }
        }.onFailure { error ->
            _state.update { it.copy(errorMessage = error.message ?: "Playback failed") }
        }
    }

    fun pause() {
        activePlayers().forEach { it.pause() }
        _state.update { it.copy(isPlaying = false) }
        publishPosition()
    }

    fun stop() {
        activePlayers().forEach {
            it.pause()
            it.seekTo(0L)
        }
        _state.update { it.copy(isPlaying = false, positionMs = 0L) }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        activePlayers().forEach { it.seekTo(clamped) }
        _state.update { it.copy(positionMs = clamped) }
    }

    fun next() {
        val current = state.value
        if (current.playlist.isEmpty()) return
        val nextIndex = (current.currentIndex + 1).floorMod(current.playlist.size)
        prepareIndex(
            songs = current.playlist,
            index = nextIndex,
            mode = current.mode,
            startPositionMs = 0L,
            autoPlay = current.isPlaying,
        )
    }

    fun previous() {
        val current = state.value
        if (current.playlist.isEmpty()) return
        val previousIndex = (current.currentIndex - 1).floorMod(current.playlist.size)
        prepareIndex(
            songs = current.playlist,
            index = previousIndex,
            mode = current.mode,
            startPositionMs = 0L,
            autoPlay = current.isPlaying,
        )
    }

    fun toggleStemMute(trackId: String) {
        val currentMuted = state.value.stemMuted[trackId] ?: false
        setStemMuted(trackId, !currentMuted)
    }

    fun setStemMuted(trackId: String, muted: Boolean) {
        stemPlayers[trackId]?.volume = if (muted) 0f else 1f
        _state.update { current ->
            current.copy(stemMuted = current.stemMuted + (trackId to muted))
        }
    }

    private fun prepareIndex(
        songs: List<Song>,
        index: Int,
        mode: PlaybackMode,
        startPositionMs: Long,
        autoPlay: Boolean,
    ) {
        val song = songs.getOrNull(index) ?: return
        val muted = song.tracks.associate { track ->
            track.id to (state.value.stemMuted[track.id] ?: track.muted)
        }
        prepareSong(song, index, songs, mode, startPositionMs, muted, autoPlay)
    }

    private fun prepareSong(
        song: Song,
        index: Int,
        playlist: List<Song>,
        mode: PlaybackMode,
        startPositionMs: Long,
        muted: Map<String, Boolean>,
        autoPlay: Boolean,
    ) {
        runCatching {
            releasePlayers()
            if (mode == PlaybackMode.Fullmix) {
                fullmixPlayer = buildPlayer(song.fullmixUri.toString(), attachPrimaryListener = true)
            } else {
                song.tracks.forEachIndexed { trackIndex, track ->
                    stemPlayers[track.id] = buildPlayer(
                        uri = track.uri.toString(),
                        attachPrimaryListener = trackIndex == 0,
                    ).also { player ->
                        player.volume = if (muted[track.id] == true) 0f else 1f
                    }
                }
            }

            _state.value = PlaybackState(
                playlist = playlist,
                currentIndex = index,
                song = song,
                mode = mode,
                isPlaying = false,
                positionMs = startPositionMs,
                durationMs = song.durationMs ?: 0L,
                stemMuted = muted,
            )

            activePlayers().forEach { it.seekTo(startPositionMs) }
            publishPosition()
            if (autoPlay) play()
        }.onFailure { error ->
            releasePlayers()
            _state.update {
                it.copy(
                    song = song,
                    currentIndex = index,
                    playlist = playlist,
                    isPlaying = false,
                    errorMessage = error.message ?: "Could not prepare this song",
                )
            }
        }
    }

    private fun buildPlayer(uri: String, attachPrimaryListener: Boolean): ExoPlayer {
        return ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(audioAttributes, true)
            setMediaItem(MediaItem.fromUri(uri))
            if (attachPrimaryListener) {
                addListener(primaryListener)
            }
            prepare()
        }
    }

    private fun publishPosition() {
        val primary = primaryPlayer()
        val songDuration = state.value.song?.durationMs ?: 0L
        val duration = primary?.duration
            ?.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: songDuration

        _state.update {
            it.copy(
                positionMs = primary?.currentPosition?.coerceAtLeast(0L) ?: it.positionMs,
                durationMs = duration,
            )
        }
    }

    private fun activePlayers(): List<ExoPlayer> {
        return fullmixPlayer?.let { listOf(it) } ?: stemPlayers.values.toList()
    }

    private fun primaryPlayer(): ExoPlayer? {
        return fullmixPlayer ?: stemPlayers.values.firstOrNull()
    }

    private fun releasePlayers() {
        fullmixPlayer?.removeListener(primaryListener)
        fullmixPlayer?.release()
        fullmixPlayer = null

        stemPlayers.values.forEach {
            it.removeListener(primaryListener)
            it.release()
        }
        stemPlayers.clear()
    }

    override fun close() {
        releasePlayers()
        scope.cancel()
    }

    private fun Int.floorMod(modulus: Int): Int {
        return ((this % modulus) + modulus) % modulus
    }
}
