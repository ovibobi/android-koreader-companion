package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.CurrentBookUi
import kotlin.math.roundToInt

// Fixed black-and-white e-ink theme, matching the existing widgets.
private val CompactWidgetTextColor = ColorProvider(day = Color.Black, night = Color.Black)
private val CompactWidgetWhite = ColorProvider(
    day = Color(0xFFFFFFFF),
    night = Color(0xFFFFFFFF),
)

private fun barTextColor(isWhite: Boolean) =
    if (isWhite) CompactWidgetWhite else CompactWidgetTextColor

/**
 * Pure Glance content for the compact 1-row Currently Reading widget,
 * implementing the owner-approved v9 design.
 *
 * Structure: a single Canvas-rendered background bitmap draws the v9
 * silhouette (opaque white card with rounded-left 11 dp / square-right
 * corners), the full-height flush right edge progress bar (track,
 * top-to-bottom black fill and moving white percentage pill plate), and the
 * uninterrupted 1 dp black outer border painted last. Native Glance Text is
 * overlaid on top for
 * crisp title / author / time-left / current page / total pages / percentage,
 * and the cover uses the existing rounded cover bitmap helper.
 *
 * Layout/geometry comes from [compactV9Layout] using the real granted
 * [LocalSize] (the widget uses SizeMode.Exact): 1x1 fallback, 2x1, 3x1, 4x1
 * and 5x1+ typical size classes, plus a 40 dp floor below 56 dp height.
 * The title wraps up to the height-derived max line count (up to 3 lines on
 * comfortable-height boxes, fewer on short ones) with end ellipsis, so long
 * titles use the available vertical space while author/time stay visible.
 * Missing cover expands the middle text left; null author/time (e.g. Mihon)
 * are omitted; 4+ digit current pages shrink to fit the bar text box.
 */
@Composable
fun CompactCurrentlyReadingWidgetContent(
    book: CurrentBookUi?,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier.fillMaxSize(),
    emptyStateMessage: String = "Open KOReader Companion to set up",
) {
    val size = LocalSize.current
    val widthDp = size.width.value
    val heightDp = size.height.value
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val scaledDensity = density * context.resources.configuration.fontScale

    if (book == null) {
        val background = remember(widthDp, heightDp, density) {
            renderCompactV9EmptyBackground(widthDp, heightDp, density)
        }
        val emptyFontSp = if (heightDp < COMPACT_V9_FLOOR_MAX_HEIGHT_DP) 10f else 12f
        Box(
            modifier = modifier.clickable(onClick),
            contentAlignment = Alignment.CenterStart,
        ) {
            Image(
                provider = ImageProvider(background),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
            Text(
                text = emptyStateMessage,
                style = TextStyle(color = CompactWidgetTextColor, fontSize = emptyFontSp.sp),
                maxLines = 1,
                modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 8.dp),
            )
        }
        return
    }

    val sizeSpec = remember(widthDp, heightDp) { compactV9SizeSpec(widthDp, heightDp) }
    val percentText = remember(book.percentLabel) { compactPercentLabel(book.percentLabel) }
    val timeLabel = remember(book.timeRemainingLabel) {
        book.timeRemainingLabel?.let { compactTimeRemainingLabel(it) }
    }
    val percentTextWidthDp = remember(percentText, sizeSpec.percentFontSp, scaledDensity, density) {
        measureBoldTextWidthDp(percentText, sizeSpec.percentFontSp, scaledDensity, density)
    }
    val layout = remember(
        widthDp,
        heightDp,
        book.currentPage,
        book.totalPages,
        percentText,
        percentTextWidthDp,
        book.progressFraction,
        book.coverBitmap != null,
        book.author != null,
        timeLabel != null,
    ) {
        compactV9Layout(
            widthDp = widthDp,
            heightDp = heightDp,
            currentPage = book.currentPage,
            totalPages = book.totalPages,
            percentText = percentText,
            percentTextWidthDp = percentTextWidthDp,
            progressFraction = book.progressFraction,
            hasCover = book.coverBitmap != null,
            hasAuthor = book.author != null,
            hasTimeRemaining = timeLabel != null,
        )
    }
    val background = remember(layout, density) { renderCompactV9Background(layout, density) }

    Box(modifier = modifier.clickable(onClick), contentAlignment = Alignment.TopStart) {
        Image(
            provider = ImageProvider(background),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )

        if (layout.coverVisible) {
            book.coverBitmap?.let { cover ->
                val widthPx = (layout.spec.coverWidthDp * density).roundToInt()
                val heightPx = (layout.spec.coverHeightDp * density).roundToInt()
                val radiusPx = layout.spec.coverCornerRadiusDp * density
                val strokePx = layout.spec.coverStrokeDp * density
                val framedCover = remember(cover, widthPx, heightPx, radiusPx, strokePx) {
                    cover.asAndroidBitmap()
                        .croppedWithRoundedCorners(widthPx, heightPx, radiusPx)
                        .withRoundedFrame(radiusPx, strokePx)
                }
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(start = layout.coverX.dp, top = layout.coverY.dp),
                ) {
                    Image(
                        provider = ImageProvider(framedCover),
                        contentDescription = null,
                        modifier = GlanceModifier
                            .width(layout.spec.coverWidthDp.dp)
                            .height(layout.spec.coverHeightDp.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }

        if (layout.middleTextVisible) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(start = layout.textX.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.width(layout.textWidthDp.dp)) {
                    Text(
                        text = book.title,
                        style = TextStyle(
                            color = CompactWidgetTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = layout.spec.titleFontSp.sp,
                        ),
                        maxLines = layout.titleMaxLines,
                    )
                    if (book.author != null) {
                        Spacer(GlanceModifier.height(layout.spec.titleAuthorGapDp.dp))
                        Text(
                            text = book.author,
                            style = TextStyle(
                                color = CompactWidgetTextColor,
                                fontSize = layout.spec.detailFontSp.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    if (timeLabel != null) {
                        Spacer(
                            GlanceModifier.height(
                                if (book.author != null) {
                                    layout.spec.authorTimeGapDp.dp
                                } else {
                                    layout.spec.titleAuthorGapDp.dp
                                },
                            ),
                        )
                        Text(
                            text = timeLabel,
                            style = TextStyle(
                                color = CompactWidgetTextColor,
                                fontSize = layout.spec.detailFontSp.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        layout.currentText?.let { current ->
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = layout.barTextX.dp, top = layout.currentTopDp.dp),
            ) {
                Text(
                    text = current,
                    style = TextStyle(
                        color = barTextColor(layout.currentIsWhite),
                        fontWeight = FontWeight.Bold,
                        fontSize = layout.currentFontSp.sp,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.width(layout.boxWidthDp.dp),
                )
            }
        }

        layout.totalText?.let { total ->
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = layout.barTextX.dp, top = layout.totalTopDp.dp),
            ) {
                Text(
                    text = total,
                    style = TextStyle(
                        color = barTextColor(layout.totalIsWhite),
                        fontWeight = FontWeight.Bold,
                        fontSize = layout.totalFontSp.sp,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.width(layout.boxWidthDp.dp),
                )
            }
        }

        if (layout.percentText.isNotEmpty()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = layout.pillLeftDp.dp, top = layout.pillTopDp.dp),
            ) {
                Box(
                    modifier = GlanceModifier
                        .width(layout.pillWidthDp.dp)
                        .height(layout.pillHeightDp.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = layout.percentText,
                        style = TextStyle(
                            color = CompactWidgetTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = layout.percentFontSp.sp,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun measureBoldTextWidthDp(
    text: String,
    fontSp: Float,
    scaledDensity: Float,
    density: Float,
): Float {
    if (text.isEmpty()) return 0f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textSize = fontSp * scaledDensity
    }
    return paint.measureText(text) / density.coerceAtLeast(0.1f)
}
