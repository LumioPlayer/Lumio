package org.lumio.media.playback.libvlc.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.di.LibVlcEngine
import org.lumio.media.playback.libvlc.LibVLCPlaybackEngine
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackLibVLCModule {

    @Binds
    @Singleton
    @LibVlcEngine
    abstract fun bindLibVlcPlaybackEngine(
        impl: LibVLCPlaybackEngine,
    ): PlaybackEngine
}
