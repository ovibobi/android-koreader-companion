package io.github.woxakv.koreadercompanion.app.widget

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import io.github.woxakv.koreadercompanion.app.MainActivity
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.CurrentBookUi
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetBookTapIntentTest {

    private val contentResolver = mockk<ContentResolver>()
    private val packageManager = mockk<PackageManager>()
    private val context = mockk<Context>()

    init {
        every { context.packageName } returns "io.github.woxakv.koreadercompanion"
        every { context.contentResolver } returns contentResolver
        every { contentResolver.getType(any()) } returns "application/epub+zip"
        every { context.packageManager } returns packageManager
        every { packageManager.getLaunchIntentForPackage(any()) } returns null
    }

    private fun book(uri: String?) = CurrentBookUi(
        title = "Test Book",
        author = null,
        coverBitmap = null,
        progressFraction = 0.5f,
        percentLabel = "50% Read",
        currentPage = 50,
        totalPages = 100,
        unitLabel = "Page",
        timeRemainingLabel = null,
        openInKoreaderUri = uri,
        accessNote = null,
        launchIntentPackage = null,
    )

    private fun installKoreader() {
        every { packageManager.getLaunchIntentForPackage("org.koreader.launcher") } answers {
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName("org.koreader.launcher", "org.koreader.launcher.MainActivity")
            }
        }
    }

    @Test
    fun `widget click always targets the trampoline and carries the book URI`() {
        val intent = widgetBookTapIntent(context, book("content://test/Foo.epub"))

        assertEquals(WidgetBookTapActivity::class.java.name, intent.component?.className)
        assertEquals("content://test/Foo.epub", intent.getStringExtra(WidgetBookTapActivity.EXTRA_BOOK_CONTENT_URI))
    }

    @Test
    fun `widget click trampoline intent carries a null URI when there is no book`() {
        val intent = widgetBookTapIntent(context, null)

        assertEquals(WidgetBookTapActivity::class.java.name, intent.component?.className)
        assertNull(intent.getStringExtra(WidgetBookTapActivity.EXTRA_BOOK_CONTENT_URI))
    }

    @Test
    fun `same trampoline intent resolves to the current setting target at tap time`() {
        installKoreader()
        val trampoline = widgetBookTapIntent(context, book("content://test/Foo.epub"))

        val direct = resolveWidgetBookTapTarget(
            context = context,
            bookContentUriString = trampoline.getStringExtra(WidgetBookTapActivity.EXTRA_BOOK_CONTENT_URI),
            tapAction = WidgetTapAction.OPEN_KOREADER,
        )
        val file = resolveWidgetBookTapTarget(
            context = context,
            bookContentUriString = trampoline.getStringExtra(WidgetBookTapActivity.EXTRA_BOOK_CONTENT_URI),
            tapAction = WidgetTapAction.OPEN_FILE,
        )

        assertEquals("org.koreader.launcher", direct.component?.packageName)
        assertEquals(Intent.ACTION_VIEW, file.action)
        assertEquals("content://test/Foo.epub", file.data.toString())
        assertNull(file.`package`)
        assertTrue(direct != file)
    }

    @Test
    fun `tap-time resolution falls back to MainActivity when there is no book and no KOReader`() {
        assertEquals(
            MainActivity::class.java.name,
            resolveWidgetBookTapTarget(context, null, WidgetTapAction.OPEN_KOREADER).component?.className,
        )
        assertEquals(
            MainActivity::class.java.name,
            resolveWidgetBookTapTarget(context, null, WidgetTapAction.OPEN_FILE).component?.className,
        )
    }
}
