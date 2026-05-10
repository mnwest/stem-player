package com.example.stemplayer.playback

import com.example.stemplayer.data.Song

enum class PlaybackMode {
    Fullmix,
    Stems,
}

data class PlaybackState(
    val playlist: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val song: Song? = null,
    val mode: PlaybackMode = PlaybackMode.Fullmix,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val stemMuted: Map<String, Boolean> = emptyMap(),
    val errorMessage: String? = null,
)
