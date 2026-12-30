package ru.sixthcup.evotor.data

import java.util.ArrayDeque

/** Очередь колбэков продления резерва: параллельные вызовы не должны терять друг друга. */
class PendingReserveCallbacks<T> {
    private val items = ArrayDeque<T>()
    val size: Int get() = items.size

    fun add(cb: T) {
        items.addLast(cb)
    }

    fun drain(): List<T> {
        if (items.isEmpty()) return emptyList()
        val out = ArrayList<T>(items.size)
        while (items.isNotEmpty()) out.add(items.removeFirst())
        return out
    }

    fun clear() {
        items.clear()
    }
}
