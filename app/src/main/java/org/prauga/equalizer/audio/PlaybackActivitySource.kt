package org.prauga.equalizer.audio

import android.content.Context
import android.media.AudioManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.prauga.equalizer.common.IoDispatcher

/**
 * Whether any app is playing music, whether or not it shared its session. Android offers no
 * callback for this, so it is polled while collected.
 */
class PlaybackActivitySource
@Inject
constructor(
    @ApplicationContext context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val audio: AudioManager? = context.getSystemService(AudioManager::class.java)

    fun musicActive(): Flow<Boolean> = flow {
        while (true) {
            emit(audio?.isMusicActive == true)
            delay(POLL_MS)
        }
    }
        .distinctUntilChanged()
        .flowOn(io)

    private companion object {
        const val POLL_MS = 2_000L
    }
}
