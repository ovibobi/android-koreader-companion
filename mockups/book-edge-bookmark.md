# Book Edge Bookmark widget rules — new separate 9th widget (v0.10.2 base)

Companion spec for [`book-edge-bookmark.html`](book-edge-bookmark.html), describing the new
separate **KOReader — Book edge bookmark** home-screen widget (label
`KOReader - Book edge bookmark`). It is built from the existing Book Edge implementation on the
v0.10.2 base, with the percentage bubble and total/outside page numbers removed and only the
current page number placed in gold on the plain dark-green ribbon bookmark. The existing Book
Edge widget/mockup/rules stay unchanged.

Both files are kept in sync with the implementation in
`BookEdgeBookmarkLayout.kt`, `BookEdgeBookmarkRenderer.kt` (thin wrapper over the unchanged
`BookEdgeRenderer.kt`), `BookEdgeBookmarkWidgetContent.kt`,
`BookEdgeBookmarkGlanceWidget.kt` / `BookEdgeBookmarkWidgetReceiver.kt`, the provider info
`book_edge_bookmark_widget_info.xml`, and the emulator screenshots
(`build/emu-book-widget/bookmark-flip/`). Update the mockup and this
spec together whenever the widget's visuals change.

## Widget identity and wiring

- **Label**: `KOReader - Book edge bookmark` (`widget_book_edge_bookmark_label`).
- **Description**: the book you're currently reading in KOReader, seen from the edge with cover,
  progress, time left and the current page number in gold on the ribbon bookmark.
- **New separate 9th widget**: own Glance widget class/receiver/provider info/preview PNG; the
  original Book Edge widget, Compact Currently Reading and all other widgets are untouched.
  README widget count is nine.
- **Provider info** (same sizing/resizing as Book Edge): default 4×1 / `targetCellWidth=4`,
  `targetCellHeight=1`, `minWidth=250dp`, `minHeight=40dp`, `minResizeWidth=110dp`,
  `minResizeHeight=40dp`, `maxResizeWidth=500dp`, `maxResizeHeight=300dp`,
  `updatePeriodMillis=0`, `resizeMode="horizontal|vertical"`, preview
  `preview_book_edge_bookmark.png` (800×230).
- **Refresh / tap**: registered in `WidgetRefresher.refreshAllWidgets()` and
  `widgetReceivers` (`hasAnyWidget`), and uses the shared `widgetBookTapIntent` trampoline like
  Book Edge.

## Cell and book geometry

- **Transparent background**: no card, no fill behind the widget; only the book is drawn over
  the launcher wallpaper.
- **Full-cell width-only book**: book width = `0.99 × cell width`, horizontally centred with a
  `0.5%` margin on each side (the right bubble gutter is gone); book height = `0.98 × cell
  height`, vertically centred.
- **Width-only resize**: height, typography, spine/cover, boards, page height, ribbon, and
  page-number font stay tied to the granted cell height; the book, pages, and text width flex
  with the granted cell width. Height font growth:
  `heightScale = 1 + (heightDp / 72 − 1) × 1.75`.
- **Left artwork panel**: same baseline proportions as Book Edge at the same cell height —
  `min(23% of baseline Book Edge book width, 106% of book height)`, capped at `35%` of the
  actual book width. The baseline Book Edge book width is
  `250 × 0.99 − bookEdgeBubbleGutter(percentFont)` (`203.3 dp` at the 108.8 dp reference), so
  the panel is `46.759 dp` at 108.8 dp height (the wider pages absorb the removed bubble
  gutter). The hinge is `7.8%` of the left section (minimum `1.5 dp`); the leather spine is the
  remainder.
- **Artwork panel inset** inside the leather spine: `5.5%` top, `5.5%` right, `7.5%` bottom,
  `7%` left; rounded-left cover window with radii
  `38% 5% 5% 38% / 36% 5% 5% 36%`.
  - With cover art: the real book cover bitmap is centre-cropped into the window.
  - Without cover art (e.g. a PDF or coverless EPUB): leather panel with a centred gold
    embossed open-book icon, icon size `min(66% of panel width, 46% of panel height)`.
- **Hard-cover boards**: top and bottom boards are `7.1%` of book height; fore-edge overhang is
  `6.2%`; board lap under the hinge is `1.1%`. Boards start under the hinge, extend to the
  rounded right edge, and overhang the straight page edge.
- **Pages**: sit between the boards, ending at the right fore-edge overhang. Straight edges; no
  card or rounded page corners.

## Typography

All main text uses the serif face (`Noto Serif` on Android) at normal weight, except the bold
gold page number on the ribbon. Sizes are derived at the 250×72 dp reference and then scaled by
`heightScale` for taller cells. Floors/caps are legibility clamps in dp/sp.

| Field | Base size | Multiplier | Clamp | Notes |
| --- | --- | --- | --- | --- |
| Title | `min(pagesW × 0.046, pagesH × 0.311)` | `1.2×` baseline | 8–24 sp before 1.2× | Up to 2 lines, ellipsized; line-height factor 1.34; `#15190A` |
| Author | `min(pagesW × 0.0275, pagesH × 0.176)` | 1× | 4.4–13 sp | Uppercase, tracked caps ≈ `0.16em`; line-height factor 1.35; `#161A0B` |
| Time left | `min(pagesW × 0.0235, pagesH × 0.150)` | `1.5×` baseline | 4.2–11 sp before 1.5× | Compact form, e.g. `7h 33m left`; line-height factor 1.35; `#242A17` |
| Page number on ribbon | `11.2 sp / heightScale(108.8) × heightScale` | 1× | 5.2–16 sp | Gold `#F0DA9E`, serif bold (`FontWeight.Bold`, closest to mock 600), line-height ~1.05; 11.2 sp at the 108.8 dp reference |

- Title (1.2×), author, and time-left (1.5×) are printed on the pages, in the text column to
  the left of the ribbon, centred vertically in the pages block. Text column padding: `6.5%`
  left and `2%` right of the available text-box width (pages width minus ribbon, its side gaps
  and the text pads).
- Gap between title → author and author → time: `clamp(pagesH × 0.013, 1 dp, 8 dp)`; author
  top padding `pagesH × 0.007`.
- Missing author/time/page fields are omitted. With no book (empty state), progress, ribbon,
  and page number are hidden and the setup message uses the full pages text area.
- The percentage bubble, percentage text, total page number and outside page numbers are
  removed entirely (no bubble font, gutter, caret, or outside page-number text).

## Progress, ribbon, and page number

- **Green fill**: starts at the top of the page block and fills down to
  `progressFraction × pagesHeight`; cream remains below. Boundary line between green and
  cream is `max(0.22 dp, 0.003 × pagesHeight)` in `#4E5530`.
- **Ribbon bookmark**: at the far-right fore-edge of the pages (right gap `1%` of pages width,
  left gap `0.6%`). Reference height is
  `45%` of pages height. Width is `0.72 × reference height × 1.147` (Option A slightly widened:
  `33.998 dp ≈ 34 dp` at the 108.8 dp reference vs Book Edge's `29.641 dp`); it widens further
  if needed to fit the measured current page text plus `0.35em` horizontal padding on each side,
  capped at `55%` of pages width.
- **70% flip rule** (constant `BOOK_EDGE_BOOKMARK_FLIP_THRESHOLD = 0.70`):
  - **Below 70% (hanging)**: top edge sits exactly on the green/cream fill boundary and the
    ribbon hangs downward. Height is `min(45% pagesH, availableBelow)`, where
    `below = (1 − progress) × pagesH`, `gap = 4.6% × pagesH`, and
    `availableBelow = below − gap` when `below > gap`, otherwise `below`. Hidden if under
    `1 dp`. V-notch at `72%` from the top (`28%` from the bottom). At the 108.8 dp reference:
    22%/50% → `41.2 dp`, 67% → `26.0 dp`, 69% → `24.2 dp` (last hanging).
  - **At/above 70% (flipped)**: the ribbon flips so its **bottom** edge sits on the fill
    boundary and it extends **upward** into the green filled area at the full reference length
    (`45% × pagesH ≈ 41.2 dp` at the 108.8 dp reference), with an inverted V-notch at the top
    (`28%` of height from the top). No shrink/stub; the ribbon is always rendered from 70% to
    100% and stays inside the page block. Length jumps at the threshold (`41.2 dp` flipped vs
    `24.2 dp` at 69%, or `23.2 dp` if 70% were still hanging).
- **Ribbon appearance**: plain Book Edge dark-green gradient
  `105deg` `#374D38 → #243828 16% → #1B2A1B 46% → #152216 78% → #0B130C`, woven texture and top
  sheen, drop shadow `2px 3px 2px rgba(10,10,4,.5)` (mirrored vertically when flipped: sheen at
  the bottom boundary edge and drop shadow `2px -3px`). **No gold trim**, side hairlines, rule
  under the number, or other gold accent is added.
- **Current page number ONLY**: the current page label (`bookEdgePageNumberLabel(page,
  totalPages)`, null when total pages is unknown/≤ 0) is rendered as native Glance serif
  `Text` in solid gold `#F0DA9E` (the widget's existing gold accent tone; Glance Text has no
  gradient support). It is centred horizontally on the ribbon and stays upright in both states.
  - **Hanging (below 70%)**: vertically centred in the ribbon body above the bottom V-notch —
    top padding `0.14em` of the page font, bottom padding `22%` of the ribbon height.
  - **Flipped (at/above 70%)**: top padding `20%` of the ribbon height, bottom padding `8%` of
    the ribbon height, so the number sits clear of the inverted V-notch at the top and is
    visible at 70%, 75%, 90%, 96% and 99%.
  No total pages are shown anywhere.
- **Page number visibility**: the page number is hidden (`showPageNumber = false`) whenever the
  ribbon is hidden (`showProgress = false` or ribbon height under `1 dp`), there is no page
  count, the measured text is wider than the ribbon minus `0.35em` padding each side, or the
  usable ribbon body is shorter than the number line (`1.05 × pageFont × fontScale`). For the
  flipped `>= 70%` ribbon the full-height body fits the number line at normal font scale, so
  the gold number is always shown from 70% to 100% (no hidden near-100% stub). Below 70% the
  hanging ribbon can still shrink too short to fit the number at very large font scales and is
  hidden then; the ribbon itself still renders while its height is at least `1 dp`.

## Materials and colours

- **Leather spine**: dark green `#1C2A19`, gradient `160deg` `#2B3B26 → #1B2818 55% →
  #101A0F`, soft green highlight top-left, deep shade bottom-right, pebble grain and inset
  top/bottom shadows.
- **Gold hinge**: layered gold strip `#F0DA9E / #D8B774 / #9E7E42` with dark edges
  `#090C02 / #0A0F06` and a dark-green lip `#202C19 / #3A482E`; thin highlight at 23%.
- **Hard-cover boards**: cream-sage highlight `#D9DEC0 / #D4D9B7` across the top, sage sides
  `#A6AD83 / #B5BC92 / #A2AA81 / #818960 / #7C8557 / #7B8255`, shadow `#5A5F3D / #3D4227`,
  dark outline `rgba(4,6,1,.92)`, fine grain.
- **Pages**: green fill `#727D4B → #87915E 54.3% → #9AA36F`; cream
  `#EFE2C3 → #E8D7B7 13.8% → #E5D3B2 50% → #D9C5A4`; fine horizontal page rules every
  `9.2%` of pages height at 62% group opacity; subtle paper fibre noise and inset edge shadows.
- **Ribbon**: gradient `105deg` `#374D38 → #243828 16% → #1B2A1B 46% → #152216 78% →
  #0B130C`, woven texture and top sheen; drop shadow `2px 3px 2px rgba(10,10,4,.5)` when
  hanging, mirrored `2px -3px` with the sheen at the bottom edge when flipped.
- **Page number**: gold `#F0DA9E` on the dark-green ribbon; no shadow/outline baked on Android.
- **Coverless fallback**: leather `145deg` `#243820 → #182714 55% → #0D160C` with gold icon
  gradient `#F7E9C0 → #E2C17F 42% → #D0A75E 75% → #9C7740`.

## Current examples in the mockup

- 4×1 cell, transparent background; sample book *The Name of the Wind* by Patrick Rothfuss,
  `7h 33m left`; gold page numbers `193` (67%), `63` (22%), `424` (69%, last hanging) and
  `431` (70%, flipped up) / `276` (96%, flipped up, number visible). No percentage bubble,
  no total pages, no outside page numbers.
- States shown: cover art, gold open-book icon fallback, 22% / 67% / 69% hanging and
  70% / 96% flipped on light and dark wallpapers.
- The mockup cell is 260.8×108.8 dp (the 3-column emulator grant), matching the v0.10.2 base
  and the emulator verification screenshots.

## Approximate / visual-only in the HTML mockup

- Cover art is a representative inline SVG illustration; the Android widget centre-crops the
  user's real cover bitmap.
- Android's `Noto Serif` is approximated by the local serif stack (`Noto Serif`, Times New
  Roman, Liberation Serif) and CSS line-boxes approximate Android text metrics.
- The mockup uses solid `#F0DA9E` for the page number, matching the Android implementation
  (Glance Text has no gold gradient support; the earlier preview gradient is not implemented).
- Leather/board/paper grain, noise, and radial glows are CSS approximations of the
  Canvas-rendered textures.
- Values are given at the mockup's 260.8×108.8 dp baseline; other cell widths/heights flex
  according to the rules above.
