# Book Edge widget rules — Option A (v0.10.1 base)

Companion spec for [`book-edge.html`](book-edge.html), describing the current
**KOReader — Book Edge** home-screen widget appearance (v0.10.1 base + Option A two-line
bubble). Both files are kept in sync with
the shipped implementation (`BookEdgeLayout.kt`, `BookEdgeRenderer.kt`,
`BookEdgeWidgetContent.kt`) and the Option A emulator screenshots. Update the mockup and this
spec together whenever the widget's visuals change and a release is made.

## Cell and book geometry

- **Transparent background**: no card, no fill behind the widget; only the book, outside
  two-line percentage/page-numbers speech bubble are drawn over the launcher wallpaper.
- **Book fills the allocated cell**: book width = `0.99 × cell width − right gutter`;
  book height = `0.98 × cell height`; vertically centred. The book + right gutter block is
  horizontally centred in the cell.
- **Width-only resize**: height, typography, spine/cover, boards, page height, ribbon, and
  bubble scale stay tied to the granted cell height; the book, pages, and text width flex
  with the granted cell width. Height font growth:
  `heightScale = 1 + (heightDp / 72 − 1) × 1.75`.
- **Left artwork panel**: `min(23% of book width, 106% of book height)`, capped at `35%`
  of book width. The hinge is `7.8%` of the left section (minimum 1.5 dp); the leather
  spine is the remainder.
- **Artwork panel inset** inside the leather spine: `5.5%` top, `5.5%` right, `7.5%`
  bottom, `7%` left; rounded-left cover window with radii
  `38% 5% 5% 38% / 36% 5% 5% 36%`.
  - With cover art: the real book cover bitmap is centre-cropped into the window.
  - Without cover art (e.g. a PDF with no cover): leather panel with a centred gold
    embossed open-book icon, icon size `min(66% of panel width, 46% of panel height)`.
- **Hard-cover boards**: top and bottom boards are `7.1%` of book height; fore-edge
  overhang is `6.2%`; board lap under the hinge is `1.1%`. Boards start under the hinge,
  extend to the rounded right edge, and overhang the straight page edge.
- **Pages**: sit between the boards, ending at the right fore-edge overhang. Straight edges;
  no card or rounded page corners.

## Typography

All main text uses the serif face (`Noto Serif` on Android) at normal weight. Sizes are
derived at the 250×72 dp reference and then scaled by `heightScale` for taller cells.
Floors/caps are legibility clamps in dp/sp.

| Field | Base size | Multiplier | Clamp | Notes |
| --- | --- | --- | --- | --- |
| Title | `min(pagesW × 0.046, pagesH × 0.311)` | `1.2×` baseline | 8–24 sp before 1.2× | Up to 2 lines, ellipsized; line-height factor 1.34 |
| Author | `min(pagesW × 0.0275, pagesH × 0.176)` | 1× | 4.4–13 sp | Uppercase, tracked caps ≈ `0.16em`; line-height factor 1.35 |
| Time left | `min(pagesW × 0.0235, pagesH × 0.150)` | `1.5×` baseline | 4.2–11 sp before 1.5× | Compact form, e.g. `7h 33m left`; line-height factor 1.35 |
| Percentage bubble | `10.5 sp × heightDp / 72` | 1× | 10.5–13 sp | Bold sans-serif, black on white pill; percentage line-height 1, page numbers `0.50em` line-height 1.05 |

- Title (1.2×), author, and time-left (1.5×) are printed on the pages, in the text column
  to the left of the ribbon, centred vertically in the pages block. Text column padding:
  `6.5%` left and `2%` right of the available text-box width.
- Gap between title → author and author → time: `clamp(pagesH × 0.013, 1 dp, 8 dp)`;
  author top padding `pagesH × 0.007`.
- Missing author/time/page fields are omitted. With no book (empty state), progress, ribbon,
  bubble, and page numbers are hidden and the setup message uses the page text area.
- Text colours: title `#15190A`, author `#161A0B`, time `#242A17`, and both bubble lines
  `#111111` (no outline/shadow on the page numbers).

## Progress, ribbon, bubble, and page numbers

- **Green fill**: starts at the top of the page block and fills down to
  `progressFraction × pagesHeight`; cream remains below. Boundary line between green and
  cream is `max(0.22 dp, 0.003 × pagesHeight)` in `#4E5530`.
- **Ribbon bookmark**: at the far-right fore-edge of the pages (right gap `1%` of pages
  width, left gap `0.6%`). Top edge sits exactly on the green/cream fill boundary.
  Reference height is `45%` of pages height; width is `0.72 ×` reference height. Height
  shrinks to fit the cream space below the boundary (minus bottom gap `4.6%` of pages
  height) and is hidden if under 1 dp. V-notch at `72%` of height.
- **Two-line percentage/page-numbers bubble is OUTSIDE right**, never inside the pages:
  white rounded speech-bubble pill with a black border
  (`clamp(percentFont × 0.05, 1.2 dp, 2 dp)`), bold black sans percentage (`67%`) on the
  top line and the combined `current / total` page numbers (`412 / 615`, hidden when the
  book has no page count) as a smaller centered second line (`0.50em`, bold black, no
  outline/shadow) inside the same pill. Padding `0.24em` vertical / `0.46em` horizontal,
  line gap `0.10em`, percentage line-height `1`, page-numbers line-height `1.05`; height =
  percentage line + gap + page-numbers line + paddings + border, i.e. `29.765 dp` at
  266×109 dp (`~29.8 dp`; without page numbers the second line is omitted). Width =
  `max(percentage text width, page-numbers text width)` + 8% text slack (min 1.5 dp) +
  paddings + border; if that overflows the cell (e.g. 4-digit page numbers), horizontal
  padding shrinks down to `0.16em` (and the pill shifts left if still needed) so the line
  still fits without ellipsis/clipping. Soft shadow `0 1px 2px rgba(0,0,0,.28)`.
- **Caret** on the bubble's left edge points at the pages fore-edge with its apex anchored
  there: width `0.58em`, half-height `0.42em`, inset `clamp(0.10 × bubble height, 1 dp,
  2 dp)` into the pill.
- Bubble vertical centre follows the fill boundary, clamped to `2%..98%` of pages height,
  and its top is kept inside the widget cell (`0 .. heightDp − bubbleHeight`).
- **Right gutter** reserved beside the book for the outside two-line bubble:
  `percentFont × 3.4` (the old page-number widening is gone).

## Materials and colours

- **Leather spine**: dark green `#1C2A19`, gradient `160deg` `#2B3B26 → #1B2818 55% →
  #101A0F`, soft green highlight top-left, deep shade bottom-right, pebble grain and
  inset top/bottom shadows.
- **Gold hinge**: layered gold strip `#F0DA9E / #D8B774 / #9E7E42` with dark edges
  `#090C02 / #0A0F06` and a dark-green lip `#202C19 / #3A482E`; thin highlight at 23%.
- **Hard-cover boards**: cream-sage highlight `#D9DEC0 / #D4D9B7` across the top, sage
  sides `#A6AD83 / #B5BC92 / #A2AA81 / #818960 / #7C8557 / #7B8255`, shadow
  `#5A5F3D / #3D4227`, dark outline `rgba(4,6,1,.92)`, fine grain.
- **Pages**: green fill `#727D4B → #87915E 54.3% → #9AA36F`; cream
  `#EFE2C3 → #E8D7B7 13.8% → #E5D3B2 50% → #D9C5A4`; fine horizontal page rules every
  `9.2%` of pages height at 62% group opacity; subtle paper fibre noise and inset edge
  shadows.
- **Ribbon**: gradient `105deg` `#374D38 → #243828 16% → #1B2A1B 46% → #152216 78% →
  #0B130C`, woven texture and top sheen; drop shadow `2px 3px 2px rgba(10,10,4,.5)`.
- **Coverless fallback**: leather `145deg` `#243820 → #182714 55% → #0D160C` with gold
  icon gradient `#F7E9C0 → #E2C17F 42% → #D0A75E 75% → #9C7740`.

## Current example in the mockup

- 4×1 cell, transparent background; sample book *The Name of the Wind* by Patrick
  Rothfuss, `7h 33m left`; the outside bubble shows `67%` over `412 / 615` inside one
  white pill.
- Two states are shown: normal cover art and the gold open-book icon fallback.
- The mockup cell is 260.8×108.8 dp, matching the v0.10.1 4×1 emulator screenshot.

## Approximate / visual-only in the HTML mockup

- Cover art is a representative inline SVG illustration; the Android widget centre-crops
  the user's real cover bitmap.
- Android's `Noto Serif` is approximated by the local serif stack (`Noto Serif`, Times New
  Roman, Liberation Serif) and CSS line-boxes approximate Android text metrics.
- Leather/board/paper grain, noise, and radial glows are CSS approximations of the
  Canvas-rendered textures.
- The speech-bubble caret outline is built with CSS triangles; Android strokes the union
  of the pill and caret as one path.
- Values are given at the mockup's 260.8×108.8 dp baseline; other cell widths/heights flex
  according to the rules above.
