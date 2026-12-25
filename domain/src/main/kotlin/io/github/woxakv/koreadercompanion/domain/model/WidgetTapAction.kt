package io.github.woxakv.koreadercompanion.domain.model

/**
 * What tapping a currently-reading widget's book does.
 *
 * [OPEN_FILE] keeps the existing behavior: an implicit ACTION_VIEW for the
 * book's content URI, so Android's normal default-app/chooser resolution
 * decides which app handles it. [OPEN_KOREADER] launches KOReader directly
 * via its package launch intent, skipping that chooser; if KOReader isn't
 * installed the tap falls back to [OPEN_FILE].
 */
enum class WidgetTapAction {
    OPEN_KOREADER,
    OPEN_FILE,
    ;

    companion object {
        /** Preserves the pre-setting behavior for existing installs. */
        val DEFAULT = OPEN_FILE
    }
}
