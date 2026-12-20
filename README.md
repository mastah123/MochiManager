# MochiManager

A soft pastel file manager for Android, built with Kotlin and Jetpack Compose.

## Status

**0.8.0** opens files in other apps (tap, or More > Open with). 0.7.0 added the Recycle Bin: Delete moves items there for 30 days, and you can restore or delete them for good. 0.6.0 added the fixed Local and Cloud Drive tabs with looping swipe and the side
menu (layout only). 0.5.0 added drag and drop to move items. 0.4.0 added select mode with copy, cut,
paste, delete, rename, properties and share. Earlier: real category counts and category tabs (0.3.0). Storage numbers, folders and
the Music, Movies, APP and Images counts are real; the other badges and the
New Files timeline on Home are still sample data.
File actions, search, viewers and the tools are not built yet.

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
  MainActivity.kt        entry point, permission refresh
  data/                  storage volumes, file listing, file operations, Recycle Bin, settings, media categories, permission, sample data
  tabs/                  tab state and saving
  ui/MochiApp.kt         pager: Home page plus one page per tab
  ui/theme/Theme.kt      Mochi light and dark palettes
  ui/components/         tab top bar, folder and file icons
  ui/home/               Home screen
  ui/browser/            folder tab and category tab screens
  ui/ops/                selection and drag state, select bars, operation pop-ups
  ui/menu/               side menu
  ui/bin/                Recycle Bin tab
  ui/cloud/              Cloud Drive page
```

## License

MIT, see [LICENSE](LICENSE).
