package org.prauga.equalizer.curve

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.prauga.equalizer.common.IoDispatcher
import timber.log.Timber

/** Reads a document the user picked to import. */
class PresetFileSource
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    sealed interface Result {
        data class Text(val text: String) : Result

        /** The document could not be opened or read. */
        data object Unreadable : Result

        /** The document is far larger than any preset, so it is not read into memory. */
        data object TooLarge : Result
    }

    suspend fun read(uri: Uri): Result =
        withContext(io) {
            try {
                context.contentResolver.openInputStream(uri)?.use(::readCapped) ?: Result.Unreadable
            } catch (error: IOException) {
                Timber.w(error, "could not read the picked document")
                Result.Unreadable
            } catch (error: SecurityException) {
                Timber.w(error, "no access to the picked document")
                Result.Unreadable
            }
        }

    private fun readCapped(stream: InputStream): Result {
        val out = ByteArrayOutputStream()
        val chunk = ByteArray(CHUNK_BYTES)
        var read = stream.read(chunk)
        while (read >= 0 && out.size() <= MAX_BYTES) {
            out.write(chunk, 0, read)
            read = stream.read(chunk)
        }
        return if (out.size() > MAX_BYTES) Result.TooLarge else Result.Text(out.toString(UTF_8))
    }

    private companion object {
        /** AutoEQ's largest exports are a few kilobytes. */
        const val MAX_BYTES = 256 * 1024
        const val CHUNK_BYTES = 8 * 1024
        const val UTF_8 = "UTF-8"
    }
}
