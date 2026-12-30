package org.prauga.equalizer.audio

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.prauga.equalizer.common.IoDispatcher
import timber.log.Timber

/**
 * The names people know apps by, for the packages that shared an audio session. A package this app
 * cannot see keeps its package name.
 */
@Singleton
class AppLabels
@Inject
constructor(
    @ApplicationContext context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val packageManager: PackageManager = context.packageManager
    private val cache = ConcurrentHashMap<String, String>()

    suspend fun of(packages: List<String>): List<String> =
        withContext(io) { packages.map { cache.getOrPut(it) { label(it) } } }

    private fun label(packageName: String): String =
        try {
            packageManager
                .getApplicationLabel(packageManager.getApplicationInfo(packageName, 0))
                .toString()
        } catch (error: PackageManager.NameNotFoundException) {
            Timber.d(error, "no label visible for a session's app")
            packageName
        }
}
