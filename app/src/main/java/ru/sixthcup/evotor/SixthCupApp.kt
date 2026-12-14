package ru.sixthcup.evotor

import android.app.Application
import android.os.StrictMode
import ru.sixthcup.evotor.data.Cart
import ru.sixthcup.evotor.data.KitchenCheckout
import ru.sixthcup.evotor.data.KitchenQueue
import ru.sixthcup.evotor.data.PreorderPullSession
import ru.sixthcup.evotor.ui.ThumbLoader

class SixthCupApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        // Корзина должна быть доступна DiscountIntegrationService даже если процесс
        // пересоздан на экране оплаты (MainActivity ещё не onCreate).
        Cart.attach(this)
        // Связь «подтянутый предзаказ → чек»: нужна и в сервисе после перезапуска процесса.
        PreorderPullSession.attach(this)
        KitchenQueue.attach(this)
        // clientOrderId kitchen-заказа переживает перезапуск процесса на экране оплаты.
        KitchenCheckout.attach(this)
        ThumbLoader.init(this)
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
            StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectLeakedClosableObjects().detectLeakedSqlLiteObjects().penaltyLog().build())
        }
    }

    companion object {
        @Volatile
        var instance: SixthCupApp? = null
            private set
    }
}
