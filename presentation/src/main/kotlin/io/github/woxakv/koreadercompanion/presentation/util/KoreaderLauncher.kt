package io.github.woxakv.koreadercompanion.presentation.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction

/**
 * Builds the same kind of intent a file manager sends when you tap a file:
 * a plain ACTION_VIEW with both the URI and its actual MIME type set, and
 * no explicit target package. Explicitly targeting a guessed KOReader
 * package name (it differs by distribution: org.koreader.launcher vs
 * org.koreader.launcher.fdroid) turned out to be counter-productive - once
 * the user sets a default app for the file type at the OS level, letting
 * Android's normal implicit-intent resolution do its job is both simpler
 * and matches exactly what already works from a file manager.
 *
 * Known limitation, confirmed by direct device testing: KOReader opens to
 * its own home dashboard rather than the reading view when given this
 * content:// URI, even though its manifest declares support for the
 * content scheme and this intent matches that declaration exactly. A
 * side-by-side test with the identical file delivered as a file:// URI
 * opened straight into the book at the correct saved position, so the gap
 * is in KOReader's own content:// resolution, not this intent. We can't
 * send file:// here - Android throws FileUriExposedException for any app
 * targeting API 24+ that puts a file:// URI in a cross-app intent, and
 * there's no other KOReader-side mechanism (checked its manifest: no
 * custom action, deep link, or shortcut exists beyond these two ACTION_VIEW
 * filters). CLEAR_TOP is kept as a harmless best-effort nudge in case a
 * future KOReader release resolves content:// URIs correctly.
 */
fun openInKoreaderIntent(context: Context, bookContentUriString: String): Intent {
    val uri = Uri.parse(bookContentUriString)
    val mimeType = context.contentResolver.getType(uri) ?: "application/epub+zip"

    return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
}

/**
 * Known KOReader Android package names. `org.koreader.launcher` is the
 * standard release package (verified installed on the owner's Palma 2);
 * `org.koreader.launcher.fdroid` is the F-Droid distribution's variant.
 * Tried in order so whichever distribution is installed is found.
 *
 * App-side package visibility is required for `getLaunchIntentForPackage`
 * to see these on Android 11+ - see AndroidManifest.xml's <queries> block.
 */
val KOREADER_PACKAGE_CANDIDATES: List<String> = listOf(
    "org.koreader.launcher",
    "org.koreader.launcher.fdroid",
)

/**
 * Launches KOReader directly, skipping Android's app chooser. Returns null
 * when no known KOReader package is installed (or visible). Uses the
 * package's launcher intent rather than an ACTION_VIEW: KOReader's manifest
 * only exposes plain file/content ACTION_VIEW filters (no deep link or
 * custom action to jump straight to a specific book), and the content:// URI
 * opens its dashboard anyway (see [openInKoreaderIntent]'s doc comment).
 */
fun koreaderLaunchIntent(context: Context): Intent? =
    KOREADER_PACKAGE_CANDIDATES.firstNotNullOfOrNull { packageName ->
        context.packageManager.getLaunchIntentForPackage(packageName)
    }?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

/**
 * Shared tap-intent builder for the currently-reading widgets.
 *
 * - [WidgetTapAction.OPEN_KOREADER]: launches KOReader directly when
 *   installed; if not, falls back to the file intent (and then null, so the
 *   caller can fall back to the companion app).
 * - [WidgetTapAction.OPEN_FILE]: the pre-setting behavior, an implicit
 *   ACTION_VIEW for the book's content URI, which may show Android's app
 *   chooser when no default app is set.
 *
 * Returns null when no book URI is available and KOReader cannot be launched
 * directly, leaving the caller to open its own main screen.
 */
fun bookTapIntent(
    context: Context,
    bookContentUriString: String?,
    tapAction: WidgetTapAction,
): Intent? = when (tapAction) {
    WidgetTapAction.OPEN_KOREADER ->
        koreaderLaunchIntent(context)
            ?: bookContentUriString?.let { openInKoreaderIntent(context, it) }

    WidgetTapAction.OPEN_FILE ->
        bookContentUriString?.let { openInKoreaderIntent(context, it) }
}
