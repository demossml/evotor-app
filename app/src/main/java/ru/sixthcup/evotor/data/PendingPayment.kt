package ru.sixthcup.evotor.data

import android.content.Context

/**
 * «Чек открыт на оплату, результат не подтверждён». Хранится в SharedPreferences,
 * чтобы экран ожидания переживал перезапуск Activity/процесса.
 */
object PendingPayment {
    private const val PREF = "sixthcup_pending_payment"
    private const val KEY_AT = "at"
    private const val TTL_MS = 30 * 60 * 1000L

    fun set(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putLong(KEY_AT, System.currentTimeMillis()).commit()
    }

    fun active(ctx: Context): Boolean {
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val at = p.getLong(KEY_AT, 0L)
        if (at == 0L) return false
        if (System.currentTimeMillis() - at > TTL_MS) { clear(ctx); return false }
        return true
    }

    /** Момент открытия чека на оплату (0 — состояния нет или устарело). */
    fun startedAt(ctx: Context): Long {
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val at = p.getLong(KEY_AT, 0L)
        if (at == 0L) return 0L
        if (System.currentTimeMillis() - at > TTL_MS) return 0L
        return at
    }

    fun clear(ctx: Context) { ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().clear().commit() }
}
