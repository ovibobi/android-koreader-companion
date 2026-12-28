# Widget mockups

This folder keeps HTML mockups of the app's home-screen widgets, kept in sync with the
widgets' actual shipped appearance.

## Practice

- Each mockup in `mockups/` is a self-contained, single-file HTML reference (inline CSS and
  SVG, no external assets, scripts, or network requests) showing the widget as currently
  released.
- Whenever a widget's visuals change, update its mockup in the same change set and commit
  the updated mockup with the change, so the copy in the repo stays in sync with what is
  actually released.
- Mockups are reference documentation for visual iteration and comparison against release
  screenshots, not generated output. Keep the widget's real layout, typography, states, and
  release version noted in the file.

## Current mockups

- [`book-edge.html`](book-edge.html) — **KOReader — Book Edge** widget, current released
  appearance **v0.10.1** (4x1 cell, transparent background): 23% leather-framed artwork
  panel on the left (cover art, or gold open-book icon fallback), hard-cover boards, page
  block with green fill tracking progress, title (1.2x scale), author, time-left (1.5x
  scale), ribbon at the fore-edge on the fill boundary, outside-right white percentage
  speech bubble with left caret, and outlined white serif current/total page numbers
  stacked under the bubble.
