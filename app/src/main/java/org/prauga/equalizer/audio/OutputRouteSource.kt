package org.prauga.equalizer.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.prauga.equalizer.common.IoDispatcher

/**
 * The output media most likely plays through, kept current as devices come and go.
 *
 * Android does not name the active media route on every supported version, so this picks the device
 * media would normally prefer: Bluetooth, then USB, then wired, then the speaker.
 */
class OutputRouteSource
@Inject
constructor(
    @ApplicationContext context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val audio: AudioManager? = context.getSystemService(AudioManager::class.java)

    fun route(): Flow<OutputRoute> {
        val manager = audio ?: return flowOf(OutputRoute.SPEAKER)
        return callbackFlow {
                val callback =
                    object : AudioDeviceCallback() {
                        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
                            trySend(Unit)
                        }

                        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) {
                            trySend(Unit)
                        }
                    }
                trySend(Unit)
                manager.registerAudioDeviceCallback(callback, null)
                awaitClose { manager.unregisterAudioDeviceCallback(callback) }
            }
            .conflate()
            .map { current(manager) }
            .distinctUntilChanged()
            .flowOn(io)
    }

    private fun current(manager: AudioManager): OutputRoute {
        val types = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type }
        return when {
            types.any { it in BLUETOOTH } -> OutputRoute.BLUETOOTH
            types.any { it in USB } -> OutputRoute.USB
            types.any { it in WIRED } -> OutputRoute.WIRED
            else -> OutputRoute.SPEAKER
        }
    }

    private companion object {
        // Older releases never report the LE audio types, so listing them there is harmless.
        @SuppressLint("InlinedApi")
        val BLUETOOTH =
            setOf(
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
            )
        val USB = setOf(AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE)
        val WIRED = setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET)
    }
}
