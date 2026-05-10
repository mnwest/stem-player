# Stem Player

Android MVP for playing locally prepared music stems. Each song is one folder under a Storage Access Framework-selected parent folder. Folders without a valid `metadata.json`, `fullmix`, or readable stem files are skipped.

## Project structure

```text
app/src/main/java/com/example/stemplayer/
  MainActivity.kt
  data/
    Song.kt
    StemTrack.kt
    MetadataParser.kt
    SongRepository.kt
  playback/
    PlaybackState.kt
    StemPlaybackController.kt
  ui/
    LibraryScreen.kt
    PlayerScreen.kt
    theme/Theme.kt
docs/sample-library/
  Song A/metadata.json
```

## Supported MVP features

- Pick a parent music folder with Storage Access Framework.
- Persist read access to the chosen tree URI.
- Scan direct subfolders and treat folders with `metadata.json` as songs.
- Play `fullmix.m4a` in fullmix mode.
- Play multiple stem files with one ExoPlayer instance per stem.
- Toggle stem mute by setting volume to `0f` or `1f`.
- Play/pause, stop through pause/seek-to-zero, seek, previous, and next.
- Playback can continue while the app is backgrounded as long as the process stays alive.

## Test folder example

```text
/Music/Stems/
  Song A/
    metadata.json
    fullmix.m4a
    vocal.m4a
    drums.m4a
    bass.m4a
    other.m4a
```

`metadata.json`:

```json
{
  "title": "Song A",
  "artist": "Artist Name",
  "album": "Album Name",
  "durationMs": 210000,
  "tracks": [
    { "id": "vocal", "label": "Vocal", "file": "vocal.m4a" },
    { "id": "drums", "label": "Drums", "file": "drums.m4a" },
    { "id": "bass", "label": "Bass", "file": "bass.m4a" },
    { "id": "other", "label": "Other", "file": "other.m4a" }
  ],
  "fullmix": "fullmix.m4a"
}
```

## Current limitations and next improvements

- Stem sync is best-effort. The controller starts, pauses, and seeks all ExoPlayer instances together, but it is not sample-accurate.
- Background playback has no MediaSessionService or notification yet. Add a Media3 session service for robust long-running playback and lock-screen controls.
- Missing fullmix files skip the song. A later version could allow stem-only songs.
- Metadata parsing uses Android `org.json` for a small MVP surface. Kotlin serialization would be nicer if the schema grows.
- There is no waveform, editing, effects, pitch, tempo, or recording support by design.
