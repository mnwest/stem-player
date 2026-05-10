package com.example.stemplayer.data

import androidx.documentfile.provider.DocumentFile
import org.json.JSONObject

class MetadataParser {
    fun parse(json: String, songFolder: DocumentFile): Song? {
        return runCatching {
            val root = JSONObject(json)
            val title = root.optString("title").takeIf { it.isNotBlank() } ?: songFolder.name ?: "Untitled"
            val artist = root.optString("artist").takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = root.optString("album").takeIf { it.isNotBlank() } ?: ""
            val durationMs = root.optLong("durationMs").takeIf { it > 0L }

            val fullmixFileName = root.optString("fullmix")
            if (fullmixFileName.isBlank()) return null

            val fullmix = songFolder.findFile(fullmixFileName)
                ?.takeIf { it.isFile && it.canRead() }
                ?: return null

            val tracksJson = root.optJSONArray("tracks") ?: return null
            val tracks = buildList {
                for (index in 0 until tracksJson.length()) {
                    val trackJson = tracksJson.optJSONObject(index) ?: continue
                    val id = trackJson.optString("id")
                    val label = trackJson.optString("label").takeIf { it.isNotBlank() } ?: id
                    val fileName = trackJson.optString("file")
                    if (id.isBlank() || fileName.isBlank()) continue

                    val stemFile = songFolder.findFile(fileName)
                        ?.takeIf { it.isFile && it.canRead() }
                        ?: continue

                    add(
                        StemTrack(
                            id = id,
                            label = label,
                            uri = stemFile.uri,
                        ),
                    )
                }
            }

            if (tracks.isEmpty()) return null

            Song(
                id = songFolder.uri.toString(),
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                folderUri = songFolder.uri,
                fullmixUri = fullmix.uri,
                tracks = tracks,
            )
        }.getOrNull()
    }
}
