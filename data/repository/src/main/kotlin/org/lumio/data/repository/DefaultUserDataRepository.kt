package org.lumio.data.repository

import kotlinx.coroutines.flow.Flow
import org.lumio.data.datastore.LumioDataStore
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultUserDataRepository @Inject constructor(
    private val dataStore: LumioDataStore,
) : UserDataRepository {

    override val userPreferences: Flow<UserPreferences> = dataStore.userPreferences

    override suspend fun setTheme(theme: ThemeConfig) {
        dataStore.setTheme(theme)
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.setDynamicColor(enabled)
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.setPlaybackSpeed(speed)
    }

    override suspend fun setDecoderPriority(priority: DecoderPriority) {
        dataStore.setDecoderPriority(priority)
    }

    override suspend fun setDebugOverlayEnabled(enabled: Boolean) {
        dataStore.setDebugOverlayEnabled(enabled)
    }

    override suspend fun setCrashReportingOptIn(enabled: Boolean) {
        dataStore.setCrashReportingOptIn(enabled)
    }
}
