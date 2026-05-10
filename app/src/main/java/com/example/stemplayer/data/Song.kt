package com.example.stemplayer.data

import android.net.Uri

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long?,
    val folderUri: Uri,
    val fullmixUri: Uri,
    val tracks: List<StemTrack>,
)
