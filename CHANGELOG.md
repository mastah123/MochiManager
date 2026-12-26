# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and
the project uses [Semantic Versioning](https://semver.org/).

## [0.47.0] - 2026-12-26
### Added
- Tools hub: one page that lists every tool in groups (Image, Document, File, Storage, Security, Codes and apps), styled like Network Tools, with a search box.
### Changed
- The side menu Tools group now has All Tools plus a few quick links.

## [0.46.0]
### Added
- Bookmarks: selection bar > More > Add to Bookmarks (files and folders). A Bookmarks card on Home opens them; X removes one.
- Open as ...: selection bar > More > Open as Text / Image / Audio / Video, whatever the file extension.
- Compare two folders: select two folders, More > Compare two folders opens Folder Compare with both filled in.
- Tools: Auto Organize. Pick a folder, choose By type / By month / Type, then month, preview what moves, run it, and Undo.
### Changed
- "Share" in the More menu is now "Share / Send to" (same share sheet for any app).

## [0.45.0]
### Added
- Archives: extract 7z, rar (not RAR5), tar, tar.gz, tgz and gz, as well as zip. Locked zips (AES) and locked 7z/rar ask for the password.
- Compress can set a password (AES-256 zip).
- App lock: a PIN (4 to 8 digits) with optional fingerprint. It locks when the app opens and after a minute away. Five wrong tries make the next ones wait. Side menu: "App lock (PIN)", Change PIN, Fingerprint unlock.
- Tools: Private Folder. Hide files from the gallery and other apps, behind the PIN. Restore, open or delete them later.
- Adds the zip4j, commons-compress, xz and junrar libraries (all work offline).
- Permission: USE_BIOMETRIC.

## [0.44.0]
### Added
- Tools: App Manager (installed and system apps, search, sort; open, app info, uninstall, back up APKs to Download/MochiManager/APK, several at once).
- Tools: Big and Old Files (find the biggest or oldest files by size, type and age, remove them).
- Tools: Duplicate Files (identical files of any type, matched by content, remove extra copies).
- Tools: Storage Map (coloured blocks by size; tap a folder to go inside).
- Removing files follows the Recycle Bin switch.
- Permissions: QUERY_ALL_PACKAGES and REQUEST_DELETE_PACKAGES (for the App Manager).
### Changed
- Filter chips scroll sideways when there are too many to fit.

## [0.43.1]
### Added
- Folders in the list show their total size next to the date. "Show folder size" switch in the side menu.
### Changed
- Picking pictures (Image converter, PDF Tools, Photo details, QR Read) and PDFs now uses the in-app chooser, like the folder chooser, with picture previews and only matching files shown.

## [0.43.0]
### Added
- Tools: QR Maker and Reader (text, link or Wi-Fi codes saved as pictures; read a code from a picture).
- Tools: Encrypted Vault (lock and unlock files with a password, AES-256, saved as .mochi).
- Tools: Text Tools (case, trim, sort, duplicates, Base64, URL encode, find and replace).
- Tools: Similar Photos (finds look-alike pictures in a folder and removes the extra copies, following the Recycle Bin switch).
- Adds the zxing-core library (QR codes only, no network).

## [0.42.3]
### Changed
- All the newer tool pages now look like the rest of the app: theme background, rounded cards with titles, tidy folder/file pickers, full-width action buttons and theme text colours.
- Restyled: Batch Rename, Checksum, Shredder, Folder Compare, PDF Tools, Image converter, Photo details, Network Tools (list, tool pages, output box, Subnet) and Sender.

## [0.42.2]
### Changed
- The image editor now looks like the gallery editor: full-screen dark page, crop frame with corner and edge handles and a grid, aspect bar (Custom, Original, 1:1, 4:3, 3:4, 16:9, 9:16), Rotate, Mirror, straighten dial with ruler, and Cancel / Reset / Done.
- Done saves a copy in Pictures/MochiManager/Edited. Straightening zooms in so the frame is always filled.

## [0.42.1]
### Changed
- The image tools moved into the image viewer, like a gallery: tap a picture for a top bar (Back, name) and a bottom bar with Share, Edit, Delete, Details and More.
- More: Rename, Convert / compress, Convert to PDF, Copy to folder, Move to folder, Remove location and camera info, Open with another app, Add to Photo Stitch.
- Removed the Image Converter, Image Editor and Photo Details rows from Tools. PDF Tools stays (it works on several pictures at once).
- Delete in the viewer follows the Recycle Bin switch.

## [0.42.0]
### Added
- Tools: Batch Rename (find/replace, name pattern with {n} {name} {date}, case, live preview, conflict check, Undo last).
- Tools: Checksum (MD5, SHA-1, SHA-256; check against a pasted checksum; compare two files).
- Tools: Shredder (overwrite then delete files or folders, 1/3/7 passes, confirmation).
- Tools: Folder Compare (compare two folders; copy A to B or B to A, optionally delete extras).
- A built-in folder/file chooser that returns real paths.

## [0.41.3]
### Fixed
- Build error: missing `sp` import in the Photo Stitch page.

## [0.41.2]
### Fixed
- Build error in Photo Details: the lens, serial number, owner and ISO tags are not in Android's built-in EXIF class. It now uses the AndroidX EXIF library (androidx.exifinterface 1.3.7).

## [0.41.1]
### Changed
- Stitch is now "Photo Stitch".
- The Vertical/Horizontal stitch bar sits above the navigation bar.
- Photo Stitch editor has no per-image buttons: tap a picture to crop it, tap again to finish. One floating bar (Back, Save) above the navigation bar.
### Fixed
- Text and icons on the Photo Stitch, Network Tools, Sender and image tool pages were black on dark themes; they now use the theme's text color.

## [0.41.0]
### Added
- Tools: Image Converter (JPG, PNG, WebP, quality and size, many files at once, shows size before and after).
- Tools: PDF Tools (pictures to a PDF in order, A4 or picture size; PDF to pictures, PNG or JPG).
- Tools: Image Editor (crop with corner handles and shapes, turn, flip; saves a copy).
- Tools: Photo Details (shows camera and location info; saves clean copies without it, lossless for JPG).
- Results go to Pictures/MochiManager/... or Documents/MochiManager; originals are never changed.

## [0.40.0]
### Added
- Stitch (side menu > Tools): its own page based on the Stitchpix app. Pick screenshots or photos (Screenshots / All photos tabs, sort, numbered selection), join them vertically or horizontally, crop each image with handles, and save as JPG (quality slider), PNG or PDF with size shown first.
- Saved to Pictures/Stitch (PDF to Documents/Stitch).

## [0.39.2]
### Fixed
- View on PC (and FTP, HTTP, WebDAV, Sender, LAN scan) could show the wrong address: mobile data also has a private 10.x address, and the first one found was used. The Wi-Fi/hotspot interface is now preferred.
### Added
- View on PC lists other addresses to try if the first one does not load.

## [0.39.1]
### Changed
- Cancel on the Paste bar now only hides the bar. Copied and cut items stay on the clipboard (swipe left to see them and paste) until you Clear them or close the app.
- Cancelling the Replace/Skip dialog no longer touches the clipboard (reverts the 0.39.0 change).

## [0.39.0]
### Added
- Sender (side menu > Network): Send files to a nearby phone, Receive, and Share link for any browser.
- Selection bar > More > Send to nearby phone.
- The receiver always gets an Accept / Decline prompt (shown even if another tab is open); files go to Download/MochiReceived.
### Fixed
- Cancelling the Replace/Skip dialog while pasting now also clears what was being pasted from the clipboard.

## [0.38.0]
### Added
- Network Tools: LAN scanner (devices on your Wi-Fi), Bonjour / UPnP finder, Wi-Fi scanner (signal, channel, security), Watcher (notifies when a host goes down or comes back).
- Permissions: Location (only so Android shows nearby Wi-Fi networks) and Wi-Fi multicast.

## [0.37.0]
### Added
- Network Tools (side menu > Network): a list of small tools that open in the same tab.
- Traceroute, Port scanner (common ports or a range), DNS lookup (name or IP), Website checker (status, time, headers, certificate).
- Subnet calculator, TCP / Telnet client, Wake-on-LAN with saved devices.
### Changed
- Cleartext http:// is allowed so the Website checker can open plain http sites.

## [0.36.1]
### Fixed
- Build error: the Share function had been cut out of MochiApp by mistake and is back.

## [0.36.0]
### Added
- Clipboard panel: swipe left from the right edge (or tap the count in the Paste bar). Each Copy or Cut is its own block with Clear and Paste, and Clear All / Paste All at the bottom.
- Paste bar now shows on every page (Paste and New are greyed on Home and category tabs). New makes a new folder in the open folder; Cancel clears the clipboard.
- Zip files open in a viewer: browse folders, tap a file to open it, Extract all.
- Note Editor setting: Wrap lines (on by default; off shows line numbers and scrolls sideways).
- Press Back again within two seconds to exit from Home.
### Changed
- Copied items stay on the clipboard after a paste so they can go to several folders. Cut items are removed once moved.
- Selected items stay when you swipe to another tab (they clear when you open another folder in the same tab).
- Analyzer keeps scanning while another tab is showing.
- Analyzer scan screen has no animation and results show straight away.
- Settings: removed the four switches that are also in the side menu.
### Removed
- "Show hidden files" from the 3-dot menu (it is in the side menu).
### Fixed
- Note Editor no longer scrolls sideways when you tap a note with Edit off.

## [0.35.0]
### Added
- WebDAV server: mount the phone as a network drive (PROPFIND, GET, PUT, DELETE, MKCOL, MOVE, COPY, LOCK).
- HTTP Server: a web page for any browser with upload, new folder, rename, copy, zip, unzip and delete buttons.
- FTP Client: connect to another FTP server, browse, download to Download, upload, new folder, rename, delete.
- Copy, Compress and Extract permissions for the HTTP and WebDAV servers.
- Network menu now lists FTP Server, WebDAV, HTTP Server, FTP Client and Network Info.

## [0.34.0]
### Added
- Network section in the side menu (expands like Tools and Favorite) with FTP Server and Network Info.
- FTP Server: port, shared folder, password login, permissions (Delete, Upload, Create folder, Rename, Edit file), keep the screen lit, keeps running with the app closed (notification with Stop).
- Network Info: connection type, Wi-Fi name, phone IP, gateway, DNS, link speed, signal, plus a Ping tool.
- New permissions: ACCESS_NETWORK_STATE and ACCESS_WIFI_STATE.

## [0.33.0]
### Added
- Custom themes: "New theme" on the Theme page, with an edit popup for name, Header, Background, Cards, Accent and Text colors (swatch grid or hex code) and a live preview.
- Edit button on every theme. Delete is inside the popup; built-in themes are hidden and "Restore built-in themes" brings them back.
### Changed
- Light/Dark and Color options moved from Settings into the Default Theme's edit popup.

## [0.32.1]
### Fixed
- Build error in the Logger: media column names are now written in full.

## [0.32.0]
### Added
- Theme page (side menu > Theme) with a small preview for each theme and a check on the one in use.
- Nine new themes from your palettes: Mist, Night Sky, Dusk, Earth, Plum, Olive, Sage, Pop and Mono. All are free.
- Default Theme keeps the Light/Dark and Color options in Settings.
- The text viewer follows the chosen theme.

## [0.31.0] - 2026-12-22

### Added
- Logger. Home tile (with a real count for today) and Tools > Logger open a tab with the last 30 days, grouped by day (Today, Yesterday, dates), newest first.
  - Actions: copy, move, delete, rename, create, zip, extract, Recycle Bin restore and empty, Cleaner, and deletes or renames done from the PC.
  - Received: Downloader downloads and View on PC uploads.
  - New: files that appeared on the phone from any app, read from the media database when the Logger opens.
  - Filter chips All, Actions, Received, New. Tap an entry to open its file or folder. Clear All empties the list (files are not touched).
  - Entries older than 30 days are removed automatically.

## [0.30.0] - 2026-12-22

### Removed
- Cloud Drive: the page, its tab pill, the Home tile and the stored "show Cloud" setting. Every cloud service needs an API key to log in, so it stays out.
- Swiping now loops through Home, your tabs and Local only.

## [0.29.0] - 2026-12-22

### Added
- View on PC. Home tile (behind the arrow) and Tools > View on PC open a tab with a Start button.
  - Start shows an address like http://192.168.1.5:8080 and a 4-digit PIN. Type the address in a computer's browser on the same Wi-Fi, then the PIN.
  - The page browses all storage, downloads files, uploads (drag and drop, multiple files, with progress), renames and deletes (delete is permanent and asks first), and plays music and videos and shows pictures in the browser.
  - Keeps running with the app closed, with a notification that has a Stop button.
  - Five wrong PINs lock that computer out for a minute. The PIN changes every time you start.

### Removed
- Encrypted and Network tiles on Home, and the Network row in the side menu.

### Fixed
- Text viewer no longer uses a Java 11 method that older Android versions don't have.

## [0.28.0] - 2026-12-22

### Added
- Downloader tile on Home (behind the arrow). Tap it, paste or type a web address (it fills in from the clipboard when you have copied a link), optionally name the file, and the phone downloads it into the Download folder with a progress notification.
- Internet permission (needed only for the Downloader).

## [0.27.0] - 2026-12-22

### Added
- Note Editor drafts survive closing the app. Unsaved text is kept on disk half a second after you stop typing and comes back (read-only until Edit) the next time the app opens. Saving the note clears the draft.
- Compressed tile on Home now works: lists every .zip, .rar, .7z and similar archive on the phone, newest first, with a real count. Long-press and drag work like the other category tabs.

## [0.26.0] - 2026-12-22

### Added
- Music keeps playing when you leave or close the app. A notification shows the song with previous, play/pause and next, and the lock screen shows the same controls.
- Music pauses when another app takes the sound (a call, a video) and resumes after short interruptions; it also pauses when headphones are unplugged.
- Swiping the notification away (while paused) stops the music; the X on the in-app strip stops it and removes the notification.
- Android 13 and newer ask once for permission to show the notification the first time you play a song.

## [0.25.0] - 2026-12-21

### Added
- Cleaner. Opens as its own tab from the Home Cleaner tile, the Analyzer's Junk Files card ("Clean Now") or Tools in the side menu.
  - Scans the storages for: temporary files (.tmp, .temp, .log, .cache, .dmp), thumbnail cache (.thumbnails, .thumbdata), empty files, empty folders and APK installers.
  - Each group shows size and count, can be ticked, and expands to list files. APK installers start unticked.
  - "Clean" shows the size to free and asks before deleting for good (not through the Recycle Bin), then scans again.
  - Skips Android/ and other hidden folders.

## [0.24.0] - 2026-12-21

### Added
- Settings page (own tab): Theme (Follow system, Light, Dark), pastel Color (Lavender, Pink, Mint, Peach), and switches for Recycle Bin, Show hidden files, Thumbnails and Show icon on folder.
- Theme row in the side menu opens the same page. The theme and color apply to the whole app, including the text viewer.
- Favorite: select folders, More > Add to Favorite. The side menu Favorite row lists them; tap opens the folder in a tab, X removes it.
- Side menu Tools row: File Analyzer, Note Editor, Recycle Bin. Network row shows "Coming soon".
- Working switches in the side menu: Show hidden files, Thumbnails (off = plain icons) and Show icon on folder (off = plain folders).

### Removed
- Swipe, Local and Library rows from the side menu.

## [0.23.1] - 2026-12-21

### Fixed
- Build error in `NewFiles.kt`: `MediaStore.Files.FileColumns` is an interface and can't be stored in a variable, so its column names are now written out in full.

## [0.23.0] - 2026-12-21

### Added
- Recycle Bin tile on Home shows how many items are in the bin (hidden when empty).
- Real New Files timeline on Home, replacing the sample cards.
  - Newest files from the media database, grouped by folder and by 30 minute gaps, up to 10 cards.
  - Card title like "4 images from Screenshots", time like "A moment ago", "12 min ago", "Today", "Yesterday".
  - Up to 4 real thumbnails (pictures, videos, app icons) per card.
  - Tapping a card opens that folder in a new tab.
  - Hidden folders and Android/ are skipped.

## [0.22.1] - 2026-12-21

### Added
- X button in the top right of the music player. It stops the music and hides the strip.

### Fixed
- Build error: `showHidden` was added to the wrong function (`BrowserScreen` now takes it and passes it on).

## [0.22.0] - 2026-12-21

### Changed
- Text files (txt, log, md, json, xml, csv, code and similar) now open in the Note Editor tab instead of the separate viewer.
  - They open read-only; tap Edit to change them. Save overwrites the same file.
  - If the editor holds unsaved changes, it asks before replacing them.
  - Files over 1 MB still open in the read-only text viewer.

## [0.21.0] - 2026-12-21

### Added
- Zip. Select items, More > Compress asks for a name and makes a .zip in the same folder (folders included).
- Unzip. Select one .zip, More > Extract unpacks it into a new folder next to it (named like the zip, "(2)" if taken). Names that try to escape the folder are skipped.
- Hidden files. The folder 3-dot menu has SHOW HIDDEN FILES / HIDE HIDDEN FILES. The choice is remembered.

## [0.20.0] - 2026-12-21

### Added
- Image viewer. Tapping a picture opens it full screen with the name on top.
  - Swipe left and right through the other pictures in the folder.
  - Pinch or double-tap to zoom, drag to move; tap to hide the name bar.
  - Photos are turned the right way up using their rotation tag.
- Text viewer. Tapping a text-like file (txt, log, md, json, xml, csv, code and similar) opens a read-only page with the name on top and selectable text. Files over 2 MB show the first 2 MB.

### Changed
- "Open with" still sends the file to another app.

## [0.19.0] - 2026-12-21

### Added
- Simple music player. Tapping a music file plays it; a strip at the bottom shows the disc, title, artist and previous / play / next.
  - Plays the other songs in the same folder in name order, then loops.
  - Plays while the app is open (no background service yet).
- Simple video player. Tapping a video opens a full-screen player with only the file name on top, centre play/pause, 10 second back and forward, time, seek bar and length. No web, cast or menu buttons.
- Music files now show the little record icon in lists and grids.

### Changed
- "Open with" still sends the file to another app.

## [0.18.1] - 2026-12-21

### Changed
- Text sizes brought down to the ES scale across the app.
  - Note Editor: 13sp text with 16sp lines, compact toolbar, narrower line-number gutter.
  - Note Editor symbols: one row by default, the arrow opens all four rows.
  - Space Analyzer, Windows and New dialog: smaller titles, sizes, notes and buttons.

## [0.18.0] - 2026-12-21

### Added
- Note Editor. The Note Editor tile on Home (behind the arrow) opens a "Note Editor" tab.
  - Toolbar: Edit, Undo, Redo, Save and a 3-dot menu (Select all, Clear).
  - The keyboard only comes up while Edit is on (green). Back turns Edit off first.
  - Monospace editor with line numbers and sideways scrolling.
  - A symbol panel while editing: { } < > , ; ' " ( ) / \ % [ ] | # = $ : & ? ! @ ^ + * - _ ` and \t \n.
  - Save asks for a name (".txt" added if left off). New notes go to Documents/Notes; a note you
    already saved is written next to its file, and its own name is allowed.
  - Typing in one burst is one undo step. The text stays while the app is open, even if the tab is closed.
- "Save as" and name prompts can now show a hint line.

## [0.17.0] - 2026-12-21

### Added
- Folder 3-dot menu (Local and opened folder tabs): NEW, REFRESH, VIEW, WINDOWS, FILE ANALYZER, HISTORY.
  Other tabs get REFRESH, WINDOWS, HISTORY; Home keeps its own.
- NEW: Folder or Text file, with a name prompt (text files get .txt if you leave the extension off).
- VIEW: nine layouts (Large, Medium, Small x Icon, List, Detail) and sort by Name, Type,
  Size or Modified, up or down. Folders always stay first. Detail layouts show size and date.
  The choice is remembered.

## [0.16.0] - 2026-12-20

### Added
- Space Analyzer, part 2.
  - Redundant Files card and Details: .tmp and .log files, empty files, empty folders and APK installers.
  - Duplicate Files card and Details: files with identical content (same size, then the first
    8 KB, then the whole file), grouped, with the space that deleting the extras would free.
    Files under 10 KB, hidden files and `Android/` are left out.
  - Select mode in the Details lists (long press marks) with Delete and Show in folder.
    Delete follows the Recycle Bin switch; deleted items disappear from every card.
  - The scan screen shows "Comparing files..." and two more checklist items.

## [0.15.0] - 2026-12-20

### Added
- Space Analyzer, part 1. Home's Analyze button opens an "Analyze" tab (pie icon, X).
  - Scan screen with the animated SD circle and a ticking checklist.
  - Results: storage ring with Picture, Audio, Video, APPs, Document and Others sizes;
    "Analyze All" dropdown (all storage, Internal, SD card).
  - Cards: App Associated Folder, Recently Created Files (last 7 days), All Files,
    Junk Files (layout only), Large Files (100 MB and up), Recycle Bin Files.
  - Details page for each card; tap a file to open it, a folder to open it in a new tab.
- Refresh in the Home menu also rescans the Analyze tab.

### Not yet (part 2)
- Redundant Files, Duplicate Files, select mode and Delete in Analyze, Show in folder.

## [0.14.0] - 2026-12-20

### Added
- Home's 3-dot menu: Refresh (reloads storage numbers and counts), Windows and History.
  Other pages' 3-dot buttons still do nothing.
- Windows: every open page as a card with X, a check on the current one, and New, Default
  and Clear All at the bottom. New opens internal storage in a new tab, Default closes the
  opened tabs and brings Local and Cloud Drive back, Clear All closes everything but Home.
- History: folders visited lately (kept between launches, up to 20); tap one to open it in a new tab,
  Clear empties the list.
- Dropping dragged items on empty space now asks to move them into the folder on screen
  ("Move N items to <folder>?"). Items already in that folder are left out.

### Changed
- Every folder in the path bar is tappable, including the ones above the tab's own folder.

## [0.13.0] - 2026-12-20

### Added
- Documents (PDF, Office, text files) is a real category with a count; the tile opens a Documents tab.
- Local and Cloud Drive tabs now have an X. It only hides them. Side menu > Local brings Local back,
  and the Cloud Drive tile on Home (behind the arrow) brings Cloud Drive back. The choice is remembered.

### Changed
- Swipe loop rebuilt: the pager now has a copy of the last tab in front of Home and a copy of Home
  after the last tab. Swiping right on Home slides onto the last tab, and swiping left on the last
  tab slides onto Home, then the pager silently jumps to the real page. Works with any number of tabs.

## [0.12.0] - 2026-12-20

### Added
- Home tiles behind the arrow: Note Editor, Cloud Drive, Network, Downloader, View on PC,
  Encrypted, Compressed and Sender (layout only, no Cast).
- Documents and Recycle Bin tiles on Home. The Recycle Bin tile opens the Recycle Bin tab.

### Changed
- Home shows two rows by default: Music, Movies, APP, Images, then Documents, Cleaner,
  Logger, Recycle Bin. The arrow shows the rest and starts closed.

### Fixed
- Swipe loop (Home to last tab, last tab to Home). The jump started while the finger was
  still down, and the drag cancelled it. It now starts when the swipe ends.

## [0.11.1] - 2026-12-20

### Changed
- Search runs main storage first (nearest folders first), then the SD card, and shows
  the first results before it moves on.
- Search skips hidden folders and `Android/`, and avoids extra work per file, so it is faster.
- Results are grouped under Folders, Images, Videos, Music, Apps, Archives, Documents
  and Other files, each with a count.

## [0.11.0] - 2026-12-20

### Added
- Search: the magnifier opens a search bar. It looks for file and folder names on every
  storage (nearest folders first, up to 1000 results, streamed as found).
  Tap a file to open it, tap a folder to open it in a new tab.
- APK files show their app's icon instead of the generic icon.

### Fixed
- Swiping right on Home now loops to the last tab, and swiping left on the last tab loops to Home.
  The loop now reacts to the swipe the pager can't use, instead of watching raw touches.

## [0.10.0] - 2026-12-20

### Added
- Select mode and drag and drop in the Music, Movies, APP and Images tabs
  (long press marks, long press a marked item to drag, delete, copy, cut, share and more work there too).

### Changed
- The app always opens on Home. Opened tabs are still restored, just not selected.
- While dragging marked items, the select bars hide and the tab bar comes back so you can drop on a tab.
- Category tabs refresh after file operations and hide files that no longer exist.

## [0.9.0] - 2026-12-20

### Added
- Image and video thumbnails in folders and category tabs (videos get a small play badge).
  Thumbnails are cached and load in the background; the pastel icon shows until ready.

### Changed
- Less clutter in the file grid: smaller names (12sp), more room between rows and around names.
- Tabs that are not active show only their icon; the active tab shows its name and X.

## [0.8.1] - 2026-12-20

### Fixed
- Build failed because the Recycle Bin setting's setter clashed with its function name.

## [0.8.0] - 2026-12-20

### Added
- Tapping a file opens it in the default app (folders and category tabs both).
- "Open with" in the More menu for a single marked file, always asking which app.
- APK files can be opened to install (adds the install-packages permission).

## [0.7.0] - 2026-12-20

### Added
- Recycle Bin. Delete now moves items to a hidden `.MochiTrash` folder on the same
  storage, kept for 30 days and purged when the app opens.
- Recycle Bin tab, opened from the side menu: original location and delete date under
  each name, select mode, Restore, Delete forever and Clear All (asks first).
- Restore puts items back in their original folder, recreating it if needed and adding
  "(1)" when the name is taken.
- The side menu's Recycle Bin switch is real: on moves Delete to the bin, off makes
  Delete permanent again. The setting is remembered.

### Changed
- The Delete pop-up says items go to the Recycle Bin, or that it can't be undone when
  the switch is off.

## [0.6.2] - 2026-12-20

### Fixed
- Build failed in the side menu because the status bar insets import was missing.

## [0.6.1] - 2026-12-20

### Changed
- Internal Storage and SD card cards on Home are bigger: larger ring and text,
  with the ring on top and the name and sizes below it.

## [0.6.0] - 2026-12-20

### Added
- Two fixed default tabs after the opened tabs: Local (internal storage, starts at
  the root and remembers its folder) and Cloud Drive. Home, Local and Cloud Drive
  cannot be closed.
- Swiping loops: swipe right on Home goes to Cloud Drive, swipe left on Cloud
  Drive goes to Home.
- Cloud Drive page in the Mochi look: illustration, message, Log in to Google Drive
  button and Log in with other cloud drive link (the buttons do nothing yet).
- Side menu from the hamburger or a swipe from the left edge, over a dimmed screen:
  Settings, Theme, Swipe, Favorite, Local, Library, Network, Tools, Recycle Bin,
  Show icon on folder and Root Explorer. Rows and switches are layout only.

### Changed
- The small cloud icon in the pill bar is replaced by the Cloud Drive pill.
- Back on the Local or Cloud Drive page returns to Home (Local goes up a folder first).
- The Internal Storage card on Home still opens a new tab, as before.

## [0.5.0] - 2026-12-20

### Added
- Drag and drop: long-press a marked item, then move your finger to drag all
  marked items. A floating copy with the item count follows the finger.
- Drop on a folder in the same tab, on a breadcrumb segment (to move up), or on a
  tab pill (into that tab's current folder). The target lights up under the finger.
- A "Move N items to "folder"?" pop-up with Yes and No; name clashes ask Replace,
  Skip or Keep both. Dropping on empty space cancels.
- The grid auto-scrolls when the finger holds near its top or bottom edge.
- Holding over a tab pill for about half a second switches to that tab.
- Swiping between tabs is off while dragging.

### Changed
- Long-press on an unmarked item still only marks it; dragging starts from a marked item.

## [0.4.0] - 2026-12-20

### Added
- Select mode: long-press marks an item, every item shows a round check, marked
  items get a green tick and a grey highlight; tapping toggles marks.
- Top bar in select mode: count (for example 2/19), Select All, Select Interval,
  Cancel. Back also leaves select mode.
- Bottom bar: Copy, Cut, Delete, Rename (one item) and More (Properties, Share).
- Paste bar in folder tabs after Copy or Cut, with Replace, Skip or Keep both
  when names clash.
- Delete with a confirmation (permanent until the recycle bin arrives).
- Share through the system chooser (files only).

### Notes
- Drag and drop is planned for 0.5.0.

## [0.3.0] - 2026-12-20

### Added
- Music, Movies, APP and Images on Home show real file counts.
- Tapping one opens a new tab listing those files, newest first, with the same
  tab, swipe and Back behavior as folder tabs.

### Changed
- The Cleaner, Cloud Drive and Logger badges are still sample data.

## [0.2.0] - 2026-12-19

### Added
- Fixed Home pill plus one tab pill per open folder; pills scroll when full and
  the active pill stays in view.
- Swipe left and right anywhere to switch tabs. New tabs always open right next
  to Home, so swiping right leads back to Home.
- X on a pill closes the tab. Back goes up one folder, and closes the tab at its
  top level.
- Opening the same folder twice makes a second tab.
- Tabs and their folders are restored when the app is reopened.
- Real folder browsing with folders first, name sorting, breadcrumb navigation
  and soft pastel file icons.
- Real storage numbers for internal storage and the SD card on Home.
- All files access permission screen (Android 11+), read access on Android 10.

### Changed
- The top bar is now shared by all pages and holds the pills.
- Home no longer has its own top bar.

## [0.1.0] - 2026-12-19

### Added
- Home wireframe: storage cards, Space Analyzer banner, category shortcuts
  with badges, collapsible second row, New Files timeline.
- Browser wireframe: top bar with location pill, breadcrumb with usage chip,
  four-column folder grid.
- Mochi pastel light and dark themes.
- GitHub Actions workflow that builds a signed release APK on `master`.
