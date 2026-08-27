package org.lumio.data.repository

import kotlinx.coroutines.flow.Flow
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences

interface UserDataRepository {
    val userPreferences: Flow<UserPreferences>
    suspend fun setTheme(theme: ThemeConfig)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setPlaybackSpeed(speed: Float)
    suspend fun setDecoderPriority(priority: DecoderPriority)
    suspend fun setDebugOverlayEnabled(enabled: Boolean)
    suspend fun setCrashReportingOptIn(enabled: Boolean)
}
