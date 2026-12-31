package com.aether.dynamic.island

import kotlinx.coroutines.flow.MutableStateFlow
import com.aether.dynamic.island.TransientEvent.Notification as Notice

internal fun progressOf(value: Int, max: Int): Int? =
    if (max <= 0) null else (100L * value / max).coerceIn(0, 100).toInt()

internal fun <T> insertActivity(items: List<T>, item: T, key: (T) -> String): List<T> {
    val index = items.indexOfFirst { key(it) == key(item) }
    return if (index < 0) listOf(item) + items
    else items.toMutableList().apply { set(index, item) }
}

/** Main-thread only. No notification contents are written to storage. */
object LiveFeed {
    val items = MutableStateFlow<List<Notice>>(emptyList())
    val chosen = MutableStateFlow<String?>(null)
    val pinned = MutableStateFlow<Set<String>>(emptySet())
    val unseen = MutableStateFlow<Set<String>>(emptySet())
    var restore: (() -> Unit)? = null
    fun clear() {
        unseen.value = emptySet()
        items.value = emptyList()
        chosen.value = null
        pinned.value = emptySet()
        if (IslandBus.transient.value is Notice) IslandBus.clearTransient()
    }
    fun remove(key: String) {
        items.value = items.value.filterNot { it.key == key }
        unseen.value -= key
        pinned.value -= key
        if (chosen.value == key) chosen.value = null
        if ((IslandBus.transient.value as? Notice)?.key == key) IslandBus.clearTransient()
    }
    fun put(n: Notice, silent: Boolean) {
        val old = items.value.firstOrNull { it.key == n.key }
        val next = insertActivity(items.value, n) { it.key }
        var count = 0
        items.value = next.filter { it.ongoing || it.key in pinned.value || ++count <= 12 }
        unseen.value = unseen.value.intersect(items.value.map { it.key }.toSet())
        if (silent) return
        if (n.ongoing || n.key in pinned.value) {
            if (old == null || !old.ongoing && n.ongoing) chosen.value = n.key
            if ((IslandBus.transient.value as? Notice)?.key == n.key) IslandBus.clearTransient()
        } else if (old == null || old.title != n.title || old.text != n.text || old.ongoing) {
            unseen.value += n.key
            IslandBus.postTransient(n)
        }
    }
}
