# Changelog

All notable changes to this project are documented here. Format loosely
follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.10.4] - 2026-12-28

### Changed
- Book Edge Bookmark widget: the ribbon bookmark now flips upward at 70%
  progress or higher so its bottom edge sits on the green/cream fill boundary
  and it extends upward into the green filled area at full length with an
  inverted V-notch at the top. The gold current page number stays upright and
  visible from 70% through 100%, while below 70% the ribbon still hangs down
  and shrinks as before. The ribbon remains plain dark green with no gold trim
  or other gold accents, and the existing Book Edge widget is unchanged.
- Updated the tracked `mockups/book-edge-bookmark.html` and
  `mockups/book-edge-bookmark.md` mockup and rules with the 70% flip rule.

### Fixed
- Book Edge Bookmark no longer hides the page number on a near-100% ribbon
  stub; the number remains visible from 70% to 100%.

## [0.10.3] - 2026-12-28

### Added
- New separate **ninth** home-screen widget **KOReader - Book edge bookmark**:
  a Book Edge variant built from the existing Book Edge implementation (the
  existing Book Edge widget and all other widgets are unchanged) with the
  percentage speech bubble and total/outside page numbers removed. It shows
  only the current page number in gold (`#F0DA9E`) serif on the plain
  dark-green ribbon bookmark at the far-right fore-edge (slightly widened per
  Option A, with no gold trim or other gold accents), alongside the full-cell
  width-only book, leather-framed cover art or gold open-book fallback, hard
  covers, straight pages, title (1.2x), author, time-left (1.5x) and green
  progress fill. The number hides when the ribbon shrinks to a near-100% stub.
- Tracked Book Edge Bookmark HTML mockup and rules spec under `mockups/`
  (`book-edge-bookmark.html`, `book-edge-bookmark.md`), with
  `mockups/README.md` updated for the ninth widget.

### Changed
- README widget list updated from eight to nine widgets with the new
  "KOReader - Book edge bookmark" widget.

## [0.10.2] - 2026-12-28

### Added
- Tracked Book Edge HTML mockup and rules spec under `mockups/`
  (`book-edge.html`, `book-edge.md`, `README.md`), kept in sync with the
  shipped widget appearance.
- Worker playbook (`docs/WORKER_PLAYBOOK.md`) documenting build, emulator,
  widget verification, release and mockup procedures, linked from the README.

### Changed
- Book Edge **Option A** layout: the current/total page numbers moved inside
  the outside white percentage speech bubble as a smaller bold black second
  line centered under the percentage (`67%` over `412 / 615`), with adaptive
  horizontal padding for 4-digit page ranges and the caret still anchored on
  the green/cream fill boundary. The outside outlined white serif page
  numbers, their gap and the right-gutter widening were removed.
  `mockups/book-edge.html` and `mockups/book-edge.md` were updated to match.

## [0.10.1] - 2026-12-28

### Changed
- Book Edge widget typography: title font size increased by 20% (1.2x the
  previous baseline) and time-left ("7h 33m left") font size increased by
  50% (1.5x the previous baseline). Author, page numbers, percentage bubble,
  cover artwork and the full-cell width-only layout are unchanged.

## [0.10.0] - 2026-12-28

### Added
- Book Edge **option B** page-number layout: the current/total page numbers
  moved outside the pages into the right gutter, stacked under the outside
  percentage speech bubble as white serif text with a crisp dark outline and
  hard drop shadow for legibility on light and dark wallpapers, with a
  0.42 em gap under the bubble and automatic gutter widening so longer
  numbers stay unclipped.
- CI auto-release workflow: a version bump merged to `main` now builds, signs,
  attests and publishes a GitHub Release and tag automatically when the tag
  does not already exist.

### Changed
- Book Edge ribbon bookmark moved from between the text and progress columns
  to the far-right fore-edge of the pages, still aligned to the green fill
  boundary and shrinking near 100%, freeing the title/author text width.
- Book Edge cover-art/spine panel widened to 23% of book width.

## [0.9.0] - 2026-12-28

### Added
- Book Edge **outside percentage speech bubble**: the reading percentage now
  sits outside the pages on the right as a compact white pill with a black
  border and a left-pointing caret touching the pages fore-edge on the
  green/cream fill boundary, with a matching right gutter.

### Changed
- Book Edge margins reduced so the book fills the launcher-allocated cell:
  full granted width minus the bubble gutter, full granted height (vertically
  centred), tighter outer margins and a left-anchored book.
- Book Edge resize-mode setting removed (per-widget config screen, DataStore /
  Glance persistence, use cases, DI wiring and tests): the widget is always
  width-only, with fixed height/typography/cover scale for a given cell height
  while resizing width flexes the book, pages and text column.
- Book Edge typography (title, author, time, page numbers) scales with the
  granted cell height and stays width-independent, with page-number rail width
  measured from the actual numbers so full current/total pages display without
  ellipsis.
- Book Edge artwork/leather spine restored to the wider mock proportion
  (15.8% of book width) while the percentage bubble uses a compact smaller
  font/pill size and gutter.

## [0.8.1] - 2026-12-26

### Fixed
- Book Edge **Width only** mode now matches Keep aspect ratio's book height,
  vertical scale, typography, cover-art/spine panel and board/page heights at
  the cell size where Width only is selected (captured as that widget
  instance's baseline width, stored in Glance per-widget state plus the
  per-appWidgetId DataStore fallback). It no longer falls back to a smaller
  4x1/72 dp baseline or shrinks below 72 dp cell height; resizing the width
  keeps the baseline height/scale and only flexes width (book width, pages and
  text column). Switching to Width only via reconfiguration re-baselines at
  the current size; re-saving Width only keeps the existing baseline;
  switching back to Keep aspect ratio clears it.

## [0.8.0] - 2026-12-26

### Added
- Per-widget resize mode configuration for the "KOReader - Book edge" widget:
  each Book Edge widget now has its own configuration screen, launched when
  the widget is added and reopenable from the launcher's widget settings
  where supported (`widgetFeatures="reconfigurable"`). Choose between:
  - **Keep aspect ratio** (default): the whole book scales with the widget
    and keeps its shape, the previous behaviour.
  - **Width only**: resizing changes only the width; the book height (fixed to
    the 4x1 / 72 dp reference), cover art and spine panel, boards, ribbon and
    all text sizes stay the same while the pages and text area flex wider.
    Taller widget cells keep that baseline vertically centred, and heights
    below 72 dp (down to the 40 dp floor) scale it down uniformly so nothing
    overflows.
- The resize mode is saved per widget instance, so two Book Edge widgets can
  use different modes independently. Cancel leaves an unconfigured first-add
  widget unplaced and keeps an existing widget's mode; Save stores the choice
  and refreshes that widget. The setting lives only on the Book Edge widget
  configuration screen (no app-wide Settings toggle) and other widgets are
  unchanged.

### Fixed
- Book Edge resize mode now applies reliably on launchers that bind the widget
  before or after the configuration screen: the selected mode is also stored
  in Glance's per-widget state (keyed by the exact widget instance) and read
  first when rendering, with the per-appWidgetId DataStore kept as fallback;
  the configuration screen reads the saved state, updates existing bound
  instances directly as well as scheduling the normal refresh, and logs
  persistence/update failures. Note the two modes are identical at the default
  4x1 (~250 dp) size because Width only fixes the 4x1 reference baseline; resize
  the widget's width (2x1/3x1/5x1) to see Keep aspect ratio scale the whole
  book while Width only keeps the height, cover art and text sizes fixed.
- The Book Edge bookmark ribbon now marks the reading-progress line precisely:
  its top edge is aligned to the green/cream fill boundary and it hangs down
  into the cream pages, shrinking to the remaining cream area near the bottom
  so it stays visible at 96%. The widget preview was regenerated to match.

## [0.7.0] - 2026-12-26

### Added
- New separate colour **"KOReader - Book edge"** widget (approved Variant A):
  the current KOReader book shown as a book seen from the edge on a
  transparent background, so the launcher wallpaper shows around the book
  silhouette. A rounded-left dark-green leather spine holds an inset
  cover-art panel with the real cover art (or the leather spine with a gold
  embossed open-book icon when the book has no cover), followed by a gold
  hinge strip, hard-cover top/bottom boards with cream-sage lips, a straight
  page block with fine page rules, and a dark-green V-notch ribbon bookmark
  between the text and progress columns.
- The Book Edge pages fill green from the top according to reading progress
  (cream below, with the mock boundary line). Title (up to two lines),
  tracked-caps author and time left (`7h 33m left`) are printed on the pages
  as native Glance serif text, while a large serif percentage rides the fill
  boundary vertically between the current page number fixed top-right and the
  total page number fixed bottom-right. Missing author/time/page data are
  omitted gracefully, long titles wrap/ellipsize, and the no-book state shows
  the setup message on the coverless book.
- Book Edge sizing/behaviour: default placement 4x1 (~250 dp), resizable
  horizontally and vertically from 2x1 up to 500 dp wide with a 40 dp height
  floor and a compact policy below 150 dp width; transparent binder-safe
  Canvas bitmap (max 480 px/side) with all text native; reuses the existing
  widget tap trampoline/setting and WidgetRefresher/live refresh; manifest
  receiver, strings, generated preview and README widget count updated.
  Existing widgets are untouched.

## [0.6.0] - 2026-12-25

### Added
- Live widget refresh while you read: widget refresh now reacts to screen-on,
  unlock, and Home-return broadcasts, and keeps refreshing every 8 seconds via
  a short non-wakeup `AlarmManager` chain while a widget is bound, the screen
  is on, and the app is backgrounded. The chain survives app process freezing
  or killing; coalesced event refreshes (2 s window), app lifecycle/app-open
  refreshes, and the 15-minute WorkManager job remain as fallbacks.
- Compact Current Book widget titles now wrap with end ellipsis on up to three
  lines when vertical space permits (line count derived from the granted
  height, title/detail font sizes, and whether author/time are present), so
  long titles stay readable while author and time-left remain visible
  underneath. The 40 dp floor caps at two lines and 1x1 keeps hiding title
  text.

### Fixed
- Compact widget page, percentage, and total pages now match KOReader's
  currently displayed values: the sidecar's `percent_finished`, `last_page`,
  and `doc_pages` are read for paged/fixed-layout documents (PDF, CBZ, ...) and
  the percentage is rounded like KOReader's Book status/footer instead of
  truncated. `percent_finished` is preferred over `last_page` so continuous
  scroll mode's partial-next-page case matches the status bar, with
  `last_page` as fallback and the statistics-DB watermark as a final fallback.
- Compact widget taps now route through the existing widget-tap preference
  trampoline, so the Setting -> Widget tap choice applies consistently.

## [0.5.0] - 2026-12-25

### Added
- New compact 1-row "KOReader - Compact current book" widget: a v9 edge-bar design
  with a flush right-edge progress bar, a moving percentage pill that rides the
  fill boundary, square right corners, an uninterrupted 1 dp outer border, and
  an opaque card background. It can be resized horizontally and vertically
  from 1x1 up to 5x1 (with a 40 dp floor) and adapts its layout to the size
  it is given.
- Widget tap setting (Settings → Widget tap): choose whether tapping a
  currently-reading widget opens KOReader directly or opens the file. The
  choice is resolved at tap time, so it applies immediately to existing
  widgets; opening KOReader falls back to opening the file if KOReader is not
  installed.

## [0.4.0] - 2026-12-24

### Added
- PDF cover art: PDF books now show their first page as the cover, rendered
  with Android's `PdfRenderer` and used throughout the app and home-screen
  widgets. Rendered covers are downsampled and cached, and unreadable,
  corrupt, or password-protected PDFs fail gracefully without a cover.
- More reliable book matching: the open book is now matched against KOReader's
  displayed title using the EPUB title, the filename without its extension,
  or the custom/display title from the book's `.sdr` sidecar. This lets PDFs,
  renamed files, and books with custom KOReader metadata pair with their
  reading stats and cover instead of falling back to the newest stats entry.
- Android CI and signed release workflow: pushes to `main`, pull requests,
  `v*` tags, and manual runs test the app and build a debug APK. Tags matching
  `versionName` build a release APK signed with the repository's release
  secrets, verify its signature, publish `SHA256SUMS.txt` and a build
  provenance attestation when available, and create a GitHub Release with the
  matching `CHANGELOG.md` notes.

## [0.3.0] - 2026-09-29

### Added
- **Vocabulary** screen: Anki-style flashcards (SM-2 grading) for words KOReader's
  vocabulary-builder plugin has logged, with real definitions parsed from KOReader's on-device
  StarDict dictionaries, filterable by book and by inferred language.
- A browsable list of every filtered word on the Vocabulary page — sortable A–Z, most recently
  added, or most recently studied, with a reverse toggle — where tapping a word opens its
  definition and the sentence it came from, with Previous/Next to step through the list.
- Dictionary cycling on both the study and word-detail screens: page through every installed
  dictionary that has an entry for a word, mirroring KOReader's own dictionary popup.
- A "Refresh" action on the Vocabulary and Stats screens, matching the one Home already had.

### Fixed
- The Vocabulary page could take several minutes to load, and sometimes showed only the Study
  button with no word list — caused by resolving every logged word's dictionary definition twice
  per page load, plus opening and closing a new SQLite connection on every single word lookup
  instead of reusing one per dictionary. Both fixed, and a permanent in-memory cache now makes
  repeat visits near-instant instead of re-resolving from scratch every time.
- The Vocabulary word-context excerpt (the sentence a word was looked up in) never actually
  included the word itself, and StarDict entries with HTML entities (like `&nbsp;`) showed the
  raw entity instead of the decoded character.

## [0.2.1] - 2026-09-14

### Fixed
- Mihon - Current Manga widget occasionally falling back to the generic
  "Open KOReader Companion to set up" message even when Mihon access was
  correctly granted and working — a transient read/decode failure of the
  Mihon backup file was propagating uncaught instead of being handled the
  same way the KOReader widget already handles its own transient failures.

## [0.2.0] - 2026-09-14

### Added
- Mihon - Current Manga: a new standalone home-screen widget mirroring the
  existing KOReader-only Currently Reading widget, for when you only want
  the manga you're reading in Mihon.
- Config screen: a one-tap "Allow background refresh" action that exempts
  the app from battery optimization, so scheduled widget refreshes actually
  run on time instead of being deferred by the OS.
- Tapping a widget's stats or reading-activity heatmap area now opens
  straight to the in-app Stats screen, on every widget that shows one
  (Reading Stats, Reading Activity, Combined, All Sources).

### Changed
- Book covers now show rounded corners everywhere they appear — in-app and
  across every widget.

### Fixed
- Widgets going stale (showing yesterday's data) on devices where the OS
  defers background jobs under Doze/App Standby — the periodic refresh
  itself was already correctly scheduled at Android's 15-minute floor; the
  real fix is letting the user exempt the app from battery optimization.

## [0.1.1] - 2026-09-07

### Fixed
- Currently Reading widget's cover now scales to the actual size the
  launcher grants it, instead of leaving dead whitespace on hosts that hand
  out more than the widget's declared minimum size.
- Status bar overlap on some devices/screen configurations.
- Lowered `minSdk` from 33 to 26 — fixes an install-parsing failure on an
  older Android device.
- Release APKs are now signed automatically when a local release keystore
  is present.

## [0.1.0] - 2026-08-20

Initial public release.
