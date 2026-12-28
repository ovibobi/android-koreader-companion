# Widget mockups

This folder keeps HTML mockups of the app's home-screen widgets, kept in sync with the
widgets' actual shipped appearance.

## Practice

- Each mockup in `mockups/` is a self-contained, single-file HTML reference (inline CSS and
  SVG, no external assets, scripts, or network requests) showing the widget as currently
  released, and ships with its matching rules/spec file (e.g. `book-edge.md`) describing
  the widget's concrete layout, typography, colours, and states.
- Whenever a widget's visuals change, update its mockup **and** its rules/spec file in the
  same change set and commit both with the change, so the copies in the repo stay in sync
  with what is actually released.
- Mockups and specs are reference documentation for visual iteration and comparison
  against release screenshots, not generated output. Keep the widget's real layout,
  typography, states, and release version noted in the files.

## Current mockups

- [`book-edge.html`](book-edge.html) + [`book-edge.md`](book-edge.md) — **KOReader — Book
  Edge** widget, current appearance **Option A on the v0.10.1 base** (4x1 cell, transparent
  background): 23% leather-framed artwork panel on the left (cover art, or gold open-book
  icon fallback), hard-cover boards, page block with green fill tracking progress, title
  (1.2x scale), author, time-left (1.5x scale), ribbon at the fore-edge on the fill
  boundary, and an outside-right white two-line speech bubble with left caret holding the
  bold percentage over the smaller current/total page numbers inside the same pill (no
  outside page numbers).
