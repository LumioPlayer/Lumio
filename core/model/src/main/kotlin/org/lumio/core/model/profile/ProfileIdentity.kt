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
    private val animeNames = listOf(
        "Levi Ackerman",
        "Satoru Gojo",
        "Roronoa Zoro",
        "Eren Yeager",
        "Spike Spiegel",
        "Kakashi Hatake",
        "Monkey D. Luffy",
        "Edward Elric",
        "Killua Zoldyck",
        "Tanjiro Kamado",
        "Itachi Uchiha",
        "Saitama",
        "Megumi Fushiguro",
        "Ken Kaneki",
        "Denji",
        "L Lawliet",
        "Roy Mustang",
        "Guts",
        "Toji Fushiguro",
        "Madara Uchiha",
        "Light Yagami",
        "Giyu Tomioka",
        "Sung Jinwoo",
        "Thorfinn",
        "Shoto Todoroki",
        "Ryomen Sukuna",
        "Minato Namikaze",
        "Mikasa Ackerman",
        "Nezuko Kamado",
        "Makima",
        "Violet Evergarden",
        "Asuka Langley",
        "Frieren",
        "Fern",
        "Nobara Kugisaki",
        "Hange Zoe",
        "Yor Forger",
        "Shinobu Kocho",
        "Kurapika",
        "Sosuke Aizen",
        "Kisuke Urahara",
        "Ichigo Kurosaki",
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
        return animeNames.random()
    }

    fun generateRandomAvatarId(): String {
        return Presets.random().id
    }

    fun getPreset(id: String): AvatarPreset {
        return Presets.firstOrNull { it.id == id } ?: Presets.first()
    }
}
