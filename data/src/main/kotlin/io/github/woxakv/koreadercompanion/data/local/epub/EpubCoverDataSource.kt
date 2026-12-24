package io.github.woxakv.koreadercompanion.data.local.epub

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreadercompanion.core.coroutines.DispatcherProvider
import io.github.woxakv.koreadercompanion.data.local.cover.CoverImageProcessor
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.InputStream
import javax.inject.Inject

class EpubCoverDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatcherProvider: DispatcherProvider,
) {
    suspend fun extractTitle(documentFile: DocumentFile): String? = withContext(dispatcherProvider.io) {
        EpubCoverExtractor.extractTitle { openStream(documentFile) }
    }

    suspend fun extractCoverBytes(documentFile: DocumentFile): ByteArray? = withContext(dispatcherProvider.io) {
        val raw = EpubCoverExtractor.extractCoverBytes { openStream(documentFile) } ?: return@withContext null
        CoverImageProcessor.downsample(raw)
    }

    private fun openStream(documentFile: DocumentFile): InputStream =
        context.contentResolver.openInputStream(documentFile.uri)
            ?: throw FileNotFoundException(documentFile.uri.toString())
}
