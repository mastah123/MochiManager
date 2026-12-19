# MochiManager

A soft pastel file manager for Android, built with Kotlin and Jetpack Compose.

## Status

**0.1.0 is a wireframe.** The Home and folder-browser layouts are in place with
sample data. Nothing reads real files yet.

## Planned

- Home: storage cards, category shortcuts, New Files timeline, Space Analyzer
- Tools: Cleaner, Cloud Drive, Logger
- File actions: copy, move, delete, rename, share, zip and unzip
- Multi-select, recycle bin, properties, hidden files toggle
- Grid and list views, sorting, search
- Built-in viewers: images, text, music, video
- Mochi pastel theme with dark mode

## Requirements

- Android 10 (API 29) or newer
- Personal use: file access will use the "All files access" permission

## Build

Pushing to `master` runs the GitHub Actions workflow in
`.github/workflows/build.yml` and uploads a signed release APK as the
`MochiManager-apk` artifact.

The workflow needs four repository secrets: `KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. Never commit the keystore.

To build locally, open the project in Android Studio.

## Project structure

```
app/src/main/java/com/mochi/manager/
  MainActivity.kt        entry point and simple screen switch
  data/SampleData.kt     sample data for the wireframe
  ui/theme/Theme.kt      Mochi light and dark palettes
  ui/components/         top bar, folder icon
  ui/home/               Home screen
  ui/browser/            folder browser screen
```

## License

MIT, see [LICENSE](LICENSE).
