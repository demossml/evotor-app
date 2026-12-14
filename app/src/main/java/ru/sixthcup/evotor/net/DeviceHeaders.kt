package ru.sixthcup.evotor.net

import android.content.Context
import android.provider.Settings
import android.util.Log
import ru.sixthcup.evotor.BuildConfig
import ru.sixthcup.evotor.SixthCupApp
import java.net.HttpURLConnection

/**
 * Общие заголовки кассы для backend: store + device.
 * Нужны catalog (уже отдельно), shift/timesheet, loyalty — чтобы не путать точки.
 */
object DeviceHeaders {
    private const val TAG = "DeviceHeaders"
    private const val PREF = "sixthcup_device"
    private const val KEY_DEV = "device_uuid"

    /** UUID точки, уже определённый при старте приложения. Сеть здесь не дергаем. */
    fun storeUuid(context: Context? = SixthCupApp.instance): String? =
        context?.let { StoreUuidResolver.peek(it) }

    /**
     * B-01: backend требует X-Evotor-Store-Uuid для loyalty/customers/queue.
     * Никогда не вызывать на UI-потоке: resolve() может сходить в whoami с таймаутом.
     */
    fun ensureStoreUuid(context: Context? = SixthCupApp.instance): String? {
        val ctx = context ?: return null
        StoreUuidResolver.peek(ctx)?.let { return it }
        return try { StoreUuidResolver.resolve(ctx) } catch (_: Throwable) { null }
    }

    fun apply(conn: HttpURLConnection, context: Context? = SixthCupApp.instance) {
        val ctx = context ?: return
        try {
            // Не дублируем: если вызывающий уже поставил точку явно (как запрос конфигурации),
            // оставляем его значение — иначе на провод уходит "uuid, uuid" и сервер ругается.
            if (conn.getRequestProperty("X-Evotor-Store-Uuid").isNullOrBlank()) {
                StoreUuidResolver.peek(ctx)?.let {
                    conn.setRequestProperty("X-Evotor-Store-Uuid", it)
                }
            }
            deviceUuid(ctx)?.let {
                conn.setRequestProperty("X-Evotor-Device-UUID", it)
                conn.setRequestProperty("X-Evotor-Device-Uuid", it)
            }
            // Версия кассы: по ней backend включает новые возможности каталога
            // (`features.serverCatalog`), не ломая старые сборки.
            conn.setRequestProperty("X-App-Version-Code", BuildConfig.VERSION_CODE.toString())
            conn.setRequestProperty("X-App-Version-Name", BuildConfig.VERSION_NAME)
            conn.setRequestProperty("X-Contract-Version", "2")
        } catch (e: Throwable) {
            Log.w(TAG, "apply headers failed: ${e.message}")
        }
    }

    fun deviceUuid(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        prefs.getString(KEY_DEV, null)?.takeIf { it.isNotBlank() }?.let { return it }
        val androidId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        } catch (_: Throwable) {
            null
        }?.takeIf { !it.isNullOrBlank() && it != "9774d56d682e549c" }
        if (androidId != null) {
            prefs.edit().putString(KEY_DEV, androidId).apply()
            return androidId
        }
        return null
    }
}
