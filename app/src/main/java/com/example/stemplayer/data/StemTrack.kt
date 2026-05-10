package com.example.stemplayer.data

import android.net.Uri

data class StemTrack(
    val id: String,
    val label: String,
    val uri: Uri,
    val muted: Boolean = false,
)
