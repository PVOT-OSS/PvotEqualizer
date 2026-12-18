package org.prauga.equalizer.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.prauga.equalizer.audio.AudioEngine
import org.prauga.equalizer.audio.DynamicsProcessingEngine
import org.prauga.equalizer.common.DefaultDispatcher

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    fun provideAudioEngine(@DefaultDispatcher dispatcher: CoroutineDispatcher): AudioEngine =
        DynamicsProcessingEngine(dispatcher)
}
