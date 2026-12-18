package org.prauga.equalizer

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.prauga.equalizer.audio.AudioEngine
import org.prauga.equalizer.audio.DynamicsProcessingEngine
import org.prauga.equalizer.common.ApplicationScope
import org.prauga.equalizer.common.DefaultDispatcher
import org.prauga.equalizer.common.IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @IoDispatcher fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(
        @DefaultDispatcher dispatcher: CoroutineDispatcher
    ): CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)

    @Provides
    @Singleton
    fun provideAudioEngine(@DefaultDispatcher dispatcher: CoroutineDispatcher): AudioEngine =
        DynamicsProcessingEngine(dispatcher)
}
