package org.lumio.media.playback.media3.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.di.Media3Engine
import org.lumio.media.playback.media3.Media3PlaybackEngine
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackMedia3Module {

    @Binds
    @Singleton
    @Media3Engine
    abstract fun bindMedia3PlaybackEngine(
        impl: Media3PlaybackEngine,
    ): PlaybackEngine
}
