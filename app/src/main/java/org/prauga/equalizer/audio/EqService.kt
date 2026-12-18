package org.prauga.equalizer.audio

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.audiofx.AudioEffect
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.prauga.equalizer.MainActivity
import org.prauga.equalizer.R
import org.prauga.equalizer.data.EqStateStore

/**
 * Keeps the equalizer alive while the app is in the background, and listens for music apps telling
 * us they have an audio session.
 *
 * The session receiver is registered here rather than in the manifest on purpose: on Android 12+
 * starting a foreground service from a background broadcast is restricted, but a receiver that is
 * already registered inside a running service can attach an effect without starting anything. It
 * also means this only works once the user has turned the equalizer on, which is the behaviour we
 * want.
 */
@AndroidEntryPoint
class EqService : Service() {

    @Inject lateinit var engine: AudioEngine

    @Inject lateinit var stateStore: EqStateStore

    @Inject lateinit var equalizer: EqController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sessionReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        createChannel(this)
        startForeground(NOTIFICATION_ID, buildNotification(engine.status.value))
        registerSessionReceiver()
        scope.launch {
            engine.status.collect { status -> updateNotification(status) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TURN_OFF -> {
                // Persist first: otherwise the app would switch itself back on the next launch.
                stateStore.savePowerOn(false)
                equalizer.setEnabled(false)
            }
            ACTION_TURN_ON -> {
                stateStore.savePowerOn(true)
                equalizer.setEnabled(true)
            }
            ACTION_BYPASS -> engine.setBypassed(true)
            ACTION_RESUME -> engine.setBypassed(false)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        sessionReceiver?.let { runCatching { unregisterReceiver(it) } }
        sessionReceiver = null
        scope.cancel()
        super.onDestroy()
    }

    private fun registerSessionReceiver() {
        val filter =
            IntentFilter().apply {
                addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
                addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
            }
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0)
                    if (sessionId <= 0) return
                    if (intent.action == AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION) {
                        engine.attach(
                            sessionId = sessionId,
                            packageName = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME),
                        )
                    } else {
                        engine.detach(sessionId)
                    }
                }
            }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        sessionReceiver = receiver
    }

    private fun buildNotification(status: EngineStatus): Notification {
        val openApp =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val text =
            when {
                status.failure != null ->
                    getString(
                        R.string.engine_notification_failed,
                        getString(status.failure.messageRes),
                    )
                status.bypassed -> getString(R.string.engine_notification_bypassed)
                status.global && status.sessions > 0 ->
                    getString(R.string.engine_notification_global)
                status.attachedPackages.isEmpty() -> getString(R.string.engine_notification_waiting)
                else ->
                    getString(
                        R.string.engine_notification_connected,
                        status.attachedPackages.joinToString(),
                    )
            }
        val bypass =
            PendingIntent.getService(
                this,
                2,
                intent(this).setAction(if (status.bypassed) ACTION_RESUME else ACTION_BYPASS),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val turnOff =
            PendingIntent.getService(
                this,
                1,
                intent(this).setAction(ACTION_TURN_OFF),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_equalizer)
            .setContentTitle(getString(R.string.engine_notification_title))
            .setContentText(text)
            .setContentIntent(openApp)
            .addAction(
                0,
                getString(
                    if (status.bypassed) R.string.engine_action_resume
                    else R.string.engine_action_bypass
                ),
                bypass,
            )
            .addAction(0, getString(R.string.engine_action_turn_off), turnOff)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(status: EngineStatus) {
        // Without the notification permission the service still runs; the notification is simply
        // not shown, so there is nothing to report.
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification(status))
        } catch (_: SecurityException) {
            // The grant was revoked between the check and the call.
        }
    }

    companion object {
        /** Stops the equalizer from the notification, without opening the app. */
        const val ACTION_TURN_OFF = "org.prauga.equalizer.action.TURN_OFF"

        /**
         * Passes audio through untouched until [ACTION_RESUME], without turning the service off.
         */
        const val ACTION_BYPASS = "org.prauga.equalizer.action.BYPASS"

        const val ACTION_RESUME = "org.prauga.equalizer.action.RESUME"

        /** Turns the equalizer on from a notification, without opening the app. */
        const val ACTION_TURN_ON = "org.prauga.equalizer.action.TURN_ON"

        const val CHANNEL_ID = "eq_engine"

        fun createChannel(context: Context) {
            val channel =
                NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.engine_notification_channel),
                        NotificationManager.IMPORTANCE_LOW,
                    )
                    .apply {
                        description =
                            context.getString(R.string.engine_notification_channel_description)
                        setShowBadge(false)
                    }
            context
                .getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        /** The intent that starts this service. */
        fun intent(context: Context): Intent = Intent(context, EqService::class.java)
    }
}

private const val NOTIFICATION_ID = 1
