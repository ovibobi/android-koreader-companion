package io.github.woxakv.koreadercompanion.presentation.util

import android.content.Context
import android.content.Intent
import android.content.ContentResolver
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class KoreaderLauncherTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `builds a plain view intent with the URI and MIME type set, no target package`() {
        val intent = openInKoreaderIntent(context, "content://test/Foo.epub")

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("content://test/Foo.epub", intent.data.toString())
        // No content provider is registered for "test" in this test, so the
        // fallback default applies; a real content:// URI from our SAF grant
        // reports its own type, same as a file manager would query.
        assertEquals("application/epub+zip", intent.type)
        assertNull(intent.`package`)
    }

    @Test
    fun `grants read permission to whichever app the system resolves this to`() {
        val intent = openInKoreaderIntent(context, "content://test/Foo.epub")

        val hasGrantFlag = intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
        assertEquals(true, hasGrantFlag)
    }

    @Test
    fun `requests a fresh dispatch rather than resuming an existing instance`() {
        val intent = openInKoreaderIntent(context, "content://test/Foo.epub")

        val hasClearTopFlag = intent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP != 0
        assertEquals(true, hasClearTopFlag)
    }

    private class TapIntentFixture {
        val contentResolver = mockk<ContentResolver>()
        val packageManager = mockk<PackageManager>()
        val context = mockk<Context>()

        init {
            every { context.contentResolver } returns contentResolver
            every { contentResolver.getType(any()) } returns "application/epub+zip"
            every { context.packageManager } returns packageManager
            every { packageManager.getLaunchIntentForPackage(any()) } returns null
        }

        fun installKoreader(packageName: String) {
            every { packageManager.getLaunchIntentForPackage(packageName) } answers {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClassName(packageName, "$packageName.MainActivity")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }
    }

    @Test
    fun `open file mode builds the file view intent even when KOReader is installed`() {
        val fixture = TapIntentFixture()
        fixture.installKoreader("org.koreader.launcher")

        val intent = bookTapIntent(fixture.context, "content://test/Foo.epub", WidgetTapAction.OPEN_FILE)

        assertNotNull(intent)
        assertEquals(Intent.ACTION_VIEW, intent!!.action)
        assertEquals("content://test/Foo.epub", intent.data.toString())
        assertEquals("application/epub+zip", intent.type)
        assertNull(intent.`package`)
    }

    @Test
    fun `open KOReader mode launches the KOReader package directly`() {
        val fixture = TapIntentFixture()
        fixture.installKoreader("org.koreader.launcher")

        val intent = bookTapIntent(fixture.context, "content://test/Foo.epub", WidgetTapAction.OPEN_KOREADER)

        assertNotNull(intent)
        assertEquals(Intent.ACTION_MAIN, intent!!.action)
        assertTrue(intent.hasCategory(Intent.CATEGORY_LAUNCHER))
        assertEquals("org.koreader.launcher", intent.component?.packageName)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun `open KOReader mode tries the F-Droid package when the standard package is absent`() {
        val fixture = TapIntentFixture()
        fixture.installKoreader("org.koreader.launcher.fdroid")

        val intent = bookTapIntent(fixture.context, "content://test/Foo.epub", WidgetTapAction.OPEN_KOREADER)

        assertNotNull(intent)
        assertEquals("org.koreader.launcher.fdroid", intent!!.component?.packageName)
    }

    @Test
    fun `open KOReader mode falls back to the file intent when KOReader is not installed`() {
        val fixture = TapIntentFixture()

        val intent = bookTapIntent(fixture.context, "content://test/Foo.epub", WidgetTapAction.OPEN_KOREADER)

        assertNotNull(intent)
        assertEquals(Intent.ACTION_VIEW, intent!!.action)
        assertEquals("content://test/Foo.epub", intent.data.toString())
        assertNull(intent.`package`)
    }

    @Test
    fun `open KOReader mode still launches KOReader when there is no book URI`() {
        val fixture = TapIntentFixture()
        fixture.installKoreader("org.koreader.launcher")

        val intent = bookTapIntent(fixture.context, null, WidgetTapAction.OPEN_KOREADER)

        assertNotNull(intent)
        assertEquals("org.koreader.launcher", intent!!.component?.packageName)
    }

    @Test
    fun `returns null when there is no book URI and KOReader cannot be launched`() {
        val fixture = TapIntentFixture()

        assertNull(bookTapIntent(fixture.context, null, WidgetTapAction.OPEN_KOREADER))
        assertNull(bookTapIntent(fixture.context, null, WidgetTapAction.OPEN_FILE))
    }

    @Test
    fun `koreaderLaunchIntent returns null when no known KOReader package is installed`() {
        val fixture = TapIntentFixture()

        assertNull(koreaderLaunchIntent(fixture.context))
    }

    @Test
    fun `koreaderLaunchIntent adds NEW_TASK to the launch intent`() {
        val fixture = TapIntentFixture()
        fixture.installKoreader("org.koreader.launcher")

        val intent = koreaderLaunchIntent(fixture.context)

        assertNotNull(intent)
        assertTrue(intent!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }
}
