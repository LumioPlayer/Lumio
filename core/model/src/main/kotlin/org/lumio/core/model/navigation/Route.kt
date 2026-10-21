package org.lumio.core.model.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface Route {
    @Serializable
    data object Onboarding : Route

    @Serializable
    data object Home : Route

    @Serializable
    data class Library(val category: String? = null) : Route

    @Serializable
    data object Videos : Route

    @Serializable
    data object Audio : Route

    @Serializable
    data object Profile : Route


    @Serializable
    data class Folder(val folderId: String, val title: String) : Route

    @Serializable
    data object Folders : Route

    @Serializable
    data class Player(
        val mediaItemId: String,
        val isAudio: Boolean? = null,
        val startOver: Boolean = false,
        val suppressResumePrompt: Boolean = false,
        val isExternal: Boolean = false,
    ) : Route

    @Serializable
    data class Playlist(val playlistId: String) : Route

    @Serializable
    data object Playlists : Route

    @Serializable
    data object Favorites : Route

    @Serializable
    data object History : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object Customize : Route

    @Serializable
    data class Search(val initialQuery: String = "", val filter: String? = null) : Route

    @Serializable
    data class Diagnostics(val mediaItemId: String? = null) : Route
}
