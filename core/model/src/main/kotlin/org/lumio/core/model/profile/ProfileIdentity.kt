package org.lumio.core.model.profile

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class AvatarPreset(
    val id: String,
    val name: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val emoji: String,
)

object ProfileIdentity {
    private val adjectives = listOf(
        "Cosmic", "Velvet", "Neon", "Midnight", "Retro",
        "Solar", "Mystic", "Echo", "Aura", "Golden",
        "Cyber", "Astral", "Starlight", "Quantum", "Lunar", "Electric"
    )

    private val nouns = listOf(
        "Cinephile", "Audiophile", "Director", "Voyager", "Melody",
        "Wave", "Reel", "Explorer", "Listener", "Conductor",
        "Nomad", "Streamer", "Horizon", "Soundwave", "Prism"
    )

    val Presets = listOf(
        AvatarPreset("avatar_1", "Director", 0xFF27272A, 0xFF18181B, "DIRECTOR"),
        AvatarPreset("avatar_2", "Audiophile", 0xFF27272A, 0xFF18181B, "AUDIOPHILE"),
        AvatarPreset("avatar_3", "Archivist", 0xFF27272A, 0xFF18181B, "ARCHIVIST"),
        AvatarPreset("avatar_4", "Cinephile", 0xFF27272A, 0xFF18181B, "CINEPHILE"),
        AvatarPreset("avatar_5", "Soundmaster", 0xFF27272A, 0xFF18181B, "SOUNDMASTER"),
        AvatarPreset("avatar_6", "Voyager", 0xFF27272A, 0xFF18181B, "VOYAGER"),
        AvatarPreset("avatar_7", "Operator", 0xFF27272A, 0xFF18181B, "OPERATOR"),
        AvatarPreset("avatar_8", "Minimalist", 0xFF27272A, 0xFF18181B, "MINIMALIST"),
    )

    fun generateRandomUsername(): String {
        val adj = adjectives.random()
        val noun = nouns.random()
        return "$adj $noun"
    }

    fun generateRandomAvatarId(): String {
        return Presets.random().id
    }

    fun getPreset(id: String): AvatarPreset {
        return Presets.firstOrNull { it.id == id } ?: Presets.first()
    }
}
