package org.prauga.equalizer.audio

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.prauga.equalizer.R
import org.prauga.equalizer.common.ApplicationScope
import timber.log.Timber

/**
 * After a restart, offers to turn the equalizer back on if it was on.
 *
 * Android 15 does not let a boot receiver start a media-playback foreground service, so this posts
 * a notification instead; tapping it is a user action, which may start the service.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var equalizer: EqController

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        scope.launch {
            try {
                if (equalizer.wasOn()) offerTurnOn(context)
            } finally {
                pending.finish()
            }
        }
    }

    private fun offerTurnOn(context: Context) {
        if (!NotificationAccess.granted(context)) {
            Timber.i("equalizer was on before restart; no notification permission to offer it")
            return
        }
        EqService.createChannel(context)
        val turnOn =
            PendingIntent.getForegroundService(
                context,
                0,
                EqService.intent(context).setAction(EqService.ACTION_TURN_ON),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val notification =
            NotificationCompat.Builder(context, EqService.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_equalizer)
                .setContentTitle(context.getString(R.string.boot_notification_title))
                .setContentText(context.getString(R.string.boot_notification_text))
                .setContentIntent(turnOn)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        try {
            NotificationManagerCompat.from(context).notify(BOOT_NOTIFICATION_ID, notification)
        } catch (error: SecurityException) {
            Timber.i(error, "notification permission revoked before posting")
        }
    }

    private companion object {
        const val BOOT_NOTIFICATION_ID = 2
    }
}
