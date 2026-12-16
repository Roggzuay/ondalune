package io.github.roggzuay.ondalune.data.model

import kotlin.math.floor

data class NavigationSlot(val id: String, val left: Float, val width: Float) {
    val center: Float get() = left + width / 2f
}

/**
 * Which destinations the navigation bar shows, from left to right. They always share the bar
 * evenly, so with an odd number the middle one sits exactly in the middle.
 */
data class NavigationLayout(val ids: List<String>) {
    /** Known destinations once each, the required ones always in, between [MinShown] and [MaxShown] of them. */
    fun sanitized(): NavigationLayout {
        val known = ids.filter { it in Known }.distinct()
        if (known.isEmpty()) return Default
        val all = (known + Required.filter { it !in known }).toMutableList()
        while (all.size > MaxShown) all.removeAt(all.indexOfLast { it !in Required })
        Default.ids.forEach { if (all.size < MinShown && it !in all) all += it }
        return if (all == ids) this else NavigationLayout(all)
    }

    fun encode(): String = sanitized().ids.joinToString(";")

    fun slots(width: Float): List<NavigationSlot> {
        val safe = sanitized().ids
        val cell = (if (width.isFinite()) width.coerceAtLeast(0f) else 0f) / safe.size
        return safe.mapIndexed { i, id -> NavigationSlot(id, i * cell, cell) }
    }

    /** [id] takes place [index]; the ones between its old and new place move over by one. */
    fun moved(id: String, index: Int): NavigationLayout {
        val safe = sanitized()
        if (id !in safe.ids) return safe
        val rest = safe.ids - id
        return NavigationLayout(rest.toMutableList().apply { add(index.coerceIn(0, rest.size), id) })
    }

    fun canAdd(id: String): Boolean = sanitized().let { id in Known && id !in it.ids && it.ids.size < MaxShown }
    fun canRemove(id: String): Boolean = sanitized().let { id in it.ids && id !in Required && it.ids.size > MinShown }
    fun with(id: String): NavigationLayout = if (canAdd(id)) NavigationLayout(sanitized().ids + id) else sanitized()
    fun without(id: String): NavigationLayout = if (canRemove(id)) NavigationLayout(sanitized().ids - id) else sanitized()

    companion object {
        const val MinShown = 3
        const val MaxShown = 6
        const val Search = "search"
        const val Settings = "settings"
        val Default = NavigationLayout(listOf("home", "library", "favourites", "playlists", "artists"))
        val Known = Default.ids + Search + Settings
        /** Every page can be reached from these two, whatever else is left off. */
        val Required = listOf("home", "library")

        /**
         * Also reads what 2.4.0 to 2.4.2 saved, `home@0.1;library@0.3;…`: the order is kept and the
         * gaps between the icons are dropped.
         */
        fun decode(value: String?): NavigationLayout {
            val entries = value?.split(';') ?: return Default
            if (entries.none { '@' in it }) return NavigationLayout(entries).sanitized()
            val ids = entries.map { entry ->
                val parts = entry.split('@')
                val space = parts.getOrNull(1)?.toFloatOrNull()
                if (parts.size != 2 || space == null || !(space in 0f..1f)) return Default
                parts[0]
            }
            return if (ids.size == Default.ids.size && ids.toSet() == Default.ids.toSet()) NavigationLayout(ids) else Default
        }

        /** The place under [x] on a bar of [count] even slots; past either end is the end one. */
        fun indexAt(x: Float, width: Float, count: Int): Int =
            if (width <= 0f || count <= 0 || x.isNaN()) 0 else floor(x / (width / count)).coerceIn(0f, count - 1f).toInt()
    }
}
