package org.lumio.core.common.util

/**
 * English singular/plural count label, e.g. "1 track" / "12 tracks".
 *
 * The app ships no string resources yet, so this centralises the rule instead of repeating
 * `if (n == 1) "track" else "tracks"` at every call site. Swap the body for a plural resource
 * lookup when the UI is localised.
 */
object CountLabel {
    fun of(
        count: Int,
        singular: String,
        plural: String = singular + "s",
    ): String = if (count == 1) "1 $singular" else "$count $plural"

    fun tracks(count: Int): String = of(count, "track")
    fun songs(count: Int): String = of(count, "song")
    fun items(count: Int): String = of(count, "item")
}
