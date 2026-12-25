package io.github.amjad_awad_allah.lavalamp

/** Keeps the [limit] entries that were used last. Not thread safe. */
internal class LavaRecentMap<K, V>(private val limit: Int) : LinkedHashMap<K, V>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<K, V>): Boolean = size > limit
}
