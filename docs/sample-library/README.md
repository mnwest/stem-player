# Test library layout

Place real audio files next to each `metadata.json`. The app intentionally skips a song folder when any declared `fullmix` file is missing or when no valid stem files are found.

```text
/Music/Stems/
  Song A/
    metadata.json
    fullmix.m4a
    vocal.m4a
    drums.m4a
    bass.m4a
    other.m4a

  Song B/
    metadata.json
    fullmix.m4a
    vocal.m4a
    drums.m4a
    bass.m4a
    other.m4a
```

For quick testing, copy `docs/sample-library/Song A/metadata.json` into a real device folder and add matching `.m4a` files.
