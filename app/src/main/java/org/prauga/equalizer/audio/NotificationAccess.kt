package org.prauga.equalizer.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.prauga.equalizer.common.IoDispatcher

/** Whether the service's notification can be shown, asked off the main thread. */
class NotificationAccess
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    suspend fun shown(): Boolean =
        withContext(io) { NotificationManagerCompat.from(context).areNotificationsEnabled() }

    /** Whether the runtime permission still has to be asked for. */
    suspend fun needsPermission(): Boolean = withContext(io) { !granted(context) }

    companion object {
        fun granted(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
    }
}
