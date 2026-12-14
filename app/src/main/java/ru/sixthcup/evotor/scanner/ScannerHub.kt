package ru.sixthcup.evotor.scanner

import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

/** Last barcode while MainActivity is not ready; consumed onResume / after resolve. */
object ScannerHub {
    /** Внутренний токен broadcast: стороннее приложение не должно подсунуть INTERNAL_SCAN. */
    internal val internalToken: String = UUID.randomUUID().toString()
    private val pending = AtomicReference<String?>(null)

    fun offer(code: String) {
        val t = code.trim()
        if (t.isNotEmpty()) pending.set(t)
    }

    fun poll(): String? = pending.getAndSet(null)

    fun peek(): String? = pending.get()
}
