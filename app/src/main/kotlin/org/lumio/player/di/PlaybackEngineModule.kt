package org.lumio.player.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.player.playback.DualPlaybackEngine
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackEngineModule {

    @Binds
    @Singleton
    abstract fun bindPlaybackEngine(
        impl: DualPlaybackEngine,
    ): PlaybackEngine
}
