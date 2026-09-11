package org.lumio.media.playback.api.di

import javax.inject.Qualifier

/**
 * Qualifier annotation for the primary Google Media3 (ExoPlayer) playback engine.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class Media3Engine

/**
 * Qualifier annotation for the secondary VideoLAN LibVLC playback engine.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class LibVlcEngine
