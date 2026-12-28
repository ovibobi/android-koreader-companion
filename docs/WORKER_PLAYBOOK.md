# Worker playbook

Practical procedures learned while building and testing KOReader Companion. Current as of
v0.10.1. If anything here disagrees with the code, README, or workflow YAML, trust the repo and
update this playbook in the same change.

## 1. Build and tests

Modules (six Gradle modules, `settings.gradle.kts`):

| Module | What lives there |
| --- | --- |
| `app` | Application entry, Hilt wiring, manifest, Glance widgets/receivers, WorkManager/live refresh |
| `core` | `Try<T>`, `AppError`, `DispatcherProvider` — pure Kotlin/JVM, no Android deps |
| `domain` | Models, repository interfaces, UseCases — pure Kotlin/JVM, only depends on `core` |
| `data` | SAF, Lua, SQLite, EPUB/PDF covers, dictionary/vocab, DataStore, repositories |
| `presentation` | ViewModels, Compose screens, onboarding/config, Glance widget content/layout/renderers |
| `design-system` | E-Ink theme, colours, typography, shared Compose components |

Toolchain: JDK 17 and Android SDK (compileSdk/targetSdk 35, build-tools 35.0.0). On this machine
`JAVA_HOME` is `C:\Program Files\Android\Android Studio\jbr` and `ANDROID_HOME` /
`ANDROID_SDK_ROOT` are `C:\Users\cutie\AppData\Local\Android\Sdk`; Gradle works even though
`java` itself is not on PATH. In PowerShell use `.\gradlew.bat` (in Git Bash `./gradlew` works).

Common commands:

```powershell
# debug APK -> app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat :app:assembleDebug --console=plain

# full unit-test suite across all modules
.\gradlew.bat test --console=plain

# explicit full unit-test + debug build (used in worker reports)
.\gradlew.bat :app:testDebugUnitTest :presentation:testDebugUnitTest :domain:test :core:test :data:testDebugUnitTest assembleDebug --console=plain

# focused widget tests (fast loop for Book Edge changes)
.\gradlew.bat :presentation:testDebugUnitTest --tests "*BookEdgeLayoutTest*" --tests "*BookEdgeRendererTest*" --console=plain
.\gradlew.bat :app:testDebugUnitTest --tests "*Widget*" --console=plain

# pure-JVM modules need no Android SDK
.\gradlew.bat :domain:test :core:test --console=plain
```

Gotchas:

- **Known pre-existing Windows-only failure:** `data`'s `StarDictIndexCacheDataSourceTest` fails on
  Windows (SQLite open-file delete semantics). It is unrelated to widget/UI work; report it as the
  known failure rather than "fixing" it in an unrelated PR. Run focused tests or accept the single
  `data` failure.
- **Robolectric flake:** Robolectric tests may fail transiently while fetching the Android
  `android-all` jar / Maven artifacts (network/fetch error on first run). Re-run the same Gradle
  command before treating it as a regression.
- Robolectric on `compileSdk 36` needs Java 21; this project stays on `compileSdk 35` / Java 17
  deliberately. Do not bump SDK/JDK as part of an unrelated task.
- **No new dependencies** unless the owner explicitly asks. Reuse existing libraries (Glance 1.1.0,
  Compose, Hilt, WorkManager, DataStore, MockK, Robolectric). Do not casually edit
  `gradle/libs.versions.toml` or module dependency blocks.
- Keep scope minimal: don't touch other widgets, app screens, themes, or unrelated refactors.
- CI ignores markdown/images/`docs/**` (`paths-ignore` in `.github/workflows/android-ci.yml`), so a
  docs-only PR will not run the build job. Say what you ran locally in the PR body.
- Build output is gitignored (`build/`, `.gradle/`). Copy an APK to `build/test-apks/` when you
  need a stable filename/SHA-256 to report; don't commit it.

## 2. Widget architecture and where to edit

All home-screen widgets are Jetpack Glance:

- `app/src/main/kotlin/io/github/woxakv/koreadercompanion/app/widget/` — eight
  `*GlanceWidget` / `*WidgetReceiver` pairs (`CurrentlyReading`, `CompactCurrentlyReading`,
  `BookEdge`, `MihonCurrentlyReading`, `Stats`, `CalendarGridGraph`, `Combined`, `AllSources`),
  plus shared `WidgetRefresher`, `WidgetRefreshWorker`, `WidgetUpdateScheduler`,
  `WidgetLiveRefresh`/`WidgetRefreshAlarms`, `WidgetBookTapActivity`, `WidgetBookTapIntent`,
  `WidgetManualRefreshAction`/`AllSourcesManualRefreshAction`.
- `presentation/src/main/kotlin/io/github/woxakv/koreadercompanion/presentation/widget/` — Glance
  content and pure layout/label/render code. Book Edge and Compact Currently Reading use the
  Canvas-bitmap + native Glance text pattern:
  - `BookEdgeLayout.kt` — pure geometry/font/label calculations, unit-testable without Android.
  - `BookEdgeRenderer.kt` — draws the transparent ARGB book bitmap with `Canvas` (boards, pages,
    green progress fill, leather spine/cover panel, hinge, ribbon, outlined page numbers). Bitmaps
    are capped at 480 px per side and 110,000 pixels for binder safety.
  - `BookEdgeWidgetContent.kt` — Glance composable using `LocalSize` (receiver uses
    `SizeMode.Exact`); overlays native Glance serif `Text` over the bitmap.
  - `CompactCurrentlyReadingLayout.kt` / `Renderer.kt` / `WidgetContent.kt` follow the same split.
- Resources: provider XML under `app/src/main/res/xml/`, preview PNGs under
  `app/src/main/res/drawable-nodpi/`, labels/descriptions in
  `app/src/main/res/values/strings.xml`, receivers in `app/src/main/AndroidManifest.xml`.

Typical files touched for a Book Edge visual change:

- `presentation/.../widget/BookEdgeLayout.kt`, `BookEdgeRenderer.kt`, `BookEdgeWidgetContent.kt`
- `presentation/src/test/.../widget/BookEdgeLayoutTest.kt`, `BookEdgeRendererTest.kt`
- `app/src/main/res/drawable-nodpi/preview_book_edge.png` (when appearance changes)
- `mockups/book-edge.html` and `mockups/book-edge.md` (when released appearance changes)
- `app/src/main/res/xml/book_edge_widget_info.xml`, `AndroidManifest.xml`,
  `app/src/main/res/values/strings.xml`, `app/.../widget/BookEdgeGlanceWidget.kt` /
  `BookEdgeWidgetReceiver.kt` only when provider wiring/settings change
- `app/.../widget/WidgetRefresher.kt` (refresh list) and `README.md` when widget set/description
  changes; update widget tests if a constructor/DI dependency changes.

Current Book Edge provider wiring (`book_edge_widget_info.xml`): default 4×1
(`targetCellWidth=4`, `targetCellHeight=1`, `minWidth=250dp`, `minHeight=40dp`), resizable from
`minResizeWidth=110dp` to `maxResizeWidth=500dp`, `minResizeHeight=40dp`, `maxResizeHeight=300dp`,
`updatePeriodMillis=0`, `resizeMode="horizontal|vertical"` (so MIUI/HyperOS exposes resize handles
and taller grants center the fixed-height book), preview `@drawable/preview_book_edge`, description
`@string/widget_book_edge_description`. There is **no** Book Edge config Activity or resize-mode
setting on main: Book Edge is always width-only (height/type/cover scale fixed for a given cell
height, book/pages flex with width).

Refresh and tap wiring:

- `updatePeriodMillis=0`; refreshes come from `WidgetRefresher.refreshAllWidgets()` (15-minute
  WorkManager fallback, app-open immediate request, screen-on/unlock/home-return live refresh, and
  the short screen-interactive alarm chain). A new widget type must be added to `widgetReceivers`
  (used by `hasAnyWidget`) and to `refreshAllWidgets()`.
- Tap uses `widgetBookTapIntent(context, book)` -> `WidgetBookTapActivity` trampoline, which
  resolves the persisted widget tap setting at tap time.
- Register the receiver in `AndroidManifest.xml` (`exported="false"`, `APPWIDGET_UPDATE` filter,
  `android.appwidget.provider` metadata pointing at the XML).

Preview asset:

- Book Edge preview: `app/src/main/res/drawable-nodpi/preview_book_edge.png` (currently 800×230, a
  transparent book over a dark-green presentation backdrop, kept in sync with the release look).
- There is no tracked generator script. Workers regenerated it from the implementation renderer
  (e.g. a temporary JVM/Robolectric test or local script) and copied the result over the drawable;
  keep any generator in ignored `build/` unless the owner asks to track it. Verify the new preview
  appears in the launcher widget picker and update `mockups/` in the same change when the released
  appearance changes.

## 3. Emulator testing recipe

Environment: AVD `medium_phone` (Android 16/API 36, 1080×2400 @420dpi, Pixel Launcher), SDK at
`C:\Users\cutie\AppData\Local\Android\Sdk`; `adb` and `emulator` are on PATH in normal shells
(explicit: `...\Sdk\platform-tools\adb.exe`, `...\Sdk\emulator\emulator.exe`). Check
`adb devices` first; another worker's emulator may already be booted — don't kill a device you
don't own.

### Start the emulator (always headless)

Never show a window unless the owner explicitly asks. Use:

```powershell
# run in background / separate log file; add -no-snapshot-save for a clean boot
emulator -avd medium_phone -no-window -no-boot-anim -no-audio -no-snapshot-save *> build\emu-book-widget\emulator.log

# wait for boot (poll until "1")
adb wait-for-device
adb shell getprop sys.boot_completed
adb shell input keyevent 82   # dismiss keyguard if needed
```

Install and launch the debug APK:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n io.github.woxakv.koreadercompanion/.app.MainActivity
```

If install fails with a signature mismatch (e.g. a release APK is installed), uninstall the
package first (`adb uninstall io.github.woxakv.koreadercompanion`) and reinstall.

### Seed KOReader data

Workers built small fixture files and pushed them to the emulator (see reference fixtures below).
KOReader's fixed paths on primary storage are:

- `/sdcard/koreader/settings.reader.lua` — Lua table with `["lastfile"]` pointing at the current
  EPUB, e.g. `/storage/emulated/0/Books/The Name of the Wind.epub`.
- `/sdcard/koreader/settings/statistics.sqlite3` — SQLite DB with `book` and `page_stat_data`
  tables. `book.title` must match the EPUB's OPF `dc:title` (after normalization) for cover art to
  show. Current progress comes from the furthest `page_stat_data.page` for the book.

Minimal fixture recipe that produced the Book Edge screenshots:

```python
# creates fixture/statistics.sqlite3 + fixture/settings.reader.lua; pass page number e.g. 412
import os, sqlite3, sys
root = os.path.dirname(os.path.abspath(__file__))
page = int(sys.argv[1]) if len(sys.argv) > 1 else 412
pages = 615
db = os.path.join(root, "statistics.sqlite3")
if os.path.exists(db): os.remove(db)
con = sqlite3.connect(db); cur = con.cursor()
cur.execute("CREATE TABLE book (id INTEGER PRIMARY KEY, title TEXT, authors TEXT, last_open INTEGER, pages INTEGER, total_read_time INTEGER, total_read_pages INTEGER)")
cur.execute("CREATE TABLE page_stat_data (id_book INTEGER, page INTEGER, start_time INTEGER, duration INTEGER)")
cur.execute("INSERT INTO book VALUES (1,'The Name of the Wind','Patrick Rothfuss',1786395275,?,13390,100)", (pages,))
cur.execute("INSERT INTO page_stat_data VALUES (1,?,1786395000,1200)", (page,))
con.commit(); con.close()
open(os.path.join(root, "settings.reader.lua"), "w", encoding="utf-8").write(
    'return {\n    ["lastfile"] = "/storage/emulated/0/Books/The Name of the Wind.epub",\n}\n')
```

- 412/615 = 67% (also gives `7h 33m left` with `total_read_time=13390`, `total_read_pages=100`);
  135/615 = 22%; 590/615 = 96%. Re-run the script and re-push the DB to change progress.
- Put a matching EPUB in `/sdcard/Books/The Name of the Wind.epub` (OPF `dc:title` matching the DB
  title, with a cover image) for the cover-art state; omit the EPUB / use a coverless book to test
  the leather + gold open-book fallback. Other fixture scripts in the old worktrees generate an
  EPUB (`make_epub.py`), cover (`make_cover.ps1`), long title, and no-author states.

Push to the emulator (quotes needed for spaces):

```powershell
adb shell mkdir -p /sdcard/koreader/settings /sdcard/Books
adb push build\emu-book-widget\fixture\settings.reader.lua /sdcard/koreader/settings.reader.lua
adb push build\emu-book-widget\fixture\statistics.sqlite3 /sdcard/koreader/settings/statistics.sqlite3
adb push "build\emu-book-widget\fixture\The Name of the Wind.epub" "/sdcard/Books/The Name of the Wind.epub"
```

### Grant SAF storage access

The app uses Storage Access Framework tree grants; it cannot read `/sdcard` directly. The
onboarding screen asks for `koreader` (required), `Books` (optional, cover art), and `Mihon`
(optional). Automation that worked:

1. Launch the app; on the Welcome screen tap the `koreader` grant button. DocumentsUI opens hinted
   at `primary:koreader` (breadcrumb `sdk_gphone64_x86_64 > koreader`). Tap **USE THIS FOLDER**
   then **Allow**.
2. Tap the `Books` grant button. The picker opens at the storage root; navigate into `Books` (the
   folder containing the epubs) and tap **USE THIS FOLDER** then **Allow**. Grant the folder that
   actually contains your fixture EPUB (`Books/`), not a parent/child mismatch.
3. (Optional `Mihon`: picker opens at `primary:mihon`; grant `mihon/` itself.) Book Edge only needs
   `koreader`; `Books` is needed for cover art.
4. You can confirm grants later from the in-app **Config** screen, or by inspecting the DataStore
   file. Verified keys in `files/datastore/koreader_companion_prefs.preferences_pb` (UTF-16LE
   values in the protobuf):

   - `granted_tree_uri_KOREADER` = `content://com.android.externalstorage.documents/tree/primary%3Akoreader`
   - `granted_tree_uri_BOOKS` = `content://com.android.externalstorage.documents/tree/primary%3ABooks`

   Prefer granting through the UI because `persistGrant` also calls
   `takePersistableUriPermission`; hand-editing the DataStore alone does not persist the Android
   URI permission. A debug build's prefs can be inspected with
   `adb exec-out run-as io.github.woxakv.koreadercompanion cat files/datastore/koreader_companion_prefs.preferences_pb > build\prefs.pb`.

### UI automation, adding the widget, screenshots

`uiautomator dump` + `input tap` works well for the launcher/DocumentsUI/config screens:

```powershell
$adb = 'C:\Users\cutie\AppData\Local\Android\Sdk\platform-tools\adb.exe'
adb shell uiautomator dump /sdcard/ui.xml
adb shell cat /sdcard/ui.xml > build\emu-book-widget\ui.xml   # inspect text/content-desc/bounds
adb shell input tap 540 2100                                  # tap center of a bounds rect
adb shell input swipe 540 1200 540 1200 1000                  # long-press
adb shell input keyevent 3                                   # HOME
adb exec-out screencap -p > build\emu-book-widget\home.png    # screenshot
```

Existing workers kept a small `ui.ps1` helper in `build/emu-book-widget/` with `dump`, `tap-text`,
`tap-desc`, `tap-xy`, and `shot` actions: it dumps UI XML, finds a node whose `text` or
`content-desc` matches, computes the center of its `[x1,y1][x2,y2]` bounds, and taps it; `shot`
runs `adb exec-out screencap -p`. Reuse that pattern (or copy the script from a reference worktree
if still present).

Adding/verifying a widget on the Pixel Launcher emulator:

1. `adb shell input keyevent 3`; long-press empty home; tap **Widgets**; find the widget by its
   label (e.g. `KOReader - Book edge`); drag/tap it onto the home screen.
2. Pixel Launcher grants **3 of its 4 columns = 266×109 dp** for Book Edge's 4×1/250 dp default
   (not 4 columns). Long-press the placed widget to resize; resize handles measured **2 columns
   (172×109 dp)** and **3 columns (266×109 dp)** in worker runs. The launcher on this emulator did
   not allow driving 4 columns or arbitrary 40 dp vertical grants from the UI; those sizes are
   covered by layout/renderer unit tests (`LocalSize` dp buckets) and, for placed widgets,
   `adb shell dumpsys appwidget`.
3. Widget provider state/ids: `adb shell dumpsys appwidget > build\emu-book-widget\dumpsys-appwidget.txt`.
   `Glance` per-widget state lives under `files/datastore/appWidget-<id>.preferences_pb`.
4. After pushing new fixture data, refresh: launch the app (`am start ...MainActivity`) then press
   HOME (app-open immediate refresh + home-press `WidgetLiveRefresh`); some widgets also have a
   tap-to-refresh option. Allow a few seconds for the refresh chain; re-open the app if a widget is
   stale.

Launcher quirks/gotchas:

- Book Edge provider uses `resizeMode="horizontal|vertical"` specifically so MIUI/HyperOS exposes
  resize handles and tall grants don't clip the fixed-height book; layout stays width-only.
- Pixel Launcher long-press exposes **Change widget settings** only for widgets with a
  `configure`/`reconfigurable` Activity. Current Book Edge has no config Activity (older resize-mode
  branches did; that setting was removed). On launchers that hide reconfigure/add-time config,
  removing and re-adding the widget is the fallback; report the launcher/device if config is
  missing entirely.
- Keep local evidence under `build/emu-<topic>/` (e.g. `build/emu-book-widget/`): full home
  screenshots (`home-*.png`), cropped widget images (`crop-*.png`), UI XML dumps (`ui-*.xml`),
  logs, fixture scripts, and a `REPORT.md`. These are gitignored/uncommitted evidence.

Light/dark wallpaper legibility (important for transparent Book Edge):

- Change wallpaper through **Settings → Wallpaper & style → Home screen** (the emulator package
  `com.google.android.apps.wallpaper`; `adb shell am start -a android.intent.action.SET_WALLPAPER`
  opens the picker). Pick a dark wallpaper and a light wallpaper, then capture the home screen and
  an uncompressed widget crop each time. Previous workers saved `outline-light.png`,
  `outline-dark.png`, `composite-light.png`, `composite-dark.png` (in
  `book-edge-option-b/build/emu-book-widget/option-b/`) and checked that the outline/halo on the
  outside percentage bubble and page numbers stays readable over both. The transparent book itself
  sits directly over the wallpaper; background/card pixels are a bug.

Comparing emulator output to the HTML mockup:

- Render `mockups/book-edge.html` with Microsoft Edge headless (`C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe`):

  ```powershell
  msedge.exe --headless=new --disable-gpu --hide-scrollbars --no-first-run `
    --disable-background-networking --force-device-scale-factor=1 `
    --window-size=1737,440 --user-data-dir="<fresh-temp-dir>" `
    --screenshot="<abs-path.png>" --virtual-time-budget=5000 "file:///C:/.../mockups/book-edge.html"
  ```

  Use a fresh `--user-data-dir` per render and delete the old PNG first; reusing a profile can
  silently leave the old file. In the Orca/DSH Windows sandbox, Edge may be blocked
  (crashpad/mojo/cache access denied) and needs escalated `danger-full-access` for that one
  command. Reusable helper scripts from earlier mockup work:
  `compact-widget-mockups\.cache\book-edge-concept\pixel-perfect\tools\render-edge.ps1`,
  `compare.ps1`, `measure-fonts.ps1`, and `TOOLS.md` (untracked; may disappear).
- Crop the emulator screenshot to the widget's bounds and compose/edit a labeled side-by-side
  comparison with PowerShell `System.Drawing` (previous artifacts: `compare-mock-vs-widget.png`,
  `comparison-mock-vs-widget-22-67-96.png`, `progress-comparison-22-67-96.png`). Compare the states
  the change affects: 22/67/96% progress, cover art vs coverless fallback, long title, no-author,
  and 2-column narrow width.
- Expect documented differences: Android `Noto Serif` vs the mock's local serif stack, CSS vs
  Android text line metrics, Canvas materials/noise vs CSS approximations. Note them in the
  report/rules file rather than chasing pixel-identical output.

## 4. Release workflow

**Ask the owner before bumping the version, merging a release PR, creating a tag, or publishing a
release.** Do not run release commands unless explicitly asked.

Current workflow (`.github/workflows/android-ci.yml`):

- Push to `main`, PRs to `main`, and `workflow_dispatch` run the **build** job:
  `./gradlew test assembleDebug --stacktrace` (JDK 17, Android SDK 35) and upload
  `koreader-companion-debug-apk` (14-day retention). Docs/markdown/image-only changes are skipped
  by `paths-ignore`.
- The **release** job runs after build on `main` pushes and manual dispatches. It reads
  `versionName` and `versionCode` from `app/build.gradle.kts`, derives tag `v<versionName>`, and
  checks via GitHub API whether that tag or release already exists. If either exists, it skips
  releasing (ordinary merges/re-runs are idempotent). If untagged, it bumps nothing for you:
  it verifies the tag matches `versionName`, builds signed release APK with
  `:app:assembleRelease -PkoreaderReleaseSigningProperties=<runner temp props>`, verifies with
  `apksigner`, writes `SHA256SUMS.txt`, requests a GitHub build-provenance attestation
  (`continue-on-error`), creates tag `v<versionName>` on the commit, and publishes the GitHub
  Release with `koreader-companion-v<version>.apk`, `SHA256SUMS.txt`, and (if successful)
  `koreader-companion-v<version>.apk.attestation.json`. Release notes extract a `## What's new`
  section from the matching `CHANGELOG.md` heading (e.g. `## [0.10.1] - 2026-12-28`; tag `v0.4`
  also matches `v0.4.0`).
- Required repository secrets (all four; missing any fails preflight and publishes nothing):
  `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`,
  `RELEASE_KEY_PASSWORD`. Local release builds without a keystore produce an unsigned APK.

To release a new version (only after owner approval):

1. Add release notes to `CHANGELOG.md` under `## [x.y.z] - YYYY-MM-DD`.
2. Bump `versionCode` (increment by 1) and `versionName` in `app/build.gradle.kts` so
   `versionName` equals the tag without the leading `v`.
3. Commit those changes in a PR and (when the owner says) merge to `main`. The single main CI run
   tests/builds, then auto-tags/publishes if the tag doesn't exist. No manual tag push needed.
   If the version is already tagged, the release job skips.

Manual dispatch: **Actions → Android CI → Run workflow** (workflow must be on default branch).
Leave `tag` empty to run the build check and auto-release the current untagged version; enter an
existing tag like `v0.10.1` to rebuild/republish that tag's release (assets/notes updated in
place with `--clobber`/`gh release edit`). The tag must match `versionName` in the checked-out
tree.

Verify a release:

```powershell
gh release view v0.10.1 -R ovibobi/android-koreader-companion --json tagName,assets,url
gh run list -R ovibobi/android-koreader-companion -L 5
# after downloading the APK + SHA256SUMS.txt from the release:
sha256sum -c SHA256SUMS.txt
gh attestation verify koreader-companion-v0.10.1.apk --repo ovibobi/android-koreader-companion `
  --signer-workflow ovibobi/android-koreader-companion/.github/workflows/android-ci.yml
```

The workflow is on the fork `ovibobi/android-koreader-companion` (`origin`); `upstream` is
`woxakv/android-koreader-companion`.

### Debug APKs for phone testing (`ovibobi/artifacts`)

The private repo **`ovibobi/artifacts`** holds debug APKs for owner phone testing, one GitHub
Release per artifact (not a version release). Existing convention:

- Tag: `koreader-companion/<artifact-name>` (e.g.
  `koreader-companion/book-edge-title-time-debug`, `koreader-companion/v0.8.1-debug`).
- Asset: one APK such as `koreader-bookedge-title-time-debug.apk`; release notes include a short
  description and the SHA-256.
- Download URL format:
  `https://github.com/ovibobi/artifacts/releases/download/koreader-companion/<artifact-name>/<apk-file>`.
  The repo is private, so the owner must be authenticated to download.

When the owner/coordinator wants a phone-test build, build `:app:assembleDebug`, copy the APK to
`build/test-apks/` with a descriptive name, compute `Get-FileHash -Algorithm SHA256`, and upload:

```powershell
gh release create koreader-companion/<artifact-name> build\test-apks\<apk-file> `
  -R ovibobi/artifacts --title "<short description> — debug APK" `
  --notes "Debug APK: <what changed>. SHA-256: <UPPERCASE_HASH>."
# republish/update: gh release upload koreader-companion/<artifact-name> <apk> -R ovibobi/artifacts --clobber
```

Do not bump `versionName`/`versionCode` just to produce a debug APK; leave version bumps for an
approved release.

## 5. Mockups and design rules

- Tracked mockups live in `mockups/`: `README.md` (practice + current list),
  `book-edge.html` (self-contained single-file HTML reference for KOReader — Book Edge) and
  `book-edge.md` (matching rules/spec: geometry, typography table, progress/ribbon/bubble/page
  numbers, materials/colours, example, approximate/visual-only notes). Both files are currently
  synced to released **v0.10.1**.
- Keep the mockup HTML **and** its rules/spec file in sync with released widget appearance. When
  widget visuals change, update both in the same change set and commit them with the change;
  update the release version noted in the files when a release ships. They are reference
  documentation, not generated output — keep real layout, typography, states, and version noted.
- HTML rules: inline CSS/SVG only, no external assets/scripts/network; representative inline SVG
  cover; CSS primitives over hard-coded artwork where practical. Reuse/edit existing mockups for
  scoped changes rather than rebuilding from scratch.
- Keep mockup experiments out of tracked changes: do scratch renders/comparisons under `build/`
  (ignored) or delete `.cache/` before committing (`git status --short` first; `.cache/` is **not**
  in `.gitignore`). Only intentionally updated tracked mockup/spec/screenshot files belong in the
  PR.
- Design skills `design-to-html`, `html-to-android`, and `minimal-change` are guidance, not
  mandates. Apply only the parts the requested change needs: for a scoped widget tweak, edit the
  existing mockup/layout/renderer in place; don't redesign or refactor surrounding code. Stop and
  ask the owner for feedback/screenshots once the result is close.
- External previews: render HTML with headless Edge (see section 3) and keep output under
  `build/`; compare emulator crops against the mockup and report known platform approximation
  differences. README screenshots live in `docs/screenshots/` and are committed only when
  intentionally updated.

## 6. Git, PR, and approval conventions

- **Ask the owner before `git commit`, `git push`, opening/merging a PR, or releasing.** Only
  commit/push/open a PR when the current task/owner explicitly authorizes that exact action. When
  asking, show `git status --short`, a short `git diff --stat`, the branch, remote, and proposed
  commit message. Approval covers one action; ask again for later commits/pushes. In a worker
  session that cannot reach the owner directly, prepare the changes and report back to the
  coordinator instead (unless the dispatch explicitly approves commit/push/PR).
- Branch from fresh `origin/main`; use a topic branch named `ovibobi/<topic>` (matches existing
  branches). Open PRs targeting `main` on `ovibobi/android-koreader-companion`; **do not merge**
  unless the owner explicitly says so. PRs are opened for owner review; the only automatic
  follow-up is the release job after the owner merges a version-bump PR to main.
- If git identity is missing, set author/committer per command or locally:
  `ovibobi <197506573+ovibobi@users.noreply.github.com>` (e.g.
  `git -c user.name="ovibobi" -c user.email="197506573+ovibobi@users.noreply.github.com" commit -m "..."`).
- Commit message style from history: `feat(book-edge): ...`, `fix: ...`, `docs(mockups): ...`,
  `ci: ...`, `chore: release vX.Y.Z`. Keep commits focused; docs/playbook and code can be one or
  separate commits as appropriate.
- PR body: concise Summary / What changed / Tests run (commands + counts, mention known Windows
  `data` failure) / Emulator verification (AVD, states, local screenshot paths) / known limits or
  open owner questions. Note docs-only PRs skip CI.
- Owner reviews screenshots/mockups before a visual PR is merged. Don't commit local emulator
  screenshots, APKs, or scratch reports (`build/`, `.cache/`); reference them as local evidence.
  Never use bare `git stash pop/drop/clear` in shared worktrees — use a WIP commit if you must set
  work aside.
- Leave the repo clean of unintended tracked changes before reporting; report PR URL, changed
  files, validation run, and anything still pending.

## 7. Other repetitive practices

- Build debug APK -> copy to `build/test-apks/<descriptive-name>.apk` -> record size/SHA-256 in
  report/PR when the owner may install it on a phone.
- Visual/widget changes: run focused layout/renderer tests, assemble debug APK, verify on the
  headless emulator with seeded fixture(s) and both cover/coverless states where relevant, compare
  against mockup, and list unverified device/launcher sizes explicitly.
- Release PR pattern: one PR with `CHANGELOG.md` section + `app/build.gradle.kts` version bump,
  commit title `chore: release vX.Y.Z`; merge triggers the release workflow only when the owner
  merges it.
- For big features, check existing `build/emu-*/REPORT.md` / PR bodies in neighboring worktrees for
  prior decisions and include files touched, tests, evidence, and open questions in your report.
- Keep generated previews/mockups/rules synced with released visuals; follow-up visual tweaks
  need their own PR/release approval, not a silent version bump.

## 8. Reference worktree files (local, untracked; may be removed later)

Relative to `C:\Users\cutie\orca\workspaces\android-koreader-companion\`:

- `book-widget/build/emu-book-widget/REPORT.md` — Book Edge build/render mapping, test counts,
  seeded states, platform limits, open questions.
- `book-widget/build/emu-book-widget/ui.ps1` — PowerShell ADB UI dump/tap/screenshot helper.
- `book-widget/build/emu-book-widget/fixture/` —
  `make_state_progress.py`, `make_db.py`, `make_epub.py`, `make_cover.ps1`,
  `settings.reader.lua`, `statistics.sqlite3`, sample EPUBs.
- `book-widget/build/emu-book-widget/fix-report.md` — resize-mode/ribbon fix verification notes
  (historical config Activity behavior, removed later).
- `book-widget/build/emu-book-widget/widthonly-height-report.md` —
  `GlanceAppWidgetManager.getAppWidgetSizes` evidence (266.2857×108.95238, 172.19048×108.95238)
  and width-only baseline semantics.
- `book-widget/build/emu-book-widget/resize-mode/REPORT.md` — per-instance mode/config emulator
  steps (historical), reconfigure entry, screenshot paths.
- `book-widget/build/emu-book-widget/full-gradle-final-pass2.log` — full test/build counts
  including known Windows-only data failure.
- `book-edge-bubble-android/build/emu-book-widget/bubble/ui.ps1` and screenshots —
  outside-bubble verification, 22/67/96% comparisons.
- `book-edge-option-a/build/emu-book-widget/option-a/prefs.pb` — pulled DataStore evidence of SAF
  tree URIs (`KOREADER`, `BOOKS`) and historical per-widget prefs.
- `book-edge-option-b/build/emu-book-widget/option-b/` — light/dark wallpaper outline and composite
  screenshots (`outline-light.png`, `outline-dark.png`, `composite-*.png`).
- `compact-widget-option-c/build/emu-v9/make_db.py`, `ui-saf.xml` — second fixture example and
  DocumentsUI picker dump (`USE THIS FOLDER`).
- `compact-widget-mockups/.cache/book-edge-concept/pixel-perfect/tools/` — `render-edge.ps1`,
  `compare.ps1`, `measure-fonts.ps1`, `TOOLS.md` (headless Edge rendering/gotchas).
- `book-edge-title-time/build/pr-body.md` — headless emulator verification note.
- `test-apks/build/test-apks/REPORT.md` — debug APK build/SHA-256 reporting example.
- `worker-playbook/mockups/` and `mockups/book-edge.html`/`book-edge.md` — tracked mockup and rules.
