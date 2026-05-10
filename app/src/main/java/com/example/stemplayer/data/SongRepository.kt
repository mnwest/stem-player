package com.example.stemplayer.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SongRepository(
    private val context: Context,
    private val parser: MetadataParser = MetadataParser(),
) {
    suspend fun loadSongs(parentTreeUri: Uri): List<Song> = withContext(Dispatchers.IO) {
        val parent = DocumentFile.fromTreeUri(context, parentTreeUri) ?: return@withContext emptyList()
        if (!parent.isDirectory || !parent.canRead()) return@withContext emptyList()

        parent.listFiles()
            .asSequence()
            .filter { it.isDirectory }
            .mapNotNull { folder -> loadSong(folder) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            .toList()
    }

    private fun loadSong(folder: DocumentFile): Song? {
        val metadata = folder.findFile("metadata.json")
            ?.takeIf { it.isFile && it.canRead() }
            ?: return null

        return runCatching {
            val json = context.contentResolver.openInputStream(metadata.uri)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: return null

            parser.parse(json, folder)
        }.getOrNull()
    }
}
