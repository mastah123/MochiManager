# Manual testing checklist

## 0.6.1 bigger storage cards

- [ ] Both cards are clearly bigger, with the ring and percent on top and the name and sizes below
- [ ] "Internal Storage" and the sizes fit without cutting off, in both light and dark
- [ ] Tapping a card still opens a new tab; with no SD card the single card sits on the left

## 0.6.0 default tabs and side menu

Tabs and loop
- [ ] The pill bar ends with Local and Cloud Drive pills, both without an X
- [ ] Opened tabs still appear right of Home, before Local and Cloud Drive
- [ ] Swiping left from Home goes through your tabs, then Local, then Cloud Drive
- [ ] Swipe right on Home loops to Cloud Drive; swipe left on Cloud Drive loops to Home
- [ ] Swiping right from a new tab still goes to Home
- [ ] Local opens at the internal storage root, remembers its folder after reopening, and supports select, copy, paste and drag
- [ ] Back inside Local goes up a folder; at its root it returns to Home
- [ ] Back on Cloud Drive returns to Home
- [ ] Hovering a dragged item over the Local pill switches to it and dropping on it moves into its folder

Cloud Drive page
- [ ] Shows the illustration, the two lines of text, the gradient button and the link
- [ ] Both buttons do nothing; light and dark look right

Side menu
- [ ] Hamburger opens the menu over a dimmed screen
- [ ] Swiping right from the very left edge (under the top bar) opens it
- [ ] Tapping the dimmed area, swiping the menu left, or Back closes it
- [ ] Rows: Settings, Theme, Swipe, Favorite, Local, Library, Network, Tools, Recycle Bin, Show icon on folder, Root Explorer
- [ ] The three switches flip but change nothing; the other rows do nothing
- [ ] The menu scrolls when the screen is short

## 0.5.0 drag and drop

Use a scratch folder with throwaway files.

- [ ] Long-press an unmarked item: it only gets marked, nothing drags
- [ ] Long-press a marked item and move: a floating copy follows the finger (with a count when several are marked)
- [ ] Dragging over a folder in the grid highlights it; other items do not highlight
- [ ] Dragging over the folder the items already live in, or over a marked folder, shows no highlight
- [ ] Release on a folder: pop-up reads Move 2 items to "name"? with Yes and No
- [ ] Yes moves the items and reloads the list; No leaves everything where it was
- [ ] A clashing name shows Replace, Skip, Keep both after Yes
- [ ] Release on empty space cancels without a pop-up
- [ ] Dragging onto a breadcrumb segment (not the last one) highlights it and moves the items up
- [ ] With two tabs open, drop on the other tab's pill: pop-up names that tab's folder
- [ ] Hold over another pill for about half a second: that tab opens and the drag continues
- [ ] Holding near the top or bottom edge scrolls the grid while dragging
- [ ] Swiping between tabs does nothing while dragging, and works again after
- [ ] Dropping on the Home pill or a Music/Movies tab never moves anything

## 0.4.0 select mode and file operations

Use a scratch folder with throwaway files for these tests, delete is permanent.

Select mode
- [ ] Long-press a folder: round checks appear on every item, that one turns green with a grey highlight
- [ ] Tapping another item toggles its mark; tapping a folder does not open it while marking
- [ ] Top bar shows 2/19 style count, Select All, Select Interval, Cancel
- [ ] Select All marks everything; Select Interval marks everything between the first and last marked
- [ ] Cancel and the Back button leave select mode without leaving the folder
- [ ] Changing folder, swiping to another tab or going Home clears the marks

Copy, cut, paste
- [ ] Copy, then open another folder and tap "Paste here": items appear there and the originals stay
- [ ] Cut then paste: items move; pasting into the same folder does nothing
- [ ] Pasting a name that exists shows Replace, Skip, Keep both and each does what it says
- [ ] Keep both names files "name (1).ext" and folders "name (1)"
- [ ] Pasting a folder into itself is refused (counts as failed)
- [ ] The paste bar only shows in folder tabs, and Cancel clears it

Delete, rename, more
- [ ] Delete asks "Delete N items?" and removes them after Delete
- [ ] Rename is greyed out unless one item is marked; empty, "/" and existing names show an error
- [ ] More > Properties shows name or count, size and modified date
- [ ] More > Share opens the system chooser for files; folders show "Folders can't be shared"
- [ ] The list reloads after every operation without jumping to the top

## 0.3.0 categories

- [ ] Music, Movies, APP and Images badges show real counts (no badge when zero)
- [ ] Cross-check one count against another app (for example the Images count against Gallery)
- [ ] Tapping a category opens a tab right of Home named after it
- [ ] The tab lists files newest first with a "Music · N files" header
- [ ] Back or the X closes the category tab; swiping and restoring after reopening work
- [ ] Without file access the category tab shows the "Allow access" card
- [ ] Tapping a file does nothing yet (opening files comes later)

## 0.2.0 tabs and folders

Permission
- [ ] First tap on a storage card opens a tab with "Allow access"
- [ ] Allow access opens Settings; after allowing and returning, folders show
- [ ] On Android 10 a normal permission dialog appears instead

Home
- [ ] Storage cards show real used and total sizes
- [ ] Tapping a card opens a new tab right of Home and slides to it
- [ ] Category tiles, arrow and eye icon still work (counts and New Files are sample data)

Tabs
- [ ] The Home pill has no X and cannot be closed
- [ ] Opening a folder from Home adds a pill directly right of Home
- [ ] Opening a second tab puts it right of Home, pushing the first to the right
- [ ] Opening the same storage twice makes two tabs
- [ ] Swiping right from a tab moves toward Home; swiping left goes to the next tab
- [ ] Swiping works anywhere on the screen, including over the folder grid
- [ ] Tapping a pill jumps to that tab
- [ ] With many tabs the pill bar scrolls and the selected pill stays visible
- [ ] X on a pill closes it; closing the selected tab lands on Home

Browsing
- [ ] Tapping a folder opens it in the same tab and the pill takes the folder name
- [ ] Breadcrumb segments inside the tab root jump back up when tapped
- [ ] Segments above the tab root look dimmer and do nothing
- [ ] Back goes up one folder; at the tab's top level it closes the tab
- [ ] Back on Home leaves the app
- [ ] Empty folders show "This folder is empty"
- [ ] Folders sort before files, both by name, dot files hidden

Saving
- [ ] Close and reopen the app: tabs, folders and the selected tab come back

Theme
- [ ] Light and dark both look right; rotating keeps the current state

Recycle Bin (0.7.0)
- [ ] Side menu > Recycle Bin row opens a Recycle Bin tab right of Home; tapping again jumps to it
- [ ] Empty bin shows the folder placeholder and "Recycle Bin is empty"; Clear All is greyed out
- [ ] Delete in a folder (switch on): pop-up says items go to the Recycle Bin; they appear in the bin
- [ ] Each bin row shows the original folder and the delete date
- [ ] Long press marks rows; tap toggles; Select All and Select Interval work
- [ ] Restore returns items to the original folder; if the folder is gone it is recreated
- [ ] Restore when the name is taken keeps both, the restored one gets "(1)"
- [ ] Delete forever asks first, then removes the marked items for good
- [ ] Clear All asks first, then empties the bin
- [ ] Switch off: Delete says "This can't be undone" and really deletes; switch back on and it uses the bin again
- [ ] The switch setting survives closing the app
- [ ] Items on the SD card go to the bin on the SD card (storage numbers do not shrink for internal)
- [ ] Items older than 30 days are gone after reopening the app (set the clock forward to check)
- [ ] The bin tab survives closing and reopening the app; X closes it

Opening files (0.8.0)
- [ ] Tapping a photo, video, music file, PDF or text file opens it in an app
- [ ] Tapping a file in Music, Movies, APP and Images tabs opens it
- [ ] Tapping while items are marked toggles the mark and does not open
- [ ] Mark one file > More > Open with shows the app chooser
- [ ] Open with is greyed out for a folder or for several items
- [ ] A file nothing can open shows "No app can open this file"
- [ ] Tapping an APK opens the installer (Android asks to allow installs the first time)

Thumbnails and tidier layout (0.9.0)
- [ ] Photos in a folder show a small picture instead of the pastel icon
- [ ] Videos show a frame with a small play badge
- [ ] Scrolling a big photo folder stays smooth; thumbnails fill in as they load
- [ ] Music, text, APK and archive files still show their pastel icons
- [ ] Names are smaller with clear space between rows; long names cut off after two lines
- [ ] Only the active tab shows its name and X; the others are icon only
- [ ] Tapping an icon-only tab switches to it; dragging items onto an icon-only tab still works
- [ ] Select mode check circles still sit on thumbnails

Start page, category select, drag bars (0.10.0)
- [ ] Close the app on any tab and reopen: it opens on Home, with the earlier tabs still there
- [ ] Long press a file in Music, Movies, APP and Images marks it; check circles appear
- [ ] Copy, Cut, Delete, Rename, Open with, Share and Properties work from a category tab
- [ ] Deleting from a category tab removes the item from the list right away
- [ ] Long press a marked item in a category tab and drag it onto a folder tab pill: Move pop-up appears
- [ ] While dragging, the select top bar turns back into the tab bar and the bottom bar disappears
- [ ] After dropping or cancelling, the select bars return (or select mode ends after a move)

Swipe loop, app icons, search (0.11.0)
- [ ] On Home, swipe right: it goes to the last tab (Cloud Drive); on the last tab swipe left: it goes to Home
- [ ] The loop works with 0, 1 and several opened tabs, and does not fire in the middle of the list
- [ ] APK files show their app icon in folders and in the APP tab
- [ ] Magnifier opens a search bar with the keyboard; Back or the arrow closes it
- [ ] Typing finds files and folders by name on internal storage and the SD card
- [ ] The count and spinner update while results stream in; clearing the text empties the list
- [ ] Tap a file opens it; tap a folder opens it in a new tab right of Home
- [ ] Searching does not list the Recycle Bin's hidden folder

Faster, grouped search (0.11.1)
- [ ] Results from main storage appear first; SD card matches appear after
- [ ] Results are split under Folders, Images, Videos, Music, Apps, Archives, Documents, Other files
- [ ] Search feels faster than 0.11.0 on a full phone
- [ ] Files inside hidden folders and inside Android/ are not listed (expected)

Home tiles and swipe loop (0.12.0)
- [ ] Home shows Music, Movies, APP, Images, then Documents, Cleaner, Logger, Recycle Bin
- [ ] The arrow below the tiles shows Note Editor, Cloud Drive, Network, Downloader, View on PC, Encrypted, Compressed, Sender; tapping again hides them
- [ ] Recycle Bin tile opens the Recycle Bin tab; the other new tiles do nothing yet
- [ ] On Home, swipe right and let go: it goes to the last tab (Cloud Drive)
- [ ] On the last tab, swipe left and let go: it goes to Home
- [ ] A normal swipe between middle tabs still works, and nothing jumps in the middle of a list

Loop, closable Local and Cloud, Documents (0.13.0)
- [ ] On Home, swipe right: it slides onto the last tab; on the last tab, swipe left: it slides onto Home
- [ ] The loop works with no extra tabs, with several tabs, and after closing Local or Cloud Drive
- [ ] Closing Local or Cloud Drive with X hides it and lands on Home; the other one becomes the last tab
- [ ] Side menu > Local brings Local back and opens it; the Cloud Drive tile on Home brings Cloud Drive back
- [ ] Closed state survives closing the app
- [ ] With only Home open there is no loop (one page)
- [ ] Documents tile shows a count and opens a list of PDF, Office and text files
- [ ] Select mode, open and drag also work in the Documents tab

Menu, windows, history, empty drop, path bar (0.14.0)
- [ ] On Home the 3-dot menu shows REFRESH, WINDOWS, HISTORY (no NEW); on other tabs it does nothing
- [ ] Refresh updates storage numbers and category counts
- [ ] Windows shows a card per page with X on closable ones and a check on the current one
- [ ] Tap a card to jump to it; X closes it; New opens a tab; Default restores Local and Cloud Drive; Clear All leaves only Home
- [ ] History lists visited folders (storages show used/total); tapping opens a new tab; Clear empties it
- [ ] Every segment of the path bar is tappable, including ones above the tab's folder
- [ ] Drag marked items and release on empty space in a folder: "Move N items to <folder>?" Yes moves, No cancels
- [ ] Releasing on empty space in the folder the items already came from does nothing
- [ ] Releasing on empty space in a category tab does nothing

Space Analyzer part 1 (0.15.0)
- [ ] Analyze on Home opens an Analyze tab (pie icon, X); pressing it again jumps to the same tab
- [ ] Scan screen shows the SD circle sweeping and the checklist ticking, then the results appear
- [ ] Ring shows used % and the six sizes; they look plausible against Home's storage numbers
- [ ] Analyze All dropdown switches to Internal or SD card and rescans
- [ ] App Associated Folder, Recently Created Files, All Files, Large Files and Recycle Bin Files cards show real data
- [ ] Details opens the full list for a card; Back or the arrow returns to the cards, a second Back closes the tab
- [ ] Tap a file opens it; tap a folder opens it in a new tab; tap a Recycle Bin item opens the bin
- [ ] Scan time on a full phone is acceptable (note how long it takes)
- [ ] Junk Files card is layout only

Space Analyzer part 2 (0.16.0)
- [ ] Scan shows "Comparing files..." and the checklist now has Redundant Files and Duplicate Files
- [ ] Redundant Files card shows an item count; Details lists .tmp/.log files, empty files and folders, APK installers
- [ ] Duplicate Files card shows the space that can be freed; Details groups identical files ("3 copies · 1.2 MB each")
- [ ] Copy a file twice somewhere, rescan with Refresh in the Home menu: the copies appear as a group
- [ ] Long press marks rows in a Details list; check circles appear; Delete asks first and honours the Recycle Bin switch
- [ ] After Delete the items vanish from the list and from the other cards, and the totals shrink
- [ ] Show in folder (one item marked) opens its folder in a new tab
- [ ] Deleting a duplicate leaves the other copy untouched
- [ ] Recycle Bin Files rows are not selectable and open the bin

Folder menu, New, View and Sort (0.17.0)
- [ ] 3-dot on Local and on a folder tab shows NEW, REFRESH, VIEW, WINDOWS, FILE ANALYZER, HISTORY
- [ ] NEW > Folder creates a folder; NEW > Text file creates an empty .txt; a taken name shows an error
- [ ] VIEW shows nine layouts and four sort keys with up/down; the current choice has a border
- [ ] Each icon size changes the number of columns; list and detail layouts are one column
- [ ] Detail layouts show size and date under the name (folders show the date)
- [ ] Sorting by Size, Type and Modified reorders files, folders stay first; descending reverses
- [ ] Select mode, drag and drop and long press still work in every layout
- [ ] View and sort survive closing the app and apply to Local and folder tabs
- [ ] FILE ANALYZER opens the Analyze tab

Note Editor (0.18.0)
- [ ] Note Editor tile (behind the arrow on Home) opens a Note Editor tab; opening it again jumps to it
- [ ] Opening the tab does not show the keyboard; tapping the text does not show it either
- [ ] Edit turns green and shows the keyboard and the symbol panel; tapping Edit again hides both
- [ ] Back with Edit on turns Edit off first; a second Back closes the tab
- [ ] Symbols insert at the cursor (including \t and \n); the arrow collapses and expands the panel
- [ ] Undo and Redo work and are greyed out when there is nothing to undo or redo
- [ ] Line numbers match the lines; long lines scroll sideways
- [ ] Save asks for a name, saves to Documents/Notes, and a taken name shows an error
- [ ] Save again on the same note keeps its name and overwrites it; the * on the title goes away after saving
- [ ] The saved .txt is visible in the folder (Documents/Notes) and opens in another app
- [ ] Closing and reopening the tab keeps the text (until the app is closed)

## 0.18.1 text sizes
- [ ] Note Editor text is small like ES; the toolbar is compact
- [ ] Symbol panel shows one row above the keyboard; the arrow expands to four rows
- [ ] Line-number gutter is narrow and widens only at 10, 100 lines
- [ ] Space Analyzer cards, Details lists, Windows cards and New dialog use smaller text

## 0.19.0 players
- [ ] Tap a song: the strip appears at the bottom and music plays
- [ ] Play/pause, previous and next work; the song after the last one goes back to the first
- [ ] The strip stays when you switch tabs; it hides while dragging files
- [ ] Music files show the record icon in the Music tab and in folders
- [ ] Tap a video: full screen, name only on top, no web, cast or 3-dot buttons
- [ ] Tap the screen to show or hide controls; they hide by themselves while playing
- [ ] Rewind and forward jump 10 seconds; the seek bar scrubs; times match
- [ ] Back closes the video and returns to the folder
- [ ] Open with (More > Open with) on a song or video still asks for another app

## 0.20.0 viewers
- [ ] Tap a photo: full screen, name only on top; tap hides and shows the name
- [ ] Swipe left and right moves through the folder's pictures in name order
- [ ] Pinch and double-tap zoom; zoomed in, drag moves the picture and swiping does not change picture; zoom resets on the next picture
- [ ] A photo taken in portrait shows upright; a large photo opens without crashing
- [ ] Tap a .txt, .log or .json: name on top, text selectable, scrolls both ways
- [ ] A file over 2 MB shows "(first 2 MB)" in the title
- [ ] Back closes the viewer; Open with on a picture or text file still asks for another app

## 0.21.0 zip and hidden files
- [ ] Select a file and a folder, More > Compress, name it: a .zip appears and opens in another app with the folder inside
- [ ] Compress with a taken name shows an error; typing a name without .zip adds it
- [ ] Select one .zip, More > Extract: a new folder with the contents appears; extracting again makes "name (2)"
- [ ] Extract is greyed out unless exactly one .zip is selected
- [ ] 3-dot menu SHOW HIDDEN FILES reveals dot files and folders; HIDE HIDDEN FILES hides them; the choice survives closing the app

## 0.22.0 text files in the Note Editor
- [ ] Tap a .txt: the Note Editor tab opens with its text, no keyboard
- [ ] Edit, change, Save: the same file is overwritten (no name prompt)
- [ ] Tap another text file while the editor has unsaved changes: asks Replace or Cancel
- [ ] Tap the same file again: just jumps to the Note Editor tab
- [ ] A text file over 1 MB opens in the read-only viewer
- [ ] More > Open with on a text file still asks for another app

## 0.22.1
- [ ] The X at the top right of the music strip stops the music and hides the strip; tapping a song brings it back
- [ ] The X doesn't overlap previous / play / next
- [ ] Show / hide hidden files still works in a folder tab

## 0.23.0 bin count and New Files
- [ ] Delete a file to the bin: Home Recycle Bin tile shows a count; empty bin shows none
- [ ] New Files shows real cards (e.g. a fresh screenshot gives "1 image from Screenshots", "A moment ago")
- [ ] Thumbnails show; non-media files show the pastel icon
- [ ] Tapping a card opens its folder in a new tab
- [ ] Refresh in the Home menu updates the list; with no recent files it says "No new files yet"

## 0.24.0 side menu
- [ ] Side menu rows: Settings, Theme, Favorite, Network, Tools, Recycle Bin, Show icon on folder, Root Explorer, Show hidden files, Thumbnails (no Swipe, Local, Library)
- [ ] Settings and Theme open one Settings tab; opening again jumps to it
- [ ] Light, Dark and Follow system change the app at once and are kept after restart
- [ ] Each color (Lavender, Pink, Mint, Peach) changes the header, ring and buttons in light and dark
- [ ] Show hidden files switch matches the folder 3-dot item
- [ ] Thumbnails off: pictures, videos and apps show plain icons; on brings previews back
- [ ] Show icon on folder off: folders lose the small picture; on brings it back
- [ ] Select a folder, More > Add to Favorite; it appears under Favorite; tap opens it; X removes it
- [ ] Add to Favorite is greyed out when only files are selected
- [ ] Tools lists File Analyzer, Note Editor and Recycle Bin and each opens its tab
- [ ] Network says "Coming soon"

## 0.25.0 Cleaner
- [ ] Home Cleaner tile, Analyzer Junk Files "Clean Now" and Tools > Cleaner each open one Cleaner tab
- [ ] It scans and lists groups with size and count; no junk shows "No junk found"
- [ ] Tap a group to see file paths; untick one and the Clean size drops
- [ ] Clean asks first; after Delete the files are gone and it says "Cleaned N items, freed X"
- [ ] APK installers start unticked
- [ ] Make a .tmp file and an empty folder, scan again: both are found

## 0.26.0 background music
- [ ] Play a song, press Home: music keeps playing and a notification shows title, previous, pause, next
- [ ] Notification buttons and the lock-screen controls work
- [ ] Tap the notification: the app opens
- [ ] Swipe the app away from recents: music keeps playing; Pause then swipe the notification: it goes away
- [ ] Play a video or get a call: music pauses; after a short interruption it resumes
- [ ] Unplug headphones: music pauses
- [ ] The X on the strip stops the music and removes the notification
- [ ] Android 13+: first song asks to allow notifications; saying no still plays the music

## 0.27.0 drafts and Compressed
- [ ] Type a note without saving, close the app completely, reopen: the Note Editor tab still holds the text
- [ ] Save it with a name: close and reopen shows the saved file, not a stale draft
- [ ] Clear the text, close and reopen: the editor is empty
- [ ] Home > arrow > Compressed shows a count and opens a list of archives
- [ ] Select an archive in that list: Copy, Delete and More > Extract work

## 0.28.0 Downloader
- [ ] Home > arrow > Downloader opens a Download box; with a copied https link the address is already filled in
- [ ] A bad address shows an error and stays open
- [ ] A good link starts a download with a notification; the file appears in the Download folder (Refresh if needed)
- [ ] "Save as" renames the file

## 0.29.0 View on PC
- [ ] Home > arrow > View on PC (and Tools > View on PC) open the tab; tiles Encrypted and Network are gone
- [ ] Start shows an address and a 4-digit PIN; no Wi-Fi shows "Connect to Wi-Fi first"
- [ ] From a computer on the same Wi-Fi the address opens a PIN page; a wrong PIN is refused, the right one opens the file list
- [ ] Browse folders, open a picture, play a song and a video in the browser (seeking works)
- [ ] Download a file; upload one and two files at once; they land in the open folder and show up
- [ ] Rename and delete from the PC work (delete asks first)
- [ ] Close the app: the page still works and the notification shows the address; Stop in the notification ends it
- [ ] Five wrong PINs lock out for a minute

## 0.30.0 Cloud removed
- [ ] Home has no Cloud Drive tile; the top bar has no Cloud Drive pill
- [ ] Swiping loops Home, tabs, Local and back to Home
- [ ] Windows > Default restores Local; Clear All hides it
- [ ] The app opens normally after updating from 0.29.0

## 0.31.0 Logger
- [ ] Home Logger tile shows a real count for today (no 47); Tools > Logger opens the same tab
- [ ] Copy, move, rename, delete a file: each shows under Today with the right words
- [ ] Compress and Extract a zip, run the Cleaner, empty the Recycle Bin: each logged
- [ ] Start a download and upload a file from the PC: shown under Received
- [ ] Take a screenshot: it shows under New after reopening or refreshing
- [ ] Filter chips work; tapping a folder entry opens the folder, a file entry opens the file; a deleted file says "That file is gone"
- [ ] Clear All asks, then the list is empty and the Home count drops

## 0.32.0 Themes
- [ ] Side menu > Theme opens a Theme tab with 10 rows and previews.
- [ ] Tap Night Sky: the whole app turns dark navy and gold, then switch to Pop and Sage and check the text is readable.
- [ ] Close and reopen the app: the theme stays.
- [ ] Default Theme: Settings Light/Dark and Color still change it.
- [ ] Open a .txt file in the viewer: it uses the same theme.

## 0.33.0 Custom themes
- [ ] Settings no longer has Theme or Color sections.
- [ ] Theme page > pencil on Default Theme: Light/Dark/System and the 4 colors work, no Delete button.
- [ ] Pencil on Plum: change Header and Accent (swatch and hex), Save; the row preview and the app update.
- [ ] Pencil on Plum > Delete theme (tap twice): it disappears. "Restore built-in themes" brings it back with original colors.
- [ ] New theme: copies the current look, rename it, Save; it is selected and survives an app restart.
- [ ] Edit a custom theme > Delete theme: it is removed and the app returns to Default Theme if it was in use.

## 0.34.0 Network (batch 1)
- [ ] Side menu > Network expands to FTP Server and Network Info.
- [ ] FTP Server: Start shows ftp://IP:2121 with user and password. Connect from a PC (FileZilla or Windows Explorer) with those.
- [ ] Browse, download a file, upload a file, make a folder, rename, delete from the PC.
- [ ] Turn Delete off, Stop, Start again: deleting from the PC is refused.
- [ ] Wrong password is refused. Turn Password login off: connects without one.
- [ ] Close the app: the notification stays and the PC still connects. Stop in the notification ends it.
- [ ] Uploads and deletes show in Logger.
- [ ] Network Info shows Wi-Fi details; Ping 8.8.8.8 prints 4 replies; Stop works.

## 0.35.0 Network (batch 2)
- [ ] HTTP Server: Start, open the address in a PC or phone browser, log in. Upload a file, make a folder, rename, copy, zip, unzip, delete.
- [ ] Turn Compress off, restart: the Zip button is gone from the page.
- [ ] Open a video from the page: it plays and seeking works.
- [ ] WebDAV: connect with a WebDAV app (or Mac Finder > Connect to Server). Browse, copy a file both ways, rename, delete.
- [ ] FTP Client: run the FTP Server on another phone (or a PC server), connect, browse, tap a file to download it into Download, upload a file, new folder, rename, delete.
- [ ] Wrong FTP client password shows "Login failed".
- [ ] Uploads and downloads show in Logger under Received.

## 0.36.0 Clipboard and fixes
- [ ] Select two files, Copy; select a folder, Cut. Swipe left from the right edge: two blocks with Clear and Paste each. Clear All / Paste All work.
- [ ] Go to Home and a category tab: the Paste bar shows with Paste and New greyed out.
- [ ] In a folder, tap New in the Paste bar: a folder is created. Paste copies the items; the copied block stays and can be pasted into another folder.
- [ ] Cut block disappears after it is pasted.
- [ ] Select an item, swipe to another tab: the selection stays and Copy/Cut works there.
- [ ] Start the Analyzer, swipe to another tab for a minute, come back: the scan has kept going (no restart).
- [ ] Analyzer scan screen has no moving line.
- [ ] Tap a .zip: contents list, open a folder, tap a text file to open it, Extract all makes a folder next to the zip.
- [ ] 3-dot menu has no Show hidden files. Settings shows only Note Editor > Wrap lines.
- [ ] Note Editor: Wrap on = no line numbers and no sideways scroll; off = line numbers. With Edit off, tapping the note does not scroll it sideways.
- [ ] On Home press Back once: "Press back again to exit"; twice within 2 seconds leaves.

## 0.37.0 Network Tools
- [ ] Side menu > Network > Network Tools opens a tab with 7 tools; tapping one opens it, Back returns to the list.
- [ ] Traceroute google.com shows hops and ends with "Reached"; Stop works.
- [ ] Port scanner on your PC IP (common ports) lists open ports; Range 1-1024 works and Stop works.
- [ ] DNS lookup: google.com shows addresses; an IP shows its name or "No name found".
- [ ] Website checker: example.com shows 200, time, headers, certificate days; http://example.com follows redirects.
- [ ] Subnet calculator: 192.168.1.10/24 gives 192.168.1.0, broadcast .255, 254 hosts; bad input shows an error.
- [ ] TCP client connects to a port (e.g. your FTP Server 2121) and shows the banner; Send and Disconnect work.
- [ ] Wake-on-LAN: invalid MAC shows a message; Save, Wake and Delete work on saved devices.

## 0.38.0 Network Tools (batch 2)
- [ ] Network Tools now lists 11 tools.
- [ ] LAN scanner lists your router, this phone and other devices after about 10 s; Stop works.
- [ ] Bonjour / UPnP shows lines starting [UPnP] and/or [Bonjour] (needs a TV, printer or speaker on the Wi-Fi).
- [ ] Wi-Fi scanner asks for Location once, then lists networks with dBm, channel and security.
- [ ] Watcher: add your router IP (no port), Start watching, it shows Up with ms; add a dead IP and a notification says it is down; Remove works; hosts are still there after restarting the app.

## 0.39.0 Sender and clipboard
- [ ] Copy a file, paste into a folder with the same name, cancel the Replace/Skip dialog: the clipboard bar is gone.
- [ ] Phone B: Sender > Receive > Start receiving. Phone A: Sender > Send shows B under Nearby; add a file and Send.
- [ ] B shows Accept/Decline even from another tab; Accept saves the file in Download/MochiReceived; Decline makes A say "declined".
- [ ] Type B's IP manually and send works.
- [ ] Select files > More > Send to nearby phone opens Sender with the files listed.
- [ ] Share link: Start sharing, open the link in a PC/phone browser, the files download; wrong link gives 404; Stop sharing closes it.

## 0.39.1 Clipboard Cancel
- [ ] Copy a file, tap Cancel on the Paste bar: the bar goes away but swiping left from the right edge still shows the item.
- [ ] Paste from that panel works; Clear All empties it; a new Copy or Cut brings the Paste bar back.
- [ ] Cancelling the Replace/Skip dialog leaves the item on the clipboard.

## 0.39.2 Wrong address fix
- [ ] With Wi-Fi AND mobile data on, View on PC shows your Wi-Fi address (same first 3 numbers as your PC, e.g. 192.168.x.x) and the page loads in the PC browser.
- [ ] "Not loading? Try ..." appears only when the phone has more than one private address.
- [ ] FTP Server, HTTP Server and WebDAV show the same Wi-Fi address and connect from the PC.
- [ ] If it still fails: phone and PC must be on the same Wi-Fi (not guest/isolated), VPN and Private DNS don't matter, but router "AP/client isolation" blocks it.

## 0.40.0 Stitch
- [ ] Side menu > Tools > Stitch opens a Stitch tab with Screenshots / All photos and a masonry grid of thumbnails.
- [ ] Tap images: numbers 1, 2, 3 appear; deselect one and the numbers renumber; with 2+ selected the Horizontal / Vertical bar appears.
- [ ] Vertical stitch shows images stacked; the scissors icon beside an image shows top/bottom handles; the check finishes.
- [ ] Horizontal stitch shows a row with left/right handles.
- [ ] Save shows dimensions and estimated size; JPG, PNG and PDF all save; the toast names the folder; the result is in Pictures/Stitch (PDF in Documents/Stitch).
- [ ] Back leaves the editor but keeps your selection; Clear (n) empties it; swiping to another tab and back keeps the selection.

## 0.41.0 Image tools
- [ ] Tools lists Image Converter, PDF Tools, Image Editor, Photo Details.
- [ ] Image Converter: add 3 photos, WebP 60% at 50% size, Convert: shows "X MB became Y MB"; files in Pictures/MochiManager/Converted open fine.
- [ ] PDF Tools > Images to PDF: add 3 images, reorder with Up/Down, Create PDF (both page sizes); opens in a PDF viewer.
- [ ] PDF Tools > PDF to images: pick a PDF, pages and count shown, Convert pages; pictures in Pictures/MochiManager/PDF/<name>.
- [ ] Image Editor: pick a photo, drag corners, try 1:1 and 16:9, Turn, Flip, Save a copy; result matches the preview.
- [ ] Photo Details: pick a phone photo: location warning and camera details; Remove details: the copy in Pictures/MochiManager/Clean shows no location when inspected again.

## 0.41.1 Photo Stitch fixes
- [ ] Menu shows "Photo Stitch"; the tab is named the same.
- [ ] The Vertical/Horizontal stitch bar is fully above the system navigation buttons.
- [ ] Editor: no scissors buttons; tapping a picture shows crop handles, tapping again hides them; floating Back + Save bar above navigation.
- [ ] In dark theme the text on Photo Stitch, Network Tools, Sender, Image Converter, PDF Tools, Image Editor and Photo Details is readable.

## 0.42.0 File tools
- [ ] Batch Rename: choose a folder of test files; pattern "Trip {n}" with 3 digits previews Trip 001.jpg ...; untick a file and it keeps its name; a duplicate name shows (duplicate) and disables Rename; Rename then Undo last works.
- [ ] Checksum: choose a file, three hashes shown with Copy; paste its SHA-256 and see Match; add a second identical copy and see "identical".
- [ ] Shredder: choose a test file and a test folder, 1 pass, confirm: both gone and not in the Recycle Bin.
- [ ] Folder Compare: two test folders; counts match what you expect; Copy A to B then compare says "The folders match".
- [ ] The chooser shows internal storage (and an SD card if present), Up works, ticked items stay ticked when you change folders.

## 0.42.1 Image viewer tools
- [ ] Open a picture: back arrow + name on top, Share / Edit / Delete / Details / More on the bottom; tapping the picture hides and shows both bars.
- [ ] Edit opens the crop/turn/flip editor for that picture; Details shows camera/location info; Back returns to the picture.
- [ ] Delete asks, then the picture leaves the swipe list (Recycle Bin if the switch is on); deleting the last one closes the viewer.
- [ ] More > Rename updates the name on top; Convert / compress and Convert to PDF open with the picture already added.
- [ ] More > Copy to folder / Move to folder with the folder chooser; Move removes it from the viewer.
- [ ] More > Remove location and camera info saves a copy in Pictures/MochiManager/Clean; Open with another app shows the chooser.
- [ ] More > Add to Photo Stitch, then in Photo Stitch the picture is already numbered.
- [ ] Tools menu no longer lists Image Converter, Image Editor, Photo Details; PDF Tools is still there.

## 0.42.2
- [ ] Image viewer > Edit opens the dark editor with the crop frame and grid.
- [ ] Drag corners, edges and the middle; tap Crop to show the aspect bar; each ratio locks the frame.
- [ ] Rotate turns left, Mirror flips, the dial ruler straightens (-45 to 45), tapping the angle resets it.
- [ ] Reset restores everything; Cancel closes without saving.
- [ ] Done saves a copy in Pictures/MochiManager/Edited and closes the editor.

## 0.42.3
- [ ] Batch Rename, Checksum, Shredder, Folder Compare, PDF Tools, Network Tools and Sender show cards on the theme background in light and dark themes.
- [ ] Tapping a Folder / File row opens the chooser and shows the chosen path.
- [ ] Nothing is black-on-dark; buttons fill the card width.
- [ ] Image viewer > More > Convert / compress, Convert to PDF and Remove location info look the same.

## 0.43.0
- [ ] Tools > QR Maker and Reader: type a link, see the code, Save as picture (Pictures/MochiManager/QR). Wi-Fi tab makes a Wi-Fi code.
- [ ] Read from picture: pick that saved QR; the text shows with Copy and Open link.
- [ ] Encrypted Vault: Lock a file (password twice) creates name.ext.mochi; Unlock restores it. A wrong password says so and leaves nothing behind. "Delete the original" works.
- [ ] Text Tools: each button changes the text; Undo brings it back; Base64 encode then decode returns the original; Replace all counts matches.
- [ ] Similar Photos: pick a folder with a copy of a photo; the pair shows as a group with the smaller one ticked; Remove follows the Recycle Bin switch.

## 0.43.1
- [ ] Folders in a list show a size after a moment (e.g. "1.2 GB  ·  date"); the side menu switch "Show folder size" turns it off.
- [ ] Image converter, PDF Tools (Images to PDF), Photo details and QR Read open the in-app chooser with picture previews; folders still open, other files are hidden.
- [ ] PDF Tools > PDF to images shows only PDFs.
- [ ] Tick several pictures, Select, and they appear in the tool.

## 0.44.0
- [ ] App Manager lists apps with icons; Installed / System / All, Name / Biggest / Newest and search work.
- [ ] Tap an app: Open, App info, Back up APK (file appears in Download/MochiManager/APK), Uninstall (system apps are greyed). Tick several and Back up.
- [ ] Big and Old Files: search with a size, type and age filter; results sort Largest or Oldest; remove ticked follows the Recycle Bin switch.
- [ ] Duplicate Files: copy a file somewhere, scan; the pair shows as a group with the older one kept; Remove works.
- [ ] Storage Map: blocks fill the box, tap a folder block to enter, Up goes back, the list below matches.

## 0.45.0
- [ ] Select a 7z, rar or tar.gz file: Extract appears and makes a folder next to it. A RAR5 file says it can't be opened yet.
- [ ] Compress with a password makes a zip; extracting it asks for the password; a wrong one is refused.
- [ ] Side menu > App lock: choose a PIN, close and reopen the app: the PIN screen shows. Leave the app 1+ minute and come back: locked again. Fingerprint button works if the phone has one.
- [ ] Five wrong PINs make you wait before the next try.
- [ ] Tools > Private Folder: asks for the PIN (or makes one), Hide files moves them out of the gallery, Open / Restore / Delete work. It locks again after half a minute away.

## 0.46.0
- [ ] Select a file and a folder, More > Add to Bookmarks; Home shows a Bookmarks card; tap opens them; X removes.
- [ ] Select a file, More > Open as ...: Text, Image, Audio and Video each open the matching viewer/player.
- [ ] Select two folders, More > Compare two folders opens Folder Compare with both filled in (also when that tab is already open).
- [ ] Auto Organize: pick a test folder, Preview shows the plan, Organize moves the files into subfolders, Undo puts them back and removes the empty folders.

## 0.47.0
- [ ] Side menu > Tools > All Tools opens the hub.
- [ ] Every row opens its tool (or switches to it if already open).
- [ ] Search narrows the list; clearing it brings the groups back.
- [ ] Dark theme: rows, headers and search box are readable.
