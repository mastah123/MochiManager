# Manual testing checklist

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
