package io.github.woxakv.koreadercompanion.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.CurrentBookUi
import kotlin.math.roundToInt

// Fixed black-and-white e-ink theme, matching the existing widgets.
private val CompactWidgetTextColor = ColorProvider(day = Color.Black, night = Color.Black)
private val CompactProgressTrackColor = ColorProvider(day = Color(0xFFE0E0E0), night = Color(0xFFE0E0E0))

/**
 * Pure Glance content for the new compact 1-row "Option C" Currently Reading
 * widget. Shows the same book-card information as
 * [CurrentlyReadingWidgetContent] in a 1-row layout: cover thumbnail (omitted
 * when unavailable), then three bands:
 *
 * 1. title (one line, ellipsized)
 * 2. author (flexible, ellipsized) + time remaining (no-wrap)
 * 3. progress bar + percent read + page/chapter position
 *
 * Layout mode is picked from the real granted size via
 * [compactWidgetLayoutSpec] (the widget sets SizeMode.Exact): Variant C at
 * heights >= 56 dp (the ~72 dp typical 1-row grant), Variant B tight at
 * 40-55 dp for widths >= 230 dp, and a 4/7-field minimal fallback for
 * 3x1 at 40 dp (see CompactCurrentlyReadingLayout.kt for the documented
 * rationale and the mockup analysis it follows). Missing optional fields
 * (author, time remaining, page total, cover - e.g. Mihon books lack author
 * and time) are omitted rather than showing filler, and the remaining
 * content expands to use their room.
 */
@Composable
fun CompactCurrentlyReadingWidgetContent(
    book: CurrentBookUi?,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier.fillMaxSize().background(WidgetBackgroundColor),
    emptyStateMessage: String = "Open KOReader Companion to set up",
) {
    val size = LocalSize.current
    val layout = remember(size) { compactWidgetLayoutSpec(size.width.value, size.height.value) }
    Row(
        modifier = modifier
            .padding(
                horizontal = layout.horizontalPaddingDp.dp,
                vertical = layout.verticalPaddingDp.dp,
            )
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (book == null) {
            Text(
                text = emptyStateMessage,
                style = TextStyle(
                    color = CompactWidgetTextColor,
                    fontSize = layout.emptyStateFontSizeSp.sp,
                ),
                maxLines = 1,
                modifier = GlanceModifier.fillMaxWidth(),
            )
            return@Row
        }

        when (layout.mode) {
            CompactWidgetLayoutMode.THREE_BAND -> ThreeBandContent(book, layout)
            CompactWidgetLayoutMode.FIELD_COLUMNS -> FieldColumnsContent(book, layout)
            CompactWidgetLayoutMode.MINIMAL -> MinimalContent(book, layout)
        }
    }
}

/**
 * Cover thumbnail on the left, omitted entirely (including its gap) when
 * there is no cover so the text column expands to the full width. The bitmap
 * is cropped/scaled to the layout's exact 2:3 box with rounded corners baked
 * into its alpha channel via the same helper as CurrentlyReadingWidgetContent.
 */
@Composable
private fun CompactCover(book: CurrentBookUi, layout: CompactWidgetLayoutSpec) {
    val cover = book.coverBitmap ?: return
    val density = LocalContext.current.resources.displayMetrics.density
    val widthPx = (layout.coverWidthDp * density).roundToInt()
    val heightPx = (layout.coverHeightDp * density).roundToInt()
    val radiusPx = layout.coverCornerRadiusDp * density
    val roundedCover = remember(cover, widthPx, heightPx, radiusPx) {
        cover.asAndroidBitmap().croppedWithRoundedCorners(widthPx, heightPx, radiusPx)
    }
    Image(
        provider = ImageProvider(roundedCover),
        contentDescription = null,
        modifier = GlanceModifier.width(layout.coverWidthDp.dp).height(layout.coverHeightDp.dp),
        contentScale = ContentScale.Fit,
    )
    Spacer(GlanceModifier.width(layout.coverGapDp.dp))
}

/** Variant C: comfortable three-band, title-first layout. */
@Composable
private fun RowScope.ThreeBandContent(book: CurrentBookUi, layout: CompactWidgetLayoutSpec) {
    CompactCover(book, layout)
    val timeLabel = book.timeRemainingLabel?.let {
        if (layout.narrow) compactTimeRemainingLabel(it) else it
    }
    Column(modifier = GlanceModifier.defaultWeight()) {
        Text(
            text = book.title,
            style = TextStyle(
                color = CompactWidgetTextColor,
                fontWeight = FontWeight.Bold,
                fontSize = layout.titleFontSizeSp.sp,
            ),
            maxLines = 1,
        )
        if (book.author != null || timeLabel != null) {
            Spacer(GlanceModifier.height(2.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                book.author?.let { author ->
                    Text(
                        text = author,
                        style = TextStyle(color = CompactWidgetTextColor, fontSize = layout.detailFontSizeSp.sp),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
                if (book.author != null && timeLabel != null) {
                    Spacer(GlanceModifier.width(4.dp))
                }
                if (timeLabel != null) {
                    Text(
                        text = timeLabel,
                        style = TextStyle(color = CompactWidgetTextColor, fontSize = layout.detailFontSizeSp.sp),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(GlanceModifier.height(3.dp))
        val positionLabel = compactPositionLabel(book.unitLabel, book.currentPage, book.totalPages)
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinearProgressIndicator(
                progress = book.progressFraction,
                modifier = GlanceModifier.defaultWeight().height(layout.barHeightDp.dp),
                color = ColorProvider(day = Color.Black, night = Color.Black),
                backgroundColor = CompactProgressTrackColor,
            )
            Spacer(GlanceModifier.width(3.dp))
            Text(
                text = compactPercentLabel(book.percentLabel),
                style = TextStyle(
                    color = CompactWidgetTextColor,
                    fontWeight = if (layout.percentBold) FontWeight.Bold else FontWeight.Normal,
                    fontSize = layout.percentFontSizeSp.sp,
                ),
                maxLines = 1,
            )
            if (positionLabel != null) {
                Spacer(GlanceModifier.width(3.dp))
                Text(
                    text = positionLabel,
                    style = TextStyle(color = CompactWidgetTextColor, fontSize = layout.detailFontSizeSp.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Variant B tight: 40-55 dp at 4x1/5x1. Cover + [title/author] +
 * [bar/percent] + [time/position]. Fixed 40 dp / 62 dp columns for the
 * progress and detail blocks (Glance has no intrinsic-width columns); long
 * Mihon chapter strings can ellipsize in the 62 dp details column, a
 * documented limitation of the mockup's Variant B.
 */
@Composable
private fun RowScope.FieldColumnsContent(book: CurrentBookUi, layout: CompactWidgetLayoutSpec) {
    CompactCover(book, layout)
    val timeLabel = book.timeRemainingLabel?.let(::compactTimeRemainingLabel)
    val positionLabel = compactPositionLabel(book.unitLabel, book.currentPage, book.totalPages)
    Column(modifier = GlanceModifier.defaultWeight()) {
        Text(
            text = book.title,
            style = TextStyle(
                color = CompactWidgetTextColor,
                fontWeight = FontWeight.Bold,
                fontSize = layout.titleFontSizeSp.sp,
            ),
            maxLines = 1,
        )
        book.author?.let { author ->
            Spacer(GlanceModifier.height(1.dp))
            Text(
                text = author,
                style = TextStyle(color = CompactWidgetTextColor, fontSize = layout.detailFontSizeSp.sp),
                maxLines = 1,
            )
        }
    }
    Spacer(GlanceModifier.width(4.dp))
    Column(modifier = GlanceModifier.width(40.dp)) {
        LinearProgressIndicator(
            progress = book.progressFraction,
            modifier = GlanceModifier.fillMaxWidth().height(layout.barHeightDp.dp),
            color = ColorProvider(day = Color.Black, night = Color.Black),
            backgroundColor = CompactProgressTrackColor,
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = compactPercentLabel(book.percentLabel),
            style = TextStyle(
                color = CompactWidgetTextColor,
                fontWeight = if (layout.percentBold) FontWeight.Bold else FontWeight.Normal,
                fontSize = layout.percentFontSizeSp.sp,
            ),
            maxLines = 1,
        )
    }
    if (timeLabel != null || positionLabel != null) {
        Spacer(GlanceModifier.width(4.dp))
        Column(modifier = GlanceModifier.width(62.dp)) {
            if (timeLabel != null) {
                Text(
                    text = timeLabel,
                    style = TextStyle(color = CompactWidgetTextColor, fontSize = layout.detailFontSizeSp.sp),
                    maxLines = 1,
                )
            }
            if (timeLabel != null && positionLabel != null) {
                Spacer(GlanceModifier.height(1.dp))
            }
            if (positionLabel != null) {
                Text(
                    text = positionLabel,
                    style = TextStyle(color = CompactWidgetTextColor, fontSize = layout.detailFontSizeSp.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 3x1 at 40 dp fallback (considered unsupported for the full 7-field set by
 * the mockup analysis): cover + title + progress bar + percent only. Uses
 * the existing "54% Read" wording (Variant A tight's 4/7 subset).
 */
@Composable
private fun RowScope.MinimalContent(book: CurrentBookUi, layout: CompactWidgetLayoutSpec) {
    CompactCover(book, layout)
    Column(modifier = GlanceModifier.defaultWeight()) {
        Text(
            text = book.title,
            style = TextStyle(
                color = CompactWidgetTextColor,
                fontWeight = FontWeight.Bold,
                fontSize = layout.titleFontSizeSp.sp,
            ),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(2.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinearProgressIndicator(
                progress = book.progressFraction,
                modifier = GlanceModifier.defaultWeight().height(layout.barHeightDp.dp),
                color = ColorProvider(day = Color.Black, night = Color.Black),
                backgroundColor = CompactProgressTrackColor,
            )
            Spacer(GlanceModifier.width(4.dp))
            Text(
                text = book.percentLabel,
                style = TextStyle(
                    color = CompactWidgetTextColor,
                    fontWeight = if (layout.percentBold) FontWeight.Bold else FontWeight.Normal,
                    fontSize = layout.percentFontSizeSp.sp,
                ),
                maxLines = 1,
            )
        }
    }
}
