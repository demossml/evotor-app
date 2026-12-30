package ru.sixthcup.evotor.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.json.JSONObject
import ru.sixthcup.evotor.BuildConfig
import ru.sixthcup.evotor.R
import ru.sixthcup.evotor.data.CardScreenRefreshGate
import ru.sixthcup.evotor.data.CardInfo
import ru.sixthcup.evotor.data.SheetToppings
import ru.sixthcup.evotor.data.SheetContract
import ru.sixthcup.evotor.data.CardPoll
import ru.sixthcup.evotor.data.CardProgress
import ru.sixthcup.evotor.data.BenefitPromptGuard
import ru.sixthcup.evotor.data.Benefits
import ru.sixthcup.evotor.data.CardReplaceRule
import ru.sixthcup.evotor.data.ClientOffers
import ru.sixthcup.evotor.data.Choice
import ru.sixthcup.evotor.data.LoyaltyPreview
import ru.sixthcup.evotor.data.AppliedPricing
import ru.sixthcup.evotor.data.FiscalCalc
import ru.sixthcup.evotor.data.PositionDiscountCalculator
import ru.sixthcup.evotor.data.ResolveVoucher
import ru.sixthcup.evotor.data.VoucherCalc
import ru.sixthcup.evotor.data.CardRefresh
import ru.sixthcup.evotor.data.RefreshOutcome
import ru.sixthcup.evotor.data.RefreshResult
import ru.sixthcup.evotor.data.PhoneRenewal
import ru.sixthcup.evotor.data.PendingReserveCallbacks
import ru.sixthcup.evotor.data.VoucherRenewalPolicy
import ru.sixthcup.evotor.data.QueueNumber
import ru.sixthcup.evotor.data.QueueNumberStore
import ru.sixthcup.evotor.data.SaleConfirmStore
import ru.sixthcup.evotor.data.SalePrintStore
import ru.sixthcup.evotor.data.ChoicePrintStore
import ru.sixthcup.evotor.data.CardSession
import ru.sixthcup.evotor.net.ShiftApi
import ru.sixthcup.evotor.net.DeviceLog
import ru.sixthcup.evotor.data.OrderQueueStore
import ru.sixthcup.evotor.data.QueueOps
import ru.sixthcup.evotor.data.QueueOrder
import ru.sixthcup.evotor.data.FoodRules
import ru.sixthcup.evotor.data.Names
import ru.sixthcup.evotor.data.Cart
import ru.sixthcup.evotor.data.CartLines
import ru.sixthcup.evotor.data.OrderScanRouter
import ru.sixthcup.evotor.data.VolumeRef
import ru.sixthcup.evotor.data.VolumeResolver
import ru.sixthcup.evotor.data.ConfigDiagnostics
import ru.sixthcup.evotor.data.RepeatOrder
import ru.sixthcup.evotor.data.RepeatInterrupt
import ru.sixthcup.evotor.data.RepeatSession
import ru.sixthcup.evotor.data.ProductConfig
import ru.sixthcup.evotor.data.ProductConfigCache
import ru.sixthcup.evotor.data.ProductConfigGuard
import ru.sixthcup.evotor.data.ServerCatalog
import ru.sixthcup.evotor.data.CartLine
import ru.sixthcup.evotor.data.CheckoutChoice
import ru.sixthcup.evotor.data.CatalogCache
import ru.sixthcup.evotor.data.CatalogMode
import ru.sixthcup.evotor.data.CatalogProduct
import ru.sixthcup.evotor.data.DiscountCalc
import ru.sixthcup.evotor.data.DiscountFailure
import ru.sixthcup.evotor.data.Combo
import ru.sixthcup.evotor.data.Combos
import ru.sixthcup.evotor.data.DrinkVariants
import ru.sixthcup.evotor.data.InventoryRepository
import ru.sixthcup.evotor.data.MenuTabs
import ru.sixthcup.evotor.data.PendingPayment
import ru.sixthcup.evotor.data.PendingOutbox
import ru.sixthcup.evotor.data.PhoneConsent
import ru.sixthcup.evotor.data.PhoneSuffix
import ru.sixthcup.evotor.data.PhoneUtil
import ru.sixthcup.evotor.data.BonusSpend
import ru.sixthcup.evotor.data.OrderBenefit
import ru.sixthcup.evotor.data.PreorderAutoPull
import ru.sixthcup.evotor.data.PreorderPaid
import ru.sixthcup.evotor.data.PreorderPullSession
import ru.sixthcup.evotor.data.PreorderPuller
import ru.sixthcup.evotor.data.PreorderQueue
import ru.sixthcup.evotor.data.KitchenCheckout
import ru.sixthcup.evotor.data.KitchenItems
import ru.sixthcup.evotor.data.KitchenQueue
import ru.sixthcup.evotor.net.KitchenApi
import ru.sixthcup.evotor.net.OrderApi
import ru.sixthcup.evotor.data.ReceiptIssue
import ru.sixthcup.evotor.data.ReceiptValidator
import ru.sixthcup.evotor.net.DeviceHeaders
import ru.sixthcup.evotor.net.LoyaltyApi
import ru.sixthcup.evotor.net.QueueNumberApi
import ru.sixthcup.evotor.net.CatalogApi
import ru.sixthcup.evotor.net.CustomersApi
import ru.sixthcup.evotor.net.ProductConfigApi
import ru.sixthcup.evotor.net.ProductConfigPolicy
import ru.sixthcup.evotor.net.StoreUuidResolver
import ru.sixthcup.evotor.data.Topping
import ru.sixthcup.evotor.data.UpsellItem
import ru.sixthcup.evotor.scanner.ScannerHub
import ru.sixthcup.evotor.scanner.ScannerReceiver
import ru.evotor.framework.inventory.InventoryApi
import ru.evotor.framework.inventory.ProductItem
import ru.sixthcup.evotor.sell.MissingProduct
import ru.sixthcup.evotor.sell.ReceiptPlan
import ru.sixthcup.evotor.sell.SellLauncher
import ru.evotor.framework.receipt.Receipt
import ru.evotor.framework.receipt.ReceiptApi
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.concurrent.thread

/** Одна денежная скидка на чек: гость получает либо ваучер, либо кэшбэк, но не оба. */
private enum class MoneyDiscount { NONE, CASHBACK, VOUCHER }

/**
 * Кассовый UI 6.7 Coffee (редизайн 4.2.0, см. CHANGELOG-CASHIER-UX.md).
 * Экран = верхняя полоса (карта) + прокручиваемый контент + нижняя полоса (счётчик, сумма чека, «В чек»).
 * Оплаты в APK нет: «В чек» отдаёт позиции Эвотору, дальше POS сам принимает деньги и печатает чек.
 * Никаких новых зависимостей: только платформа, AppCompat, Material (уже подключены).
 */
class MainActivity : AppCompatActivity() {
    private lateinit var root: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var orderPane: LinearLayout

    private var products: List<CatalogProduct> = emptyList()
    /** Витрина: один напиток = одна плитка, размеры — вариантами внутри item-sheet. */
    private var variantModel: DrinkVariants.Model = DrinkVariants.Model()
    /** Комбо из номенклатуры (товар-определение с `#drink=`/`#food=`). */
    private var combos: List<Combo> = emptyList()
    private var upsellDefault: List<UpsellItem> = emptyList()
    private var productsLoading = false
    private var productsError = false
    private var catalogGen = 0
    private var group: String? = null
    /** UI only (index order-type); not sent to Evotor. */
    private var orderType: String = "С собой"
    /** Рекомендации показываем один раз за заказ (index: state.recShown). */
    private var recShown = false

    private var screen: Screen = Screen.ORDER
    /** shift-page sub-view: home | ops | timesheet | team | stats | breaks | close */
    private var shiftView: String = "home"
    /** Табель: отображаемый месяц (локальный календарь; смены — только с API). */
    private var tsYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    private var tsMonth: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) // 0-based
    private var tsSelectedDay: Int = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
    private var resolving = false
    /** Меняется при смене/сбросе карты: старый фоновый refresh не должен вернуть её в сессию. */
    private var cardEpoch = 0
    private var resolveSeq = 0
    private var input: EditText? = null
    private var notice: String? = null
    private var noticeKind: Kind = Kind.ERROR
    private var lastCardCode: String? = null   // только в памяти процесса, на диск не пишется
    private var lastCardLabel: String? = null
    /** Телефонная идентичность переживает пересоздание Activity в CardSession.phoneUserId/phoneSuffix. */
    private var reservationRefreshing = false
    private val pendingReserveCbs = PendingReserveCallbacks<(CardInfo?, Boolean) -> Unit>()
    private var lastMissingPhoneIdentity: String? = null
    private var pendingCashbackSheet = false
    private var cardScreenRefreshed = false

    private var chipsScroll: HorizontalScrollView? = null
    private var chipsRow: LinearLayout? = null
    private val chipViews = ArrayList<Pair<String?, TextView>>()
    private var groupsCache: List<String> = emptyList()
    /** Настройка вкладок, под которую построены чипы: меняется — чипы перестраиваем. */
    private var menuCache: CatalogApi.Menu? = null
    private var recycler: RecyclerView? = null
    private var adapter: CatalogAdapter? = null
    private var searchRunnable: Runnable? = null
    private var lastEnrich: CatalogApi.Payload? = null
    /** Каталог получен по HTTP в этой сессии (не кэш): только тогда пустая схема = ошибка сопоставления. */
    private var catalogFetchOk = false
    private var payButton: Button? = null
    private var cartButton: Button? = null
    private var cartBarRoot: View? = null
    private var emptyCartBarRoot: View? = null
    private var repeatOrderView: View? = null
    private var cartCountView: TextView? = null
    private var cartTotalView: TextView? = null
    private var cartSubView: TextView? = null
    private var cartSidebar: LinearLayout? = null
    private var cartSidebarRows: LinearLayout? = null
    private var cartSidebarTotal: TextView? = null

    /** Окно льготы — ровно один раз на привязку карты (см. [BenefitPromptGuard]). */
    private val benefitGuard = BenefitPromptGuard()
    private var wideLayout: Boolean = false
    private var cartDockFill: (() -> Unit)? = null
    private var cartDialog: BottomSheetDialog? = null
    private var checkoutDialog: BottomSheetDialog? = null

    private val handler = Handler(Looper.getMainLooper())
    private var qrRunnable: Runnable? = null

    private enum class Screen { CARD, ORDER, SHIFT, QUEUE, POSTPAY }
    private enum class Kind { ERROR, WARN, INFO, OK }

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Accept both official ScannedCode and our internal forward.
            val code = when (intent.action) {
                ScannerReceiver.ACTION_SCANNED -> ScannerReceiver.extractCode(intent).orEmpty().trim()
                ScannerReceiver.ACTION_INTERNAL_SCAN -> {
                    if (intent.getStringExtra("internal_token") != ScannerHub.internalToken) return
                    intent.getStringExtra(ScannerReceiver.EXTRA_CODE).orEmpty().trim()
                }
                else -> ""
            }
            if (code.isEmpty()) return
            handleScannedCode(code)
        }
    }

    /** Single entry for hardware scan: fill field + resolve (or queue if busy). */
    private fun handleScannedCode(code: String) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return
        // Предзаказ гостя (ord1.<payload>.<signature>) — свой экран. loyalty-ветка ниже не меняется.
        if (OrderScanRouter.isOrderQr(trimmed)) {
            val oid = OrderScanRouter.extractOid(trimmed)?.takeIf { it.isNotBlank() }
            Log.i(TAG, "order_qr_scan oid=${oid != null}")
            handleOrderQr(oid)
            return
        }
        if (resolving) {
            // Do not drop silently — apply when resolve finishes.
            ScannerHub.offer(trimmed)
            notice = "Скан сохранён, применяем после проверки карты…"
            noticeKind = Kind.INFO
            safeRender()
            return
        }
        val active = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
        // Тот же QR/код — это повторный скан той же карты: молча обновляем, без вопроса.
        // Другой код — новая сессия: сбрасываем выбор льготы и открываем окно клиента.
        if (CardReplaceRule.shouldReplaceCard(active, trimmed)) {
            forgetCard()
            CheckoutChoice.clear(this)
        }
        applyScan(trimmed)
    }

    /**
     * QR заказа: готовый заказ при пустой корзине сразу наполняет обычное меню (кассир видит
     * «как будто сам набрал»), остальные статусы открывают панель заказа.
     */
    private fun handleOrderQr(oid: String?) {
        if (oid.isNullOrBlank()) {
            openOrderPanel(null)
            return
        }
        if (!Cart.isEmpty()) {
            Log.i(TAG, "order_auto_skip order=${oid.take(8)} reason=cart_not_empty")
            openOrderPanel(oid)
            return
        }
        thread(name = "order-auto-pull") {
            when (val r = OrderApi.resolveByOid(oid)) {
                is OrderApi.Result.Ok -> {
                    val o = r.value
                    if (o.status.trim().equals(PreorderQueue.PAID, ignoreCase = true)) {
                        runOnUiThread { if (!isFinishing && !isDestroyed) showPaidOrderInfo(o) }
                        return@thread
                    }
                    if (!PreorderAutoPull.shouldPull(o.status, Cart.isEmpty())) {
                        runOnUiThread { if (!isFinishing && !isDestroyed) openOrderPanel(o.id) }
                        return@thread
                    }
                    val catalog = try {
                        InventoryRepository.load(this)
                    } catch (t: Throwable) {
                        Log.w(TAG, "order_auto_catalog_failed", t)
                        emptyList()
                    }
                    val prepared = PreorderPuller.prepare(o, catalog, Cart.all().map { it.cartKey }.toSet())
                    if (!PreorderAutoPull.allowsSilentPull(prepared)) {
                        Log.w(
                            TAG,
                            "order_auto_skip order=${o.id.take(8)} reason=plan_issues " +
                                "missing=${prepared.plan.missingUuid.size} notFound=${prepared.plan.notFound.size}",
                        )
                        runOnUiThread { if (!isFinishing && !isDestroyed) openOrderPanel(o.id) }
                        return@thread
                    }
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        PreorderPuller.commit(prepared)
                        screen = Screen.ORDER
                        onCartChanged()
                        notice = if (prepared.plan.hasAnything) {
                            "Заказ ${o.shortCode} в корзине"
                        } else {
                            "Заказ ${o.shortCode} уже в корзине"
                        }
                        noticeKind = Kind.OK
                        Log.i(
                            TAG,
                            "order_auto_pull order=${o.id.take(8)} lines=${prepared.plan.added} " +
                                "already=${prepared.plan.alreadyPresent.size}",
                        )
                        safeRender()
                    }
                }
                is OrderApi.Result.Err -> {
                    Log.w(TAG, "order_auto_resolve_failed order=${oid.take(8)} err=${r.error}")
                    runOnUiThread { if (!isFinishing && !isDestroyed) openOrderPanel(oid) }
                }
            }
        }
    }

    private fun openOrderPanel(oid: String?) {
        val i = Intent(this, ru.sixthcup.evotor.ui.orders.OrderDetailActivity::class.java)
        oid?.takeIf { it.isNotBlank() }
            ?.let { i.putExtra(ru.sixthcup.evotor.ui.orders.OrderDetailActivity.EXTRA_OID, it) }
        startActivity(i)
    }

    /** Онлайн-оплаченный заказ: предоплаченные позиции второй раз не пробиваем. */
    private fun showPaidOrderInfo(o: OrderApi.Order) {
        AlertDialog.Builder(this)
            .setTitle("Заказ ${o.shortCode} оплачен")
            .setMessage(
                "Заказ оплачен онлайн. Предоплаченные позиции в чек не добавляем —\n" +
                    "добавки оформите отдельным чеком.",
            )
            .setPositiveButton("К кассе", null)
            .setNegativeButton("Открыть заказ") { _, _ -> openOrderPanel(o.id) }
            .show()
    }

    private fun applyScan(code: String) {
        cardScreenRefreshed = CardScreenRefreshGate.onLeave()
        screen = Screen.CARD
        safeRender()
        input?.setText(code)
        resolve(code)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)
            Cart.attach(this)
            val frame = findViewById<FrameLayout>(R.id.root)
            val shell = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            topBar = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(4)) }
            scroll = ScrollView(this)
            root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(16)) }
            scroll.addView(root)
            // Экран заказа: поиск + чипы закреплены, список (RecyclerView) занимает всё остальное.
            orderPane = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(4), dp(12), 0); visibility = View.GONE
            }
            bottomBar = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setBackgroundColor(PAGE); setPadding(dp(12), dp(6), dp(12), dp(6)); elevation = dp(4).toFloat()
            }
            shell.addView(topBar, LinearLayout.LayoutParams(MATCH, WRAP))
            shell.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
            shell.addView(orderPane, LinearLayout.LayoutParams(MATCH, 0, 1f))
            shell.addView(bottomBar, LinearLayout.LayoutParams(MATCH, WRAP))
            frame.addView(shell, FrameLayout.LayoutParams(MATCH, MATCH))
            // Системные панели/вырезы: контент не уезжает под них (раньше отступы не учитывались).
            ViewCompat.setOnApplyWindowInsetsListener(frame) { _, insets ->
                val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                shell.setPadding(b.left, b.top, b.right, b.bottom)
                insets
            }
            ViewCompat.requestApplyInsets(frame)

            screen = when {
                PendingPayment.active(this) -> Screen.ORDER // оплата только на экране Эвотор; pending обрабатывает onResume
                // Витрина по умолчанию (PWA-like); карта — chip/sheet, не стартовый экран
                else -> Screen.ORDER
            }
            loadProducts(userInitiated = false)
            safeRender()
            val storeShort = StoreUuidResolver.peek(this)?.take(8)
            DeviceLog.info(
                "app_start",
                JSONObject()
                    .put("versionName", BuildConfig.VERSION_NAME)
                    .put("versionCode", BuildConfig.VERSION_CODE)
                    .put("store", storeShort ?: ""),
            )
        } catch (e: Throwable) {
            Log.e(TAG, "onCreate", e)
            Toast.makeText(this, "Не удалось запустить приложение. Перезапустите его.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    // ───────────────────────── каталог (в фоне) ─────────────────────────

    /**
     * Двухфазная загрузка: (1) Inventory Эвотор (локально, быстро) → каталог показывается сразу;
     * (2) backend /api/devices/catalog (сеть) → фото, топинги, upsell добавляются поверх без перерисовки всего.
     * Сеть больше не блокирует первый показ каталога.
     */
    private var catalogLoadedAt = 0L
    /** Идёт фоновый перезапрос карты — второй параллельный не запускаем. */
    private var cardRefreshing = false
    /** Один запрос статуса kitchen-заказа в полёте: опрос не должен наслаиваться. */
    private var kitchenStatusInFlight = false
    /** Сколько ждём номер очереди перед открытием чека (спека: 1.0–1.5 с). */
    private val QUEUE_NUMBER_WAIT_MS = 1_500L
    /** Идёт фоновый опрос карты (C04). */
    private var cardPollActive = false
    /** Заказ, только что подтверждённый оплатой: показывается на post-pay экране. */
    private var postPayOrder: QueueOrder? = null
    private val cardPollHandler = Handler(Looper.getMainLooper())
    private var catalogAttemptAt = 0L
    /** Пауза до следующего фонового запроса каталога: 5 мин после успеха, 1 мин после ошибки. */
    @Volatile private var catalogCooldownMs = CATALOG_REFRESH_MS
    /** Ручное «Обновить» каталога: конфигурации старше этого момента считаются устаревшими. */
    private var configFreshSince = 0L
    /** Плашка о происхождении каталога: кэш/пустой ответ сервера. null — данные свежие. */
    private var catalogNote: String? = null
    private var swipeRefresh: SwipeRefreshLayout? = null

    /**
     * Витрина и лист собраны из серверного каталога (`features.serverCatalog`).
     * В этом режиме добавки листа берутся только с самого продукта — «донора» по имени
     * и соседнему размеру нет (CHANGES-FROM-PLAN F3).
     */
    private var serverCatalogMode = false

    /** Лист товара: не даём добавить одну и ту же конфигурацию дважды подряд. */
    private var sheetAdding = false

    /** Конфигурация, полученная для открываемой карточки (молоко/добавки с сервера). */
    private var pendingConfig: ProductConfig? = null
    /** Идёт запрос конфигурации для этого uuid — второй тап игнорируем. */
    private var configLoadingUuid: String? = null
    private var productsLoadingSheet = false
    /** Поколение запросов конфигурации: ответ для закрытой карточки не применяем. */
    private var configGen = 0
    /**
     * Решение сервера «у товара нет схем» по uuid плитки. Нужно быстрому «+»:
     * без него каждый тап делал бы запрос конфигурации, а любой другой ответ
     * открывал бы окно (молчаливая продажа запрещена).
     */
    private val silentAddByUuid = HashMap<String, Boolean>()
    /**
     * Итог последней попытки получить конфигурацию — чтобы кассир видел причину пустого окна
     * (на терминале нет доступа к logcat).
     */
    private var configFetch = ConfigDiagnostics.Fetch.none
    /** Состояние панели отладки конфигурации в открытом листе товара. */
    private var sheetDebug = ConfigSheetDebug.State(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
    )
    private var debugPanel: TextView? = null
    /** Товар, чей лист сейчас открыт (для применения конфигурации без переоткрытия). */
    private var sheetProductUuid: String? = null
    /** Пересобрать опции уже открытого листа после прихода конфигурации. */
    private var sheetApplyConfig: ((ProductConfig?) -> Unit)? = null
    /** Лист этого товара кассир закрыл до ответа сервера: сами его не переоткрываем. */
    private var sheetClosedForUuid: String? = null
    /** Открытый лист товара: нужен, чтобы пересобрать его после ответа конфигурации. */
    private var itemSheetDialog: BottomSheetDialog? = null
    /** Отладочная строка 8: что реально лежит в picker открытого листа. */
    private var sheetPickerDebug: (() -> String)? = null
    /**
     * Очередь «Повторить»: каждая позиция снова проходит путь конфигурации
     * (`openProduct`), а не копируется из прошлого чека.
     */
    private val repeat = RepeatSession()
    /** Сколько позиций осталось не добавлено после прерывания повтора (null — прерывания нет). */
    private var repeatInterrupt: Int? = null
    /** Отложенная проверка «можно ли показать диалог прерывания». */
    private val repeatInterruptCheck = Runnable { showRepeatInterruptIfIdle() }
    /** Открыт лист поверх каталога (карточка, комбо, клиент): диалог повтора поверх не показываем. */
    private var catalogSheetOpen = false
    private var repeatDialog: BottomSheetDialog? = null

    /** Состав листа: в server-режиме только собственные добавки продукта. */
    private fun sheetProduct(selected: CatalogProduct, variants: List<CatalogProduct>): CatalogProduct =
        if (serverCatalogMode) selected else SheetToppings.effective(selected, variants, lastEnrich)

    private fun setProducts(list: List<CatalogProduct>) {
        products = list
        // Флаг «можно в подарок» мог измениться в админке — обновляем строки корзины.
        Cart.applyEligibility(list.associate { it.uuid to it.freeEligible })
        variantModel = DrinkVariants.build(list)
        combos = Combos.from(list)
        // Диагностика витрины: сколько плиток, сколько строк присоединено к карточкам
        // и сколько дублей объёма отброшено. Раз на обновление каталога, не на кадр.
        Log.i(
            TAG,
            "menu_tiles tiles=${variantModel.tiles.size} variantsLinked=${variantModel.attachedVariants} " +
                "duplicatesDropped=${variantModel.droppedDuplicates} products=${list.size}",
        )
    }

    /**
     * Каталог: (1) номенклатура Эвотор локально → витрина сразу; (2) backend /api/devices/catalog → фото,
     * добавки, upsell. Фоновое обновление — не чаще раза в 60 с; ручное (pull-to-refresh/меню) — всегда.
     * Пустой ответ сервера и сетевые ошибки НЕ затирают кэш: показываем сохранённое с пометкой времени.
     */
    private fun loadProducts(userInitiated: Boolean = true) {
        val now = System.currentTimeMillis()
        if (!userInitiated && now - catalogAttemptAt < catalogCooldownMs) return
        catalogAttemptAt = now
        catalogCooldownMs = CATALOG_REFRESH_MS
        // Явное действие (pull-to-refresh / «Повторить»): следующий тап по карточке
        // перечитает схему с сервера даже при кэше моложе мягкого TTL.
        if (userInitiated) configFreshSince = now
        val gen = ++catalogGen
        productsLoading = products.isEmpty(); productsError = false
        if (screen == Screen.ORDER) refreshChromeAndRows(false)
        val ctx = applicationContext
        thread(name = "catalog-load") {
            val startedAt = System.currentTimeMillis()
            val inv = try { InventoryRepository.load(ctx) } catch (e: Throwable) { Log.e(TAG, "catalog", e); null }
            val cachedStore = StoreUuidResolver.peek(ctx)
            val known = lastEnrich ?: CatalogCache.load(ctx, cachedStore)
            val knownAt = CatalogCache.savedAt(ctx, cachedStore)
            val cachedServerMode = CatalogMode.useServerCatalog(known?.features?.serverCatalog)
            val first = when {
                inv != null && known != null && cachedServerMode -> ServerCatalog.build(inv, known).products
                inv != null && known != null -> CatalogApi.merge(inv, known)
                inv != null -> CatalogApi.applySoftFocus(inv)
                else -> null
            }
            runOnUiThread {
                if (isFinishing || isDestroyed || gen != catalogGen) return@runOnUiThread
                productsLoading = false
                // Время «свежести» — по последнему реальному ответу (сеть или кэш).
                if (inv != null) catalogLoadedAt = if (knownAt > 0L) knownAt else System.currentTimeMillis()
                if (known != null) {
                    lastEnrich = known
                    upsellDefault = known.upsellDefault
                    if (knownAt > 0L) {
                        catalogNote = "Сохранённые данные от " + hhmm(knownAt)
                        Log.i(TAG, "catalog_cache ageMin=${((System.currentTimeMillis() - knownAt) / 60_000L).coerceAtLeast(0L)}")
                    }
                }
                serverCatalogMode = cachedServerMode
                if (first == null) { if (products.isEmpty()) productsError = true } else setProducts(first)
                CheckoutChoice.saveCombo(this, comboDiscountRub())
                if (screen == Screen.ORDER) refreshChromeAndRows(false)
            }
            if (inv == null) {
                // Локальная номенклатура недоступна — повторим скоро, а не через 5 мин.
                catalogCooldownMs = CATALOG_RETRY_MS
                runOnUiThread { swipeRefresh?.isRefreshing = false }
                Log.e(TAG, "catalog_inventory_failed source=ProductTable")
                return@thread
            }
            val storeUuid = StoreUuidResolver.resolve(ctx)
            val res = CatalogApi.fetchDetailed(storeUuid)
            val enrich = res.payload
            if (enrich == null || res.emptyResponse || (enrich.byUuid.isEmpty() && enrich.byName.isEmpty())) {
                // Сервер не отдал каталог — следующую попытку делаем через минуту.
                catalogCooldownMs = CATALOG_RETRY_MS
                runOnUiThread {
                    if (isFinishing || isDestroyed || gen != catalogGen) return@runOnUiThread
                    swipeRefresh?.isRefreshing = false
                    val keep = lastEnrich
                    val at = " от " + hhmm(if (knownAt > 0L) knownAt else System.currentTimeMillis())
                    catalogNote = when {
                        res.emptyResponse -> "Сервер вернул пустой каталог — оставлены сохранённые данные$at"
                        res.httpStatus >= 500 -> "Сервер каталога недоступен (HTTP ${res.httpStatus}) — данные$at"
                        else -> "Нет связи с сервером — данные$at"
                    }
                    if (keep == null && products.isEmpty()) productsError = true
                    val ms = System.currentTimeMillis() - startedAt
                    when {
                        res.httpStatus >= 400 ->
                            Log.e(TAG, "http_error GET /api/devices/catalog code=${res.httpStatus} ms=$ms")
                        res.emptyResponse -> Log.w(TAG, "catalog_empty ms=$ms")
                        else -> Log.w(TAG, "catalog_offline ms=$ms")
                    }
                    if (screen == Screen.ORDER) refreshChromeAndRows(false)
                }
                return@thread
            }
            // whoami/peek/catalog — одна точка: эхо backend не подменяет запрошенный store.
            if (storeUuid != null && enrich.storeUuid != null && !storeUuid.equals(enrich.storeUuid, ignoreCase = true)) {
                Log.e(TAG, "store_mismatch requested=$storeUuid echoed=${enrich.storeUuid}")
            }
            StoreUuidResolver.remember(ctx, storeUuid ?: enrich.storeUuid)
            CatalogCache.save(ctx, enrich, storeUuid ?: enrich.storeUuid)
            // Как строить витрину, решает флаг backend, но серверный режим пока выключен
            // на стороне кассы: в нём витрина рассыпается на отдельные объёмы (см. CatalogMode).
            val serverMode = CatalogMode.useServerCatalog(enrich.features?.serverCatalog)
            val serverShelf = if (serverMode) ServerCatalog.build(inv, enrich) else null
            val mergedResult = CatalogApi.mergeWithStats(inv, enrich)
            val merged = serverShelf?.products ?: mergedResult.first
            val match = mergedResult.second
            if (serverShelf != null) {
                Log.i(
                    "SC_CAT",
                    "mode=server store=${storeUuid ?: "-"} sellable=${serverShelf.shown} shown=${serverShelf.shown} " +
                        "hidden_flag=${serverShelf.hiddenByFlag} not_sellable=${serverShelf.notSellable} " +
                        "missing_terminal=${serverShelf.missingOnTerminal} absent_on_server=${serverShelf.absentOnServer}",
                )
            } else {
                Log.i(
                    "SC_CAT",
                    "mode=merge store=${storeUuid ?: "-"} shown=${merged.size} " +
                        "toppings=${merged.count { it.toppings.isNotEmpty() }}",
                )
            }
            val withTop = merged.count { it.toppings.isNotEmpty() }
            val withSellable = merged.count { it.toppings.any { top -> !top.evotorUuid.isNullOrBlank() } }
            runOnUiThread {
                if (isFinishing || isDestroyed || gen != catalogGen) return@runOnUiThread
                swipeRefresh?.isRefreshing = false
                lastEnrich = enrich
                silentAddByUuid.clear()
                serverCatalogMode = serverMode
                catalogFetchOk = true
                products = merged
                variantModel = DrinkVariants.build(merged)
                combos = Combos.from(merged)
                upsellDefault = enrich.upsellDefault
                catalogNote = serverShelf?.let { sh ->
                    when {
                        sh.missingOnTerminal > 0 -> "Каталог сервера: ${sh.shown} позиций, ${sh.missingOnTerminal} ещё не загружены на терминал"
                        sh.notSellable > 0 -> "Каталог сервера: ${sh.shown} позиций, ${sh.notSellable} не готовы к продаже"
                        else -> null
                    }
                }
                catalogLoadedAt = System.currentTimeMillis()
                Log.i(TAG, "enrich ok products=${merged.size} matchedUuid=${enrich.byUuid.size} matchedName=${enrich.byName.size} withToppings=$withTop sellableToppings=$withSellable store=$storeUuid")
                // Диагностика: ответ непустой, но ни один товар не обогащён — обычно значит,
                // что пришёл каталог другой точки (storeUuid не тот или отсутствует).
                val matched = merged.count { it.toppings.isNotEmpty() || it.hideFromMenu }
                if (matched == 0) Log.w(TAG, "enrich merge matched NOTHING store=$storeUuid — toppings will be empty")
                Log.i(
                    TAG,
                    "catalog_match total=${match.total} uuid=${match.byUuid} article=${match.byArticle} " +
                        "exactName=${match.byExactName} name=${match.byName} unmatched=${match.unmatched} " +
                        "hiddenFlag=${match.hiddenByFlag} hiddenCategory=${match.hiddenByCategory} " +
                        "grouped=${match.groupedExplicit} store=${storeUuid ?: "-"}",
                )
                if (match.unmatched > 0) {
                    // Почему товар не сопоставлен: артикул/имя, без секретов. Не больше 3 строк.
                    val sample = merged.asSequence()
                        .filter { it.toppings.isEmpty() && !it.hideFromMenu }
                        .take(3)
                        .map { "${it.article ?: it.uuid}:${it.name}" }
                        .toList()
                    Log.w(TAG, "catalog_unmatched count=${match.unmatched} sample=$sample")
                }
                Log.i(TAG, "catalog_loaded products=${merged.size} withToppings=$withTop ms=${System.currentTimeMillis() - startedAt}")
                if (screen == Screen.ORDER) refreshChromeAndRows(false)
            }
        }
    }

    // ───────────────────────── рендер ─────────────────────────

    private fun safeRender() {
        try { render() } catch (e: Throwable) {
            Log.e(TAG, "render", e)
            Toast.makeText(this, "Не удалось обновить экран", Toast.LENGTH_SHORT).show()
        }
    }

    private fun render() {
        dismissSheets()
        root.removeAllViews(); topBar.removeAllViews(); bottomBar.removeAllViews(); orderPane.removeAllViews()
        searchRunnable?.let { handler.removeCallbacks(it) }
        chipsScroll = null; chipsRow = null; chipViews.clear(); groupsCache = emptyList()
        recycler = null; adapter = null; payButton = null; cartButton = null; cartBarRoot = null; emptyCartBarRoot = null
        repeatOrderView = null; cartCountView = null; cartTotalView = null; cartSubView = null
        cartSidebar = null; cartSidebarRows = null; cartSidebarTotal = null; wideLayout = false
        scroll.visibility = View.VISIBLE; orderPane.visibility = View.GONE
        root.setPadding(dp(12), dp(8), dp(12), dp(16))
        bottomBar.setPadding(dp(12), dp(6), dp(12), dp(6)); bottomBar.setBackgroundColor(PAGE)
        if (screen != Screen.CARD) cardScreenRefreshed = CardScreenRefreshGate.onLeave()
        when (screen) {
            Screen.CARD -> renderCard()
            Screen.ORDER -> renderOrder()
            Screen.SHIFT -> renderShift()
            Screen.QUEUE -> renderQueue()
            Screen.POSTPAY -> renderPostPay()
        }
        if (screen != Screen.QUEUE) stopQueueTicker()
        Fonts.apply(topBar); Fonts.apply(root); Fonts.apply(orderPane); Fonts.apply(bottomBar)
        topBar.visibility = if (topBar.childCount == 0) View.GONE else View.VISIBLE
        bottomBar.visibility = if (bottomBar.childCount == 0) View.GONE else View.VISIBLE
    }

    private fun dismissSheets() {
        try { cartDialog?.dismiss() } catch (_: Throwable) {}
        try { checkoutDialog?.dismiss() } catch (_: Throwable) {}
        cartDialog = null; checkoutDialog = null
        if (screen != Screen.CARD) {
            val g = guestDialog
            guestDialog = null; guestBody = null
            try { g?.dismiss() } catch (_: Throwable) {}
        }
    }

    // ── Экран 1: карта (guest-sheet 1:1 index) ──

    private var guestDialog: BottomSheetDialog? = null
    private var guestBody: LinearLayout? = null

    /** Экран CARD = витрина под листом «Карта гостя» (`guest-sheet` в index). */
    private fun renderCard() {
        renderOrder()
        // Открыли карту гостя — один раз на вход подтягиваем свежее состояние с сервера.
        val card = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
        if (card != null && CardScreenRefreshGate.onEnter(cardScreenRefreshed)) {
            cardScreenRefreshed = true
            DeviceLog.info("card_screen_refresh", JSONObject().put("action", "enter"))
            refreshCardAsync()
        }
        val existing = guestDialog
        if (existing != null && existing.isShowing) { fillGuest(); return }
        openGuestSheet()
    }

    private fun openGuestSheet() {
        val dialog = BottomSheetDialog(this)
        guestDialog = dialog
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(WHITE) }
        sheetHead(root, "Карта гостя", "Лояльность 6.7 · чашки и бонусы") { closeGuestSheet() }
        val scroll = NestedScrollView(this).apply { overScrollMode = View.OVER_SCROLL_NEVER }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(4), dp(16), dp(16)) }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        guestBody = body
        dialog.setContentView(root)
        styleSheet(dialog)
        dialog.setOnDismissListener {
            if (guestDialog === dialog) {
                guestDialog = null; guestBody = null
                if (screen == Screen.CARD) { screen = Screen.ORDER; notice = null; safeRender() }
            }
        }
        fillGuest()
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    private fun closeGuestSheet() { guestDialog?.dismiss() }

    /**
     * Карта кэшбэка по телефону: 4 последние цифры или полный номер.
     *
     * 4 цифры → список клиентов. Хвост у всех матчей одинаковый, поэтому различает
     * код оператора в `phoneHint` (`+7 999 ••• 45 67`). Один матч выбирается сам,
     * при нескольких кассир спрашивает гостя. Полный номер → lookup; создание карты —
     * только явной кнопкой и с согласием. Поиск ничего не создаёт и не меняет.
     */
    private fun showPhoneCardSheet() {
        val dialog = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }
        sheetHead(root, "Карта кэшбэка", "4 последние цифры или телефон") { dialog.dismiss() }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(16))
        }
        val scroll = sheetScroll(root, box)

        val result = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        var busy = false

        fun money(kopecks: Long): String =
            rub(BigDecimal(kopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN))

        fun showError(text: String) {
            result.removeAllViews()
            result.addView(banner(text, Kind.WARN, 11f))
        }

        /** lookup/register отдают либо код, либо уже готовый текст — не маскируем второе. */
        fun profileError(p: CustomersApi.Profile): String = when {
            p.error == null -> "Не удалось выполнить запрос."
            p.error == "network" || p.error == "timeout" -> CustomersApi.errorText(0, p.error)
            p.httpStatus > 0 -> p.error
            else -> CustomersApi.errorText(0, p.error)
        }

        fun suffixError(r: CustomersApi.SuffixResult): String =
            if (r.httpStatus == 404) "Сервер не поддерживает поиск по 4 цифрам. Введите полный номер."
            else CustomersApi.errorText(r.httpStatus, r.error?.takeIf { it != "http_error" })

        fun selectError(r: CustomersApi.SelectResult): String =
            if (r.httpStatus == 404) "Клиент не найден. Обновите поиск."
            else CustomersApi.errorText(r.httpStatus, r.error?.takeIf { it != "http_error" })

        // Согласие нужно только для полного номера и выпуска карты; 4 цифры — без него.
        val consent = android.widget.CheckBox(this).apply {
            text = "Клиент согласен на обработку номера телефона для бонусной программы 6.7 COFFEE (версия v1)."
            textSize = 11f
            setTextColor(INK)
            setPadding(0, dp(8), 0, dp(4))
        }
        consent.setOnCheckedChangeListener { _, checked -> if (checked) consent.error = null }

        val phone = EditText(this).apply {
            hint = "4 последние цифры или +7 999 123-45-67"
            setRawInputType(InputType.TYPE_CLASS_NUMBER)
            isSingleLine = true
            textSize = 13f
            setTextColor(INK)
            setHintTextColor(UiKit.MUTED)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = rounded(WHITE, 11, LINE)
            setPadding(dp(12), 0, dp(12), 0)
        }
        fun inputDigits(): String = PhoneSuffix.digits(phone.text?.toString())
        val modeHint = TextView(this).apply {
            textSize = 10f
            setTextColor(UiKit.MUTED)
            setPadding(dp(2), dp(4), 0, 0)
        }
        fun renderModeHint() {
            modeHint.text = PhoneSuffix.hint(phone.text?.toString())
        }
        phone.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                // Одно поле, только цифры: 4 — суффикс, 10–11 — полный номер.
                val digits = PhoneSuffix.digits(s?.toString())
                if (digits != s?.toString()) {
                    s?.replace(0, s.length, digits)
                    phone.setSelection(phone.text?.length ?: 0)
                }
                renderModeHint()
            }
        })
        renderModeHint()

        /** Привязка подтверждённой карты: профиль + уже полученный resolve. */
        fun applyCard(
            profile: CustomersApi.Profile,
            resolved: CardInfo,
            label: String,
            phone: String? = null,
            suffixIt: String? = null,
            after: (CardInfo) -> Unit,
        ) {
            val cardCode = profile.cardCode?.trim().orEmpty()
            if (cardCode.isEmpty()) {
                showError("Сервер не вернул номер карты. Карта не выдана.")
                return
            }
            val identity = PhoneRenewal.fromSuffix(suffixIt.orEmpty(), profile.userId)
                ?: PhoneRenewal.of(phone, profile.userId)
            val info = resolved.copy(
                code = cardCode,
                cardCode = cardCode,
                cashbackKopecks = profile.balanceKopecks,
                balanceKopecks = profile.balanceKopecks,
                effectiveEarnPercent = profile.effectiveEarnPercent,
                phoneMasked = profile.phoneMasked ?: label,
                identifiedBy = "PHONE",
                kind = resolved.kind ?: "code",
                phoneUserId = identity?.userId,
                phoneSuffix = identity?.suffix,
            )
            // Новый гость не наследует выбор льготы предыдущего.
            CheckoutChoice.clearCard(this)
            benefitGuard.onCardCleared()
            pendingCashbackSheet = false
            reservationRefreshing = false
            pendingReserveCbs.clear()
            lastMissingPhoneIdentity = null
            cardScreenRefreshed = CardScreenRefreshGate.onLeave()
            cardEpoch++
            CardSession.set(this, info)
            lastCardCode = cardCode
            lastCardLabel = profile.phoneMasked ?: label
            notice = if (info.canRedeem) null else
                "Карта привязана. Списание бонусов недоступно без подтверждения сервера."
            noticeKind = if (info.canRedeem) Kind.INFO else Kind.WARN
            DeviceLog.info(
                "phone_card_applied",
                JSONObject()
                    .put("userId", identity?.userId ?: 0)
                    .put("renew", identity != null)
                    .put("canRedeem", info.canRedeem)
                    .put("reserved", info.reservationId != null)
                    .put("vouchers", info.vouchers.size)
                    .put("cashback", info.cashbackKopecks)
                    .put("kind", info.kind ?: "code")
                    .put("masked", DeviceLog.maskCard(info.cardCode)),
            )
            screen = Screen.ORDER
            safeRender()
            after(info)
        }

        /** Телефонный/4-значный клиент: сразу привязываем карту и открываем выбор льготы. */
        fun bindProfile(profile: CustomersApi.Profile, label: String, phone: String?, resolve: () -> CardInfo?) {
            if (busy) return
            busy = true
            result.removeAllViews()
            result.addView(banner("Проверяем карту…", Kind.INFO, 11f), LinearLayout.LayoutParams(MATCH, WRAP))
            thread(name = "phone-card-bind") {
                val resolved = try { resolve() } catch (t: Throwable) {
                    Log.w(TAG, "phone_card_bind", t)
                    null
                }
                runOnUiThread {
                    busy = false
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (resolved == null || resolved.code.isEmpty()) {
                        showError(
                            if (resolved?.freeStatus == "ERROR") resolved.note ?: "Карта не найдена на сервере"
                            else CustomersApi.NO_CONNECTION_MESSAGE,
                        )
                        return@runOnUiThread
                    }
                    applyCard(profile, resolved, label, phone) { info ->
                        dialog.dismiss()
                        handler.post { openAfterIdentify(info, autoClient = false, preferBonus = false) }
                    }
                }
            }
        }

        /**
         * Карточка клиента. [resolve] вызывается по кнопке: готовый ответ select или
         * `LoyaltyApi.resolveByPhone` для полного номера. cardCode — только серверный.
         */
        fun renderProfile(profile: CustomersApi.Profile, label: String, resolve: () -> CardInfo?) {
            result.removeAllViews()
            val cardBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = rounded(UiKit.SURFACE_2, 14, UiKit.LINE)
            }
            cardBox.addView(TextView(this).apply {
                text = "КАРТА КЭШБЭКА 6.7"
                textSize = 9.5f
                letterSpacing = 0.12f
                weight(Fonts.SEMIBOLD)
                setTextColor(UiKit.MUTED)
            })
            cardBox.addView(TextView(this).apply {
                text = profile.phoneMasked ?: label
                textSize = 17f
                weight(Fonts.STRONG)
                setTextColor(INK)
                setPadding(0, dp(3), 0, 0)
            })
            cardBox.addView(TextView(this).apply {
                text = "Баланс: " + money(profile.balanceKopecks)
                textSize = 12f
                weight(Fonts.SEMIBOLD)
                setTextColor(INK)
                setPadding(0, dp(6), 0, 0)
            })
            cardBox.addView(TextView(this).apply {
                text = "Кэшбэк: " + (profile.effectiveEarnPercent?.let { "$it%" } ?: "—")
                textSize = 11f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(2), 0, 0)
            })
            result.addView(cardBox, LinearLayout.LayoutParams(MATCH, WRAP))

            fun bind(after: (CardInfo) -> Unit) {
                if (busy) return
                busy = true
                result.addView(banner("Проверяем карту…", Kind.INFO, 11f),
                    LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) })
                thread(name = "phone-card-bind") {
                    val resolved = try { resolve() } catch (t: Throwable) {
                        Log.w(TAG, "phone_card_bind", t)
                        null
                    }
                    runOnUiThread {
                        busy = false
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        // Сессию создаём только из успешного resolve: OFFLINE/5xx не дают карту.
                        if (resolved == null || resolved.code.isEmpty()) {
                            showError(
                                if (resolved?.freeStatus == "ERROR") {
                                    resolved.note ?: "Карта не найдена на сервере"
                                } else {
                                    CustomersApi.NO_CONNECTION_MESSAGE
                                },
                            )
                            return@runOnUiThread
                        }
                        applyCard(profile, resolved, label, after = after)
                    }
                }
            }

            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(10), 0, 0)
            }
            actions.addView(btn("К заказу", "primary") { bind { info ->
                dialog.dismiss()
                handler.post { openAfterIdentify(info, autoClient = false, preferBonus = false) }
            } },
                LinearLayout.LayoutParams(0, dp(48), 1f))
            actions.addView(btn("Списать бонусы", "ghost") { bind { info ->
                dialog.dismiss()
                handler.post { openAfterIdentify(info, autoClient = false, preferBonus = true) }
            } }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(8) })
            result.addView(actions, LinearLayout.LayoutParams(MATCH, WRAP))
        }

        /** Номер не найден: регистрация только по явному действию и с согласием. */
        fun renderCreate(digits: String) {
            result.removeAllViews()
            result.addView(banner("Номер не найден. Проверьте согласие и создайте карту.", Kind.INFO, 11f))
            result.addView(btn("Создать карту", "primary") {
                if (!PhoneConsent.createAllowed(consent.isChecked)) {
                    consent.error = PhoneConsent.MESSAGE
                    scroll.post { scroll.smoothScrollTo(0, consent.top.coerceAtLeast(0)) }
                    consent.requestFocus()
                    return@btn
                }
                if (busy) return@btn
                busy = true
                thread(name = "phone-card-register") {
                    val created = try {
                        CustomersApi.register(digits, CustomersApi.CONSENT_VERSION)
                    } catch (t: Throwable) {
                        Log.w(TAG, "phone_card_register", t)
                        CustomersApi.Profile(found = false, error = "network")
                    }
                    runOnUiThread {
                        busy = false
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        when {
                            !created.ok -> showError(profileError(created))
                            created.cardCode.isNullOrBlank() ->
                                showError("Сервер не вернул номер карты. Карта не выдана.")
                            else -> bindProfile(created, PhoneUtil.masked(digits), digits) {
                                LoyaltyApi.resolveByPhone(digits)
                            }
                        }
                    }
                }
            }, LinearLayout.LayoutParams(MATCH, dp(48)).apply { topMargin = dp(8) })
        }

        /** Выбор клиента: сервер ещё раз проверяет суффикс и делает телефонный resolve. */
        fun selectAndBind(suffix: String, match: CustomersApi.SuffixMatch) {
            if (busy) return
            busy = true
            result.removeAllViews()
            result.addView(banner("Проверяем карту…", Kind.INFO, 11f))
            thread(name = "phone-suffix-select") {
                val picked = try {
                    CustomersApi.selectSuffix(suffix, match.userId)
                } catch (t: Throwable) {
                    Log.w(TAG, "phone_suffix_select", t)
                    CustomersApi.SelectResult(error = "network")
                }
                runOnUiThread {
                    busy = false
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    val selected = picked.selected
                    if (picked.error != null || selected == null) {
                        showError(selectError(picked))
                        return@runOnUiThread
                    }
                    val label = selected.profile.phoneMasked ?: match.phoneHint ?: "•••• $suffix"
                    applyCard(selected.profile, selected.loyalty, label, phone = null, suffixIt = suffix) { info ->
                        dialog.dismiss()
                        handler.post { openAfterIdentify(info, autoClient = false, preferBonus = false) }
                    }
                }
            }
        }

        fun renderMatches(suffix: String, matches: List<CustomersApi.SuffixMatch>) {
            result.removeAllViews()
            result.addView(TextView(this).apply {
                text = "Найдено: ${matches.size}. Спросите гостя, какой номер его."
                textSize = 11f
                setTextColor(UiKit.MUTED)
                setPadding(0, 0, 0, dp(8))
            })
            matches.forEach { match ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = rounded(WHITE, 12, LINE)
                    isClickable = true
                }
                val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                texts.addView(TextView(this).apply {
                    text = match.phoneHint ?: "•••• $suffix"
                    textSize = 13f
                    weight(Fonts.SEMIBOLD)
                    setTextColor(INK)
                })
                match.nickname?.takeIf { it.isNotBlank() }?.let { nick ->
                    texts.addView(TextView(this).apply {
                        text = nick
                        textSize = 10.5f
                        setTextColor(UiKit.MUTED)
                    })
                }
                row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))
                row.addView(TextView(this).apply {
                    text = "Выбрать"
                    textSize = 11f
                    weight(Fonts.SEMIBOLD)
                    setTextColor(BRAND)
                })
                row.setOnClickListener { selectAndBind(suffix, match) }
                result.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6) })
            }
        }

        fun searchSuffix(suffix: String) {
            if (busy) return
            busy = true
            result.removeAllViews()
            result.addView(banner("Ищем по 4 цифрам…", Kind.INFO, 11f))
            thread(name = "phone-suffix") {
                val res = try {
                    CustomersApi.suffix(suffix)
                } catch (t: Throwable) {
                    Log.w(TAG, "phone_suffix", t)
                    CustomersApi.SuffixResult(error = "network")
                }
                runOnUiThread {
                    busy = false
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    when {
                        res.error != null -> showError(suffixError(res))
                        // Сервер отдаёт максимум 20 + truncated: дальше уточняем полный номер.
                        res.truncated || res.matches.size > PhoneSuffix.MAX_MATCHES -> {
                            result.removeAllViews()
                            result.addView(banner("Больше 20 совпадений. Введите полный номер телефона.", Kind.WARN, 11f))
                        }
                        res.matches.isEmpty() -> {
                            result.removeAllViews()
                            result.addView(
                                banner("Номер с такими последними цифрами не найден. Введите полный номер или создайте карту.", Kind.INFO, 11f),
                            )
                        }
                        else -> {
                            val only = PhoneSuffix.autoSelect(res.matches)
                            if (only != null) selectAndBind(suffix, only) else renderMatches(suffix, res.matches)
                        }
                    }
                }
            }
        }

        fun searchFull(digits: String) {
            if (busy) return
            // Полный номер — только с согласием: без него даже lookup не уходит.
            if (!PhoneConsent.fullLookupAllowed(consent.isChecked)) {
                consent.error = PhoneConsent.MESSAGE
                showError(PhoneConsent.MESSAGE)
                scroll.post { scroll.smoothScrollTo(0, consent.top.coerceAtLeast(0)) }
                consent.requestFocus()
                return
            }
            busy = true
            result.removeAllViews()
            result.addView(banner("Ищем карту…", Kind.INFO, 11f))
            thread(name = "phone-card-lookup") {
                val found = try {
                    CustomersApi.lookup(digits)
                } catch (t: Throwable) {
                    Log.w(TAG, "phone_card_lookup", t)
                    CustomersApi.Profile(found = false, error = "network")
                }
                runOnUiThread {
                    busy = false
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    when {
                        !found.ok -> showError(profileError(found))
                        found.found -> bindProfile(found, PhoneUtil.masked(digits), digits) {
                            LoyaltyApi.resolveByPhone(digits)
                        }
                        else -> renderCreate(digits)
                    }
                }
            }
        }

        fun hidePhoneKeyboard() {
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.hideSoftInputFromWindow(phone.windowToken, 0)
            phone.clearFocus()
        }

        fun submit() {
            if (busy) return
            hidePhoneKeyboard()
            val digits = inputDigits()
            when (PhoneSuffix.mode(digits)) {
                PhoneSuffix.Mode.SUFFIX -> searchSuffix(digits)
                PhoneSuffix.Mode.PHONE -> searchFull(PhoneUtil.toApiDigits(digits))
                else -> showError("Введите 4 последние цифры или полный номер (10–11 цифр).")
            }
        }

        val find = btn("Найти", "primary") { submit() }
        phone.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                actionId == EditorInfo.IME_ACTION_GO ||
                actionId == EditorInfo.IME_ACTION_DONE ||
                actionId == EditorInfo.IME_NULL
            ) {
                submit(); true
            } else false
        }
        box.addView(consent, LinearLayout.LayoutParams(MATCH, WRAP))
        box.addView(phone, LinearLayout.LayoutParams(MATCH, dp(50)).apply { topMargin = dp(6) })
        box.addView(modeHint, LinearLayout.LayoutParams(MATCH, WRAP))
        box.addView(find, LinearLayout.LayoutParams(MATCH, dp(48)).apply { topMargin = dp(10) })
        box.addView(result, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) })
        box.addView(
            noteRow("4 цифры ищут без согласия. Полный номер и выпуск карты — только с ним."),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) },
        )

        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        dialog.show()
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    private fun fillGuest() {
        val body = guestBody ?: return
        body.removeAllViews()
        val card = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }

        if (resolving) body.addView(banner("Проверяем карту…", Kind.INFO, 11f), LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
        notice?.let { body.addView(banner(it, noticeKind, 11f), LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) }) }

        if (card != null) {
            // .guest-card
            val gc = FrameLayout(this).apply { background = rounded(BRAND, 18, null) }
            gc.addView(android.widget.ImageView(this).apply {
                setImageResource(R.drawable.logo_67_mark); alpha = 0.08f
                setColorFilter(WHITE, android.graphics.PorterDuff.Mode.SRC_IN)
            }, FrameLayout.LayoutParams(dp(162), dp(165), Gravity.BOTTOM or Gravity.END).apply { rightMargin = -dp(18); bottomMargin = -dp(28) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(15), dp(15), dp(15)) }
            col.addView(TextView(this).apply {
                text = "6.7 CLUB · КАРТА ГОСТЯ"; textSize = 10f; weight(Fonts.SEMIBOLD); letterSpacing = 0.16f; setTextColor(0x9EFFFFFF.toInt())
            })
            col.addView(TextView(this).apply {
                text = card.cardCode.ifBlank { "Гость" }; textSize = 21f; weight(Fonts.STRONG); letterSpacing = -0.025f; setTextColor(WHITE)
                setPadding(0, dp(4), 0, 0)
            })
            if (card.freeStatus == "OFFLINE") col.addView(TextView(this).apply {
                text = "Нет связи · баланс неизвестен"; textSize = 10f; setTextColor(0xADFFFFFF.toInt())
            })
            val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(18), 0, 0) }
            fun stat(label: String, value: String, first: Boolean) {
                val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                c.addView(TextView(this).apply { text = label; textSize = 10f; letterSpacing = 0.08f; setTextColor(0x8CFFFFFF.toInt()) })
                c.addView(TextView(this).apply { text = value; textSize = 19f; weight(Fonts.STRONG); letterSpacing = -0.02f; setTextColor(WHITE); setPadding(0, dp(2), 0, 0) })
                stats.addView(c, LinearLayout.LayoutParams(WRAP, WRAP).apply { if (!first) leftMargin = dp(22) })
            }
            // Прогресс и «подарок» считает CardProgress: для ручного кода сервер скрывает льготы,
            // поэтому показываем то, что известно, и не обещаем списание.
            val progress = CardProgress.of(card)
            stat("ЧАШКИ", "${progress.cups} / ${progress.goal}", true)
            stat("БОНУСЫ", if (progress.cashbackKnown) "${progress.cashbackKopecks / 100}" else "—", false)
            col.addView(stats)
            col.addView(UiKit.loyaltyDots(this, progress.cups, progress.goal, onColor = 0xFFF6F3EE.toInt()).apply {
                // .gc-progress .lc-dots i: высота 7
                for (i in 0 until childCount) getChildAt(i).layoutParams.height = dp(7)
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) })
            col.addView(TextView(this).apply {
                text = cardProgressLine(card, progress, inReceipt = true)
                textSize = 10f; setTextColor(0xB3FFFFFF.toInt()); setPadding(0, dp(7), 0, 0)
            })
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(14), 0, 0) }
            actions.addView(TextView(this).apply {
                text = "К заказу"; textSize = 10f; weight(Fonts.SEMIBOLD); gravity = Gravity.CENTER; setTextColor(INK)
                setPadding(dp(12), 0, dp(12), 0); background = rounded(0xFFF6F3EE.toInt(), 9, null); isClickable = true
                setOnClickListener { notice = null; screen = Screen.ORDER; safeRender() }
            }, LinearLayout.LayoutParams(WRAP, dp(36)).apply { rightMargin = dp(6) })
            actions.addView(TextView(this).apply {
                text = "Сменить клиента"; textSize = 10f; weight(Fonts.SEMIBOLD); gravity = Gravity.CENTER; setTextColor(WHITE)
                setPadding(dp(12), 0, dp(12), 0); background = rounded(0x24FFFFFF.toInt(), 9, null); isClickable = true
                setOnClickListener { forgetCard(); notice = null; screen = Screen.CARD; safeRender() }
            }, LinearLayout.LayoutParams(WRAP, dp(36)))
            col.addView(actions)
            gc.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))
            body.addView(gc, LinearLayout.LayoutParams(MATCH, WRAP))
            body.addView(noteRow("Бонусы списываются на этот чек. Чашки начисляются после оплаты — по одной за каждый напиток."),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) })
            Fonts.apply(body)
            return
        }

        // .qr-zone — видоискатель сканера (QR гостя считывает сканер кассы)
        val qr = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(18), dp(12), dp(14))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(UiKit.SURFACE_2); cornerRadius = dp(16).toFloat()
                setStroke(dp(1), UiKit.LINE_STRONG, dp(4).toFloat(), dp(3).toFloat())
            }
        }
        qr.addView(FrameLayout(this).apply {
            background = rounded(WHITE, 12, null); Ds.shadowS(this)
            addView(icon(this@MainActivity, R.drawable.ic_scan, 78f, INK), FrameLayout.LayoutParams(dp(78), dp(78), Gravity.CENTER))
        }, LinearLayout.LayoutParams(dp(134), dp(134)))
        qr.addView(TextView(this).apply { text = "Поднесите карту гостя"; textSize = 11.5f; weight(Fonts.SEMIBOLD); setTextColor(INK); setPadding(0, dp(10), 0, 0) })
        qr.addView(TextView(this).apply { text = "QR в PWA 6.7 Coffee · или введите номер карты"; textSize = 10f; setTextColor(UiKit.MUTED); gravity = Gravity.CENTER; setPadding(0, dp(2), 0, 0) })
        body.addView(qr, LinearLayout.LayoutParams(MATCH, WRAP))

        // .guest-divider
        val div = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(14), 0, dp(10)) }
        div.addView(View(this).apply { setBackgroundColor(LINE) }, LinearLayout.LayoutParams(0, dp(1), 1f))
        div.addView(TextView(this).apply { text = "ИЛИ ПО НОМЕРУ"; textSize = 10f; letterSpacing = 0.11f; weight(Fonts.SEMIBOLD); setTextColor(UiKit.MUTED) },
            LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(10); rightMargin = dp(10) })
        div.addView(View(this).apply { setBackgroundColor(LINE) }, LinearLayout.LayoutParams(0, dp(1), 1f))
        body.addView(div)

        // .phone-field
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val field = EditText(this).apply {
            hint = "Номер карты или QR"
            setRawInputType(InputType.TYPE_CLASS_NUMBER)
            isSingleLine = true
            textSize = 12f
            setTextColor(INK)
            setHintTextColor(UiKit.MUTED)
            imeOptions = EditorInfo.IME_ACTION_GO
            setSelectAllOnFocus(true)
            isEnabled = !resolving
            background = rounded(WHITE, 11, LINE)
            setPadding(dp(12), 0, dp(12), 0)
        }
        input = field
        row.addView(field, LinearLayout.LayoutParams(0, dp(44), 1f))
        row.addView(FrameLayout(this).apply {
            background = rounded(INK, 11, null); isClickable = true; contentDescription = "Найти гостя"
            addView(icon(this@MainActivity, R.drawable.ic_search, 17f, WHITE), FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER))
            setOnClickListener { if (!resolving) resolve(field.text.toString()) }
        }, LinearLayout.LayoutParams(dp(46), dp(44)).apply { leftMargin = dp(7) })
        body.addView(row)
        body.addView(btn("Телефон / карта кэшбэка", "ghost") { showPhoneCardSheet() },
            LinearLayout.LayoutParams(MATCH, dp(46)).apply { topMargin = dp(8) })

        val last = lastCardCode
        if (last != null && !resolving) {
            body.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(9), dp(10), dp(9)); background = rounded(WHITE, 12, LINE); isClickable = true
                setOnClickListener { resolve(last) }
                addView(TextView(this@MainActivity).apply {
                    text = (lastCardLabel ?: last).take(1).uppercase(); textSize = 11f; weight(Fonts.STRONG); gravity = Gravity.CENTER
                    setTextColor(BRAND); background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(UiKit.BRAND_SOFT) }
                }, LinearLayout.LayoutParams(dp(32), dp(32)).apply { rightMargin = dp(9) })
                val t = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
                t.addView(TextView(this@MainActivity).apply { text = "Последняя: ${lastCardLabel ?: last.take(12)}"; textSize = 10.5f; weight(Fonts.SEMIBOLD); setTextColor(INK) })
                t.addView(TextView(this@MainActivity).apply { text = "Нажмите, чтобы привязать снова"; textSize = 10f; setTextColor(UiKit.MUTED) })
                addView(t, LinearLayout.LayoutParams(0, WRAP, 1f))
                addView(icon(this@MainActivity, R.drawable.ic_chevron_sm, 12f, UiKit.MUTED), LinearLayout.LayoutParams(dp(12), dp(12)))
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) })
        }
        body.addView(noteRow("Карта гостя одна для кассы и PWA: чашки, бонусы и подарки считаются одинаково."),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) })
        body.addView(btn("Продолжить без карты", "ghost") { forgetCard(); notice = null; screen = Screen.ORDER; safeRender() },
            LinearLayout.LayoutParams(MATCH, dp(50)).apply { topMargin = dp(14) })

        field.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) { resolve(field.text.toString()); true } else false
        }
        field.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val value = s?.toString()?.trim().orEmpty()
                if (value.contains('.') && value.length > 20 && value.length < 4000) {
                    qrRunnable?.let { handler.removeCallbacks(it) }
                    val r = Runnable { if (!resolving && screen == Screen.CARD) resolve(value) }
                    qrRunnable = r; handler.postDelayed(r, 250)
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        Fonts.apply(body)
    }

    /** `.cart-note`: значок i 12 + текст 9→10. */
    private fun noteRow(t: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(icon(this@MainActivity, R.drawable.ic_info, 12f, UiKit.MUTED), LinearLayout.LayoutParams(dp(12), dp(12)).apply { rightMargin = dp(5); topMargin = dp(1) })
        addView(TextView(this@MainActivity).apply { text = t; textSize = 10f; setTextColor(UiKit.MUTED); setLineSpacing(0f, 1.2f) }, LinearLayout.LayoutParams(0, WRAP, 1f))
    }

    private fun resolve(raw: String) {
        val code = raw.trim().removePrefix("6.7:").removePrefix("67coffee:").trim()
        if (code.isEmpty()) { input?.error = "Введите номер карты или отсканируйте QR"; return }
        if (resolving) return
        val seq = ++resolveSeq
        val epoch = cardEpoch
        resolving = true; notice = null; safeRender()
        thread(name = "loyalty-lookup") {
            val info = LoyaltyApi.resolve(code)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                // Более новый resolve или сброс карты уже отменил этот ответ.
                if (seq != resolveSeq) return@runOnUiThread
                resolving = false
                if (epoch != cardEpoch) return@runOnUiThread
                // Apply barcode that arrived while resolve was in flight.
                val pendingScan = ScannerHub.poll()
                if (info.code.isNotEmpty()) {
                    val previous = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
                    if (previous != null && previous.code != info.code && previous.cardCode != info.cardCode) {
                        // Новый клиент: старый выбор льготы не должен утечь в чужой чек.
                        CheckoutChoice.clearCard(this)
                        benefitGuard.onCardCleared()
                    }
                    pendingReserveCbs.clear()
                    lastMissingPhoneIdentity = null
                    pendingCashbackSheet = false
                    cardScreenRefreshed = CardScreenRefreshGate.onLeave()
                    cardEpoch++
                    CardSession.set(this, info)
                    DeviceLog.info(
                        "card_resolved",
                        JSONObject()
                            .put("kind", CardSession.kindOf(code))
                            .put("free", info.freeAvailable)
                            .put("cb", info.cashbackKopecks)
                            .put("reserved", info.reservationId != null),
                    )
                    lastCardCode = code; lastCardLabel = info.cardCode.ifBlank { null }
                    screen = Screen.ORDER
                    // Причина сбоя/ограничения остаётся видна на экране заказа.
                    when {
                        info.freeStatus == "OFFLINE" && info.note != null -> {
                            notice = info.note; noticeKind = Kind.WARN
                        }
                        info.freeStatus == "ALREADY_RESERVED" -> {
                            notice = "Карта уже зарезервирована на другой кассе. Завершите там чек или подождите."
                            noticeKind = Kind.WARN
                        }
                        else -> notice = null
                    }
                } else {
                    // Карта не подтвердилась: следующая привязка снова получит окно льготы.
                    forgetCard()
                    if (info.freeStatus == "ERROR") {
                        Log.e(TAG, "resolve_failed kind=${CardSession.kindOf(code)} code=${info.errorCode ?: "unknown"} reason=${info.note}")
                    } else {
                        Log.w(TAG, "resolve_offline kind=${CardSession.kindOf(code)}")
                    }
                    if (info.freeStatus == "ERROR") {
                        notice = info.note ?: "Карта не найдена"; noticeKind = Kind.ERROR
                    } else {
                        notice = (info.note ?: "Нет связи с сервером.") + " Номер карты без связи принять нельзя: отсканируйте QR или продолжите без карты."
                        noticeKind = Kind.WARN
                    }
                }
                safeRender()
                // G02: сразу после привязки карты спрашиваем один раз, применить ли льготу.
                if (info.code.isNotEmpty()) openAfterIdentify(info, autoClient = true)
                if (!pendingScan.isNullOrBlank() && !resolving) {
                    handleScannedCode(pendingScan)
                }
            }
        }
    }

    // ── Экран 2: каталог + липкая корзина ──

    private fun renderOrder() {
        val card = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
        val m = Ds.metrics(this)
        scroll.visibility = View.GONE
        orderPane.visibility = View.VISIBLE
        orderPane.setPadding(0, 0, 0, 0)
        wideLayout = m.mode == Ds.Mode.M10
        cartSidebar = null; cartSidebarRows = null; cartSidebarTotal = null; cartDockFill = null

        // .pos-head
        topBar.setPadding(dp(m.headPadH), dp(m.headPadTop), dp(m.headPadH), dp(m.headPadBottom))
        topBar.addView(buildPosHead(card), LinearLayout.LayoutParams(MATCH, WRAP))
        notice?.let { topBar.addView(banner(it, noticeKind, 12f).apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(6) }) }
        catalogNote?.let {
            topBar.addView(banner(it, Kind.WARN, 11f).apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(6) })
        }

        val stage = FrameLayout(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
        val catalogColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(catalogColumn, LinearLayout.LayoutParams(0, MATCH, 1f))

        // .search + .scan-btn  (строка прокручивается вместе со списком, как .sale-scroll)

        // .cats
        val strip = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; clipToPadding = false; overScrollMode = View.OVER_SCROLL_NEVER
            setPadding(dp(m.sidePad), 0, dp(m.sidePad), dp(2))
        }
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        strip.addView(chips)
        chipsScroll = strip; chipsRow = chips
        chipsHost = strip

        val ad = CatalogAdapter(CatalogCallbacks(
            onTap = { onProductTap(it) },
            onInfo = { showRecipe(it) },
            onRetry = { loadProducts() },
            onInc = { prod ->
                // Комбо нельзя добавить одной позицией: набор собирается из реальных товаров.
                val combo = combos.firstOrNull { it.id == prod.uuid }
                when {
                    combo != null -> showComboSheet(combo)
                    variantModel.hasChoice(prod) -> openProduct(prod)
                    // «+» на плитке — такой же путь в чек: без подтверждения сервера
                    // («схем нет») продавать нельзя, иначе обязательное молоко обходится.
                    silentAddByUuid[prod.uuid] != true -> openProduct(prod)
                    else -> {
                        Cart.add(CartLine(prod.uuid, prod.name, prod.priceRub, BigDecimal.ONE, prod.recipe, prod.freeEligible))
                        onCartChanged()
                    }
                }
            },
            onDec = { prod ->
                if (combos.none { it.id == prod.uuid }) {
                    Cart.decAny(variantModel.variantsOf(prod).map { it.uuid })
                    onCartChanged()
                }
            },
            qtyOf = { prod -> Cart.qtyAny(variantModel.variantsOf(prod).map { it.uuid }) },
            benefitBadge = { prod -> catalogBenefitBadge(prod) },
        ))
        adapter = ad
        val columns = m.cols
        val rv = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, columns).also { gm ->
                gm.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int {
                        val row = ad.currentList.getOrNull(position) ?: return columns
                        return when (row) { is CatalogRow.Item, is CatalogRow.Skeleton -> 1; else -> columns }
                    }
                }
            }
            adapter = ad
            addItemDecoration(TileGridDecoration(columns, dp(m.sidePad), dp(m.gap)))
            itemAnimator = null
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
            // .sale-scroll: padding-bottom 96 — чтобы корзина-бар не закрывала последний ряд
            setPadding(0, dp(4), 0, dp(if (m.mode == Ds.Mode.M10) 24 else 96))
            setHasFixedSize(true)
            setItemViewCacheSize(8)
            contentDescription = "Каталог товаров"
        }
        recycler = rv
        // Pull-to-refresh: ручное обновление каталога (п.6 контракта) без перезапуска приложения.
        val swipe = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(UiKit.BRAND, INK)
            setProgressBackgroundColorSchemeColor(WHITE)
            setOnRefreshListener { loadProducts(userInitiated = true) }
            addView(rv, ViewGroup.LayoutParams(MATCH, MATCH))
        }
        swipeRefresh = swipe
        catalogColumn.addView(swipe, LinearLayout.LayoutParams(MATCH, 0, 1f))

        if (wideLayout) {
            // Закреплённый чек справа 372 (`.mode-10 #cartOverlay .sheet`).
            val (panel, fill) = buildCartPanel(true) { }
            cartDockFill = fill
            val dock = FrameLayout(this).apply {
                background = leftBorder(WHITE)
                addView(panel, FrameLayout.LayoutParams(MATCH, MATCH))
            }
            content.addView(dock, LinearLayout.LayoutParams(dp(m.cartDockW), MATCH))
        }
        stage.addView(content, FrameLayout.LayoutParams(MATCH, MATCH))

        // .cartbar / .empty-cartbar плавают поверх списка
        if (!wideLayout) {
            val bar = buildCartBar(card)
            stage.addView(bar, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM).apply {
                leftMargin = dp(m.barInset); rightMargin = dp(m.barInset); bottomMargin = dp(m.barBottom)
            })
        }
        orderPane.addView(stage, LinearLayout.LayoutParams(MATCH, 0, 1f))
        bottomBar.setPadding(0, 0, 0, 0)
        bottomBar.setBackgroundColor(PAGE)
        bottomBar.elevation = 0f
        refreshChromeAndRows(false)
        updateBar()
    }

    private var chipsHost: View? = null
    private var searchQuery: String = ""


    private fun leftBorder(color: Int): android.graphics.drawable.Drawable {
        val line = android.graphics.drawable.ColorDrawable(LINE)
        val fill = android.graphics.drawable.ColorDrawable(color)
        return android.graphics.drawable.LayerDrawable(arrayOf(line, fill)).apply { setLayerInset(1, dp(1), 0, 0, 0) }
    }

    private fun refreshCartSidebar() { cartDockFill?.invoke() }

    /** Поиск/чипы (если набор групп изменился) + строки списка. */
    private fun refreshChromeAndRows(toTop: Boolean) {
        // Группы: из Evotor parent + из merge categoryName (6.7).
        val labels = products.filter { !it.hideFromMenu }.mapNotNull { it.groupName?.takeIf { n -> n.isNotBlank() } }
            .distinct()
        // Порядок и чип «Всё» — из админки (`menu`); без настройки — алфавит и «Всё», как раньше.
        val menu = lastEnrich?.menu
        val groups = MenuTabs.order(labels, products, menu)
        if (groups != groupsCache || menu != menuCache || chipViews.isEmpty()) {
            groupsCache = groups
            menuCache = menu
            rebuildChips()
        }
        refreshRows(toTop)
    }

    /** cats + .chip 1:1 index: height 38, pill, selected = ink (не brand). */
    private fun rebuildChips() {
        val row = chipsRow ?: return
        row.removeAllViews(); chipViews.clear()
        if (group == GROUP_COMBOS && combos.isEmpty()) group = null
        if (group != null && group != GROUP_COMBOS && group !in groupsCache) group = null
        // Без чипа «Всё» список не должен остаться «без выбранной вкладки»: открываем первую группу.
        if (group == null && groupsCache.isNotEmpty() && !MenuTabs.showAll(lastEnrich?.menu)) {
            group = groupsCache.first()
        }
        fun add(label: String, value: String?) {
            val tv = TextView(this).apply {
                text = label
                textSize = 11.5f
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dp(14), 0, dp(14), 0)
                weight(Fonts.MEDIUM)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (group != value) { group = value; updateChipStyles(); refreshRows(true) }
                }
            }
            row.addView(tv, LinearLayout.LayoutParams(WRAP, dp(38)).apply { rightMargin = dp(6) })
            chipViews.add(value to tv)
        }
        if (MenuTabs.showAll(lastEnrich?.menu)) add("Всё", null)
        if (combos.isNotEmpty()) add("Комбо", GROUP_COMBOS)
        groupsCache.forEach { add(it, it) }
        updateChipStyles()
        chipsScroll?.visibility =
            if (groupsCache.isEmpty() && combos.isEmpty()) View.GONE else View.VISIBLE
        Fonts.apply(row)
    }

    private fun updateChipStyles() {
        for ((value, tv) in chipViews) {
            val on = group == value
            // index .chip.on → background: var(--ink); color: #fff
            tv.setTextColor(if (on) WHITE else UiKit.INK_2)
            tv.background = rounded(if (on) INK else WHITE, 999, if (on) INK else LINE)
        }
    }

    /** Пересчёт строк в памяти (каталог уже загружен) и diff в адаптер; дерево view не пересобирается. */
    private fun refreshRows(toTop: Boolean) {
        val ad = adapter ?: return
        val rows = computeRows()
        if (toTop) ad.submitList(rows) { recycler?.scrollToPosition(0) } else ad.submitList(rows)
    }

    /**
     * Одна короткая фраза, объясняющая кассиру состояние льгот (блок C).
     * Возвращает null, если объяснять нечего.
     */
    private fun loyaltyHint(card: CardInfo, progress: CardProgress): String? {
        val reserved = DiscountCalc.reserved(card, System.currentTimeMillis() / 1000)
        val eligible = Cart.all().any { it.freeEligible }
        val phone = CardSession.isPhoneCard(card)
        return when {
            card.freeStatus == "ALREADY_RESERVED" ->
                "Подарок уже зарезервирован на другой кассе. Завершите там чек или подождите."
            card.freeStatus == "OFFLINE" ->
                "Нет связи: подарок и кэшбэк недоступны, чашки начислятся после чека."
            progress.giftAvailable && !reserved && progress.kind == "code" && !phone ->
                "Для списания подарка нужен QR клиента: по номеру карты подарок не списывается."
            progress.giftAvailable && reserved && !eligible ->
                "Нет подходящего напитка в чеке для подарка."
            progress.giftAvailable && reserved && eligible ->
                "Подарок доступен — примените в листе «Лояльность»."
            progress.cashbackKnown && progress.cashbackKopecks > 0L && !reserved && phone ->
                "Бонусы можно списать на кассе."
            progress.cashbackKnown && progress.cashbackKopecks > 0L && !reserved ->
                "Кэшбэк по номеру карты не списывается — нужен QR или телефон."
            else -> null
        }
    }

    /**
     * Подпись под прогрессом карты. Никогда не обещает списание, которого не будет:
     * по ручному коду сервер скрывает льготы, поэтому там — «по QR-карте».
     */
    private fun cardProgressLine(card: CardInfo, progress: CardProgress, inReceipt: Boolean): String {
        val phone = CardSession.isPhoneCard(card)
        return when {
            !progress.giftKnown && !progress.giftAvailable -> "Бонусы и подарок — по QR-карте"
            progress.redeemEnabled && inReceipt -> "Бесплатный напиток доступен в этом чеке"
            progress.giftAvailable && progress.kind == "code" && !phone ->
                "Подарок доступен · списание по QR-карте"
            progress.giftAvailable -> "Подарок доступен"
            else -> "Ещё ${progress.left} ${plural(progress.left, "чашка", "чашки", "чашек")} до бесплатного напитка"
        }
    }

    private fun plural(n: Int, one: String, few: String, many: String): String {
        val m100 = n % 100; val m10 = n % 10
        return when {
            m100 in 11..14 -> many
            m10 == 1 -> one
            m10 in 2..4 -> few
            else -> many
        }
    }

    /** `.tile-meta`: «3 размера · молоко» для напитка с выбором, иначе категория. */
    private fun tileMeta(p: CatalogProduct): String {
        if (p.isCombo) return "Напиток + выпечка"
        val sizes = variantModel.variantsOf(p).size
        val parts = ArrayList<String>(2)
        if (sizes > 1) parts.add("$sizes ${plural(sizes, "размер", "размера", "размеров")}")
        if (p.supportsMods && (!variantModel.options.milk.isEmpty() || p.toppings.any { it.groupKey.equals("milk", true) })) parts.add("молоко")
        if (parts.isEmpty()) return p.groupName.orEmpty()
        return parts.joinToString(" · ")
    }

    private fun computeRows(): List<CatalogRow> {
        val hostRows = ArrayList<CatalogRow>(8)
        val q = "" // поиск убран с витрины
        if (products.isEmpty()) {
            val st: List<CatalogRow> = when {
                productsLoading -> List(6) { CatalogRow.Skeleton(it) }
                productsError -> listOf(CatalogRow.State("err", "Каталог не загрузился.", true, "Повторить"))
                else -> listOf(CatalogRow.State("empty", "В каталоге Эвотор нет доступных товаров. Синхронизируйте номенклатуру.", true, null))
            }
            return hostRows + st
        }
        val tiles = variantModel.tiles
        val comboTiles = if (combos.isNotEmpty() && q.isEmpty() && (group == null || group == GROUP_COMBOS))
            combos.map { Combos.tile(it, products) } else emptyList()
        val filtered = if (group == GROUP_COMBOS) emptyList() else tiles.filter {
            (group == null || it.groupName == group) && (q.isEmpty() || it.name.contains(q, ignoreCase = true))
        }
        val rows = ArrayList<CatalogRow>(filtered.size + comboTiles.size + 8)
        rows.addAll(hostRows)
        if (group == null && q.isEmpty()) {
            val focus = filtered.filter { it.featured }.take(8)
            if (focus.isNotEmpty()) {
                rows.add(CatalogRow.Header("Сейчас берут"))
                rows.add(CatalogRow.Focus(focus))
            }
        }
        chipsHost?.let { rows.add(CatalogRow.Host("cats", it, 12)) }
        val total = filtered.size + comboTiles.size
        val title = when {
            q.isNotEmpty() -> "Результаты"
            group == GROUP_COMBOS -> "Комбо"
            group == null -> "Всё меню"
            else -> group!!
        }
        rows.add(CatalogRow.MenuHead(title, "$total ${plural(total, "позиция", "позиции", "позиций")}"))
        if (total == 0) {
            rows.add(CatalogRow.State("nf", if (q.isNotEmpty()) "Ничего не нашли по «$q»" else "В этой категории пока нет позиций", false, null))
            return rows
        }
        comboTiles.forEach { rows.add(CatalogRow.Item(it, tileMeta(it))) }
        filtered.forEach { rows.add(CatalogRow.Item(it, tileMeta(it))) }
        return rows
    }

    private fun onProductTap(p: CatalogProduct) {
        combos.firstOrNull { it.id == p.uuid }?.let { showComboSheet(it); return }
        // Конфигурация товара с сервера: молоко и добавки — отдельные схемы.
        openProduct(p)
    }

    /**
     * Карточка товара: тянем актуальную конфигурацию через прокси Evotor Cloud.
     *
     * Никогда не добавляет товар в чек молча: если у товара может быть обязательная схема
     * молока, касса либо покажет окно, либо честно скажет, что конфигурации нет.
     * 404 — маршрут ещё не реализован на backend, работаем по каталогу как раньше.
     */
    private fun openProduct(p: CatalogProduct) {
        if (configLoadingUuid == p.uuid) return // двойной тап по той же карточке
        // Новое открытие отменяет ответы предыдущей карточки — даже когда сеть не нужна (FRESH кэш).
        val gen = ++configGen
        pendingConfig = null
        configFetch = ConfigDiagnostics.Fetch.none
        configLoadingUuid = null
        productsLoadingSheet = false
        val backendId = CatalogApi.enrichFor(lastEnrich, p)?.productId?.takeIf { it > 0 }
        val storeUuid = lastEnrich?.storeUuid ?: StoreUuidResolver.peek(this)
        if (backendId == null || storeUuid.isNullOrBlank()) {
            // Backend не опознал товар: подтверждения «схем нет» нет → окно, а не молчаливая продажа.
            configFetch = ConfigDiagnostics.Fetch(
                productId = backendId,
                storeUuid = storeUuid,
                requested = false,
                httpStatus = 0,
                unsupported = false,
                error = null,
                fromCache = false,
            )
            sheetDebug = ConfigSheetDebug.State(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                phase = ConfigSheetDebug.Phase.FAILED,
                productId = backendId,
                storeUuid = storeUuid,
                requested = false,
                error = if (backendId == null) {
                    "у товара нет productId на сервере — обновите каталог"
                } else {
                    "не определён storeUuid точки"
                },
                terminalUuid = p.uuid,
            )
            // Нет productId — серверной схемы у товара быть не может (запросить нечего).
            // Прямое добавление разрешаем только без локальных опций; иначе окно, но продаваемое.
            openProductLegacy(
                p,
                "config_skipped reason=no_product_id",
                allowDirectAdd = backendId == null && !p.supportsMods && !variantModel.hasChoice(p),
            )
            return
        }
        // Этап A (5.3.37 cache-first): кэш → UI сразу.
        // FRESH — HTTP configuration на тап не ходим. STALE — UI из кэша, сеть фоном.
        // MISS — окно с ожиданием + сеть (без молчаливого тапа).
        val cacheEntry = ProductConfigCache.load(this, storeUuid, backendId, freshSince = configFreshSince)
        val cachedBefore = cacheEntry?.config
        val cacheAge = cacheEntry?.age ?: ProductConfigCache.Age.MISS
        val cachedAt = cacheEntry?.savedAt ?: 0L
        val networkNeeded = cacheAge != ProductConfigCache.Age.FRESH
        if (cachedBefore != null) {
            pendingConfig = cachedBefore
            // Устаревшая запись годится только для окна: молчаливое добавление по ней запрещено.
            silentAddByUuid[p.uuid] = cacheAge == ProductConfigCache.Age.FRESH && !cachedBefore.hasChoices
            configFetch = ConfigDiagnostics.Fetch(
                productId = backendId,
                storeUuid = storeUuid,
                requested = false,
                httpStatus = 0,
                unsupported = false,
                error = null,
                fromCache = true,
            )
            sheetDebug = ConfigSheetDebug.State(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                phase = ConfigSheetDebug.Phase.DONE,
                productId = backendId,
                storeUuid = storeUuid,
                requested = networkNeeded,
                fromCache = true,
                configPresent = true,
                volumes = cachedBefore.volumes.size,
                milkOptions = cachedBefore.milk?.byProductId?.values?.sumOf { it.options.size },
                additionOptions = cachedBefore.additions?.byProductId?.values?.sumOf { it.options.size },
                configErrors = cachedBefore.configErrors,
                terminalUuid = p.uuid,
                error = if (cacheAge == ProductConfigCache.Age.STALE) "кэш устарел — фоновое обновление" else null,
            )
            Log.i(TAG, "config_cache_preloaded age=$cacheAge product=$backendId volumes=${cachedBefore.volumes.size}")
            if (pendingConfigFor(p) == null) {
                Log.w(TAG, "config_not_applied reason=not_matched source=cache product=$backendId")
            }
        } else {
            // Панель отладки показывает строки 1-2 ещё до ответа сервера.
            sheetDebug = ConfigSheetDebug.State(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                phase = ConfigSheetDebug.Phase.WAITING,
                productId = backendId,
                storeUuid = storeUuid,
                requested = true,
                terminalUuid = p.uuid,
            )
        }
        // Замок двойного тапа: для FRESH снимается короткой задержкой, для сети — по ответу.
        configLoadingUuid = p.uuid
        productsLoadingSheet = networkNeeded
        // Лист показываем сразу (при кэше — сразу полный): иначе «тихо ждём» и на кассе
        // выглядит как «ничего не происходит».
        val sheetWhy = when (cacheAge) {
            ProductConfigCache.Age.FRESH -> "config_cache_fresh"
            ProductConfigCache.Age.STALE -> "config_cache_stale"
            ProductConfigCache.Age.MISS -> "config_loading"
        }
        if (variantModel.hasChoice(p)) {
            openProductLegacy(p, sheetWhy, allowDirectAdd = false)
        } else if (cachedBefore != null) {
            // Прямое добавление — только по свежему кэшу: устаревшая схема могла скрыть
            // появившееся обязательное молоко/выбор, поэтому для неё всегда окно.
            openProductLegacy(p, sheetWhy, allowDirectAdd = !networkNeeded && !cachedBefore.hasChoices)
        } else {
            // Кэша нет и один объём: окно с ожиданием, а не молчаливый тап.
            openProductLegacy(p, "config_loading", allowDirectAdd = false)
        }
        if (!networkNeeded) {
            handler.postDelayed({ if (configLoadingUuid == p.uuid) configLoadingUuid = null }, FRESH_OPEN_LOCK_MS)
            Log.i(TAG, "config_network_skipped reason=fresh product=$backendId")
            return
        }
        thread(name = "product-config") {
            val startedAt = System.currentTimeMillis()
            val res = ProductConfigApi.fetch(backendId, storeUuid)
            val elapsed = System.currentTimeMillis() - startedAt
            // При ошибке сети берём то, что уже показано из кэша (второй раз с диска не читаем).
            val cacheFallback = if (res.config == null) cachedBefore else null
            runOnUiThread {
                if (isFinishing || isDestroyed || gen != configGen) return@runOnUiThread
                configLoadingUuid = null
                productsLoadingSheet = false
                val cfg = res.config ?: cacheFallback
                if (cfg == null) {
                    Log.i(
                        TAG,
                        "config_unknown product=$backendId status=${res.httpStatus} " +
                            "reason=${if (res.unsupported) "http_404" else res.error ?: "unknown"}",
                    )
                }
                val hit = cfg?.let { VolumeResolver.resolve(it, volumeRefOf(p)) }
                sheetDebug = sheetDebug.copy(
                    phase = if (cfg != null || res.httpStatus in 200..299) ConfigSheetDebug.Phase.DONE
                    else ConfigSheetDebug.Phase.FAILED,
                    httpStatus = res.httpStatus,
                    elapsedMs = elapsed,
                    fromCache = res.config == null && cacheFallback != null,
                    error = if (cfg == null) res.error ?: "конфигурация не получена (config=null)" else null,
                    volumes = cfg?.volumes?.size ?: 0,
                    milkOptions = cfg?.milk?.byProductId?.values?.sumOf { it.options.size },
                    additionOptions = cfg?.additions?.byProductId?.values?.sumOf { it.options.size },
                    configErrors = cfg?.configErrors.orEmpty(),
                    matchBy = hit?.by?.name?.lowercase() ?: "none",
                    matchPid = hit?.productId,
                    configPresent = cfg != null,
                )
                // Панель обновляем только внутри листа (после bind и новой лямбды строки 8):
                // ранний refresh успевал прочитать picker прошлого листа — парадокс строк 6 vs 8.
                val sheetOpen = sheetProductUuid == p.uuid && sheetApplyConfig != null
                val sheetWasClosed = sheetClosedForUuid == p.uuid
                // Лист уже показан из кэша: второй раз ничего не открываем и не добавляем.
                val cacheHit = cachedBefore != null
                val sameAsCached = cacheHit && cfg == cachedBefore
                fun deliver(why: String, allowDirectAdd: Boolean, cacheOnly: Boolean = false) {
                    when {
                        // Лист уже открыт (показан до запроса): пересобираем его целиком.
                        // Патч на месте (rebind) не гарантировал секции: picker мог остаться
                        // с опциями, которых на экране не было (скрин 155: opts 2/7/10, видно только объём).
                        sheetOpen -> when {
                            sameAsCached -> Log.i(TAG, "config_unchanged product=${p.uuid}")
                            else -> {
                                logSheetRecall(p, why)
                                rebuildItemSheet(p)
                            }
                        }
                        // Кассир закрыл карточку раньше, чем пришёл ответ — не всплываем повторно.
                        sheetWasClosed -> Log.i(TAG, "product_open ${p.uuid} $why sheet=closed_by_user")
                        // Решение уже принято по кэшу (лист открыт или позиция добавлена).
                        // Повторное openProductLegacy добавило бы вторую порцию.
                        cacheOnly -> Log.i(TAG, "product_open ${p.uuid} $why cache_only")
                        else -> openProductLegacy(p, why, allowDirectAdd)
                    }
                }
                when {
                    cfg != null -> {
                        if (res.config != null) ProductConfigCache.save(this, cfg)
                        silentAddByUuid[p.uuid] = !cfg.hasChoices
                        pendingConfig = cfg
                        if (pendingConfigFor(p) == null) {
                            Log.w(
                                TAG,
                                "config_not_applied reason=no_links source=server product=$backendId " +
                                    "volumes=${cfg.volumes.size} errors=${cfg.configErrors}",
                            )
                        }
                        configFetch = ConfigDiagnostics.Fetch(
                            productId = backendId,
                            storeUuid = storeUuid,
                            requested = true,
                            httpStatus = res.httpStatus,
                            unsupported = false,
                            error = null,
                            fromCache = res.config == null,
                        )
                        if (cacheFallback != null) {
                            notice = "Конфигурация с сервера недоступна — используются сохранённые данные"
                            noticeKind = Kind.WARN
                            Log.i(TAG, "config_cache_used product=$backendId ageMs=${System.currentTimeMillis() - cachedAt}")
                        }
                        deliver(
                            "config_ok volumes=${cfg.volumes.size} milk=${cfg.milk != null} additions=${cfg.additions != null}",
                            allowDirectAdd = !cfg.hasChoices,
                            cacheOnly = cacheHit,
                        )
                    }
                    res.unsupported -> {
                        silentAddByUuid[p.uuid] = true
                        configFetch = ConfigDiagnostics.Fetch(
                            productId = backendId,
                            storeUuid = storeUuid,
                            requested = true,
                            httpStatus = res.httpStatus,
                            unsupported = true,
                            error = res.error,
                            fromCache = false,
                        )
                        deliver(
                            "config_unsupported_legacy",
                            allowDirectAdd = !p.supportsMods && !variantModel.hasChoice(p),
                            cacheOnly = cacheHit,
                        )
                    }
                    res.noConfiguration -> {
                        val direct = ProductConfigPolicy.silentAddAllowed(res)
                        silentAddByUuid[p.uuid] = direct
                        configFetch = ConfigDiagnostics.Fetch(
                            productId = backendId,
                            storeUuid = storeUuid,
                            requested = true,
                            httpStatus = res.httpStatus,
                            unsupported = false,
                            error = null,
                            fromCache = false,
                        )
                        deliver("config_empty", allowDirectAdd = direct, cacheOnly = cacheHit)
                    }
                    else -> {
                        // Достоверной конфигурации нет: не продаём «вслепую» товар, у которого схема может быть.
                        notice = ConfigDiagnostics.errorText(res.error)
                            ?: res.error
                            ?: "Не удалось получить конфигурацию товара"
                        noticeKind = Kind.WARN
                        Log.w(TAG, "config_failed_no_cache product=$backendId status=${res.httpStatus} err=${res.error}")
                        silentAddByUuid.remove(p.uuid)
                        configFetch = ConfigDiagnostics.Fetch(
                            productId = backendId,
                            storeUuid = storeUuid,
                            requested = true,
                            httpStatus = res.httpStatus,
                            unsupported = false,
                            error = res.error ?: "HTTP ${res.httpStatus}",
                            fromCache = false,
                        )
                        deliver("config_fallback_catalog", allowDirectAdd = false, cacheOnly = cacheHit)
                    }
                }
            }
        }
    }

    /**
     * «Повторить» на пустом чеке: план считает [RepeatOrder], поэтому обязательное молоко
     * и объём не обходятся, платные опции не восстанавливаются автоматически, а удалённый
     * из каталога товар не возвращается.
     */
    private fun repeatLastOrder() {
        val plan = RepeatOrder.plan(Cart.lastOrderLines(), products) { uuid ->
            silentAddByUuid[uuid] == true
        }
        if (plan.isEmpty) {
            repeat.cancel()
            notice = plan.skipped.firstOrNull()?.let { "Повторить нельзя: ${it.label} — ${it.reason}" }
                ?: "Повторить нечего — прошлый заказ не сохранён"
            noticeKind = Kind.WARN
            safeRender()
            return
        }
        plan.restore.forEach { Cart.add(it) }
        if (plan.restore.isNotEmpty()) onCartChanged()
        plan.skipped.forEach { Log.i(TAG, "repeat_skip ${it.productUuid} reason=${it.reason}") }
        // Новая очередь не смешивается со старой: RepeatSession.start очищает предыдущую.
        val first = repeat.start(plan.needsChoice)
        Log.i(
            TAG,
            "repeat_plan restore=${plan.restore.size} choice=${plan.needsChoice.size} skipped=${plan.skipped.size}",
        )
        if (plan.skipped.isNotEmpty()) {
            notice = "Не восстановлено: " + plan.skipped.joinToString(", ") { it.label }
            noticeKind = Kind.WARN
        }
        first?.let { openProduct(it) }
    }

    /** Позиция повтора фактически добавлена: только теперь открываем следующую. */
    private fun repeatAdvanced(added: CatalogProduct) {
        val next = repeat.added(added)
        Log.i(TAG, "repeat_added ${added.uuid} left=${repeat.remaining}")
        next?.let { openProduct(it) }
    }

    /**
     * Окно товара закрыто без добавления (крестик, Back, тап мимо): повтор прерван,
     * остаток не теряется молча. Диалог показываем не сразу и не поверх другой карточки.
     */
    private fun onRepeatSheetClosed(closed: CatalogProduct) {
        if (!repeat.closedWithoutAdd(closed)) return
        val left = repeat.remaining
        Log.i(TAG, "repeat_interrupted ${closed.uuid} left=$left")
        repeatInterrupt = left
        notice = RepeatInterrupt.notice(left, closed.name)
        noticeKind = Kind.WARN
        safeRender()
        scheduleRepeatInterrupt()
    }

    /** Отложенная проверка: пока открыта другая карточка, решение не навязываем. */
    private fun scheduleRepeatInterrupt() {
        if (repeatInterrupt == null) return
        val host = window?.decorView ?: return
        host.removeCallbacks(repeatInterruptCheck)
        host.postDelayed(repeatInterruptCheck, REPEAT_INTERRUPT_DELAY_MS)
    }

    private fun showRepeatInterruptIfIdle() {
        if (isFinishing || isDestroyed) return
        val pending = repeatInterrupt
        if (!RepeatInterrupt.shouldShow(pending, catalogSheetOpen, repeatDialog?.isShowing == true)) {
            // Кассир уже открыл другую карточку или диалог уже на экране — не мешаем.
            if (pending != null) Log.i(TAG, "repeat_interrupt_postponed sheet_open=${catalogSheetOpen}")
            return
        }
        askRepeatRemainder(repeat.remaining)
    }

    /**
     * Явный выбор кассира: продолжить прерванный повтор или отменить остаток.
     * Повторное открытие безопасно: второй диалог не создаётся.
     */
    private fun askRepeatRemainder(left: Int) {
        if (repeatDialog?.isShowing == true) return
        val hasQueue = repeat.active
        val dialog = BottomSheetDialog(this)
        repeatDialog = dialog
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
            setPadding(dp(20), dp(18), dp(20), dp(16))
        }
        root.addView(TextView(this).apply {
            text = "Повтор не завершён"
            textSize = 17f
            weight(Fonts.STRONG)
            setTextColor(INK)
        })
        root.addView(TextView(this).apply {
            text = when {
                hasQueue && left > 0 -> "Не добавлено: $left поз. Продолжить повтор или отменить остаток?"
                hasQueue -> "Позиция не добавлена. Продолжить повтор?"
                else -> "Позиция не добавлена. Повторить заказ заново?"
            }
            textSize = 13f
            setTextColor(UiKit.MUTED)
            setPadding(0, dp(6), 0, dp(12))
        })
        fun actionButton(label: String, primary: Boolean, act: () -> Unit) = TextView(this).apply {
            text = label
            textSize = 13.5f
            weight(Fonts.SEMIBOLD)
            gravity = Gravity.CENTER
            setTextColor(if (primary) WHITE else INK)
            background = rounded(if (primary) BRAND else WHITE, 13, if (primary) null else LINE)
            isClickable = true
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener { act() }
        }
        root.addView(
            actionButton(if (hasQueue) "Продолжить повтор" else "Повторить заново", primary = true) {
                repeatInterrupt = null
                dialog.dismiss()
                if (hasQueue) {
                    repeat.resume()?.let { openProduct(it) }
                } else {
                    // Очередь пуста: «заново» — это новый план по прошлому чеку.
                    repeatLastOrder()
                }
            },
            LinearLayout.LayoutParams(MATCH, WRAP),
        )
        root.addView(
            actionButton("Отменить повтор", primary = false) {
                repeatInterrupt = null
                dialog.dismiss()
                cancelRepeat()
            },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) },
        )
        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        dialog.setOnDismissListener { if (repeatDialog === dialog) repeatDialog = null }
        dialog.show()
    }

    /** Отмена остатка: ничего не открываем автоматически. */
    private fun cancelRepeat() {
        repeatInterrupt = null
        val lost = repeat.cancel()
        notice = if (lost > 0) "Повтор отменён: не добавлено $lost поз." else "Повтор отменён"
        noticeKind = Kind.WARN
        safeRender()
    }

    /**
     * Открытие окна или добавление по данным каталога.
     *
     * [allowDirectAdd] = true только если сервер подтвердил, что схем нет. Иначе товар
     * открывается окном: у него может быть обязательное молоко, и добавлять его в чек
     * без окна нельзя (аудит Q1/Q2).
     */
    private fun openProductLegacy(p: CatalogProduct, why: String, allowDirectAdd: Boolean) {
        Log.i(TAG, "product_open ${p.uuid} $why direct=$allowDirectAdd")
        val hasSheet = variantModel.hasChoice(p) || pendingConfigFor(p) != null
        if (hasSheet || !allowDirectAdd) showItemSheet(p)
        else {
            Cart.add(CartLine(p.uuid, p.name, p.priceRub, BigDecimal.ONE, p.recipe, p.freeEligible))
            onCartChanged()
            repeatAdvanced(p)
        }
    }

    /** Конфигурация относится к этому товару (по одному из его объёмов). */
    private fun pendingConfigFor(p: CatalogProduct): ProductConfig? {
        val cfg = pendingConfig ?: return null
        val uuids = variantModel.variantsOf(p).map { it.uuid }.toSet() + p.uuid
        // Если схемы в конфигурации есть, а объём не сопоставлен, конфигурация всё равно
        // относится к этой карточке: продавать «по каталогу» в обход схем нельзя.
        return if (ProductConfigGuard.appliesTo(cfg, uuids, productIdOf(p.uuid))) cfg else null
    }
    /**
     * item-sheet 1:1 index: hero → название+цена → описание → теги → «в чеке уже N» →
     * группы опций (Объём / Молоко / Сироп / Сахар / Добавки) → qty + «В чек · сумма».
     *
     * Цена каждой опции — PRICE_OUT реального товара Эвотор (никаких дельт на клиенте):
     * иначе чек разойдётся с номенклатурой, а склад модификаторов не спишется.
     * Опция без evotorUuid и с ценой > 0 недоступна — её нельзя провести фискально.
     */
    /**
     * backend `productId` по uuid терминала — с fallback по артикулу/имени, как у витрины.
     * Раньше брали только `byUuid`: товары, сматченные по `sc-<id>`/имени, оставались без схемы.
     */
    private fun productIdOf(uuid: String): Int? {
        products.firstOrNull { it.uuid == uuid }?.let { p ->
            CatalogApi.enrichFor(lastEnrich, p)?.productId?.takeIf { it > 0 }?.let { return it }
        }
        return lastEnrich?.byUuid?.get(uuid)?.productId?.takeIf { it > 0 }
    }

    /**
     * `productId` товара на сервере. `null` — запрашивать configuration не по чему:
     * серверной схемы у товара быть не может, продажа идёт по каталогу.
     */
    private fun serverProductIdOf(p: CatalogProduct): Int? =
        CatalogApi.enrichFor(lastEnrich, p)?.productId?.takeIf { it > 0 }

    /**
     * Чем товар терминала опознаётся в ответе конфигурации: uuid, серверный id, объём, имя.
     * Одного uuid мало — backend берёт его из связей точки ([VolumeResolver]).
     */
    /** Схема обязательного выбора (корица) для объёма; `null` — не назначена или конфигурации нет. */
    private fun choiceSchemeFor(p: CatalogProduct): ru.sixthcup.evotor.data.ChoiceScheme? =
        pendingConfigFor(p)?.let { ProductConfigGuard.choiceScheme(it, volumeRefOf(p)) }

    private fun volumeRefOf(p: CatalogProduct) = VolumeRef(
        evotorUuid = p.uuid,
        backendProductId = CatalogApi.enrichFor(lastEnrich, p)?.productId?.takeIf { it > 0 },
        sizeMl = p.sizeMl,
        name = p.name,
    )

    /**
     * Опции из серверной конфигурации: молоко — отдельный блок схемы `milk`,
     * остальное — из схемы `additions`. Цена берётся из номенклатуры Эвотор по uuid,
     * бесплатное молоко показывается без цены и в чек не идёт.
     */
    /**
     * Одна строка `SC_SHEET` на открытие листа: видно, дошла ли конфигурация, чем опознан объём
     * и сколько опций реально попало в окно. На терминале logcat недоступен, поэтому те же
     * данные дублируются текстом-подсказкой в самом окне.
     */
    /**
     * Пересобрать открытый лист с уже полученной конфигурацией.
     * Дешевле и надёжнее, чем точечно обновлять picker: разметка строится из финального состояния.
     */
    private fun rebuildItemSheet(p: CatalogProduct) {
        val dialog = itemSheetDialog
        if (dialog == null) {
            openProductLegacy(p, "config_rebuilt reason=no_sheet", allowDirectAdd = false)
            return
        }
        // Снимаем ссылку ДО закрытия: dismiss-листенер по идентичности поймёт, что это наша инициатива.
        itemSheetDialog = null
        // Старая лямбда читала прошлый picker: до новой привязки она не должна пережить пересборку.
        sheetPickerDebug = null
        try {
            dialog.dismiss()
        } catch (t: Throwable) {
            Log.w(TAG, "sheet_rebuild_dismiss", t)
        }
        showItemSheet(p)
    }

    /** Лист уже открыт: пишем в лог то же, что раньше писал openProductLegacy. */
    private fun logSheetRecall(p: CatalogProduct, why: String) {
        Log.i(TAG, "product_open ${p.uuid} $why direct=false sheet=open")
    }

    /** Перерисовать панель отладки (если лист открыт и флаг включён). */
    private fun refreshDebugPanel() {
        if (!ConfigSheetDebug.SHOW_CONFIG_SHEET) return
        val panel = debugPanel ?: return
        val extra = sheetPickerDebug?.invoke()
        panel.text = ConfigSheetDebug.text(sheetDebug.copy(extra = extra))
    }

    private fun logSheet(
        where: String,
        p: CatalogProduct,
        cfg: ProductConfig?,
        needOpts: Boolean,
        opts: OptionPicker.Opts,
    ) {
        val ref = volumeRefOf(p)
        val resolved = cfg?.let { VolumeResolver.resolve(it, ref) }
        val hit = resolved?.productId
        val uuids = cfg?.volumes?.map { "${it.productId}:${it.evotorUuid}" }.orEmpty()
        sheetDebug = sheetDebug.copy(
            terminalUuid = p.uuid,
            needOpts = needOpts,
            configPresent = cfg != null,
            volumes = cfg?.volumes?.size ?: sheetDebug.volumes,
            milkOptions = cfg?.milk?.byProductId?.values?.sumOf { it.options.size } ?: sheetDebug.milkOptions,
            additionOptions = cfg?.additions?.byProductId?.values?.sumOf { it.options.size } ?: sheetDebug.additionOptions,
            configErrors = cfg?.configErrors ?: sheetDebug.configErrors,
            matchBy = resolved?.by?.name?.lowercase() ?: "none",
            matchPid = hit,
            uiMilk = opts.milk.size,
            uiSyrup = opts.syrup.size,
            uiSugar = opts.sugar.size,
            uiExtra = opts.extra.size,
        )
        refreshDebugPanel()
        Log.i(
            "SC_SHEET",
            "$where uuid=${p.uuid} size=${p.sizeMl} name=${p.name} pid=${ref.backendProductId} " +
                "config=${cfg != null} http=${configFetch.httpStatus} err=${configFetch.error} " +
                "cache=${configFetch.fromCache} need=$needOpts volumePid=$hit " +
                "cfgVolumes=$uuids milk=${opts.milk.size} " +
                "additions=${opts.syrup.size + opts.sugar.size + opts.extra.size} " +
                "configMilk=${cfg?.milk != null} configAdditions=${cfg?.additions != null}",
        )
    }

    private fun configOpts(cfg: ProductConfig, volume: VolumeRef): OptionPicker.Opts? {
        val opts = ConfigOptsMapper.all(cfg, volume) { u ->
            products.firstOrNull { it.uuid == u }?.priceRub
        } ?: return null
        Log.i(
            TAG,
            "config_opts volume=${volume.evotorUuid} pid=${volume.backendProductId} size=${volume.sizeMl} " +
                "milk=${opts.milk.size} syrup=${opts.syrup.size} " +
                "sugar=${opts.sugar.size} extra=${opts.extra.size} requiredMilk=${cfg.milk?.required == true}",
        )
        return opts
    }

    private fun optionsFor(p: CatalogProduct): OptionPicker.Opts {
        val cfg = pendingConfigFor(p)
        if (cfg != null) {
            // Строго свой объём: чужую схему не подставляем (аудит Q4).
            configOpts(cfg, volumeRefOf(p))?.let { return it }
        }
        val evotor = variantModel.options
        // maxCount у опций из номенклатуры не задан: milk/syrup/sugar — одиночный выбор,
        // extra — «можно несколько» (лимит backend-схемы применяется к её же опциям).
        fun mapEv(list: List<CatalogProduct>, max: Int = 1) = list.map {
            OptionPicker.Opt(it.uuid, it.optionLabel, it.priceRub, it.uuid, it.defaultVariant, maxCount = max)
        }
        // Одна точка сборки: поля схемы и `Topping.id` (нужен ReceiptValidator) не расходятся.
        fun fromTopping(t: Topping) = OptionPicker.Opt(
            key = "t:${t.id}",
            label = t.name,
            price = t.priceRub,
            evotorUuid = t.evotorUuid?.takeIf { u -> u.isNotBlank() },
            isDefault = t.isDefault,
            required = t.required,
            zeroOption = t.zeroOption,
            available = t.available,
            maxCount = t.maxCount,
            id = t.id,
            sendToReceipt = t.sendToReceipt,
        )
        val g = SheetContract.group(p.toppings)
        // Merge Evotor #opt= inventory items with backend toppings (do not drop one for the other).
        return OptionPicker.Opts(
            milk = mapEv(evotor.milk) + g.milk.map(::fromTopping),
            syrup = mapEv(evotor.syrup) + g.syrup.map(::fromTopping),
            sugar = mapEv(evotor.sugar) + g.sugar.map(::fromTopping),
            extra = mapEv(evotor.extra, max = EVOTOR_EXTRA_LIMIT) + g.extra.map(::fromTopping),
        )
    }

    /**
     * item-sheet 1:1 index: hero → название+цена → описание → теги → «в чеке уже N» →
     * опции → qty + «В чек · сумма».
     */
    private fun showItemSheet(p: CatalogProduct) {
        dismissSheets()
        val own = variantModel.variantsOf(p)
        // Карточка объёмов — одна сущность: схема добавок общая для всех размеров.
        val variants = SheetContract.cardVariants(own, lastEnrich)
        val start = variants.firstOrNull { it.uuid == p.uuid } ?: sheetProduct(p, variants)
        val hasTops = variants.any { it.toppings.isNotEmpty() }
        // Конфигурация с сервера — тоже источник опций: без неё в этом условии лист оставался
        // с одними объёмами (прод: milk + 17 additions, а блоков нет).
        val cfgForSheet = pendingConfigFor(start)
        val serverPid = serverProductIdOf(start)
        // Прямой лист (без openProduct) не должен показывать ложное «нет productId»:
        // фиксируем, что запрос конфигурации не запускался, но pid товара известен.
        if (configFetch.productId == null && serverPid != null) {
            configFetch = ConfigDiagnostics.Fetch(
                productId = serverPid,
                storeUuid = lastEnrich?.storeUuid ?: StoreUuidResolver.peek(this),
                requested = false,
                httpStatus = 0,
                unsupported = false,
                error = null,
                fromCache = false,
            )
        }
        val needOpts = SheetOptionsPolicy.needed(
            configPresent = cfgForSheet != null,
            supportsMods = start.supportsMods,
            hasToppings = hasTops,
            hasEvotorOptions = !variantModel.options.isEmpty,
        )
        val opts = if (needOpts) optionsFor(start) else OptionPicker.Opts()
        logSheet("item", start, cfgForSheet, needOpts, opts)
        // Блокируем только то, что сервер реально подтвердил (обязательное молоко, объём и т.п.).
        var configBlocked = ProductConfigGuard.blockers(
            pendingConfigFor(start), volumeRefOf(start),
            serverPid != null && !configFetch.unsupported,
        )
        // Кэша нет, ответ ещё в пути: короткое ожидание, а не блокировка по неизвестной схеме.
        if (productsLoadingSheet && cfgForSheet == null) {
            configBlocked = listOf("Загружаю параметры…")
        }
        // Схему не получили (сеть/404/нет productId): продаём по каталогу, но причину показываем.
        val unknownConfigNote = if (!productsLoadingSheet && cfgForSheet == null) {
            serverPid?.let { pid ->
                Log.i(
                    TAG,
                    "config_unknown product=$pid status=${configFetch.httpStatus} " +
                        "reason=${configFetch.error ?: "-"}",
                )
                "Схема с сервера не получена: " +
                    ConfigDiagnostics.unknownReason(configFetch) +
                    if (configFetch.unsupported) ". Legacy-режим: продажа по каталогу." else ". Продажа заблокирована до получения схемы."
            }
        } else {
            null
        }
        val scheme = SheetContract.scheme(variants, lastEnrich, catalogFetchOk)
        Log.i(
            "SC_TOP",
            "sheet base=${p.name} variants=${variants.size} topsPerVariant=${SheetContract.topsPerVariant(variants)} " +
                "ownPerVariant=${SheetContract.topsPerVariant(own)} scheme=$scheme " +
                "opts(milk=${opts.milk.size},syrup=${opts.syrup.size},extra=${opts.extra.size})",
        )
        if (scheme == SheetContract.Scheme.MAPPING_ERROR) {
            Log.e(
                "SC_TOP",
                "mapping_error base=${p.name} store=${lastEnrich?.storeUuid ?: "-"} " +
                    "variants=${own.map { "${it.article ?: "-"}|${it.uuid}|${it.name}" }}",
            )
        }

        val dialog = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }
        root.addView(buildItemHero(p) { dialog.dismiss() }, LinearLayout.LayoutParams(MATCH, dp(128)))

        val scroll = NestedScrollView(this).apply { overScrollMode = View.OVER_SCROLL_NEVER }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val priceView = TextView(this).apply {
            textSize = 17f
            letterSpacing = -0.02f
            weight(Fonts.BOLD)
            setTextColor(INK)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        titleRow.addView(TextView(this).apply {
            text = p.name
            textSize = 20f
            letterSpacing = -0.025f
            weight(Fonts.STRONG)
            setLineSpacing(0f, 0.95f)
            setTextColor(INK)
        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(10) })
        titleRow.addView(priceView)
        body.addView(titleRow)

        // Рецепт только по «i» / восклицательному знаку (showRecipe), не в sheet.
        val tags = itemTags(p)
        if (tags.childCount > 0) body.addView(tags)

        val existing = Cart.all()
            .filter { it.productUuid in variants.map { v -> v.uuid } }
            .fold(BigDecimal.ZERO) { acc, l -> acc.add(l.quantity) }
        if (existing.signum() > 0) {
            body.addView(TextView(this).apply {
                text = "В корзине уже $existing порц. Новая сохранится отдельной позицией."
                textSize = 10f
                setTextColor(UiKit.MUTED)
                setPadding(dp(9), dp(7), dp(9), dp(7))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(UiKit.SURFACE_2); cornerRadius = dp(9).toFloat()
                    setStroke(dp(1), UiKit.LINE_STRONG, dp(3).toFloat(), dp(3).toFloat())
                }
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(9) })
        }

        val addBtn = TextView(this).apply {
            textSize = 12.5f
            setOnest(true)
            setTextColor(WHITE)
            gravity = Gravity.CENTER
            background = rounded(BRAND, 14, null)
            isClickable = true
            isFocusable = true
        }
        val qtyLabel = TextView(this).apply {
            text = "1"
            textSize = 12.5f
            weight(Fonts.STRONG)
            gravity = Gravity.CENTER
            setTextColor(INK)
            minWidth = dp(20)
        }
        var qty = 1

        // Платная добавка без товара Эвотор не выбирается: фиксируем в журнале, что схема неполная.
        val blockedToppings = listOf(opts.milk, opts.syrup, opts.sugar, opts.extra).flatten()
            .filter { it.price.signum() > 0 && !it.zeroOption && it.evotorUuid.isNullOrBlank() }
            .mapNotNull { it.id }
        if (blockedToppings.isNotEmpty()) {
            Log.w(TAG, "topping_blocked_no_uuid productId=${productIdOf(p.uuid)} toppingIds=$blockedToppings")
        }

        if (scheme == SheetContract.Scheme.MAPPING_ERROR) {
            body.addView(TextView(this).apply {
                text = "Ошибка сопоставления с каталогом 6.7: добавки этой карточки не найдены на терминале. " +
                    "Обновите каталог; если не помогло — сообщите администратору."
                textSize = 11f
                setTextColor(android.graphics.Color.rgb(0xB4, 0x23, 0x18))
                setPadding(dp(9), dp(7), dp(9), dp(7))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(android.graphics.Color.rgb(0xFD, 0xEC, 0xEA)); cornerRadius = dp(9).toFloat()
                }
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(9) })
        }

        // Схема не получена: продажа не блокируется, но кассир видит причину, а не пустое окно.
        if (unknownConfigNote != null) {
            body.addView(TextView(this).apply {
                text = unknownConfigNote
                textSize = 11f
                setTextColor(android.graphics.Color.rgb(0x7A, 0x4A, 0x00))
                setPadding(dp(9), dp(7), dp(9), dp(7))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(android.graphics.Color.rgb(0xFB, 0xF3, 0xE2)); cornerRadius = dp(9).toFloat()
                }
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(9) })
        }

        // Панель отладки: видно состав ответа конфигурации сразу при открытии листа (без adb).
        if (ConfigSheetDebug.SHOW_CONFIG_SHEET) {
            val panel = TextView(this).apply {
                text = ConfigSheetDebug.text(sheetDebug)
                textSize = 10f
                typeface = android.graphics.Typeface.MONOSPACE
                setTextColor(UiKit.MUTED)
                setTextIsSelectable(true)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = rounded(UiKit.SURFACE_2, 10, LINE)
            }
            body.addView(panel, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
            debugPanel = panel
            // Refresh — только после picker.bind и новой лямбды (иначе строка 8 читает прошлый picker).
        }

        val picker = OptionPicker(this)
        // Обязательный выбор без цены: схема объёма из конфигурации (не из каталога).
        picker.choiceProvider = ::choiceSchemeFor
        picker.bind(variants, opts, start)
        body.addView(picker, LinearLayout.LayoutParams(MATCH, WRAP))
        sheetProductUuid = p.uuid
        // Доказательство «что в picker сейчас»: picker.currentOpts, а не локальная переменная.
        sheetPickerDebug = {
            val cur = picker.currentOpts
            val shown = SheetSections.headers(
                picker.variantCount, cur.milk.size, cur.syrup.size, cur.sugar.size, cur.extra.size,
            )
            "Picker: milk=${cur.milk.size} syrup=${cur.syrup.size} sugar=${cur.sugar.size} " +
                "extra=${cur.extra.size} sections=[${shown.joinToString(",")}]"
        }
        refreshDebugPanel()
        sheetClosedForUuid = null

        // Диагностика на экране: на терминале нет logcat, поэтому причина пустого окна
        // (нет productId, 404, нет сети, схема не назначена объёму) должна быть видна кассиру.
        val sheetCfg = pendingConfigFor(start)
        val configHint = ConfigDiagnostics.hint(
            configFetch,
            ConfigDiagnostics.View(
                milkOptions = opts.milk.size,
                additionOptions = opts.syrup.size + opts.sugar.size + opts.extra.size,
                catalogToppings = own.sumOf { it.toppings.size },
                // Объёмов в ответе нет — схема относится к товару целиком, считать нечего.
                volumeMatched = sheetCfg == null || sheetCfg.volumes.isEmpty() ||
                    ProductConfigGuard.volumeProductId(sheetCfg, start.uuid) != null,
                hasSchemes = sheetCfg?.let { it.milk != null || it.additions != null } == true,
                configErrors = sheetCfg?.configErrors.orEmpty(),
                terminalUuid = start.uuid,
                volumeProductId = sheetCfg?.let { ProductConfigGuard.volumeProductId(it, volumeRefOf(start)) },
                volumeUuids = sheetCfg?.volumes?.map { "${it.productId}:${it.evotorUuid ?: "-"}" }.orEmpty(),
            ),
        )
        if (configHint != null) {
            // Версия в той же строке: на терминале нет «О программе», а по скриншоту сразу видно,
            // какая сборка установлена (иначе «после 153 всё так же» невозможно опровергнуть).
            val hintText = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · " + configHint
            body.addView(TextView(this).apply {
                text = hintText
                textSize = 11.5f
                setTextColor(UiKit.MUTED)
                setPadding(dp(2), dp(2), dp(2), dp(8))
            }, LinearLayout.LayoutParams(MATCH, WRAP))
            Log.i(TAG, "config_hint ${start.uuid} text=$hintText")
        }

        fun paint() {
            priceView.text = rub(picker.unitPrice())
            val blocked = configBlocked + picker.blockers()
            addBtn.text = if (blocked.isEmpty()) "В чек · ${rub(picker.unitPrice().multiply(BigDecimal(qty)))}" else blocked.first()
            addBtn.alpha = if (blocked.isEmpty()) 1f else 0.55f
            addBtn.isEnabled = blocked.isEmpty()
            qtyLabel.text = qty.toString()
        }
        picker.onChange = { paint() }
        // Конфигурация пришла, пока лист уже открыт: пересобрать опции текущего объёма.
        sheetApplyConfig = { cfg ->
            val current = picker.selectedVariant ?: start
            val effective = sheetProduct(current, variants)
            configBlocked = ProductConfigGuard.blockers(
            cfg, volumeRefOf(current),
            serverProductIdOf(current) != null && !configFetch.unsupported,
        )
            val fresh = optionsFor(current)
            picker.rebindOpts(effective, fresh)
            logSheet("item-cfg", current, cfg, needOpts = fresh.milk.isNotEmpty() ||
                fresh.syrup.isNotEmpty() || fresh.sugar.isNotEmpty() || fresh.extra.isNotEmpty(), opts = fresh)
            paint()
        }
        // Смена объёма: пересчитать opts для выбранного варианта (rebind), не оставлять
        // opts от первого variant на весь sheet.
        picker.onVariantChanged = { selected ->
            // Донор: у выбранного размера добавок может не быть, у соседнего той же карточки они есть.
            val effective = sheetProduct(selected, variants)
            Log.i("SC_TOP", "volumeChanged -> name=${selected.name} tops=${effective.toppings.size} own=${selected.toppings.size}")
            val cfgForVolume = pendingConfigFor(selected)
            val needOptsVolume = SheetOptionsPolicy.needed(
                configPresent = cfgForVolume != null,
                supportsMods = effective.supportsMods,
                hasToppings = effective.toppings.isNotEmpty(),
                hasEvotorOptions = !variantModel.options.isEmpty,
            )
            val newOpts = if (needOptsVolume) optionsFor(effective) else OptionPicker.Opts()
            logSheet("volume", selected, cfgForVolume, needOptsVolume, newOpts)
            // Схемы привязаны к объёму: у выбранного размера их может не быть — тогда блок.
            configBlocked = ProductConfigGuard.blockers(
            pendingConfigFor(selected), volumeRefOf(selected),
            serverProductIdOf(selected) != null && !configFetch.unsupported,
        )
            picker.rebindOpts(selected, newOpts)
            paint()
        }
        paint()

        val foot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(11))
            background = topBorder(WHITE)
        }
        val qtyWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(UiKit.SURFACE_2, 13, LINE)
        }
        fun qBtn(label: String, act: () -> Unit) = TextView(this).apply {
            text = label
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(UiKit.INK_2)
            isClickable = true
            setOnClickListener { act() }
        }
        qtyWrap.addView(qBtn("−") {
            if (qty > 1) { qty -= 1; paint() }
        }, LinearLayout.LayoutParams(dp(44), dp(50)))
        qtyWrap.addView(qtyLabel, LinearLayout.LayoutParams(WRAP, dp(50)))
        qtyWrap.addView(qBtn("+") {
            if (qty < 99) { qty += 1; paint() }
        }, LinearLayout.LayoutParams(dp(44), dp(50)))
        foot.addView(qtyWrap, LinearLayout.LayoutParams(WRAP, dp(50)).apply { rightMargin = dp(10) })
        foot.addView(addBtn, LinearLayout.LayoutParams(0, dp(50), 1f))
        root.addView(foot, LinearLayout.LayoutParams(MATCH, WRAP))

        addBtn.setOnClickListener {
            val variant = picker.selectedVariant ?: return@setOnClickListener
            // Проверяем заново по факту нажатия: объём мог смениться, конфигурация — обновиться.
            val blocked = ProductConfigGuard.blockers(
                pendingConfigFor(variant), volumeRefOf(variant),
                serverProductIdOf(variant) != null && !configFetch.unsupported,
            ) + picker.blockers()
            if (blocked.isNotEmpty()) {
                Toast.makeText(this, blocked.first(), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // Аудит: продали позицию, для которой серверная схема не была получена.
            val soldPid = serverProductIdOf(variant)
            if (soldPid != null && pendingConfigFor(variant) == null) {
                Log.w(
                    TAG,
                    "config_unknown_sold product=$soldPid status=${configFetch.httpStatus} " +
                        "reason=${configFetch.error ?: if (configFetch.fromCache) "stale_cache" else "-"} " +
                        "vc=${BuildConfig.VERSION_CODE}",
                )
            }
            val chosen = picker.chosen()
            if (chosen.isNotEmpty()) {
                Log.i(
                    TAG,
                    "toppings_selected productId=${productIdOf(variant.uuid)} " +
                        "toppingIds=${chosen.mapNotNull { it.id }} " +
                        "total=${chosen.fold(BigDecimal.ZERO) { acc, o -> acc.add(o.price) }.toPlainString()}",
                )
            }
            // Защита от двойного нажатия: одно открытие листа = одно добавление.
            if (sheetAdding) return@setOnClickListener
            sheetAdding = true
            try {
                // Объём — сам товар; платное молоко и платные добавки — отдельные позиции.
                // Обычное молоко (zeroOption) и опции с sendToReceipt=false в чек не идут.
                // Сборка строк — [CartLines] (её же проверяют тесты).
                val lines = CartLines.of(
                    variant, picker.chosenToppings(), picker.modsText(), picker.signature(), qty,
                    choiceTitle = picker.choiceTitle(), choiceLabel = picker.selectedChoice()?.label,
                )
                lines.forEach { Cart.add(it) }
                Log.i(
                    TAG,
                    "cart_lines volume=${variant.uuid} lines=${lines.size} qty=$qty " +
                        "options=${lines.count { it.optionId != null }}",
                )
                onCartChanged()
                // Продвигаем очередь ДО закрытия окна: иначе его dismiss посчитает повтор прерванным.
                repeatAdvanced(p)
                dialog.dismiss()
            } finally {
                sheetAdding = false
            }
        }

        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        // Конфигурация живёт ровно одно открытие карточки товара.
        var closedOnce = false
        val sheetGen = configGen
        itemSheetDialog = dialog
        dialog.setOnDismissListener {
            if (closedOnce) return@setOnDismissListener
            closedOnce = true
            val current = itemSheetDialog === dialog
            if (current) itemSheetDialog = null
            // Не наш текущий лист: это закрытие при пересборке после ответа конфигурации.
            if (!current) return@setOnDismissListener
            catalogSheetOpen = false
            // Конфигурацию стираем, только если она ещё про этот лист: иначе закрытие
            // предыдущей карточки уносило данные уже открытой следующей.
            if (sheetGen == configGen) {
                pendingConfig = null
                configFetch = ConfigDiagnostics.Fetch.none
                configLoadingUuid = null
                productsLoadingSheet = false
            }
            debugPanel = null
            sheetApplyConfig = null
            sheetPickerDebug = null
            sheetProductUuid = null
            sheetClosedForUuid = p.uuid
            onRepeatSheetClosed(p)
            // Другая карточка могла закрыться раньше: даём шанс показать решение по повтору.
            scheduleRepeatInterrupt()
        }
        catalogSheetOpen = true
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    /**
     * combo-sheet 1:1 index: два фото со «+», название и цена набора, выгода,
     * состав (напиток + выпечка), опции напитка, «В заказ · цена».
     *
     * В чек уходят две реальные позиции; выгода — скидкой на чек.
     */
    private fun showComboSheet(combo: Combo, editingGroupId: String? = null) {
        dismissSheets()
        val drink = products.firstOrNull { it.uuid == combo.drinkUuid }
        val food = products.firstOrNull { it.uuid == combo.foodUuid }
        if (drink == null || food == null) {
            notice = "Комбо «${combo.name}»: в каталоге нет состава"
            noticeKind = Kind.ERROR
            safeRender()
            return
        }
        val variants = SheetContract.cardVariants(variantModel.variantsOf(drink), lastEnrich)
        val drinkCard = variants.firstOrNull { it.uuid == drink.uuid } ?: sheetProduct(drink, variants)
        val cfgForCombo = pendingConfigFor(drinkCard)
        val needOptsCombo = SheetOptionsPolicy.needed(
            configPresent = cfgForCombo != null,
            supportsMods = drinkCard.supportsMods,
            hasToppings = drinkCard.toppings.isNotEmpty(),
            hasEvotorOptions = !variantModel.options.isEmpty,
        )
        val opts = if (needOptsCombo) optionsFor(drinkCard) else OptionPicker.Opts()
        val configBlockedCombo = ProductConfigGuard.blockers(
            cfgForCombo, volumeRefOf(drinkCard),
            serverProductIdOf(drinkCard) != null && !configFetch.unsupported,
        )
        logSheet("combo", drinkCard, cfgForCombo, needOptsCombo, opts)

        val dialog = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }

        // ── hero: два фото + «+» ──
        val hero = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFFF7F2E9.toInt(), 0xFFECE3D6.toInt()),
            )
        }
        val pics = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        pics.addView(ThumbView(this).apply { setCorner(0); setContain(104, 86); bind(drink.name, drink.imageUrl, 360) },
            LinearLayout.LayoutParams(dp(104), dp(86)))
        pics.addView(TextView(this).apply {
            text = "+"
            textSize = 13f
            weight(Fonts.MEDIUM)
            setTextColor(UiKit.MUTED)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(16), WRAP).apply { leftMargin = dp(4); rightMargin = dp(4) })
        pics.addView(ThumbView(this).apply { setCorner(0); setContain(104, 86); bind(food.name, food.imageUrl, 360) },
            LinearLayout.LayoutParams(dp(104), dp(86)))
        hero.addView(pics, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))
        hero.addView(TextView(this).apply {
            text = "КОМБО"
            textSize = 10f
            setOnest(true)
            setTextColor(UiKit.INK_2)
            setPadding(dp(6), dp(3), dp(6), dp(3))
            background = rounded(0xEBFFFFFF.toInt(), 5, null)
        }, FrameLayout.LayoutParams(WRAP, WRAP).apply {
            gravity = Gravity.TOP or Gravity.START
            topMargin = dp(12); leftMargin = dp(16)
        })
        hero.addView(closeButton("Закрыть") { dialog.dismiss() }.apply { background = rounded(0xE6FFFFFF.toInt(), 22, null); Ds.shadowS(this) }, FrameLayout.LayoutParams(dp(44), dp(44)).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = dp(10); rightMargin = dp(12)
        })
        root.addView(hero, LinearLayout.LayoutParams(MATCH, dp(128)))

        val scroll = NestedScrollView(this).apply { overScrollMode = View.OVER_SCROLL_NEVER }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val priceView = TextView(this).apply {
            textSize = 17f
            letterSpacing = -0.02f
            weight(Fonts.BOLD)
            setTextColor(INK)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        titleRow.addView(TextView(this).apply {
            text = combo.name
            textSize = 20f
            letterSpacing = -0.025f
            weight(Fonts.STRONG)
            setTextColor(INK)
        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(10) })
        titleRow.addView(priceView)
        body.addView(titleRow)

        combo.desc?.takeIf { it.isNotBlank() }?.let { d ->
            body.addView(TextView(this).apply {
                text = d
                textSize = 10.5f
                setTextColor(UiKit.MUTED)
                setLineSpacing(0f, 1.25f)
                setPadding(0, dp(4), 0, 0)
            })
        }

        // .combo-saving: «Выгода −X ₽ ~~старая~~»
        val oldSum = combo.drinkBasePriceRub.add(combo.foodPriceRub)
        body.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(3), dp(7), dp(3))
            background = rounded(UiKit.SUCCESS_SOFT, 6, null)
            addView(TextView(this@MainActivity).apply {
                text = "Выгода"; textSize = 10f; weight(Fonts.MEDIUM); setTextColor(UiKit.SUCCESS)
            })
            addView(TextView(this@MainActivity).apply {
                text = rub(combo.discountRub); textSize = 10f; weight(Fonts.STRONG); setTextColor(UiKit.SUCCESS)
            }, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(6) })
            addView(TextView(this@MainActivity).apply {
                text = rub(oldSum); textSize = 10f; setTextColor(0xFF4A7A5E.toInt()); alpha = 0.8f
                paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            }, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(6) })
        }, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(8) })

        // .combo-composition
        val comp = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = rounded(UiKit.SURFACE_2, 11, LINE)
        }
        body.addView(comp, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) })
        val compHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM; setPadding(0, 0, 0, dp(4)) }
        compHeader.addView(TextView(this).apply {
            text = "СОСТАВ КОМБО"; textSize = 10f; letterSpacing = 0.11f; weight(Fonts.STRONG); setTextColor(UiKit.INK_2)
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        compHeader.addView(TextView(this).apply { text = "2 позиции в чеке"; textSize = 10f; setTextColor(UiKit.MUTED) })
        comp.addView(compHeader)

        fun compRow(p: CatalogProduct, detail: String?, price: BigDecimal) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            row.addView(ThumbView(this).apply { setCorner(7); bind(p.name, p.imageUrl, 200) },
                LinearLayout.LayoutParams(dp(32), dp(32)))
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(9), 0, dp(6), 0)
            }
            col.addView(TextView(this).apply {
                text = p.name
                textSize = 11f
                setOnest(true)
                setTextColor(INK)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            col.addView(TextView(this).apply {
                text = detail.orEmpty()
                textSize = 10f
                setTextColor(UiKit.MUTED)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            row.addView(TextView(this).apply {
                text = rub(price)
                textSize = 11f
                setTextColor(UiKit.INK_2)
            })
            comp.addView(row)
        }

        val foodPrice = combo.foodPriceRub

        val picker = OptionPicker(this)
        picker.choiceProvider = ::choiceSchemeFor
        // При редактировании подставляем уже выбранный в чеке объём.
        val editingDrink = editingGroupId?.let { gid ->
            val uuids = variants.map { it.uuid }.toSet()
            Cart.comboLines(gid).firstOrNull { it.productUuid in uuids }
        }
        val preselect = editingGroupId?.let { gid ->
            Cart.comboLines(gid).filter { it.cartKey.contains("#opt:") }.map { it.productUuid }.toSet()
        }.orEmpty()
        picker.bind(
            variants,
            opts,
            editingDrink?.let { line -> variants.firstOrNull { it.uuid == line.productUuid } } ?: drink,
            preselect,
        )
        // строка напитка обновляется вместе с опциями
        val drinkRowHost = LinearLayout(this)
        comp.addView(drinkRowHost, LinearLayout.LayoutParams(MATCH, WRAP))
        compRow(food, null, foodPrice)
        fun paintDrinkRow() {
            drinkRowHost.removeAllViews()
            val v = picker.selectedVariant ?: drink
            val detail = picker.modsText().ifBlank { null }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            row.addView(ThumbView(this).apply { setCorner(7); bind(v.name, v.imageUrl, 200) },
                LinearLayout.LayoutParams(dp(32), dp(32)))
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(9), 0, dp(6), 0)
            }
            col.addView(TextView(this).apply {
                text = v.name
                textSize = 11f
                setOnest(true)
                setTextColor(INK)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            if (detail != null) col.addView(TextView(this).apply {
                text = detail
                textSize = 10f
                setTextColor(UiKit.MUTED)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            row.addView(TextView(this).apply {
                text = rub(v.priceRub)
                textSize = 11f
                setTextColor(UiKit.INK_2)
            })
            drinkRowHost.addView(row)
        }
        paintDrinkRow()
        body.addView(TextView(this).apply {
            text = "ОПЦИИ НАПИТКА"; textSize = 10f; letterSpacing = 0.11f; weight(Fonts.STRONG); setTextColor(UiKit.INK_2)
            setPadding(0, dp(16), 0, 0)
        })
        body.addView(TextView(this).apply {
            text = "как у обычного ${drink.name.lowercase()}"; textSize = 10f; setTextColor(UiKit.MUTED); setPadding(0, dp(2), 0, 0)
        })
        body.addView(picker, LinearLayout.LayoutParams(MATCH, WRAP))

        val addBtn = TextView(this).apply {
            textSize = 12.5f
            setOnest(true)
            setTextColor(WHITE)
            gravity = Gravity.CENTER
            background = rounded(BRAND, 14, null)
            isClickable = true
            isFocusable = true
        }
        fun paint() {
            val total = picker.unitPrice().add(foodPrice)
            priceView.text = rub(total.subtract(combo.discountRub))
            val blocked = configBlockedCombo + picker.blockers()
            addBtn.text = if (blocked.isEmpty()) {
                (if (editingGroupId != null) "Сохранить · " else "В заказ · ") + rub(total.subtract(combo.discountRub))
            } else blocked.first()
            addBtn.alpha = if (blocked.isEmpty()) 1f else 0.55f
            addBtn.isEnabled = blocked.isEmpty()
        }
        picker.onChange = { paintDrinkRow(); paint() }
        paint()

        val foot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(11))
            background = topBorder(WHITE)
        }
        foot.addView(addBtn, LinearLayout.LayoutParams(MATCH, dp(50)))
        root.addView(foot, LinearLayout.LayoutParams(MATCH, WRAP))

        addBtn.setOnClickListener {
            val blocked = configBlockedCombo + picker.blockers()
            if (blocked.isNotEmpty()) {
                Toast.makeText(this, blocked.first(), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val variant = picker.selectedVariant ?: drink
            val groupId = editingGroupId ?: ("combo-" + System.nanoTime())
            if (editingGroupId != null) Cart.removeComboGroup(editingGroupId)
            val mods = picker.modsText()
            Cart.add(
                CartLine(
                    productUuid = variant.uuid,
                    name = variant.name,
                    priceRub = variant.priceRub,
                    quantity = BigDecimal.ONE,
                    recipe = mods,
                    freeEligible = variant.freeEligible,
                    cartKey = "$groupId#drink",
                    comboGroupId = groupId,
                    comboId = combo.id,
                    choiceLabel = picker.selectedChoice()?.label,
                    choiceTitle = picker.choiceTitle(),
                ),
            )
            Cart.add(
                CartLine(
                    productUuid = food.uuid,
                    name = food.name,
                    priceRub = food.priceRub,
                    quantity = BigDecimal.ONE,
                    recipe = null,
                    freeEligible = food.freeEligible,
                    cartKey = "$groupId#food",
                    comboGroupId = groupId,
                    comboId = combo.id,
                ),
            )
            picker.chosen().forEach { o ->
                val uuid = o.evotorUuid?.takeIf { it.isNotBlank() } ?: return@forEach
                Cart.add(
                    CartLine(
                        productUuid = uuid,
                        name = "${o.label} (${variant.name})",
                        priceRub = o.price,
                        quantity = BigDecimal.ONE,
                        cartKey = "$groupId#opt:$uuid",
                        comboGroupId = groupId,
                        comboId = combo.id,
                        optionId = o.id,
                        fromMilkScheme = o.key.startsWith("c:m:"),
                    ),
                )
            }
            onCartChanged()
            dialog.dismiss()
        }

        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        var closedOnce = false
        dialog.setOnDismissListener {
            if (closedOnce) return@setOnDismissListener
            closedOnce = true
            catalogSheetOpen = false
            scheduleRepeatInterrupt()
        }
        catalogSheetOpen = true
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    /** hero item-sheet: фото, флаг «Хит/Комбо», крестик. */
    private fun buildItemHero(p: CatalogProduct, onClose: () -> Unit): View {
        val hero = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFFF7F2E9.toInt(), 0xFFECE3D6.toInt()),
            )
        }
        hero.addView(ThumbView(this).apply { setCorner(0); setContain(150, 120); bind(p.name, p.imageUrl, 480) }, FrameLayout.LayoutParams(MATCH, MATCH))
        val badge = when {
            p.isCombo -> "КОМБО"
            p.featured -> "ХИТ"
            else -> null
        }
        if (badge != null) {
            hero.addView(TextView(this).apply {
                text = badge
                textSize = 10f
                letterSpacing = 0.09f
                weight(Fonts.STRONG)
                setTextColor(UiKit.INK_2)
                setPadding(dp(6), dp(3), dp(6), dp(3))
                background = rounded(0xEBFFFFFF.toInt(), 5, null)
            }, FrameLayout.LayoutParams(WRAP, WRAP).apply {
                gravity = Gravity.TOP or Gravity.START
                topMargin = dp(12); leftMargin = dp(16)
            })
        }
        hero.addView(closeButton("Закрыть", onClose).apply {
            background = rounded(0xE6FFFFFF.toInt(), 22, null)
            Ds.shadowS(this)
        }, FrameLayout.LayoutParams(dp(44), dp(44)).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = dp(10); rightMargin = dp(12)
        })
        return hero
    }

    /** Теги позиции: группа Эвотор + метка «6.7» для напитков. */
    private fun itemTags(p: CatalogProduct): LinearLayout {
        val tags = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(7), 0, 0)
        }
        listOfNotNull(
            p.groupName?.takeIf { it.isNotBlank() },
            if (p.freeEligible) "6.7" else null,
        ).forEach { t ->
            tags.addView(TextView(this).apply {
                text = t.uppercase()
                textSize = 10f
                letterSpacing = 0.07f
                weight(Fonts.SEMIBOLD)
                setTextColor(UiKit.MUTED)
                setPadding(dp(5), dp(2), dp(5), dp(2))
                background = rounded(WHITE, 4, LINE)
            }, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(5) })
        }
        return tags
    }

    /** Скидка комбо по текущей корзине (рубли). */
    private fun comboDiscountRub(): BigDecimal = Combos.discountFor(Cart.all(), combos)

    /**
     * К оплате: остаток после льготы и комбо (общий фискальный split).
     * Цифра справочная — деньги принимает POS, но она совпадает с тем, что уйдёт в ККТ.
     */
    private fun cartTotalRub(): BigDecimal = currentBenefits().payable.max(BigDecimal.ZERO)

    private fun nowSec(): Long = System.currentTimeMillis() / 1000

    /** Выбор льготы, который кассир сделал в листе (или в подсказке сразу после карты). */
    private fun currentChoice(): Choice = Choice.normalize(
        CheckoutChoice.free(this), CheckoutChoice.cashback(this),
        CheckoutChoice.cashbackKopecks(this), CheckoutChoice.voucherId(this),
    )

    /** Те же числа, что уйдут в `DiscountIntegrationService`: один источник — [DiscountCalc]. */
    private fun currentBenefits(): Benefits = LoyaltyPreview.of(
        CardSession.get(this), currentChoice(), Cart.gross(),
        Cart.giftEligibleLines().map { it.priceRub }, nowSec(),
        activeOrderBenefit(),
        // Фактическая скидка считается по позициям (пол 1 ₽), чтобы сумма на экране == чек.
        Cart.all(),
        comboDiscountRub(),
    )

    /** Фактическая раскладка скидки по позициям — один источник для UI, логов и чека. */
    private fun currentAppliedPricing(): AppliedPricing? {
        val lines = Cart.all()
        if (lines.isEmpty()) return null
        val split = FiscalCalc.split(
            Cart.gross(), Cart.giftEligibleLines().map { it.priceRub },
            CardSession.get(this), currentChoice(), nowSec(),
            orderBenefitRub = activeOrderBenefit()?.amountRub ?: BigDecimal.ZERO,
            comboRub = comboDiscountRub(),
        )
        return PositionDiscountCalculator.apply(lines, split)
    }

    private fun rubKopecks(kopecks: Long): String =
        rub(BigDecimal(kopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN))

    /** Льгота предзаказа действует, пока её состав реально лежит в корзине. */
    private fun activeOrderBenefit(): OrderBenefit? {
        val id = PreorderPullSession.orderId() ?: return null
        if (Cart.all().none { it.cartKey.startsWith("pre:$id:") }) return null
        return PreorderPullSession.benefit()
    }

    /** Бейдж строки корзины: «Заказ 123456» для подтянутых позиций предзаказа. */
    private fun preorderBadge(line: CartLine): String? {
        if (!line.cartKey.startsWith("pre:")) return null
        val id = line.cartKey.removePrefix("pre:").substringBefore(':')
        if (id.isBlank()) return null
        val code = if (PreorderPullSession.orderId() == id) PreorderPullSession.shortCode() else null
        return if (code.isNullOrBlank()) "Предзаказ" else "Заказ $code"
    }

    /** Компактный маркер в полосе корзины, пока в чеке есть строки предзаказа. */
    private fun preorderChipText(): String? {
        val id = PreorderPullSession.orderId() ?: return null
        if (Cart.all().none { it.cartKey.startsWith("pre:$id:") }) return null
        val code = PreorderPullSession.shortCode()
        return if (code.isNullOrBlank()) "предзаказ в корзине" else "заказ $code в корзине"
    }

    /** Подпись под заголовком корзины: тип заказа + маркер предзаказа. */
    private fun cartSubText(): String = buildString {
        append("Чек · ").append(orderType.lowercase())
        preorderChipText()?.let { append(" · ").append(it) }
    }

    /** Полный сброс гостя: карта, выбранные льготы и «последняя карта» в памяти UI. */
    private fun forgetCard() {
        cardEpoch++
        resolveSeq++
        resolving = false
        CardSession.clear(this)
        // Сбрасываем только free/cashback/voucher; combo-скидка к карте не относится.
        CheckoutChoice.clearCard(this)
        lastCardCode = null
        lastCardLabel = null
        pendingCashbackSheet = false
        reservationRefreshing = false
        pendingReserveCbs.clear()
        lastMissingPhoneIdentity = null
        cardScreenRefreshed = CardScreenRefreshGate.onLeave()
        benefitGuard.onCardCleared()
    }

    private fun saveChoice(free: Boolean, cashback: Boolean, kopecks: Long, voucherId: Int?) {
        CheckoutChoice.save(this, free, cashback, kopecks, voucherId)
        adapter?.notifyDataSetChanged()
        updateBar()
        val applied = currentAppliedPricing()
        DeviceLog.info(
            "choice_saved",
            JSONObject()
                .put("free", free)
                .put("cb", cashback)
                .put("kopecks", kopecks)
                .put("voucher", voucherId ?: 0)
                .put("gross", Cart.gross().toPlainString())
                .put("payable", cartTotalRub().toPlainString())
                .put("applied", applied?.appliedDiscountKopecks ?: 0L)
                .put("voucherKopecks", applied?.voucherKopecks ?: 0L)
                .put("payableKopecks", applied?.payableKopecks ?: 0L),
        )
        logPreviewState()
    }

    /** Диагностика: что видит расчёт цены после выбора льготы. */
    private fun logPreviewState() {
        val card = CardSession.get(this) ?: return
        val choice = currentChoice()
        if (choice.voucherId == null && !choice.cashback && !choice.free) return
        val benefits = currentBenefits()
        val pricing = currentAppliedPricing()
        DeviceLog.info(
            "preview_state",
            JSONObject()
                .put("voucherId", choice.voucherId ?: 0)
                .put("voucherInSession", choice.voucherId?.let { id -> card.vouchers.any { it.id == id } } ?: false)
                .put("reserved", DiscountCalc.reserved(card, nowSec()))
                .put("canRedeem", card.canRedeem)
                .put("gross", Cart.gross().toPlainString())
                .put("voucherDiscount", benefits.voucher.toPlainString())
                .put("cashback", choice.cashback)
                .put("payable", benefits.payable.toPlainString())
                .put("applied", pricing?.appliedDiscountKopecks ?: 0L)
                .put("voucherKopecks", pricing?.voucherKopecks ?: 0L)
                .put("giftKopecks", pricing?.giftKopecks ?: 0L)
                .put("cashbackKopecks", pricing?.cashbackKopecks ?: 0L)
                .put("comboKopecks", pricing?.comboKopecks ?: 0L)
                .put("payableKopecks", pricing?.payableKopecks ?: 0L)
                .put("lineDiscounts", pricing?.lines?.joinToString(",") { "${it.lineIndex}:${it.discountKopecks}" } ?: ""),
        )
    }

    /** Корзина изменилась: обновить плашки «×N» (payload, без перебинда) и нижнюю полосу. */
    /**
     * Что написать на плитке каталога. Подарок помечаем, ваучер — нет: в ответе `resolve`
     * у ваучера нет scope (categoryIds/productIds), он действует на весь чек, и бейдж
     * на каждой плитке был бы шумом. Каталог не фильтруем.
     */
    private fun catalogBenefitBadge(p: CatalogProduct): String? {
        val choice = currentChoice()
        if (!choice.free) return null
        val card = CardSession.get(this) ?: return null
        if (!DiscountCalc.reserved(card, nowSec()) || card.freeAvailable <= 0) return null
        return if (p.freeEligible) "ПОДАРОК" else null
    }

    private fun onCartChanged() {
        if (Cart.isEmpty()) recShown = false
        adapter?.refreshQty()
        updateBar()
        if (currentChoice().voucherId != null) logPreviewState()
        // Скидку комбо читает DiscountIntegrationService при открытии чека.
        CheckoutChoice.saveCombo(this, comboDiscountRub())
        val card = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
        if (pendingCashbackSheet && !Cart.isEmpty() && card != null) {
            pendingCashbackSheet = false
            handler.post { openCashbackChoice(card) }
        }
        maybeRenewVoucherReservation()
    }

    private fun updateBar() {
        val empty = Cart.isEmpty()
        val n = cartLineCount(Cart.all())
        cartCountView?.text = n.toString()
        cartTotalView?.text = rub(cartTotalRub())
        val benefitLabel = currentBenefits().shortLabel()
        cartSubView?.text = buildString {
            append(cartSubText())
            benefitLabel?.let { append(" · ").append(it) }
        }
        cartBarRoot?.visibility = if (empty) View.GONE else View.VISIBLE
        emptyCartBarRoot?.visibility = if (empty) View.VISIBLE else View.GONE
        repeatOrderView?.visibility = if (Cart.hasLastOrder()) View.VISIBLE else View.GONE
        (repeatOrderView as? TextView)?.text =
            if (repeat.active || repeat.incomplete || repeatInterrupt != null) "Продолжить повтор" else "Повторить"
        val cta = cartBarRoot?.tag as? View
        cta?.isEnabled = !empty
        cta?.alpha = if (empty) 0.5f else 1f
        refreshCartSidebar()
    }

    /**
     * cartbar index: dark bar height 66, count circle, sum, CTA brand «В чек».
     * Тап по count/sum → showCart; CTA «В чек» → showUpsellThenReceipt.
     * empty-cartbar: без «Повторить» — прошлого заказа в APK нет (не выдумываем).
     */
    private fun buildCartBar(card: CardInfo?): View {
        val m = Ds.metrics(this)
        val wrap = FrameLayout(this)

        // .empty-cartbar: пунктир, высота 62, «Повторить» 36×радиус 10
        val empty = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), 0, dp(14), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xF2FBF9F5.toInt())
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), UiKit.LINE_STRONG, dp(4).toFloat(), dp(3).toFloat())
            }
        }
        val emptyText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        emptyText.addView(TextView(this).apply {
            text = "Чек пуст"
            textSize = 12f
            weight(Fonts.SEMIBOLD)
            setTextColor(INK)
        })
        emptyText.addView(TextView(this).apply {
            text = if (Cart.hasLastOrder()) "Начните с хитов или повторите прошлый" else "Начните с хитов"
            textSize = 10.5f
            setTextColor(UiKit.MUTED)
            setPadding(0, dp(1), 0, 0)
        })
        empty.addView(emptyText, LinearLayout.LayoutParams(0, WRAP, 1f))
        val repeat = TextView(this).apply {
            text = "Повторить"
            textSize = 10.5f
            weight(Fonts.SEMIBOLD)
            setTextColor(INK)
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(12), 0)
            background = rounded(WHITE, 10, LINE)
            isClickable = true
            contentDescription = "Повторить прошлый заказ"
            visibility = if (Cart.hasLastOrder()) View.VISIBLE else View.GONE
            setOnClickListener {
                if (repeat.active || repeat.incomplete || repeatInterrupt != null) {
                    // Открывает решение «продолжить / отменить» — в том числе повторно.
                    askRepeatRemainder(repeat.remaining)
                } else {
                    repeatLastOrder()
                }
            }
        }
        repeatOrderView = repeat
        empty.addView(repeat, LinearLayout.LayoutParams(WRAP, dp(36)).apply { leftMargin = dp(10) })
        emptyCartBarRoot = empty
        wrap.addView(empty, FrameLayout.LayoutParams(MATCH, dp(62)))

        // .cartbar: тёмная плашка 66/70, счётчик 31, сумма, CTA
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11), 0, dp(8), 0)
            background = rounded(0xFF171410.toInt(), 20, null)
            elevation = 10f * resources.displayMetrics.density
        }
        val count = TextView(this).apply {
            text = "0"
            textSize = 12f
            weight(Fonts.STRONG)
            gravity = Gravity.CENTER
            setTextColor(0xFF171410.toInt())
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFFF6F3EE.toInt()) }
        }
        cartCountView = count
        bar.addView(count, LinearLayout.LayoutParams(dp(31), dp(31)))

        val sumCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, dp(8), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { showCart() }
        }
        val sub = TextView(this).apply {
            text = "Чек · ${orderType.lowercase()}"
            textSize = 10f
            letterSpacing = 0.04f
            weight(Fonts.MEDIUM)
            setTextColor(0x9EF6F3EE.toInt())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        cartSubView = sub
        sumCol.addView(sub)
        val total = TextView(this).apply {
            text = "0 ₽"
            textSize = m.sumSp
            letterSpacing = -0.02f
            weight(Fonts.STRONG)
            setTextColor(WHITE)
            maxLines = 1
            includeFontPadding = false
        }
        cartTotalView = total
        sumCol.addView(total, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(2) })
        bar.addView(sumCol, LinearLayout.LayoutParams(0, WRAP, 1f))

        val cta = TextView(this).apply {
            text = "В чек"
            textSize = 12f
            letterSpacing = 0.01f
            weight(Fonts.SEMIBOLD)
            setTextColor(WHITE)
            gravity = Gravity.CENTER
            compoundDrawablePadding = dp(7)
            setCompoundDrawables(null, null, tinted(R.drawable.ic_arrow_right, WHITE, 15), null)
            setPadding(dp(if (m.mode == Ds.Mode.M5) 14 else 18), 0, dp(if (m.mode == Ds.Mode.M5) 14 else 18), 0)
            background = rounded(BRAND, 14, null)
            isClickable = true
            isFocusable = true
            contentDescription = "Передать позиции в чек Эвотор"
            setOnClickListener { showUpsellThenReceipt(card) }
        }
        bar.addView(cta, LinearLayout.LayoutParams(WRAP, dp(m.ctaH)))
        bar.tag = cta
        cartBarRoot = bar
        wrap.addView(bar, FrameLayout.LayoutParams(MATCH, dp(m.barH)))
        return wrap
    }

    private fun buildPosHead(card: CardInfo?): View {
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        // lockup
        val lockup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.logo_67_tile)
            contentDescription = "6.7 Coffee"
        }
        lockup.addView(logo, LinearLayout.LayoutParams(dp(34), dp(34)))

        val brandCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(9), 0, 0, 0)
        }
        brandCol.addView(TextView(this).apply {
            text = "6.7 Coffee"
            textSize = 14.5f
            setTextColor(INK)
            letterSpacing = -0.015f
            weight(Fonts.STRONG)
            includeFontPadding = false
            maxLines = 1
        })
        // shift-chip visual (index) — действия = существующий showMore
        val shift = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(3), 0, 0)
            isClickable = true
            isFocusable = true
            contentDescription = "Меню смены"
        }
        // .shift-dot: 5px + кольцо 2px success-soft
        val dot = View(this).apply {
            val chipOn = shiftOpenState()
            background = android.graphics.drawable.LayerDrawable(arrayOf(
                GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(if (chipOn == true) UiKit.SUCCESS_SOFT else UiKit.LINE) },
                GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(when (chipOn) { true -> UiKit.SUCCESS; false -> UiKit.DANGER; null -> UiKit.MUTED }) },
            )).apply { setLayerInset(1, dp(2), dp(2), dp(2), dp(2)) }
        }
        shift.addView(dot, LinearLayout.LayoutParams(dp(9), dp(9)).apply { rightMargin = dp(2); gravity = Gravity.CENTER_VERTICAL })
        shift.addView(TextView(this).apply {
            text = when (shiftOpenState()) { true -> "Смена открыта"; false -> "Смена не открыта"; null -> "Смена" }
            textSize = 10f
            weight(Fonts.MEDIUM)
            setTextColor(UiKit.MUTED)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(WRAP, WRAP))
        shift.addView(icon(this, R.drawable.ic_chevron_sm, 9f, UiKit.MUTED).apply { alpha = 0.75f },
            LinearLayout.LayoutParams(dp(9), dp(9)).apply { leftMargin = dp(4) })
        shift.setOnClickListener {
            shiftView = "home"
            notice = null
            screen = Screen.SHIFT
            safeRender()
        }
        brandCol.addView(shift, LinearLayout.LayoutParams(WRAP, WRAP))
        lockup.addView(brandCol, LinearLayout.LayoutParams(WRAP, WRAP))

        head.addView(lockup, LinearLayout.LayoutParams(0, WRAP, 1f))
        // Вход в предзаказы гостя: минимальная кнопка в шапке, без изменений витрины.
        head.addView(ordersChip(), LinearLayout.LayoutParams(WRAP, dp(34)).apply { leftMargin = dp(8) })
        queueIndicator()?.let { head.addView(it, LinearLayout.LayoutParams(WRAP, dp(48)).apply { leftMargin = dp(8) }) }
        head.addView(guestChip(card, clickable = true), LinearLayout.LayoutParams(WRAP, dp(48)).apply { leftMargin = dp(10) })
        return head
    }

    /** guest-chip 1:1 с index: avatar + name + cups. Тап → экран карты (как раньше). */
    private fun guestChip(card: CardInfo?, clickable: Boolean): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), 0, dp(10), 0)
            background = rounded(WHITE, 999, LINE)
            minimumHeight = dp(48)
            Ds.shadowS(this)
        }
        val letter: String
        val name: String
        val cups: String
        val empty = card == null || card.code.isEmpty()
        if (empty) {
            letter = "?"
            name = "Гость"
            cups = "Карта не привязана"
        } else {
            val code = card!!.cardCode.ifBlank { "Карта" }
            letter = code.first().uppercaseChar().toString()
            name = code
            cups = when {
                card.freeStatus == "OFFLINE" -> "Нет связи · бонусы недоступны"
                else -> {
                    val p = CardProgress.of(card)
                    "${p.cups} из ${p.goal} чашек"
                }
            }
        }
        val avatar = AvatarView(this).apply {
            bind(letter, solid = !empty, textSp = 12.5f)
        }
        box.addView(avatar, LinearLayout.LayoutParams(dp(33), dp(33)))
        val meta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(7), 0, 0, 0)
            gravity = Gravity.CENTER_VERTICAL
        }
        meta.addView(TextView(this).apply {
            text = name
            textSize = 11.5f
            weight(Fonts.SEMIBOLD)
            setTextColor(INK)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        meta.addView(TextView(this).apply {
            text = cups
            textSize = 10f
            weight(Fonts.MEDIUM)
            setTextColor(UiKit.MUTED)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(2), 0, 0)
        })
        box.addView(meta, LinearLayout.LayoutParams(WRAP, WRAP))
        if (clickable) {
            box.isClickable = true
            box.isFocusable = true
            box.contentDescription = "Карта гостя"
            box.setOnClickListener {
                notice = null
                val bound = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
                if (bound != null) openBenefitsChooser(bound) else { screen = Screen.CARD; safeRender() }
            }
        }
        return box
    }

    /** Совместимость: старые вызовы cardChip → guestChip. */
    private fun cardChip(card: CardInfo?, clickable: Boolean): View = guestChip(card, clickable)

    private fun showRecipe(p: CatalogProduct) {
        fun showText(r: String?) {
            if (isFinishing || isDestroyed) return
            AlertDialog.Builder(this).setTitle(p.name).setMessage(r ?: "Рецепт для этой позиции не указан.").setPositiveButton("Закрыть", null).show()
        }
        // recipeText с backend (после merge лежит в p.recipe) или DESCRIPTION кассы по «i».
        if (!p.recipe.isNullOrBlank()) { showText(p.recipe); return }
        val ctx = applicationContext
        thread(name = "recipe-load") {
            val r = InventoryRepository.recipeFor(ctx, p.uuid)
            runOnUiThread { showText(r) }
        }
    }

    private fun showMore(anchor: View, card: CardInfo?) {
        val pm = PopupMenu(this, anchor)
        pm.menu.add(0, 1, 0, "Обновить каталог")
        pm.menu.add(0, 2, 1, "Ввести другую карту")
        if (card != null) pm.menu.add(0, 3, 2, "Сменить клиента")
        if (!Cart.isEmpty()) pm.menu.add(0, 4, 3, "Очистить корзину")
        pm.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> loadProducts()
                2 -> { notice = null; screen = Screen.CARD; safeRender() }
                3 -> confirm("Сменить клиента?", "Карта будет отвязана от заказа, корзина останется.", "Сменить") {
                    forgetCard()
                    notice = null
                    screen = Screen.CARD
                    safeRender()
                }
                4 -> confirm("Очистить корзину?", "Все ${Cart.count()} поз. будут удалены.", "Очистить") { Cart.clear(); onCartChanged() }
            }
            true
        }
        pm.show()
    }

    private fun confirm(title: String, msg: String, action: String, onYes: () -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setMessage(msg)
            .setPositiveButton(action) { _, _ -> onYes() }
            .setNegativeButton("Отмена", null).show()
    }

    // ── Корзина (bottom sheet) ──

    /**
     * cart-sheet 1:1 index: head (Чек + count + Очистить + close),
     * order-type, cart-list rows, note, foot (Итого + «В чек»).
     * Upsell track — из upsellDefault, только товары с evotorUuid в каталоге.
     * orderType — только подпись UI, в Эвотор не уходит.
     */
    /** Строк в чеке: комбо-группа считается одной позицией (как `cartLineCount` в index). */
    private fun cartLineCount(lines: List<CartLine>): Int =
        lines.count { it.comboGroupId == null } + lines.mapNotNull { it.comboGroupId }.distinct().size

    /** Карточка комбо в чеке: название набора, цена со скидкой, состав, «Изменить»/удалить. */
    private fun buildComboCartCard(groupId: String): View {
        val rows = Cart.comboLines(groupId)
        val combo = rows.firstOrNull()?.comboId?.let { id -> combos.firstOrNull { it.id == id } }
        val componentSum = rows.fold(BigDecimal.ZERO) { acc, l -> acc.add(l.lineTotal()) }
        val price = combo?.let { componentSum.subtract(it.discountRub) } ?: componentSum

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(UiKit.SURFACE_2, 14, LINE)
        }

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val badgeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        badgeRow.addView(TextView(this).apply {
            text = "КОМБО"
            textSize = 10f
            setOnest(true)
            setTextColor(UiKit.WHITE)
            setPadding(dp(5), dp(2), dp(5), dp(2))
            background = rounded(BRAND, 4, null)
        }, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(6) })
        badgeRow.addView(TextView(this).apply {
            text = combo?.name ?: "Комбо"
            textSize = 12f
            setOnest(true)
            setTextColor(INK)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        titleCol.addView(badgeRow)

        if (combo != null && combo.discountRub.signum() > 0) {
            titleCol.addView(TextView(this).apply {
                text = "выгода ${rub(combo.discountRub)} · ${rub(componentSum)}"
                textSize = 10f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(2), 0, 0)
            })
        }
        head.addView(titleCol, LinearLayout.LayoutParams(0, WRAP, 1f))
        head.addView(TextView(this).apply {
            text = rub(price)
            textSize = 12.5f
            setOnest(true)
            setTextColor(INK)
        })
        head.addView(closeButton("Удалить комбо") {
                Cart.removeComboGroup(groupId)
                onCartChanged()
                showCart()
            }.apply { background = null }, LinearLayout.LayoutParams(dp(36), dp(36)).apply { leftMargin = dp(4) })
        card.addView(head)

        rows.filterNot { it.cartKey.contains("#opt:") }.forEach { l ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, 0)
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply {
                text = l.name
                textSize = 10.5f
                setTextColor(UiKit.INK_2)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            if (!l.recipe.isNullOrBlank()) col.addView(TextView(this).apply {
                text = l.recipe
                textSize = 10f
                setTextColor(UiKit.MUTED)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            row.addView(TextView(this).apply {
                text = rub(l.lineTotal())
                textSize = 10f
                setTextColor(UiKit.MUTED)
            })
            card.addView(row)
        }

        if (combo != null) {
            card.addView(TextView(this).apply {
                text = "Изменить опции"
                textSize = 10f
                setOnest(true)
                setTextColor(BRAND)
                setPadding(0, dp(8), 0, 0)
                isClickable = true
                setOnClickListener {
                    showComboSheet(combo, groupId)
                }
            })
        }
        return card
    }
    /**
     * Лояльность в чеке (index `.loyalty-card`): тёмная карта с чашками и бонусами.
     * Без карты — пунктирная плашка «Привязать карту гостя».
     * Список бонусов/подарка решается в листе «Лояльность» перед «В чек».
     */
    private fun buildCartLoyalty(card: CardInfo?): View {
        if (card == null || card.code.isEmpty()) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(11), dp(12), dp(11))
                background = rounded(UiKit.SURFACE_2, 14, UiKit.LINE_STRONG)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    dismissSheets()
                    screen = Screen.CARD
                    safeRender()
                }
            }
            box.addView(TextView(this).apply {
                text = "+"
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(BRAND)
                background = rounded(WHITE, 15, LINE)
            }, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(9) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply {
                text = "Привязать карту гостя"
                textSize = 11f
                setOnest(true)
                setTextColor(INK)
            })
            col.addView(TextView(this).apply {
                text = "Чашки и бонусы спишутся в этом чеке"
                textSize = 10f
                setTextColor(UiKit.MUTED)
            })
            box.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            box.addView(TextView(this).apply {
                text = "Сканировать"
                textSize = 10f
                setOnest(true)
                setTextColor(UiKit.INK_2)
                gravity = Gravity.CENTER
                setPadding(dp(10), 0, dp(10), 0)
                background = rounded(WHITE, 8, LINE)
            }, LinearLayout.LayoutParams(WRAP, dp(32)))
            return box
        }

        val progress = CardProgress.of(card)
        val cups = progress.cups
        val goal = progress.goal

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(11), dp(12), dp(12))
            background = rounded(UiKit.INK, 16, null)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val code = card.cardCode.ifBlank { "Карта" }
        top.addView(AvatarView(this).apply { bind(code, solid = true, textSp = 10f) },
            LinearLayout.LayoutParams(dp(24), dp(24)).apply { rightMargin = dp(7) })
        top.addView(TextView(this).apply {
            text = code
            textSize = 11.5f
            setOnest(true)
            setTextColor(0xFFF6F3EE.toInt())
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        if (card.cashbackKopecks > 0) {
            top.addView(TextView(this).apply {
                text = "${card.cashbackKopecks / 100} бонусов"
                textSize = 10f
                setTextColor(0xB3F6F3EE.toInt())
            })
        }
        top.addView(TextView(this).apply {
            text = if (CardSession.isStale(this@MainActivity)) "Обновить ·" else "Обновить"
            textSize = 10f
            setOnest(true)
            setTextColor(0x99F6F3EE.toInt())
            isClickable = true
            isFocusable = true
            contentDescription = "Обновить данные карты"
            setPadding(dp(8), 0, 0, 0)
            setOnClickListener { refreshCardAsync(notifyOnChange = true) }
        })
        box.addView(top)

        box.addView(TextView(this).apply {
            text = if (progress.giftAvailable) "Подарок доступен" else "$cups из $goal чашек"
            textSize = 10.5f
            setOnest(true)
            setTextColor(0xFFF6F3EE.toInt())
            setPadding(0, dp(9), 0, 0)
        })
        box.addView(TextView(this).apply {
            text = loyaltyHint(card, progress) ?: when {
                card.freeStatus == "OFFLINE" -> "Нет связи · бонусы недоступны"
                progress.redeemEnabled -> "1 бесплатный напиток"
                !progress.giftKnown -> "Бонусы и подарок — по QR-карте"
                else -> "${progress.left} до подарка"
            }
            textSize = 10f
            setTextColor(0xB3F6F3EE.toInt())
            setPadding(0, dp(2), 0, 0)
        })
        box.addView(
            UiKit.loyaltyDots(this, cups, goal, onColor = 0xFFF6F3EE.toInt()),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) },
        )
        box.addView(TextView(this).apply {
            text = "Сменить клиента"
            textSize = 10f
            weight(Fonts.SEMIBOLD)
            setTextColor(0xCCF6F3EE.toInt())
            setPadding(0, dp(8), 0, 0)
            isClickable = true
            isFocusable = true
            contentDescription = "Отвязать карту и выбрать другого гостя"
            setOnClickListener {
                dismissSheets()
                forgetCard()
                notice = null
                screen = Screen.CARD
                safeRender()
            }
        }, LinearLayout.LayoutParams(WRAP, WRAP))
        return box
    }

    /**
     * Панель чека `.cart-sheet`. docked = true — закреплена справа на 10″ (без ручки и «✕»), иначе содержимое bottom-sheet.
     * Возвращает корневую view и функцию перерисовки.
     */
    private fun buildCartPanel(docked: Boolean, close: () -> Unit): Pair<View, () -> Unit> {
        val sidePad = if (docked) 18 else 16
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }
        // sheet-grip 34×4
        if (!docked) root.addView(View(this).apply {
            background = rounded(UiKit.LINE_STRONG, 2, null)
        }, LinearLayout.LayoutParams(dp(34), dp(4)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(7); bottomMargin = dp(0)
        })

        // sheet-head
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(sidePad), dp(if (docked) 18 else 10), dp(if (docked) sidePad else 16), dp(8))
        }
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleTv = TextView(this).apply {
            text = "Чек"
            textSize = 16f
            letterSpacing = -0.02f
            weight(Fonts.STRONG)
            setTextColor(INK)
        }
        val countBadge = TextView(this).apply {
            textSize = 10f
            setOnest(true)
            setTextColor(UiKit.MUTED)
            gravity = Gravity.CENTER
            setPadding(dp(5), 0, dp(5), 0)
            background = rounded(UiKit.SURFACE_2, 5, LINE)
            minWidth = dp(20)
            minHeight = dp(19)
        }
        titleRow.addView(titleTv)
        titleRow.addView(countBadge, LinearLayout.LayoutParams(WRAP, dp(19)).apply { leftMargin = dp(6) })
        titleCol.addView(titleRow)
        val subTv = TextView(this).apply {
            textSize = 10f
            setTextColor(UiKit.MUTED)
        }
        titleCol.addView(subTv)
        head.addView(titleCol, LinearLayout.LayoutParams(0, WRAP, 1f))
        val clearBtn = TextView(this).apply {
            text = "Очистить"
            textSize = 12f
            setTextColor(UiKit.MUTED)
            setPadding(dp(8), dp(10), dp(8), dp(10))
            isClickable = true
            contentDescription = "Очистить заказ"
        }
        head.addView(clearBtn)
        if (!docked) head.addView(closeButton("Закрыть чек", close), LinearLayout.LayoutParams(dp(44), dp(44)).apply { leftMargin = dp(4) })
        root.addView(head, LinearLayout.LayoutParams(MATCH, WRAP))

        val scroll = NestedScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(sidePad), 0, dp(sidePad), dp(16))
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))

        // sheet-foot
        val foot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(if (docked) 18 else 14), dp(10), dp(if (docked) 18 else 14), dp(11))
            background = topBorder(WHITE)
        }
        val footPriceCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        footPriceCol.addView(TextView(this).apply {
            text = "ИТОГО"
            textSize = 10f
            letterSpacing = 0.07f
            setTextColor(UiKit.MUTED)
        })
        val footTotal = TextView(this).apply {
            textSize = 17f
            setOnest(true)
            setTextColor(INK)
        }
        footPriceCol.addView(footTotal)
        foot.addView(footPriceCol, LinearLayout.LayoutParams(0, WRAP, 1f))
        val goPay = TextView(this).apply {
            text = "В чек"
            textSize = 12.5f
            setOnest(true)
            setTextColor(WHITE)
            gravity = Gravity.CENTER
            compoundDrawablePadding = dp(8)
            setCompoundDrawables(null, null, tinted(R.drawable.ic_arrow_right, WHITE, 15), null)
            setPadding(dp(18), 0, dp(18), 0)
            background = rounded(BRAND, 14, null)
            isClickable = true
            isFocusable = true
        }
        foot.addView(goPay, LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(10) })
        footPriceCol.minimumWidth = dp(84)
        (footPriceCol.layoutParams as LinearLayout.LayoutParams).apply { width = WRAP; weight = 0f }
        root.addView(foot, LinearLayout.LayoutParams(MATCH, WRAP))

        fun paintOrderType(row: LinearLayout) {
            row.removeAllViews()
            listOf("С собой", "Здесь").forEach { label ->
                val on = orderType == label
                val b = TextView(this).apply {
                    text = label
                    textSize = 11f
                    setOnest(true)
                    gravity = Gravity.CENTER
                    setTextColor(if (on) INK else UiKit.MUTED)
                    background = if (on) rounded(WHITE, 9, null) else null
                    isClickable = true
                    setOnClickListener {
                        orderType = label
                        paintOrderType(row)
                        subTv.text = cartSubText()
                    }
                }
                row.addView(b, LinearLayout.LayoutParams(0, dp(40), 1f))
            }
        }

        fun fill() {
            body.removeAllViews()
            body.post { Fonts.apply(body) }
            val lines = Cart.all()
            val pricing = currentAppliedPricing()
            val n = cartLineCount(lines)
            countBadge.text = n.toString()
            countBadge.visibility = if (n > 0) View.VISIBLE else View.GONE
            subTv.text = cartSubText()
            clearBtn.visibility = if (lines.isEmpty()) View.GONE else View.VISIBLE
            foot.visibility = if (lines.isEmpty()) View.GONE else View.VISIBLE
            footTotal.text = rub(cartTotalRub())
            goPay.setOnClickListener {
                close()
                val card = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
                showUpsellThenReceipt(card)
            }
            clearBtn.setOnClickListener {
                confirm(
                    "Очистить заказ?",
                    "Позиции сбросятся. Карта гостя останется привязанной.",
                    "Очистить",
                ) {
                    Cart.clear()
                    onCartChanged()
                    fill()
                }
            }

            // order-type
            val typeWrap = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(3), dp(3), dp(3), dp(3))
                background = rounded(UiKit.SURFACE_2, 12, LINE)
            }
            paintOrderType(typeWrap)
            body.addView(typeWrap, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                topMargin = dp(2); bottomMargin = dp(6)
            })

            if (lines.isEmpty()) {
                body.addView(TextView(this).apply {
                    text = "Чек пуст"
                    textSize = 14f
                    setOnest(true)
                    setTextColor(INK)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(24), 0, dp(4))
                })
                body.addView(TextView(this).apply {
                    text = "Добавьте позиции из меню"
                    textSize = 12f
                    setTextColor(UiKit.MUTED)
                    gravity = Gravity.CENTER
                    setPadding(0, 0, 0, dp(24))
                })
                return
            }

            val renderedCombos = HashSet<String>()
            lines.forEachIndexed { lineIndex, line ->
                val gid = line.comboGroupId
                if (gid != null) {
                    if (renderedCombos.add(gid)) body.addView(buildComboCartCard(gid))
                    return@forEachIndexed
                }
                val key = line.cartKey.ifBlank { line.productUuid }
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, dp(12), 0, dp(12))
                }
                // .cart-thumb 46×46, радиус 12, градиент; картинка вписана
                val thumb = FrameLayout(this).apply {
                    background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFFF3EEE5.toInt(), 0xFFECE3D6.toInt()))
                        .apply { cornerRadius = dp(12).toFloat() }
                    clipToOutline = true
                }
                val tv = ThumbView(this).apply { setCorner(0); setContain(48, 39) }
                tv.bind(line.name, products.firstOrNull { it.uuid == line.productUuid }?.imageUrl, 120)
                thumb.addView(tv, FrameLayout.LayoutParams(MATCH, MATCH))
                row.addView(thumb, LinearLayout.LayoutParams(dp(46), dp(46)))

                val info = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(10), 0, dp(4), 0)
                }
                info.addView(TextView(this).apply {
                    text = line.name
                    textSize = 12.5f
                    setOnest(true)
                    setTextColor(INK)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                preorderBadge(line)?.let { badge ->
                    info.addView(TextView(this).apply {
                        text = badge
                        textSize = 9.5f
                        weight(Fonts.SEMIBOLD)
                        setTextColor(BRAND)
                        background = rounded(0xFFF2F8F1.toInt(), 6, UiKit.LINE)
                        setPadding(dp(6), dp(1), dp(6), dp(1))
                    }, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(3) })
                }
                if (!line.recipe.isNullOrBlank()) {
                    info.addView(TextView(this).apply {
                        text = line.recipe
                        textSize = 10.5f
                        setTextColor(UiKit.MUTED)
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(0, dp(3), 0, 0)
                    })
                }
                val lineRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(7), 0, 0)
                }
                val linePrice = pricing?.lines?.getOrNull(lineIndex)
                val lineDiscount = linePrice?.discountKopecks ?: 0L
                lineRow.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    if (lineDiscount > 0L && linePrice != null) {
                        addView(TextView(this@MainActivity).apply {
                            text = rubKopecks(linePrice.payableTotalKopecks)
                            textSize = 12.5f
                            setOnest(true)
                            setTextColor(INK)
                        })
                        addView(TextView(this@MainActivity).apply {
                            text = rubKopecks(linePrice.originalTotalKopecks)
                            textSize = 10f
                            setOnest(true)
                            setTextColor(UiKit.MUTED)
                            paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                            setPadding(dp(6), 0, 0, 0)
                        })
                        addView(TextView(this@MainActivity).apply {
                            text = "−${rubKopecks(lineDiscount)}"
                            textSize = 10f
                            weight(Fonts.SEMIBOLD)
                            setOnest(true)
                            setTextColor(BRAND)
                            setPadding(dp(6), 0, 0, 0)
                        })
                    } else {
                        addView(TextView(this@MainActivity).apply {
                            text = rub(line.lineTotal())
                            textSize = 12.5f
                            setOnest(true)
                            setTextColor(INK)
                        })
                    }
                }, LinearLayout.LayoutParams(0, WRAP, 1f))
                val stepper = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = rounded(WHITE, 10, LINE)
                }
                fun step(label: String, desc: String, act: () -> Unit) = TextView(this).apply {
                    text = label
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(UiKit.INK_2)
                    contentDescription = "$desc: ${line.name}"
                    isClickable = true
                    setOnClickListener { act(); onCartChanged(); fill() }
                }
                stepper.addView(step("−", "Уменьшить") {
                    Cart.setQty(key, line.quantity.subtract(BigDecimal.ONE))
                }, LinearLayout.LayoutParams(dp(44), dp(44)))
                stepper.addView(TextView(this).apply {
                    text = line.quantity.stripTrailingZeros().toPlainString()
                    textSize = 12f
                    setOnest(true)
                    gravity = Gravity.CENTER
                    setTextColor(INK)
                    minWidth = dp(28)
                }, LinearLayout.LayoutParams(WRAP, dp(44)))
                stepper.addView(step("+", "Увеличить") {
                    Cart.add(line.copy(quantity = BigDecimal.ONE))
                }, LinearLayout.LayoutParams(dp(44), dp(44)))
                lineRow.addView(stepper, LinearLayout.LayoutParams(WRAP, dp(44)))
                info.addView(lineRow, LinearLayout.LayoutParams(MATCH, WRAP))
                row.addView(info, LinearLayout.LayoutParams(0, WRAP, 1f))

                val remove = FrameLayout(this).apply {
                    contentDescription = "Удалить: ${line.name}"
                    isClickable = true
                    addView(icon(this@MainActivity, R.drawable.ic_close, 14f, UiKit.MUTED), FrameLayout.LayoutParams(dp(14), dp(14), Gravity.CENTER))
                    setOnClickListener {
                        Cart.remove(key)
                        onCartChanged()
                        fill()
                    }
                }
                row.addView(remove, LinearLayout.LayoutParams(dp(32), dp(32)).apply { topMargin = dp(1) })
                body.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
                body.addView(View(this).apply { setBackgroundColor(0xFFF1EBE1.toInt()) }, LinearLayout.LayoutParams(MATCH, dp(1)))
            }

            // upsell from backend default — never scheme modifiers (syrup/milk products)
            val modUuids = products.asSequence().flatMap { it.toppings.asSequence() }
                .mapNotNull { it.evotorUuid?.takeIf { u -> u.isNotBlank() } }.toSet()
            val modNames = products.asSequence().flatMap { it.toppings.asSequence().filter { t -> !t.zeroOption } }
                .map { Names.normalize(it.name) }.filter { it.isNotEmpty() }.toSet()
            val upsell = upsellDefault.filter { u ->
                val uuid = u.evotorUuid?.takeIf { it.isNotBlank() }
                    ?: products.firstOrNull { it.name.equals(u.name, true) }?.uuid
                if (uuid == null || Cart.qty(uuid) != 0) return@filter false
                if (uuid in modUuids) return@filter false
                if (Names.normalize(u.name) in modNames) return@filter false
                val prod = products.firstOrNull { it.uuid == uuid }
                if (prod?.hideFromMenu == true) return@filter false
                true
            }.take(6)
            if (upsell.isNotEmpty()) {
                body.addView(TextView(this).apply {
                    text = "ДОБАВИТЬ К ЗАКАЗУ"
                    textSize = 10f
                    setOnest(true)
                    setTextColor(UiKit.MUTED)
                    letterSpacing = 0.12f
                    setPadding(0, dp(14), 0, dp(6))
                })
                val track = HorizontalScrollView(this).apply {
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = View.OVER_SCROLL_NEVER
                }
                val trackRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                upsell.forEach { u ->
                    val uuid = u.evotorUuid?.takeIf { it.isNotBlank() }
                        ?: products.firstOrNull { it.name.equals(u.name, true) }?.uuid
                        ?: return@forEach
                    val chip = TextView(this).apply {
                        text = "${u.name} · ${rub(u.priceRub)}"
                        textSize = 11f
                        setTextColor(INK)
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = rounded(WHITE, 12, LINE)
                        isClickable = true
                        setOnClickListener {
                            Cart.add(CartLine(uuid, u.name, u.priceRub, BigDecimal.ONE, null, false))
                            onCartChanged()
                            fill()
                        }
                    }
                    trackRow.addView(chip, LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(8) })
                }
                track.addView(trackRow)
                body.addView(track, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
            }

            body.addView(buildCartLoyalty(CardSession.get(this)), LinearLayout.LayoutParams(MATCH, WRAP).apply {
                topMargin = dp(14)
            })

            // Явное действие кассира: перед оплатой окно льготы само больше не всплывает.
            val guestCard = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
            if (guestCard != null) {
                body.addView(TextView(this).apply {
                    text = "Изменить льготу"
                    textSize = 10.5f
                    weight(Fonts.SEMIBOLD)
                    setTextColor(BRAND)
                    setPadding(0, dp(8), 0, 0)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { close(); openLoyaltyForEdit(guestCard) }
                }, LinearLayout.LayoutParams(WRAP, WRAP))
            }

            // G04: строки льгот — ровно те суммы, что уйдут в DiscountIntegrationService.
            val benefits = currentBenefits()
            if (benefits.hasAny) {
                val block = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    background = rounded(0xFFF2F8F1.toInt(), 12, UiKit.LINE_STRONG)
                }
                for (line in benefits.lines()) {
                    block.addView(TextView(this).apply {
                        text = line
                        textSize = 11f
                        weight(Fonts.MEDIUM)
                        setTextColor(INK)
                        setPadding(0, dp(1), 0, dp(1))
                    })
                }
                block.addView(TextView(this).apply {
                    text = "К оплате ${rub(benefits.payable)}"
                    textSize = 10.5f
                    setTextColor(UiKit.MUTED)
                    setPadding(0, dp(3), 0, 0)
                })

                body.addView(block, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10) })
            }

            // note from index
            body.addView(TextView(this).apply {
                text = "Позиции уйдут в фискальный чек Эвотора. Оплата — на штатном экране терминала."
                textSize = 10.5f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(10), 0, dp(4))
            })
        }

        fill()
        return root to { fill(); Fonts.apply(body) }
    }

    private fun showCart() {
        if (Ds.mode(this) == Ds.Mode.M10) { cartDockFill?.invoke(); return }
        dismissSheets()
        val dialog = BottomSheetDialog(this)
        val (root, _) = buildCartPanel(false) { dialog.dismiss() }
        Fonts.apply(root)
        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        dialog.setOnDismissListener { onCartChanged(); if (cartDialog === dialog) cartDialog = null }
        cartDialog = dialog
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    // ── Лояльность и передача позиций в Эвотор ──


    /** Есть ли в чеке еда — тогда рекомендации не нужны (index: !hasFood()). */
    private fun hasFoodInCart(): Boolean =
        FoodRules.cartHasFood(Cart.all(), products.filter { it.isFood }.map { it.uuid }.toSet())

    private fun showUpsellThenReceipt(card: CardInfo?) {
        val hasFood = hasFoodInCart()
        if (recShown || hasFood) {
            Log.i(TAG, "hasFood=$hasFood upsellShown=false (recShown=$recShown)")
            openLoyaltyOrSend(card)
            return
        }
        Log.i(TAG, "hasFood=false upsellShown=true")
        val inCart = Cart.all().map { it.productUuid }.toSet()
        val modUuidsRec = products.asSequence().flatMap { it.toppings.asSequence() }
            .mapNotNull { it.evotorUuid?.takeIf { x -> x.isNotBlank() } }.toSet()
        val modNamesRec = products.asSequence().flatMap { it.toppings.asSequence().filter { t -> !t.zeroOption } }
            .map { Names.normalize(it.name) }.filter { it.isNotEmpty() }.toSet()
        val candidates = LinkedHashMap<String, UpsellItem>()
        fun resolveUuid(u: UpsellItem): String? {
            u.evotorUuid?.takeIf { it.isNotBlank() }?.let { return it }
            val pid = u.productId
            if (pid <= 0) return null
            lastEnrich?.byUuid?.forEach { (uuid, e) -> if (e.productId == pid) return uuid }
            products.firstOrNull { it.name.equals(u.name, ignoreCase = true) }?.uuid?.let { return it }
            return null
        }
        products.forEach { p ->
            if (p.uuid in inCart) p.upsell.forEach { u ->
                val id = resolveUuid(u) ?: return@forEach
                if (id in modUuidsRec) return@forEach
                if (Names.normalize(u.name) in modNamesRec) return@forEach
                if (products.firstOrNull { it.uuid == id }?.hideFromMenu == true) return@forEach
                candidates[id] = u.copy(evotorUuid = id)
            }
        }
        upsellDefault.forEach { u ->
            val id = resolveUuid(u) ?: return@forEach
            if (id in modUuidsRec) return@forEach
            if (Names.normalize(u.name) in modNamesRec) return@forEach
            if (products.firstOrNull { it.uuid == id }?.hideFromMenu == true) return@forEach
            if (!candidates.containsKey(id)) candidates[id] = u.copy(evotorUuid = id)
        }
        val list = candidates.entries.take(3)
        if (list.isEmpty()) {
            openLoyaltyOrSend(card)
            return
        }
        recShown = true

        // rec-sheet 1:1 index
        dismissSheets()
        val dialog = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }
        sheetHead(root, "Что-то к напитку?", "Выпечка к кофе · можно пропустить") { dialog.dismiss(); openLoyaltyOrSend(card) }

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(8))
        }
        body.addView(TextView(this).apply {
            text = "Короткая подборка. Добавьте 0, 1 или несколько — или сразу к оплате."
            textSize = 10f
            setLineSpacing(0f, 1.3f)
            setTextColor(UiKit.MUTED)
            setPadding(0, 0, 0, dp(9))
        })

        val payCta = btn("", "primary") { dialog.dismiss(); openLoyaltyOrSend(card) }.apply { textSize = 11.5f }
        fun paintPay() { payCta.text = "В чек · ${rub(cartTotalRub())}" }
        paintPay()

        val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(listBox)
        fun paintList() {
            listBox.removeAllViews()
            list.forEachIndexed { idx, (uuid, u) ->
                val prod = products.firstOrNull { it.uuid == uuid }
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(10), 0, dp(10))
                }
                val thumb = FrameLayout(this).apply {
                    background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFFF3EEE5.toInt(), 0xFFECE3D6.toInt())).apply { cornerRadius = dp(12).toFloat() }
                    clipToOutline = true
                    addView(ThumbView(this@MainActivity).apply { setCorner(0); setContain(56, 46); bind(u.name, u.imageUrl ?: prod?.imageUrl, 160) },
                        FrameLayout.LayoutParams(MATCH, MATCH))
                }
                row.addView(thumb, LinearLayout.LayoutParams(dp(52), dp(52)).apply { rightMargin = dp(10) })
                val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                info.addView(TextView(this).apply {
                    text = u.name; textSize = 12.5f; weight(Fonts.SEMIBOLD); letterSpacing = -0.005f; setTextColor(INK)
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                })
                prod?.recipe?.takeIf { it.isNotBlank() }?.let { meta ->
                    info.addView(TextView(this).apply {
                        text = meta; textSize = 10f; setTextColor(UiKit.MUTED); maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                        setPadding(0, dp(1), 0, 0)
                    })
                }
                info.addView(TextView(this).apply {
                    text = rub(u.priceRub); textSize = 12.5f; weight(Fonts.STRONG); setTextColor(INK); setPadding(0, dp(3), 0, 0)
                })
                row.addView(info, LinearLayout.LayoutParams(0, WRAP, 1f))
                val q = Cart.qty(uuid)
                fun add() { Cart.add(CartLine(uuid, u.name, u.priceRub, BigDecimal.ONE, null, false)); onCartChanged(); paintPay(); paintList() }
                if (q == 0) {
                    row.addView(TextView(this).apply {
                        text = "Добавить"; textSize = 10f; weight(Fonts.SEMIBOLD); setTextColor(INK); gravity = Gravity.CENTER
                        setPadding(dp(12), 0, dp(12), 0); background = rounded(WHITE, 9, LINE); isClickable = true
                        setOnClickListener { add() }
                    }, LinearLayout.LayoutParams(WRAP, dp(40)))
                } else {
                    val st = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = rounded(WHITE, 9, LINE) }
                    fun stepBtn(label: String, act: () -> Unit) = TextView(this).apply {
                        text = label; textSize = 15f; gravity = Gravity.CENTER; setTextColor(UiKit.INK_2); isClickable = true
                        setOnClickListener { act() }
                    }
                    st.addView(stepBtn("−") { Cart.decProduct(uuid); onCartChanged(); paintPay(); paintList() }, LinearLayout.LayoutParams(dp(36), dp(40)))
                    st.addView(TextView(this).apply { text = q.toString(); textSize = 11f; weight(Fonts.STRONG); gravity = Gravity.CENTER; setTextColor(INK); minWidth = dp(18) }, LinearLayout.LayoutParams(WRAP, dp(40)))
                    st.addView(stepBtn("+") { add() }, LinearLayout.LayoutParams(dp(36), dp(40)))
                    row.addView(st, LinearLayout.LayoutParams(WRAP, dp(40)))
                }
                listBox.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
                if (idx < list.size - 1) listBox.addView(View(this).apply { setBackgroundColor(0xFFF1EBE1.toInt()) }, LinearLayout.LayoutParams(MATCH, dp(1)))
            }
            Fonts.apply(listBox)
        }
        paintList()
        root.addView(NestedScrollView(this).apply { addView(body) }, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val foot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(11))
            background = topBorder(WHITE)
        }
        foot.addView(btn("Пропустить", "ghost") { dialog.dismiss(); openLoyaltyOrSend(card) }, LinearLayout.LayoutParams(WRAP, dp(50)).apply { rightMargin = dp(10) })
        foot.addView(payCta, LinearLayout.LayoutParams(0, dp(50), 1f))
        root.addView(foot, LinearLayout.LayoutParams(MATCH, WRAP))

        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    /** Общая «шапка» листа: ручка 34×4, заголовок + подпись, ✕. */
    /**
     * Контент листа кладём в собственный скролл с весом 1: длинный список ваучеров
     * и блоки льгот не выдавливают кнопку действия за пределы экрана.
     */
    private fun sheetScroll(host: LinearLayout, content: View): NestedScrollView =
        NestedScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(content, ViewGroup.LayoutParams(MATCH, WRAP))
            host.addView(this, LinearLayout.LayoutParams(MATCH, 0, 1f))
        }

    private fun sheetHead(root: LinearLayout, title: String, sub: String, onClose: () -> Unit): TextView {
        root.addView(View(this).apply {
            background = rounded(UiKit.LINE_STRONG, 2, null)
        }, LinearLayout.LayoutParams(dp(34), dp(4)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(7)
        })
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(8))
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(this).apply {
            text = title
            textSize = 16f
            letterSpacing = -0.02f
            weight(Fonts.STRONG)
            setTextColor(INK)
        })
        val subTv = TextView(this).apply {
            text = sub
            textSize = 10f
            weight(Fonts.MEDIUM)
            setTextColor(UiKit.MUTED)
            setPadding(0, dp(2), 0, 0)
        }
        col.addView(subTv)
        head.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
        head.addView(closeButton("Закрыть", onClose), LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(head)
        return subTv
    }

    /** `.btn`: высота 50, радиус 14, 12.5/600. kind: primary | ink | ghost. */
    private fun btn(label: String, kind: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 12.5f
        weight(Fonts.SEMIBOLD)
        gravity = Gravity.CENTER
        setPadding(dp(18), 0, dp(18), 0)
        when (kind) {
            "primary" -> { setTextColor(WHITE); background = rounded(BRAND, 14, null) }
            "ink" -> { setTextColor(WHITE); background = rounded(INK, 14, null) }
            else -> { setTextColor(INK); background = rounded(WHITE, 14, LINE) }
        }
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    /** Плитка выбора `.opt`: обводка ink у выбранной, галочка 14. */
    private fun choiceCell(title: String, sub: String?, on: Boolean, onClick: () -> Unit): View {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            minimumHeight = dp(48)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val base = rounded(WHITE, 11, if (on) INK else LINE)
        cell.background = if (!on) base else android.graphics.drawable.LayerDrawable(arrayOf(base, GradientDrawable().apply {
            setColor(0); cornerRadius = dp(10).toFloat(); setStroke(dp(1), INK)
        })).apply { setLayerInset(1, dp(1), dp(1), dp(1), dp(1)) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(this).apply {
            text = title; textSize = 10.5f; weight(Fonts.MEDIUM)
            setTextColor(if (on) INK else UiKit.INK_2)
        })
        if (sub != null) col.addView(TextView(this).apply {
            text = sub; textSize = 10f; setTextColor(UiKit.MUTED)
        })
        cell.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
        if (on) cell.addView(FrameLayout(this).apply {
            background = rounded(INK, 7, null)
            addView(icon(this@MainActivity, R.drawable.ic_check, 9f, WHITE), FrameLayout.LayoutParams(dp(9), dp(9), Gravity.CENTER))
        }, LinearLayout.LayoutParams(dp(14), dp(14)).apply { leftMargin = dp(6) })
        return cell
    }

    /** Подзаголовок окна клиента: маска карты и прогресс. */
    private fun clientScreenSubtitle(card: CardInfo): String {
        val mask = card.cardCode.ifBlank { "QR" }
        val progress = CardProgress.of(card)
        val cups = if (progress.goal > 0) "${progress.cups} из ${progress.goal}" else null
        return listOfNotNull("карта $mask", cups, "${card.cashbackKopecks / 100} ₽ кэшбэк").joinToString(" · ")
    }

    /** Строка состояния клиента внутри окна. */
    private fun clientCardRow(card: CardInfo, progress: CardProgress): View {
        val reserved = DiscountCalc.reserved(card, nowSec())
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(UiKit.SURFACE_2, 12, UiKit.LINE_STRONG)
            addView(TextView(this@MainActivity).apply {
                text = progressText(progress)
                textSize = 12f
                weight(Fonts.SEMIBOLD)
                setTextColor(INK)
            })
            addView(TextView(this@MainActivity).apply {
                text = when {
                    !reserved -> "Льготы недоступны: нет активного резерва. Повторите поиск клиента или отсканируйте QR."
                    card.freeAvailable > 0 -> "Доступен бесплатный напиток (6-й)"
                    else -> "Бесплатный напиток ещё не накоплен"
                }
                textSize = 10.5f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(3), 0, 0)
            })
        }
    }

    private fun progressText(progress: CardProgress): String =
        if (progress.goal > 0) "Чашки: ${progress.cups} из ${progress.goal}" else "Чашки: ${progress.cups}"

    /**
     * Единая точка после идентификации клиента (QR, телефон, 4 цифры):
     * 1) если есть активные сертификаты — сначала окно «Применить сертификат?»;
     * 2) при отказе/отсутствии сертификата — бонусы/подарок по текущим правилам.
     */
    private fun openAfterIdentify(card: CardInfo, autoClient: Boolean, preferBonus: Boolean = false) {
        val offers = ClientOffers.of(card, nowSec())
        DeviceLog.info(
            "benefit_offers",
            JSONObject()
                .put("kind", card.kind ?: "code")
                .put("canRedeem", card.canRedeem)
                .put("reserved", DiscountCalc.reserved(card, nowSec()))
                .put("vouchers", offers.vouchers.size)
                .put("cashback", offers.cashback)
                .put("gift", offers.gift),
        )
        if (!offers.any) {
            if (autoClient) openClientScreen(card)
            return
        }
        if (!benefitGuard.ask(card.code, hasOffer = true)) return
        if (preferBonus && offers.vouchers.isEmpty() && offers.cashback) {
            openCashbackChoice(card)
        } else {
            openBenefitsChooser(card, offers)
        }
    }

    /**
     * Единое окно выбора льготы: сертификат, баллы, подарок или без льготы.
     * Выбор взаимоисключающий; после нажатия на вариант цена сразу пересчитывается.
     */
    private fun openBenefitsChooser(card: CardInfo, initialOffers: ClientOffers? = null) {
        val offers = initialOffers ?: ClientOffers.of(card, nowSec())
        dismissSheets()
        val dialog = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }
        sheetHead(root, "Льгота на чек", clientScreenSubtitle(card)) { dialog.dismiss() }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(14))
        }
        sheetScroll(root, box)

        val progress = CardProgress.of(card)
        box.addView(clientCardRow(card, progress), LinearLayout.LayoutParams(MATCH, WRAP))
        val persisted = currentChoice()
        val eligible = Cart.giftEligibleLines().map { it.priceRub }
        val cheapest = DiscountCalc.cheapestEligible(eligible) ?: BigDecimal.ZERO
        val cheapestName = Cart.giftEligibleLines().minByOrNull { it.priceRub }?.name
        val cells = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun add(row: View) {
            cells.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                if (cells.childCount > 0) topMargin = dp(6)
            })
        }
        val noneSelected = !persisted.free && !persisted.cashback && persisted.voucherId == null
        add(
            choiceCell("Без льготы", "Обычная продажа", noneSelected) {
                dialog.dismiss()
                saveChoice(false, false, 0L, null)
                notice = null
                safeRender()
            },
        )
        if (offers.gift) {
            add(
                choiceCell(
                    "Бесплатный напиток",
                    if (cheapest.signum() > 0) "«${cheapestName ?: ""}» −${rub(cheapest)}" else "6-й напиток в подарок",
                    persisted.free,
                ) {
                    dialog.dismiss()
                    saveChoice(true, false, 0L, null)
                    notice = null
                    safeRender()
                },
            )
        }
        offers.vouchers.forEach { v ->
            val sub = buildString {
                append("−").append(VoucherCalc.amountLabel(v))
                if (v.redemptionMode == "multi") append(" · многоразовый")
                VoucherCalc.expiryLabel(v.expiresDay)?.let { append(" · до ").append(it) }
            }
            add(
                choiceCell("Сертификат «${v.title}»", sub, persisted.voucherId == v.id) {
                    dialog.dismiss()
                    applyVoucherChoice(card, v)
                },
            )
        }
        if (offers.cashback) {
            add(
                choiceCell(
                    "Списать баллы",
                    "до ${(if (card.balanceKopecks > 0) card.balanceKopecks else card.cashbackKopecks) / 100} ₽ · сумму можно изменить",
                    persisted.cashback,
                ) {
                    dialog.dismiss()
                    openCashbackChoice(card)
                },
            )
        }
        box.addView(cells)
        box.addView(
            noteRow("Можно выбрать одну льготу: сертификат или баллы. Они не суммируются."),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) },
        )
        if (!offers.any && persisted.voucherId == null && !persisted.cashback && !persisted.free) {
            box.addView(
                noteRow("Сейчас у карты нет доступных льгот. Прогресс и кэшбэк сохраняются."),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) },
            )
        }
        val foot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(11))
            background = topBorder(WHITE)
        }
        foot.addView(btn("К заказу", "primary") { dialog.dismiss() },
            LinearLayout.LayoutParams(MATCH, dp(50)))
        root.addView(foot, LinearLayout.LayoutParams(MATCH, WRAP))

        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        var closedOnce = false
        dialog.setOnDismissListener {
            if (closedOnce) return@setOnDismissListener
            closedOnce = true
            catalogSheetOpen = false
            scheduleRepeatInterrupt()
        }
        catalogSheetOpen = true
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    /** Применить выбранный сертификат; если резерв истёк — сначала продлить его. */
    private fun applyVoucherChoice(card: CardInfo, voucher: ResolveVoucher) {
        DeviceLog.info(
            "voucher_choice_enter",
            JSONObject()
                .put("id", voucher.id)
                .put("reservation", card.reservationId ?: "")
                .put("exp", card.reservationExpiresAt)
                .put("canRedeem", card.canRedeem)
                .put("vouchers", card.vouchers.size)
                .put("reserved", DiscountCalc.reserved(card, nowSec())),
        )
        fun applyTo(freshCard: CardInfo?) {
            val fresh = freshCard?.let { ClientOffers.of(it, nowSec()).vouchers.firstOrNull { v -> v.id == voucher.id } }
            DeviceLog.info("voucher_choice_apply", JSONObject().put("id", voucher.id).put("fresh", fresh != null))
            if (fresh == null) {
                if (currentChoice().voucherId == voucher.id) saveChoice(false, false, 0L, null)
                notice = "Сертификат больше недоступен — повторите поиск клиента"
                noticeKind = Kind.WARN
            } else {
                saveChoice(false, false, 0L, fresh.id)
                notice = "Сертификат «${fresh.title}» применён"
                noticeKind = Kind.INFO
            }
            safeRender()
        }
        if (DiscountCalc.reserved(card, nowSec()) && card.reservationId != null) {
            DeviceLog.info("voucher_choice_path", JSONObject().put("id", voucher.id).put("reserved", true))
            applyTo(card)
            return
        }
        DeviceLog.info("voucher_choice_path", JSONObject().put("id", voucher.id).put("reserved", false))
        notice = "Обновляем резерв…"
        noticeKind = Kind.INFO
        safeRender()
        ensureReservation(card) { fresh, ok ->
            if (ok && fresh != null) {
                applyTo(fresh)
            } else {
                notice = if (CardSession.isPhoneCard(card) && PhoneRenewal.credential(card) == null) {
                    "Не удалось продлить карту — повторите поиск клиента"
                } else {
                    "Резерв истёк — повторите поиск клиента"
                }
                noticeKind = Kind.WARN
                safeRender()
            }
        }
    }

    /** Повторная идентификация тем же способом: телефонная идентичность из сессии или QR-токен. */
    private fun fetchFreshCard(card: CardInfo): CardInfo? {
        PhoneRenewal.credential(card)?.let { id ->
            val picked = CustomersApi.selectSuffix(id.suffix, id.userId)
            val selected = picked.selected ?: return null
            val p = selected.profile
            val l = selected.loyalty
            val cardCode = p.cardCode?.trim().orEmpty()
            if (cardCode.isEmpty()) return null
            return l.copy(
                code = cardCode,
                cardCode = cardCode,
                cashbackKopecks = p.balanceKopecks,
                balanceKopecks = p.balanceKopecks,
                effectiveEarnPercent = p.effectiveEarnPercent,
                phoneMasked = p.phoneMasked ?: card.phoneMasked,
                identifiedBy = "PHONE",
                kind = l.kind ?: "code",
                phoneUserId = id.userId,
                phoneSuffix = id.suffix,
            )
        }
        if (CardSession.isPhoneCard(card)) {
            // Старая сессия PHONE без идентичности: продлить нельзя, но и молчать нельзя.
            if (lastMissingPhoneIdentity != card.code) {
                lastMissingPhoneIdentity = card.code
                DeviceLog.warn(
                    "phone_identity_missing",
                    JSONObject().put("masked", DeviceLog.maskCard(card.cardCode)),
                )
            }
            return null
        }
        if (CardSession.effectiveKind(card) == "token" && card.code.isNotBlank()) {
            val r = LoyaltyApi.resolve(card.code)
            return if (r.code.isNotEmpty()) r else null
        }
        return null
    }

    private fun ensureReservation(card: CardInfo, onReady: (CardInfo?, Boolean) -> Unit) {
        if (reservationRefreshing) {
            pendingReserveCbs.add(onReady)
            return
        }
        reservationRefreshing = true
        val epoch = cardEpoch
        thread(name = "reserve-refresh") {
            val fresh = try {
                fetchFreshCard(card)
            } catch (t: Throwable) {
                DeviceLog.warn("reserve_refresh_failed", JSONObject().put("error", t.javaClass.simpleName))
                null
            }
            runOnUiThread {
                reservationRefreshing = false
                val queued = pendingReserveCbs.drain()
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (epoch != cardEpoch) return@runOnUiThread
                if (fresh != null) CardSession.set(this, fresh)
                onReady(fresh, fresh != null)
                queued.forEach { it(fresh, fresh != null) }
            }
        }
    }

    /** Выбор суммы баллов: для QR/телефона с истёкшим резервом сначала продлеваем карту. */
    private fun openCashbackChoice(card: CardInfo) {
        Log.i(TAG, "cashback_choice balance=${card.cashbackKopecks} cartEmpty=${Cart.isEmpty()}")
        if (Cart.isEmpty()) {
            pendingCashbackSheet = true
            notice = "Добавьте позиции — откроем выбор суммы баллов."
            noticeKind = Kind.INFO
            safeRender()
            return
        }
        val needsReserve = !CardSession.isPhoneCard(card)
        if (needsReserve && !(DiscountCalc.reserved(card, nowSec()) && card.reservationId != null)) {
            notice = "Обновляем резерв…"
            noticeKind = Kind.INFO
            safeRender()
            ensureReservation(card) { fresh, ok ->
                if (ok && fresh != null) {
                    openBonusSpendSheet(fresh)
                } else {
                    notice = "Резерв истёк — повторите поиск клиента"
                    noticeKind = Kind.WARN
                    safeRender()
                }
            }
            return
        }
        openBonusSpendSheet(card)
    }

    /** Если выбран сертификат, а резерв истёк по время сборки заказа — продлить автоматически. */
    private fun maybeRenewVoucherReservation() {
        val card = CardSession.get(this)?.takeIf { it.code.isNotEmpty() } ?: return
        val choice = currentChoice()
        if (choice.voucherId == null) return
        if (DiscountCalc.reserved(card, nowSec()) && card.reservationId != null) return
        if (reservationRefreshing) return
        notice = "Резерв истёк — обновляем карту…"
        noticeKind = Kind.INFO
        ensureReservation(card) { fresh, ok ->
            val offered = fresh != null && ClientOffers.of(fresh, nowSec()).vouchers.any { it.id == choice.voucherId }
            DeviceLog.info(
                "voucher_renew",
                JSONObject().put("voucherId", choice.voucherId).put("ok", ok).put("offered", offered),
            )
            when (VoucherRenewalPolicy.decide(ok, offered)) {
                VoucherRenewalPolicy.Decision.DROP -> {
                    saveChoice(false, false, 0L, null)
                    notice = "Сертификат больше недоступен — выберите льготу заново"
                    noticeKind = Kind.WARN
                }
                VoucherRenewalPolicy.Decision.KEEP -> if (!ok) {
                    // Сбой сети/сервера не стирает выбор: чек не уходит, кассир повторит попытку.
                    notice = if (CardSession.isPhoneCard(card) && PhoneRenewal.credential(card) == null) {
                        "Не удалось продлить карту — повторите поиск клиента"
                    } else {
                        "Нет связи — резерв не продлён. Повторите попытку"
                    }
                    noticeKind = Kind.WARN
                } else {
                    notice = "Резерв продлён"
                    noticeKind = Kind.INFO
                }
            }
            safeRender()
        }
    }

    /**
     * Окно клиента: карта, прогресс, подарок, ваучеры, кэшбэк — всё в одном месте.
     * Показывается один раз на привязку и только когда backend реально дал резерв со льготой.
     * Ручной числовой код сюда не попадает — по нему списания нет.
     */
    private fun openClientScreen(card: CardInfo, force: Boolean = false, onDone: (() -> Unit)? = null) {
        val now = nowSec()
        val offers = ClientOffers.of(card, now)
        // force — явное действие кассира (тап по карте в шапке или «Изменить льготу» в корзине).
        // Автопоказ — только когда реально есть что предложить, а не после каждой карты.
        if (!force && !benefitGuard.ask(card.code, hasOffer = offers.any)) return

        val eligible = Cart.giftEligibleLines().map { it.priceRub }
        val voucherList = offers.vouchers
        val giftPossible = offers.gift
        val cbPossible = offers.cashback
        val cheapest = DiscountCalc.cheapestEligible(eligible) ?: BigDecimal.ZERO
        val cheapestName = Cart.giftEligibleLines().minByOrNull { it.priceRub }?.name

        dismissSheets()
        val dialog = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }
        sheetHead(root, "Клиент", clientScreenSubtitle(card)) { dialog.dismiss() }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(14))
        }
        sheetScroll(root, box)

        // Шапка клиента: маска карты, прогресс чашек и остаток кэшбэка.
        val progress = CardProgress.of(card)
        box.addView(clientCardRow(card, progress), LinearLayout.LayoutParams(MATCH, WRAP))

        val persisted = currentChoice()
        var selectedVoucher: ResolveVoucher? = persisted.voucherId?.let { id -> card.vouchers.firstOrNull { it.id == id } }
        var useGift = persisted.free && giftPossible
        var useCashback = persisted.cashback && cbPossible
        val cells = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun paint() {
            cells.removeAllViews()
            fun add(row: View) {
                cells.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { if (cells.childCount > 0) topMargin = dp(6) })
            }
            fun selectedNone() = !useGift && !useCashback && selectedVoucher == null
            add(
                choiceCell("Без льготы", "Обычная продажа", selectedNone()) {
                    useGift = false; useCashback = false; selectedVoucher = null; paint()
                },
            )
            if (giftPossible) {
                add(
                    choiceCell(
                        "Бесплатный напиток",
                        if (cheapest.signum() > 0) "«${cheapestName ?: ""}» −${rub(cheapest)}" else "6-й напиток в подарок",
                        useGift,
                    ) {
                        // Одна льгота на чек: подарок снимает ваучер и кэшбэк.
                        useGift = true; useCashback = false; selectedVoucher = null; paint()
                    },
                )
            }
            for (v in voucherList) {
                add(
                    choiceCell(
                        "Ваучер «${v.title}»",
                        "−${VoucherCalc.amountLabel(v)}" + if (v.redemptionMode == "multi") " · многоразовый" else "",
                        selectedVoucher?.id == v.id,
                    ) {
                        selectedVoucher = v; useGift = false; useCashback = false; paint()
                    },
                )
            }
            if (cbPossible) {
                add(
                    choiceCell(
                        "Оплатить бонусами",
                        "до ${(if (card.balanceKopecks > 0) card.balanceKopecks else card.cashbackKopecks) / 100} ₽ · сумму можно изменить",
                        useCashback,
                    ) {
                        // Сумму выбирает отдельный лист: до 100% корзины, с полом 1 ₽ в чеке.
                        dialog.dismiss()
                        openBonusSpendSheet(card)
                    },
                )
            }
            Fonts.apply(cells)
        }
        paint()
        box.addView(cells)
        if (!offers.any) {
            box.addView(
                noteRow(
                    if (CardSession.effectiveKind(card) != "token" && !CardSession.isPhoneCard(card))
                        "Списание подарка и купона — только по QR или телефону."
                    else "Сейчас у карты нет доступных льгот. Прогресс и кэшбэк сохраняются.",
                ),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) },
            )
        } else {
            box.addView(
                noteRow("Подарок применится к напитку в чеке. Скидку считает касса, деньги принимает Эвотор."),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) },
            )
        }

        val foot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(11))
            background = topBorder(WHITE)
        }
        foot.addView(btn("К заказу", "primary") {
            dialog.dismiss()
            // Модель сама снимает конфликты: ваучер вытесняет подарок и кэшбэк.
            saveChoice(useGift, useCashback, if (useCashback) card.cashbackKopecks else 0L, selectedVoucher?.id)
            notice = null
            // saveChoice сам обновляет бейджи и суммы; полная перерисовка сбросила бы скролл каталога.
            onDone?.invoke()
        }, LinearLayout.LayoutParams(MATCH, dp(50)))
        root.addView(foot, LinearLayout.LayoutParams(MATCH, WRAP))

        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        var closedOnce = false
        dialog.setOnDismissListener {
            if (closedOnce) return@setOnDismissListener
            closedOnce = true
            catalogSheetOpen = false
            scheduleRepeatInterrupt()
        }
        catalogSheetOpen = true
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    /** Кнопка «Заказы» в шапке: список активных предзаказов гостя. */
    private var ordersChipView: TextView? = null
    private var activeOrders: List<ru.sixthcup.evotor.net.OrderApi.ActiveRow> = emptyList()
    /** Опрос очереди предзаказов: только пока экран на переднем плане. */
    private val ordersPoll = object : Runnable {
        override fun run() {
            refreshActiveOrders(silent = true)
            handler.postDelayed(this, ORDERS_POLL_MS)
        }
    }

    private fun startOrdersPoll() {
        handler.removeCallbacks(ordersPoll)
        handler.post(ordersPoll)
    }

    private fun stopOrdersPoll() {
        handler.removeCallbacks(ordersPoll)
    }

    private fun refreshActiveOrders(silent: Boolean) {
        thread(name = "orders-active") {
            val r = OrderApi.active()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                when (r) {
                    is OrderApi.Result.Ok -> {
                        activeOrders = r.value
                        paintOrdersChip()
                    }
                    is OrderApi.Result.Err -> {
                        if (!silent) {
                            notice = PreorderQueue.errorText(r.error)
                            noticeKind = Kind.WARN
                            safeRender()
                        }
                    }
                }
            }
        }
    }

    /** Баннер очереди: пока заказов нет — обычная кнопка «Заказы». */
    private fun paintOrdersChip() {
        val chip = ordersChipView ?: return
        val banner = PreorderQueue.bannerText(activeOrders)
        chip.text = if (banner != null) "● $banner" else "Заказы"
        chip.setTextColor(if (banner != null) UiKit.BRAND else INK)
    }

    private fun ordersChip(): View = TextView(this).apply {
        ordersChipView = this
        text = if (PreorderQueue.bannerText(activeOrders) != null) "● ${PreorderQueue.bannerText(activeOrders)}" else "Заказы"
        textSize = 10.5f
        weight(Fonts.SEMIBOLD)
        setTextColor(INK)
        gravity = Gravity.CENTER
        setPadding(dp(12), 0, dp(12), 0)
        background = rounded(WHITE, 10, LINE)
        isClickable = true
        isFocusable = true
        contentDescription = "Активные заказы гостя"
        setOnClickListener {
            try {
                startActivity(Intent(this@MainActivity, ru.sixthcup.evotor.ui.orders.OrdersListActivity::class.java))
            } catch (t: Throwable) {
                Log.e(TAG, "orders_open_failed", t)
                notice = "Не удалось открыть заказы"
                noticeKind = Kind.ERROR
                safeRender()
            }
        }
    }

    /**
     * Перед передачей в чек. Экрана оплаты в APK нет: способ оплаты, сумма, сдача и чек — это Эвотор POS.
     * Здесь решается только льгота по карте гостя (подарок / списание кэшбэка) — и только из резерва.
     */
    /** Списание бонусов до 100% корзины: кассир может уменьшить сумму ползунком. */
    private fun openBonusSpendSheet(card: CardInfo) {
        val balance = if (card.balanceKopecks > 0) card.balanceKopecks else card.cashbackKopecks
        val cartKopecks = DiscountCalc.kopecks(Cart.gross())
        val max = BonusSpend.maxSpendKopecks(balance, cartKopecks)
        val canSpend = CardSession.cashbackRedeemable(
            card, DiscountCalc.reserved(card, System.currentTimeMillis() / 1000),
        )
        val dialog = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(WHITE)
        }
        sheetHead(root, "Списать бонусы", card.phoneMasked ?: card.cardCode.ifBlank { "карта гостя" }) { dialog.dismiss() }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(16))
        }
        sheetScroll(root, box)

        fun money(kopecks: Long): String =
            rub(BigDecimal(kopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN))

        if (!canSpend || max <= 0L) {
            box.addView(noteRow(
                when {
                    !canSpend -> "Сервер не разрешил списание бонусов по этой карте."
                    balance <= 0L -> "На карте нет бонусов."
                    else -> "Корзина пуста — сначала добавьте напиток."
                },
            ), LinearLayout.LayoutParams(MATCH, WRAP))
            box.addView(btn("Понятно", "ghost") { dialog.dismiss() },
                LinearLayout.LayoutParams(MATCH, dp(48)).apply { topMargin = dp(12) })
            Fonts.apply(root)
            dialog.setContentView(root)
            styleSheet(dialog)
            dialog.show()
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.skipCollapsed = true
            return
        }

        val maxUi = minOf(max, Int.MAX_VALUE.toLong()).toInt()
        var spendKopecks = maxUi.toLong()
        val amount = TextView(this).apply {
            textSize = 24f
            weight(Fonts.STRONG)
            setTextColor(INK)
        }
        fun paintAmount() {
            amount.text = money(spendKopecks)
        }
        paintAmount()
        val seek = android.widget.SeekBar(this).apply {
            this.max = maxUi.coerceAtLeast(1)
            progress = maxUi
        }

        box.addView(TextView(this).apply {
            text = "Доступно: ${money(balance)} · в корзине: ${money(cartKopecks)}"
            textSize = 11f
            setTextColor(UiKit.MUTED)
        })
        box.addView(amount, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10) })
        val coverHint = TextView(this).apply {
            text = if (spendKopecks >= cartKopecks) "Покрывает 100% корзины (в чеке останется 1 ₽)" else "Частичное списание"
            textSize = 10f
            setTextColor(UiKit.MUTED)
        }
        box.addView(coverHint)
        box.addView(seek, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6) })
        val apply = btn("Списать ${money(spendKopecks)}", "primary") {
            val spend = BonusSpend.clamp(spendKopecks, balance, cartKopecks)
            if (spend <= 0L) return@btn
            CheckoutChoice.save(this, free = false, cashback = true, cashbackKopecks = spend, voucherId = null)
            notice = "Бонусы к списанию: ${money(spend)}"
            noticeKind = Kind.INFO
            dialog.dismiss()
            screen = Screen.ORDER
            safeRender()
        }
        seek.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                spendKopecks = BonusSpend.clamp(progress.toLong(), balance, cartKopecks)
                paintAmount()
                apply.text = "Списать ${money(spendKopecks)}"
                coverHint.text = if (spendKopecks >= cartKopecks) {
                    "Покрывает 100% корзины (в чеке останется 1 ₽)"
                } else {
                    "Частичное списание"
                }
            }
            override fun onStartTrackingTouch(bar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(bar: android.widget.SeekBar?) {}
        })
        box.addView(apply, LinearLayout.LayoutParams(MATCH, dp(50)).apply { topMargin = dp(12) })
        box.addView(noteRow("Процент начисления задаёт сервер; бариста меняет только сумму списания."),
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(12) })
        Fonts.apply(root)
        dialog.setContentView(root)
        styleSheet(dialog)
        dialog.show()
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
    }

    private fun openLoyaltyOrSend(card: CardInfo?) {
        if (Cart.isEmpty()) {
            notice = "Корзина пуста — добавьте позиции."
            noticeKind = Kind.WARN
            safeRender()
            return
        }
        val choice = currentChoice()
        val needsReserve = card != null && (
            choice.voucherId != null ||
                (choice.cashback && !CardSession.isPhoneCard(card))
            )
        if (card != null && needsReserve && !(DiscountCalc.reserved(card, nowSec()) && card.reservationId != null)) {
            notice = "Обновляем резерв…"
            noticeKind = Kind.INFO
            safeRender()
            ensureReservation(card) { fresh, ok ->
                if (!ok || fresh == null) {
                    // Выбор не стираем: при повторном «В чек» продление снова запустится.
                    notice = if (CardSession.isPhoneCard(card) && PhoneRenewal.credential(card) == null) {
                        "Не удалось продлить карту — повторите поиск клиента"
                    } else {
                        "Резерв не продлён — нет связи с сервером. Повторите."
                    }
                    noticeKind = Kind.WARN
                    safeRender()
                } else if (choice.voucherId != null &&
                    VoucherRenewalPolicy.decide(
                        true,
                        ClientOffers.of(fresh, nowSec()).vouchers.any { it.id == choice.voucherId },
                    ) == VoucherRenewalPolicy.Decision.DROP
                ) {
                    saveChoice(false, false, 0L, null)
                    notice = "Сертификат больше недоступен — выберите льготу заново"
                    noticeKind = Kind.WARN
                    safeRender()
                } else {
                    sendChosen()
                }
            }
            return
        }
        // Перед оплатой окно клиента НЕ открывается: выбор льготы сделан после привязки карты
        // (или явной кнопкой «Изменить льготу»). Здесь только отправка позиций в чек.
        sendChosen()
    }

    /** Отправка в чек того выбора льготы, который кассир уже сделал. */
    private fun sendChosen() {
        val card = CardSession.get(this)
        val choice = currentChoice()
        val kopecks = if (choice.cashback) {
            choice.cashbackKopecks.takeIf { it > 0 } ?: card?.cashbackKopecks ?: 0L
        } else 0L
        sendReceipt(choice.free, choice.cashback && kopecks > 0, kopecks, choice.voucherId)
    }

    /** Явное действие кассира: открыть окно клиента (подарок / ваучер / кэшбэк). */
    private fun openLoyaltyForEdit(card: CardInfo) {
        openBenefitsChooser(card)
    }


    /** Защита от двойного нажатия «В чек»: второй вызов, пока первый не завершился, игнорируется. */
    private var sendingReceipt = false
    /** A-34: поколение preflight; onDestroy отменяет устаревший фоновый результат. */
    private var preflightGen = 0

    /** Один mark-paid на заказ: onResume и повторный возврат не должны дублировать запрос. */
    private val paidInFlight: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    /**
     * Финальная проверка корзины по последнему каталогу и передача позиций Эвотору.
     * Платная добавка без evotorUuid / удалённый товар / изменившаяся схема — чек не открываем.
     */
    private fun sendReceipt(free: Boolean, spend: Boolean, cashbackKopecks: Long, voucherId: Int? = null) {
        if (sendingReceipt) return
        if (Cart.isEmpty()) {
            notice = "Корзина пуста — добавьте позиции."
            noticeKind = Kind.WARN
            safeRender()
            return
        }
        sendingReceipt = true
        val preflightId = ++preflightGen
        val activity = this
        val cartSnapshot = Cart.all()
        val productsSnapshot = products
        // A-04: ReceiptApi и InventoryApi — блокирующие content-provider вызовы Evotor.
        // Предварительную проверку делаем в фоне; UI-поток только рисует результат.
        thread(name = "receipt-preflight") {
            val openSell = try {
                ReceiptApi.getReceipt(activity, Receipt.Type.SELL)
            } catch (t: Throwable) {
                Log.w(TAG, "open_receipt_check_failed", t)
                null
            }
            val terminalItems = HashMap<String, ProductItem.Product>()
            val missing = ArrayList<MissingProduct>()
            ReceiptPlan.cartUuids(cartSnapshot).forEach { uuid ->
                val item = try {
                    InventoryApi.getProductByUuid(activity, uuid) as? ProductItem.Product
                } catch (t: Throwable) {
                    Log.w(TAG, "terminal_lookup_failed uuid=$uuid", t)
                    null
                }
                if (item == null) {
                    val name = cartSnapshot.firstOrNull { it.productUuid == uuid }?.name.orEmpty()
                    missing.add(MissingProduct(uuid, name))
                } else {
                    terminalItems[uuid] = item
                }
            }
            if (preflightId != preflightGen) return@thread
            runOnUiThread {
                if (preflightId != preflightGen || isFinishing || isDestroyed) {
                    sendingReceipt = false
                    return@runOnUiThread
                }
                val openPositions = openSell?.getPositions()?.size ?: 0
                if (openSell != null && openPositions > 0) {
                    Log.w(TAG, "receipt_precheck blocked reason=open_receipt_filled positions=$openPositions")
                    sendingReceipt = false
                    notice = "В Эвоторе уже открыт чек с позициями. Закройте его и повторите."
                    noticeKind = Kind.WARN
                    safeRender()
                    return@runOnUiThread
                }
                if (openSell != null) {
                    Log.i(TAG, "receipt_precheck empty_draft=true positions=0")
                }
                val issues = ReceiptValidator.validate(cartSnapshot, productsSnapshot) { line ->
                    productsSnapshot.firstOrNull { it.uuid == line.productUuid }?.let { choiceSchemeFor(it) } != null
                }
                if (issues.isNotEmpty()) {
                    sendingReceipt = false
                    showReceiptIssues(issues)
                    return@runOnUiThread
                }
                if (missing.isNotEmpty()) {
                    Log.e(TAG, "receipt_blocked_missing products=${missing.map { it.productUuid }}")
                    sendingReceipt = false
                    notice = ReceiptPlan.missingMessage(missing)
                    noticeKind = Kind.ERROR
                    loadProducts(userInitiated = true)
                    safeRender()
                    return@runOnUiThread
                }
                // Выгода комбо должна быть уже записана: её применяет DiscountIntegrationService.
                CheckoutChoice.saveCombo(this, comboDiscountRub())
                // Корзину фиксируем: пока ждём номер очереди, кассир мог её изменить.
                val cartFingerprint = cartStateFingerprint()
                thread(name = "send-receipt") {
                    requestQueueNumberBlocking()
                    runOnUiThread {
                        if (isFinishing || isDestroyed) {
                            sendingReceipt = false
                            return@runOnUiThread
                        }
                        if (cartStateFingerprint() != cartFingerprint) {
                            sendingReceipt = false
                            QueueNumberStore.clear(this)
                            SalePrintStore.clear(this)
                            ChoicePrintStore.clear(this)
                            notice = "Корзина изменилась — нажмите «В чек» ещё раз."
                            noticeKind = Kind.WARN
                            safeRender()
                            return@runOnUiThread
                        }
                        SellLauncher.openSellReceipt(
                            this, free, spend, cashbackKopecks, voucherId, terminalItems, openSell,
                        ) { outcome ->
                            sendingReceipt = false
                            if (outcome.ok) {
                                markPendingOrder()
                                PendingPayment.set(this)
                                screen = Screen.ORDER
                            } else {
                                notice = outcome.message
                                noticeKind = Kind.ERROR
                                if (outcome.blockedBeforeSend) {
                                    QueueNumberStore.clear(this)
                                    SalePrintStore.clear(this)
                                    ChoicePrintStore.clear(this)
                                    Log.i(TAG, "receipt_blocked_before_send number_cleared")
                                }
                                if (outcome.catalogRefresh) loadProducts(userInitiated = true)
                                if (screen == Screen.ORDER) safeRender()
                            }
                        }
                    }
                }
            }
        }
    }

    /** Отпечаток состава корзины: защита от изменений, пока ждём номер очереди вне UI-потока. */
    private fun cartStateFingerprint(): String =
        Cart.all().joinToString("|") { "${it.cartKey}:${it.productUuid}:${it.quantity}:${it.priceRub}" }

    /**
     * Запросить публичный номер заказа у backend **до** открытия чека.
     *
     * Вызывается из фонового потока продажи: сеть не должна идти в UI-поток, но и «успеет
     * в фоне» не годится — к моменту PrintExtra номер обязан лежать в хранилище. Ждём
     * не дольше [QUEUE_NUMBER_WAIT_MS]; не дождались — печатаем чек без номера.
     */
    private fun requestQueueNumberBlocking() {
        QueueNumberStore.clear(this)
        SalePrintStore.clear(this)
        ChoicePrintStore.clear(this)
        val ready = java.util.concurrent.CountDownLatch(1)
        val fetched = java.util.concurrent.atomic.AtomicReference<QueueNumber?>()
        thread(name = "queue-number") {
            fetched.set(try { QueueNumberApi.issue() } catch (t: Throwable) { Log.w(TAG, "queue_number", t); null })
            ready.countDown()
        }
        val waited = ready.await(QUEUE_NUMBER_WAIT_MS, java.util.concurrent.TimeUnit.MILLISECONDS)
        val number = fetched.get()
        if (number != null) {
            QueueNumberStore.save(this, number)
            Log.i(TAG, "queue_number_ready number=${number.publicNumber}")
        } else {
            Log.i(TAG, "queue_number_skipped reason=${if (waited) "offline" else "timeout"}")
        }
    }

    /**
     * Заказ ждёт оплаты: состав фиксируется сейчас, номер выдаётся только после подтверждения.
     * Локально на терминале, backend не участвует.
     */
    /**
     * Предзаказ оплачен: сообщаем backend. Ошибка сети не откатывает фискальный чек —
     * оплата уже прошла, поэтому сеть/5xx повторяем ограниченно ([PreorderPaid]),
     * а 4xx не повторяем: там ответ уже финальный.
     */
    private fun markPreorderPaid(orderId: String) {
        // onResume может сработать несколько раз (возврат с экрана оплаты, повторный resume).
        // Один заказ — один активный поток mark-paid; повторный вызов просто игнорируется.
        if (!paidInFlight.add(orderId)) {
            Log.i(TAG, "preorder_paid_skip reason=inflight order=$orderId")
            return
        }
        val outboxId = PendingOutbox.enqueueMarkPaid(this, orderId)
        thread(name = "preorder-paid") {
            try {
                var attempt = 1
                while (true) {
                    when (val r = OrderApi.markPaid(orderId)) {
                        is OrderApi.Result.Ok -> {
                            PendingOutbox.remove(this, outboxId)
                            PreorderPullSession.clear()
                            SaleConfirmStore.clear(this)
                            Log.i(TAG, "preorder_paid order=$orderId status=${r.value.status} attempt=$attempt")
                            return@thread
                        }
                        is OrderApi.Result.Err -> {
                            if (r.error == "already_paid") {
                                // Ответ на предыдущий запрос потерялся, но backend уже принял оплату.
                                // Это успех по смыслу: снимаем локальный pending и не дублируем SELL.
                                Log.i(TAG, "preorder_paid_already order=$orderId attempt=$attempt")
                                PendingOutbox.remove(this, outboxId)
                                PreorderPullSession.clear()
                                SaleConfirmStore.clear(this)
                                refreshActiveOrders(silent = true)
                                return@thread
                            }
                            if (r.error == "invalid_transition") {
                                // Статус уже изменился (например, заказ отменён): не повторяем,
                                // но подтягиваем актуальное состояние, чтобы кассир не работал по старому.
                                Log.w(TAG, "preorder_paid_invalid_transition order=$orderId attempt=$attempt")
                                PendingOutbox.remove(this, outboxId)
                                refreshActiveOrders(silent = true)
                                return@thread
                            }
                            if (r.error == "benefit_conflict") {
                                // Бонус гостя занят другим чеком: повтор не поможет, нужен администратор.
                                Log.w(TAG, "preorder_paid_conflict order=$orderId attempt=$attempt")
                                PendingOutbox.remove(this, outboxId)
                                PreorderPullSession.clear()
                                SaleConfirmStore.clear(this)
                                runOnUiThread {
                                    if (isFinishing || isDestroyed) return@runOnUiThread
                                    notice = PreorderQueue.errorText(r.error)
                                    noticeKind = Kind.WARN
                                    safeRender()
                                }
                                refreshActiveOrders(silent = true)
                                return@thread
                            }
                            val retry = PreorderPaid.retryable(r.error) && attempt < PreorderPaid.MAX_ATTEMPTS
                            Log.w(
                                TAG,
                                "preorder_paid_failed order=$orderId err=${r.error} attempt=$attempt " +
                                    "retry=$retry msg=${r.message}",
                            )
                            if (!retry) {
                                if (!PendingOutbox.bumpAttempt(this, outboxId)) {
                                    Log.e(TAG, "preorder_paid_dead_letter order=$orderId")
                                }
                                return@thread
                            }
                            try {
                                Thread.sleep(PreorderPaid.delayMs(attempt))
                            } catch (_: InterruptedException) {
                                return@thread
                            }
                            attempt++
                        }
                    }
                }
            } finally {
                paidInFlight.remove(orderId)
            }
        }
    }

    private fun markPendingOrder() {
        try {
            val lines = Cart.all()
            if (lines.isEmpty()) return
            val pending = OrderQueueStore.addPending(
                this,
                lines.map { l ->
                    val q = l.quantity.stripTrailingZeros().toPlainString()
                    if (q == "1") l.name else "${l.name} × $q"
                },
                cartTotalRub(),
            )
            // clientOrderId привязывается к попытке оформления: повтор create (retry) идёт с тем же
            // id, а новый заказ после clear корзины — с новым (см. KitchenCheckout).
            KitchenCheckout.bind(pending.id)
        } catch (t: Throwable) {
            Log.e(TAG, "queue pending", t)
        }
    }

    /** Оплата подтверждена (чек закрыт в POS): присвоить номер и поставить в очередь бариста. */
    private fun confirmPendingOrder(): QueueOrder? {
        return try {
            val id = OrderQueueStore.pendingId(this) ?: return null
            // Номер на чеке выдаёт сервер; локальный счётчик — только аварийный fallback.
            val serverNumber = QueueNumberStore.peek(this)?.publicNumber?.toIntOrNull()
            OrderQueueStore.confirm(this, id, shiftInfo?.number, publicNumber = serverNumber)
        } catch (t: Throwable) {
            Log.e(TAG, "queue confirm", t)
            null
        }
    }

    /**
     * Kitchen-очередь: создать заказ для бариста после подтверждённой оплаты.
     *
     * Продажа уже прошла — ошибка API её не откатывает: пишем лог, одна повторная попытка,
     * кассиру короткий toast. `clientOrderId` тот же на retry (idempotency на backend).
     */
    private fun createKitchenOrderAsync(
        pendingId: String,
        lines: List<KitchenItems.Line>,
        totalRub: BigDecimal,
    ) {
        val store = DeviceHeaders.storeUuid(this)
        if (store.isNullOrBlank()) {
            Log.w(TAG, "kitchen_skipped missing_store")
            return
        }
        val clientId = KitchenCheckout.current(pendingId)
            ?: KitchenCheckout.bind(pendingId, java.util.UUID.randomUUID().toString())
        val queueOrderId = kitchenQueueOrderId()
        val totalKopecks = totalRub.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        val apiLines = lines.map { KitchenApi.Line(it.name, it.qty, it.mods, it.note) }
        val outboxId = PendingOutbox.enqueueKitchen(this, clientId, store, apiLines, totalKopecks, queueOrderId)
        thread(name = "kitchen-create") {
            val created = try {
                KitchenQueue.createWithRetry(
                    clientOrderId = clientId,
                    storeUuid = store,
                    lines = apiLines,
                    totalKopecks = totalKopecks,
                    queueOrderId = queueOrderId,
                ) { message -> Log.w(TAG, message) }
            } catch (t: Throwable) {
                Log.w(TAG, "kitchen_create_failed", t)
                null
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (created != null) {
                    PendingOutbox.remove(this, outboxId)
                    KitchenCheckout.forget()
                    Log.i(TAG, "kitchen_ready number=${created.queueNumber}")
                    if (screen == Screen.POSTPAY) safeRender()
                } else {
                    if (!PendingOutbox.bumpAttempt(this, outboxId)) Log.e(TAG, "kitchen_outbox_dead_letter task=$outboxId")
                    Toast.makeText(this, "Очередь не создана — повторите заказ вручную", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** `orderId` выданного номера: связывает kitchen-заказ с номером на чеке. */
    private fun kitchenQueueOrderId(): String? =
        try {
            QueueNumberStore.peek(this)?.orderId
        } catch (_: Throwable) {
            null
        }

    private val kitchenPoll = object : Runnable {
        override fun run() {
            refreshKitchenStatus()
            handler.postDelayed(this, KITCHEN_POLL_MS)
        }
    }

    private fun startKitchenPoll() {
        handler.removeCallbacks(kitchenPoll)
        handler.postDelayed(kitchenPoll, KITCHEN_POLL_MS)
    }

    private fun stopKitchenPoll() {
        handler.removeCallbacks(kitchenPoll)
    }

    /**
     * Статус kitchen-заказа: бариста отмечает «исполнен» в своём приложении.
     * Ошибка сети игнорируется — статус не влияет на продажу.
     */
    private fun refreshKitchenStatus() {
        val current = KitchenQueue.last() ?: return
        if (current.done) return
        val store = DeviceHeaders.storeUuid(this) ?: return
        if (kitchenStatusInFlight) return
        kitchenStatusInFlight = true
        thread(name = "kitchen-status") {
            val result = try {
                KitchenApi.statuses(listOf(current.orderId), store)
            } catch (t: Throwable) {
                KitchenApi.Result.Err(t.message ?: "network")
            }
            runOnUiThread {
                kitchenStatusInFlight = false
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (result is KitchenApi.Result.Ok) {
                    val update = result.value.firstOrNull { it.id == current.orderId }
                    if (update != null && update.status != current.status) {
                        KitchenQueue.applyStatus(update)
                        if (screen == Screen.POSTPAY || screen == Screen.QUEUE) safeRender()
                    }
                }
            }
        }
    }

    /**
     * Перезапросить карту в фоне. После продажи backend видит новые чашки только после poll,
     * поэтому обновление идёт и сразу, и по таймеру (C04).
     */
    private fun refreshCardAsync(notifyOnChange: Boolean = false) {
        val current = CardSession.get(this)?.takeIf { it.code.isNotEmpty() } ?: return
        if (cardRefreshing) return
        val epoch = cardEpoch
        cardRefreshing = true
        val phone = CardSession.isPhoneCard(current)
        thread(name = "card-refresh") {
            val result = try {
                if (phone) {
                    // Телефонную карту обновляем только телефонным resolve: числовой cardCode
                    // не создаёт резерв и стёр бы активные сертификаты/резерв.
                    val fresh = fetchFreshCard(current)
                    if (fresh != null) {
                        RefreshResult(RefreshOutcome.UPDATED, fresh)
                    } else {
                        RefreshResult(RefreshOutcome.KEPT_STALE, current)
                    }
                } else {
                    CardSession.refreshFromServer(
                        this,
                        { LoyaltyApi.resolve(it) },
                        shouldApply = { cardEpoch == epoch },
                    )
                }
            } catch (t: Throwable) {
                DeviceLog.warn("card_refresh_failed", JSONObject().put("error", t.javaClass.simpleName))
                null
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                cardRefreshing = false
                // Пока шёл запрос, гостя сменили/сбросили — старый ответ не применяем.
                if (cardEpoch != epoch) return@runOnUiThread
                when {
                    result == null -> Unit
                    result.dropped -> {
                        notice = "Карта больше недоступна. Привяжите карту заново."
                        noticeKind = Kind.WARN
                        safeRender()
                    }
                    result.updated && result.info != null -> {
                        val fresh = result.info
                        // Телефонный refresh не пишет сессию в фоне: применяем только после проверки epoch.
                        if (phone) CardSession.set(this, fresh)
                        if (notifyOnChange && CardRefresh.isNotable(current, fresh)) {
                            val p = CardProgress.of(fresh)
                            notice = if (p.giftAvailable) "Карта обновлена: подарок доступен"
                            else "Карта обновлена: ${p.cups} из ${p.goal} чашек"
                            noticeKind = Kind.INFO
                        }
                        if (screen == Screen.CARD) fillGuest() else safeRender()
                    }
                    else -> Unit
                }
            }
        }
    }

    /** Фоновый опрос карты: пока экран виден и карта привязана, не чаще [CardPoll.INTERVAL_MS]. */
    private val cardPollTick = object : Runnable {
        override fun run() {
            if (!cardPollActive) return
            val attached = CardSession.get(this@MainActivity)?.code?.isNotEmpty() == true
            if (!attached) { cardPollActive = false; return }
            refreshCardAsync(notifyOnChange = true)
            cardPollHandler.postDelayed(this, CardPoll.INTERVAL_MS)
        }
    }

    private fun startCardPoll() {
        if (cardPollActive) return
        if (CardSession.get(this)?.code?.isNotEmpty() != true) return
        cardPollActive = true
        cardPollHandler.postDelayed(cardPollTick, CardPoll.INTERVAL_MS)
    }

    private fun stopCardPoll() {
        cardPollActive = false
        cardPollHandler.removeCallbacks(cardPollTick)
    }

    /** Чек остался открытым: оплаты не было, PENDING удаляем — номер не израсходован. */
    private fun cancelPendingOrder() {
        try {
            val id = OrderQueueStore.pendingId(this) ?: return
            OrderQueueStore.cancelPending(this, id)
        } catch (t: Throwable) {
            Log.e(TAG, "queue cancel", t)
        }
    }

    /** Позиции, которые нельзя провести в чеке: показываем причину и после подтверждения убираем их. */
    private fun showReceiptIssues(issues: List<ReceiptIssue>) {
        Log.w(
            TAG,
            "receipt_blocked count=${issues.size} reasons=${issues.map { it.reason }.distinct()} " +
                "options_without_uuid=${issues.count { it.reason == "option_without_uuid" }}",
        )
        val text = issues.take(8).joinToString("\n") { "• ${it.name}: ${it.message}" }
        AlertDialog.Builder(this)
            .setTitle("Позиции не попадут в чек")
            .setMessage(text)
            .setPositiveButton("Убрать и обновить") { _, _ ->
                issues.forEach { Cart.remove(it.cartKey) }
                onCartChanged()
                loadProducts(userInitiated = true)
                safeRender()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // ── Экран SHIFT: хаб смены (index shift-page) ──

    /**
     * Block 11: оболочка «Смена» 1:1 по структуре index.
     * Цифры выручки/чеков НЕ рисуем из воздуха — пока нет API смены.
     * Подэкраны timesheet/ops/… — заглушки до блоков 12+.
     */

    private var shiftInfo: ru.sixthcup.evotor.shift.EvotorShift.Info? = null
    private var shiftBusy = false

    private fun loadShiftInfo() {
        ru.sixthcup.evotor.shift.EvotorShift.load(this) { info ->
            val changed = shiftInfo != info
            shiftInfo = info
            if (changed && (screen == Screen.SHIFT || screen == Screen.ORDER || screen == Screen.CARD)) safeRender()
        }
    }

    private fun shiftOpenState(): Boolean? = when (shiftInfo?.state) {
        ru.sixthcup.evotor.shift.EvotorShift.State.OPEN -> true
        ru.sixthcup.evotor.shift.EvotorShift.State.CLOSED -> false
        else -> null
    }

    /** `.shift-local-back`: иконка-стрелка + подпись. */
    private fun shiftLocalBack(label: String, onClick: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(44)
        isClickable = true
        isFocusable = true
        addView(icon(this@MainActivity, R.drawable.ic_back, 16f, BRAND))
        addView(TextView(this@MainActivity).apply {
            text = label; textSize = 12.5f; weight(Fonts.SEMIBOLD); setTextColor(BRAND)
            setPadding(dp(6), 0, dp(8), 0)
        })
        setOnClickListener { onClick(); safeRender() }
    }

    private fun toastMsg(msg: String) =
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show()

    /** Внесение / изъятие: сумма + комментарий → команда Эвотора. */
    private fun showCashOpSheet(out: Boolean, collection: Boolean = false) {
        dismissSheets()
        val dialog = BottomSheetDialog(this)
        val rootV = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(WHITE) }
        val titleText = if (collection) "Инкассация" else if (out) "Изъятие" else "Внесение"
        sheetHead(rootV, titleText, "Наличные · проведёт Эвотор") { dialog.dismiss() }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), 0, dp(16), dp(14)) }
        rootV.addView(body, LinearLayout.LayoutParams(MATCH, WRAP))
        val amount = android.widget.EditText(this).apply {
            hint = "Сумма, ₽"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            textSize = 22f; weight(Fonts.BOLD); setTextColor(INK)
            setPadding(dp(12), 0, dp(12), 0); background = rounded(UiKit.SURFACE_2, 12, LINE)
        }
        body.addView(amount, LinearLayout.LayoutParams(MATCH, dp(56)))
        val comment = android.widget.EditText(this).apply {
            hint = "Комментарий (необязательно)"; textSize = 14f; setTextColor(INK)
            if (collection) setText("Инкассация")
            setPadding(dp(12), 0, dp(12), 0); background = rounded(WHITE, 12, LINE); setSingleLine()
        }
        body.addView(comment, LinearLayout.LayoutParams(MATCH, dp(48)).apply { topMargin = dp(10) })
        val err = TextView(this).apply { textSize = 12f; setTextColor(UiKit.DANGER); setPadding(0, dp(8), 0, 0); visibility = View.GONE }
        body.addView(err)
        body.addView(btn(if (collection) "Инкассировать" else if (out) "Изъять" else "Внести", "primary") {
            val sum = amount.text.toString().replace(',', '.').toBigDecimalOrNull()
            if (sum == null || sum.signum() <= 0) {
                err.text = "Введите сумму больше нуля"; err.visibility = View.VISIBLE
            } else if (sum > java.math.BigDecimal("100000000")) {
                err.text = "Слишком большая сумма"; err.visibility = View.VISIBLE
            } else if (!shiftBusy) {
                shiftBusy = true
                val type = if (collection) "collection" else if (out) "out" else "in"
                val commentText = comment.text.toString().trim()
                val sumKopecks = sum.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
                val cb: (String?) -> Unit = { e ->
                    shiftBusy = false
                    if (e == null) {
                        dialog.dismiss()
                        toastMsg(if (collection) "Инкассация проведена" else if (out) "Изъятие проведено" else "Внесение проведено")
                        // журнал в backend: фискальный документ уже создан Эвотором; ошибка лога не отменяет операцию
                        val sessionNo = shiftInfo?.number
                        val clientId = java.util.UUID.randomUUID().toString()
                        Thread {
                            val r = ShiftApi.opsLog(type, sumKopecks, commentText, sessionNo, clientId)
                            if (r is ShiftApi.Res.Fail) Log.w("ShiftOpsLog", "ops-log failed: ${r.message}")
                        }.start()
                        summaryRemote.state = "idle"; summaryRemote.key = null
                        safeRender()
                    } else { err.text = e; err.visibility = View.VISIBLE }
                }
                if (out) ru.sixthcup.evotor.shift.EvotorShift.cashOut(this, sum, commentText, cb)
                else ru.sixthcup.evotor.shift.EvotorShift.cashIn(this, sum, commentText, cb)
            }
        }, LinearLayout.LayoutParams(MATCH, dp(52)).apply { topMargin = dp(12) })
        dialog.setContentView(rootV)
        styleSheet(dialog)
        Fonts.apply(rootV)
        dialog.show()
    }

    // ── Данные смены с сервера: загрузка / ошибка / пусто / готово ──
    private class Remote<T> {
        var state: String = "idle"   // idle | loading | error | empty | ready
        var data: T? = null
        var error: String? = null
        var key: String? = null
    }
    private val tsRemote = Remote<Map<String, ShiftApi.TsDay>>()
    private var tsStaffLinked: Boolean? = null
    private var tsEmployeeName: String? = null
    private var tsStoreName: String? = null
    private var tsPublished: Boolean? = null
    private val teamRemote = Remote<List<ShiftApi.Member>>()
    private val summaryRemote = Remote<ShiftApi.Summary>()
    private val breakRemote = Remote<ShiftApi.BreakState>()
    private var breakBusy = false

    /** Запускает загрузку, если для [key] данных ещё нет (или [force]). Ответ — в UI-потоке с перерисовкой. */
    private fun <T> ensureLoaded(r: Remote<T>, key: String, force: Boolean = false, isEmpty: (T) -> Boolean, fetch: () -> ShiftApi.Res<T>, onData: (T) -> Unit = {}) {
        if (r.state == "loading" && r.key == key) return
        if (!force && r.key == key && r.state != "idle") return
        r.state = "loading"; r.key = key; r.error = null
        Thread {
            val res = fetch()
            runOnUiThread {
                if (r.key != key) return@runOnUiThread
                when (res) {
                    is ShiftApi.Res.Ok -> { r.data = res.value; r.state = if (isEmpty(res.value)) "empty" else "ready"; onData(res.value) }
                    is ShiftApi.Res.Fail -> { r.data = null; r.state = "error"; r.error = res.message }
                }
                if (screen == Screen.SHIFT) safeRender()
            }
        }.start()
    }

    /**
     * Статус загрузки в виде карточки. true → есть что рисовать (state ready).
     * [emptyTitle]/[emptyText] — честное «нет данных» без выдуманных строк.
     */
    private fun <T> remoteStatus(r: Remote<T>, what: String, emptyText: String, retry: () -> Unit): Boolean {
        if (r.state == "ready") return true
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(18), dp(16), dp(16))
            background = rounded(WHITE, 14, LINE)
        }
        val (title, text) = when (r.state) {
            "error" -> "Не удалось загрузить: $what" to (r.error ?: "Проверьте подключение")
            "empty" -> "Нет данных" to emptyText
            else -> "Загрузка…" to what
        }
        card.addView(TextView(this).apply { this.text = title; textSize = 14f; weight(Fonts.STRONG); setTextColor(INK); gravity = Gravity.CENTER })
        card.addView(TextView(this).apply { this.text = text; textSize = 12f; setTextColor(UiKit.MUTED); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
        if (r.state != "loading") card.addView(btn("Обновить", "ghost") { retry() }, LinearLayout.LayoutParams(MATCH, dp(44)).apply { topMargin = dp(12) })
        root.addView(card, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10) })
        return false
    }

    private fun monthKey(y: Int, m0: Int) = "%04d-%02d".format(y, m0 + 1)
    private fun monthRu(m0: Int) = arrayOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")[m0]

    private fun loadTimesheet(force: Boolean = false) {
        val key = monthKey(tsYear, tsMonth)
        val last = java.util.Calendar.getInstance().apply { set(tsYear, tsMonth, 1) }.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        ensureLoaded(tsRemote, key, force, isEmpty = { it.isEmpty() }, fetch = {
            when (val r = ShiftApi.timesheetPage("$key-01", "$key-%02d".format(last))) {
                is ShiftApi.Res.Ok -> {
                    tsStaffLinked = r.value.staffLinked
                    tsEmployeeName = r.value.employeeName
                    tsStoreName = r.value.storeName
                    tsPublished = r.value.published
                    ShiftApi.Res.Ok(r.value.days.associateBy { it.date })
                }
                is ShiftApi.Res.Fail -> r
            }
        })
    }

    private fun hoursLabel(minutes: Int): String {
        if (minutes <= 0) return "0 ч"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "$h ч" else "$h ч $m мин"
    }
    private fun planHours(from: String?, to: String?): String {
        if (from == null || to == null) return ""
        val a = from.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        val b = to.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        return hoursLabel(maxOf(0, b - a))
    }
    private fun dayText(d: ShiftApi.TsDay?): String {
        if (d == null) return "—"
        if (d.status.isBlank() && (d.actualMinutes > 0 || d.actualNames.isNotEmpty())) return "факт"
        if (d.match == "absent") return "нет"
        if (d.match == "replacement" || d.match == "unscheduled") return "зам"
        return when (d.status) {
            "off" -> "вых"
            "vacation" -> "отп"
            "sick" -> "бол"
            else -> when {
                d.from == null || d.to == null -> "смена"
                d.from.endsWith(":00") && d.to.endsWith(":00") -> "${d.from.take(2)}–${d.to.take(2)}"
                else -> "${d.from.take(5)}–${d.to.take(5)}"
            }
        }
    }

    private fun dayLong(d: ShiftApi.TsDay?): String {
        val plan = when (d?.status) {
            null -> "В этот день смен нет."
            "off" -> "Выходной"
            "vacation" -> "Отпуск"
            "sick" -> "Больничный"
            else -> "План" + (if (!d?.planEmployeeName.isNullOrBlank()) ": ${d!!.planEmployeeName}" else "") + (if (d?.from != null && d?.to != null) " ${d?.from}–${d?.to}" else "") + (if (d?.from != null && d?.to != null) " · ${planHours(d?.from, d?.to)}" else "")
        }
        val factLabel = when (d?.factSource) {
            "plan" -> "В табеле (по плану)"
            "plan_override" -> "В табеле (изменено)"
            else -> "Факт" + (if (d?.manualFact == true) " (ручной)" else "")
        }
        val fact = if (d?.actualNames?.isNotEmpty() == true) {
            "\n$factLabel: " + d!!.actualNames.joinToString(", ") + " · " + hoursLabel(d.actualMinutes)
        } else if ((d?.actualMinutes ?: 0) > 0) {
            "\n$factLabel: " + hoursLabel(d!!.actualMinutes)
        } else ""
        val cashRef = if ((d?.cashMinutes ?: 0) > 0 && d?.factSource == "plan" && d.cashMinutes != d.actualMinutes) {
            "\nКасса (справочно): " + hoursLabel(d.cashMinutes)
        } else ""
        val approval = when {
            d?.approvalStatus == "pending" || d?.replacementPending == true -> "\nЗамена требует утверждения"
            d?.approvalStatus == "approved" -> "\nЗамена утверждена"
            else -> ""
        }
        val match = when (d?.match) {
            "absent" -> "\nНе вышел"
            "replacement" -> "\nЗамена"
            "unscheduled" -> "\nВне графика"
            "off_but_worked" -> "\nРаботал в выходной"
            "open_shift" -> "\nСмена открыта"
            "unknown_employee" -> "\nСотрудник не определён"
            else -> ""
        }
        val warnings = if (d?.warnings?.isNotEmpty() == true) "\n" + d.warnings.joinToString("; ") else ""
        return plan + fact + cashRef + approval + match + warnings + (d?.note?.let { "\n$it" } ?: "")
    }

    private fun closeButtonBack(label: String, onClick: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(44)
        isClickable = true
        isFocusable = true
        addView(icon(this@MainActivity, R.drawable.ic_back, 16f, BRAND))
        addView(TextView(this@MainActivity).apply {
            text = label; textSize = 12.5f; weight(Fonts.SEMIBOLD); setTextColor(BRAND)
            setPadding(dp(6), 0, dp(12), 0)
        })
        setOnClickListener { onClick() }
    }

    private fun renderShift() {
        if (shiftInfo == null) loadShiftInfo()
        topBar.setPadding(dp(12), dp(10), dp(12), dp(8))
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(closeButtonBack("К заказам") {
            shiftView = "home"
            notice = null
            screen = Screen.ORDER
            safeRender()
        })
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(TextView(this).apply {
            text = "Смена"
            textSize = 16f
            setOnest(true)
            setTextColor(INK)
        })
        titleCol.addView(TextView(this).apply {
            text = when (shiftView) {
                "ops" -> "Операции"
                "stats" -> "Моя статистика"
                "team" -> "Команда"
                "timesheet" -> "Табель"
                "breaks" -> "Перерывы"
                "close" -> "Закрытие смены"
                else -> when (shiftOpenState()) { true -> "Открыта"; false -> "Не открыта"; null -> "Статус неизвестен" }
            }
            textSize = 10f
            setTextColor(UiKit.MUTED)
        })
        head.addView(titleCol, LinearLayout.LayoutParams(0, WRAP, 1f))
        head.addView(View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(when (shiftOpenState()) { true -> UiKit.SUCCESS; false -> UiKit.DANGER; null -> UiKit.MUTED })
            }
        }, LinearLayout.LayoutParams(dp(8), dp(8)))
        topBar.addView(head, LinearLayout.LayoutParams(MATCH, WRAP))

        when (shiftView) {
            "home" -> renderShiftHome()
            "timesheet" -> renderShiftTimesheet()
            "team" -> renderShiftTeam()
            "ops" -> renderShiftOps()
            "stats" -> renderShiftStats()
            "breaks" -> renderShiftBreaks()
            "close" -> renderShiftClose()
            else -> renderShiftHome()
        }
    }

    private fun renderShiftHome() {
        // hero — без выдуманных метрик
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(15), dp(15), dp(15))
            background = rounded(WHITE, 18, LINE)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val st = shiftOpenState()
        top.addView(TextView(this).apply {
            text = when (st) { true -> "●  Смена открыта"; false -> "●  Смена не открыта"; null -> "●  Статус смены неизвестен" }
            textSize = 11f
            weight(Fonts.SEMIBOLD)
            setTextColor(when (st) { true -> UiKit.SUCCESS; false -> UiKit.DANGER; null -> UiKit.MUTED })
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        top.addView(TextView(this).apply {
            text = shiftInfo?.number?.let { "№ $it" } ?: "Эвотор"
            textSize = 10f
            setTextColor(UiKit.MUTED)
        })
        hero.addView(top)
        hero.addView(TextView(this).apply {
            text = when (st) {
                true -> "Фискальная смена открыта на кассе. Итоги смены — в разделе «Моя статистика»."
                false -> "Откройте смену, чтобы принимать заказы и проводить операции."
                null -> "Не удалось прочитать состояние смены у Эвотора. Проверьте разрешения приложения."
            }
            textSize = 12f
            setTextColor(UiKit.MUTED)
            setPadding(0, dp(10), 0, 0)
        })
        if (st == false) {
            hero.addView(btn("Открыть смену", "primary") {
                if (!shiftBusy) {
                    shiftBusy = true
                    ru.sixthcup.evotor.shift.EvotorShift.openShift(this) { e ->
                        shiftBusy = false
                        if (e != null) toastMsg(e)
                        loadShiftInfo()
                    }
                }
            }, LinearLayout.LayoutParams(MATCH, dp(52)).apply { topMargin = dp(12) })
        }
        root.addView(hero, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12) })

        // action grid 2 cols
        fun action(title: String, sub: String, view: String): View {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = rounded(WHITE, 14, LINE)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    shiftView = view
                    safeRender()
                }
            }
            card.addView(TextView(this).apply {
                text = title
                textSize = 13f
                setOnest(true)
                setTextColor(INK)
            })
            card.addView(TextView(this).apply {
                text = sub
                textSize = 10.5f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(3), 0, 0)
            })
            return card
        }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun pair(a: View, b: View?) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(a, LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = if (b != null) dp(8) else 0 })
            if (b != null) row.addView(b, LinearLayout.LayoutParams(0, WRAP, 1f))
            grid.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
        }
        pair(action("Операции", "Внесение, изъятие", "ops"), action("Моя статистика", "Чеки и выручка", "stats"))
        pair(action("Команда", "Кто на смене", "team"), action("Табель", "План и факт", "timesheet"))
        pair(action("Перерывы", "Рекомендации и учёт", "breaks"), null)
        root.addView(grid)

        root.addView(TextView(this).apply {
            text = "Закрыть смену"
            textSize = 13f
            weight(Fonts.SEMIBOLD)
            gravity = Gravity.CENTER
            setTextColor(UiKit.DANGER)
            setPadding(0, dp(16), 0, dp(8))
            isClickable = true
            setOnClickListener {
                shiftView = "close"
                safeRender()
            }
        })
        root.addView(TextView(this).apply {
            text = "Смена и фискальные операции связаны с Эвотором. 6.7 показывает статус, цифры и подготовку операций."
            textSize = 10.5f
            setTextColor(UiKit.MUTED)
            setPadding(0, dp(4), 0, dp(8))
        })

        // service: keep old «Ещё» tools
        bottomBar.setPadding(dp(12), dp(6), dp(12), dp(10))
        bottomBar.addView(TextView(this).apply {
            text = "Сервис · каталог / карта"
            textSize = 12.5f
            setOnest(true)
            gravity = Gravity.CENTER
            setTextColor(INK)
            background = rounded(WHITE, 14, LINE)
            isClickable = true
            setOnClickListener { v ->
                val card = CardSession.get(this@MainActivity)?.takeIf { it.code.isNotEmpty() }
                showMore(v, card)
            }
        }, LinearLayout.LayoutParams(MATCH, dp(48)))
    }

    private fun renderShiftTimesheet() {
        root.addView(shiftLocalBack("Назад к смене") { shiftView = "home" }, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10) })

        val store = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(10)) }
        store.addView(FrameLayout(this).apply {
            background = rounded(WHITE, 8, LINE)
            addView(icon(this@MainActivity, R.drawable.ic_store, 16f, UiKit.INK_2), FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER))
        }, LinearLayout.LayoutParams(dp(28), dp(28)).apply { rightMargin = dp(9) })
        val storeCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        storeCol.addView(TextView(this).apply { text = tsStoreName ?: "6.7 Coffee"; textSize = 12f; weight(Fonts.STRONG); setTextColor(INK) })
        storeCol.addView(TextView(this).apply { text = listOfNotNull(tsEmployeeName, "только ваша точка").joinToString(" · "); textSize = 10f; setTextColor(UiKit.MUTED) })
        store.addView(storeCol, LinearLayout.LayoutParams(0, WRAP, 1f))
        root.addView(store)

        loadTimesheet()
        if (tsRemote.state == "ready" && tsStaffLinked == false) {
            root.addView(TextView(this).apply {
                text = "Касса не привязана к сотруднику — табель недоступен. Выберите кассу в админке 6.7."
                textSize = 12f; setTextColor(UiKit.WARN); setPadding(0, dp(8), 0, dp(12))
            })
        }
        if (tsRemote.state == "ready" && tsPublished == false) {
            root.addView(TextView(this).apply {
                text = "Табель ещё не опубликован администратором — показан последний сохранённый план."
                textSize = 11.5f; setTextColor(UiKit.MUTED); setPadding(0, dp(4), 0, dp(8))
            })
        }
        val data = tsRemote.data.orEmpty()

        fun navBtn(prev: Boolean, onClick: () -> Unit): View = FrameLayout(this).apply {
            background = rounded(WHITE, 9, LINE)
            isClickable = true
            contentDescription = if (prev) "Предыдущий месяц" else "Следующий месяц"
            addView(icon(this@MainActivity, R.drawable.ic_chevron_sm, 16f, UiKit.INK_2).apply { if (prev) rotation = 180f }, FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER))
            setOnClickListener { onClick() }
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bar.addView(navBtn(true) {
            if (tsMonth == 0) { tsMonth = 11; tsYear -= 1 } else tsMonth -= 1
            tsSelectedDay = 1; safeRender()
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        val mid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        mid.addView(TextView(this).apply { text = "${monthRu(tsMonth)} $tsYear"; textSize = 14f; weight(Fonts.STRONG); setTextColor(INK); gravity = Gravity.CENTER })
        mid.addView(TextView(this).apply { text = "только просмотр"; textSize = 10f; setTextColor(UiKit.MUTED); gravity = Gravity.CENTER })
        bar.addView(mid, LinearLayout.LayoutParams(0, WRAP, 1f))
        bar.addView(navBtn(false) {
            if (tsMonth == 11) { tsMonth = 0; tsYear += 1 } else tsMonth += 1
            tsSelectedDay = 1; safeRender()
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(bar, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })

        // Календарь показываем всегда (можно листать месяцы); статус загрузки — карточкой под ним.
        val wd = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { d ->
            wd.addView(TextView(this).apply { text = d; textSize = 10f; gravity = Gravity.CENTER; setTextColor(UiKit.MUTED) }, LinearLayout.LayoutParams(0, WRAP, 1f))
        }
        root.addView(wd, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(4) })

        val cal = java.util.Calendar.getInstance().apply { set(tsYear, tsMonth, 1) }
        val daysInMonth = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        val lead = (cal.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
        val today = java.util.Calendar.getInstance()
        val isThisMonth = today.get(java.util.Calendar.YEAR) == tsYear && today.get(java.util.Calendar.MONTH) == tsMonth
        val todayDay = today.get(java.util.Calendar.DAY_OF_MONTH)
        if (tsSelectedDay > daysInMonth) tsSelectedDay = daysInMonth
        val mk = monthKey(tsYear, tsMonth)

        var day = 1
        var cell = 0
        repeat((lead + daysInMonth + 6) / 7) {
            val week = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            repeat(7) {
                if (cell < lead || day > daysInMonth) {
                    week.addView(View(this), LinearLayout.LayoutParams(0, dp(56), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
                } else {
                    val d = day
                    val selected = d == tsSelectedDay
                    val isToday = isThisMonth && d == todayDay
                    val entry = data["$mk-%02d".format(d)]
                    val cellV = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(2), dp(4), dp(2), dp(4))
                        background = when {
                            selected -> rounded(BRAND, 10, BRAND)
                            isToday -> rounded(UiKit.BRAND_SOFT, 10, BRAND)
                            else -> rounded(WHITE, 10, LINE)
                        }
                        isClickable = true
                        setOnClickListener { tsSelectedDay = d; safeRender() }
                    }
                    cellV.addView(TextView(this).apply { text = d.toString(); textSize = 12f; weight(Fonts.STRONG); gravity = Gravity.CENTER; setTextColor(if (selected) WHITE else INK) })
                    cellV.addView(TextView(this).apply {
                        text = dayText(entry); textSize = 10f; gravity = Gravity.CENTER; maxLines = 1
                        setTextColor(if (selected) 0xB3FFFFFF.toInt() else if (entry?.status == "work") BRAND else UiKit.MUTED)
                    })
                    week.addView(cellV, LinearLayout.LayoutParams(0, dp(56), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
                    day++
                }
                cell++
            }
            root.addView(week, LinearLayout.LayoutParams(MATCH, WRAP))
        }

        root.addView(TextView(this).apply {
            text = "День $tsSelectedDay · ${monthRu(tsMonth).lowercase()}"; textSize = 13f; weight(Fonts.STRONG); setTextColor(INK); setPadding(0, dp(14), 0, dp(4))
        })
        if (tsRemote.state == "ready") {
            root.addView(TextView(this).apply { text = dayLong(data["$mk-%02d".format(tsSelectedDay)]); textSize = 12f; setTextColor(INK) })
        } else {
            remoteStatus(tsRemote, "табель за ${monthRu(tsMonth).lowercase()}", "На этот месяц график для вашей точки не опубликован.") { loadTimesheet(true); safeRender() }
        }

        root.addView(TextView(this).apply {
            text = "Пожелания и правки графика — только в админке 6.7."
            textSize = 11f; setTextColor(UiKit.MUTED); setPadding(0, dp(12), 0, 0)
        })
        root.addView(TextView(this).apply {
            text = "Табель на кассе только для просмотра. Правки графика — в админке."
            textSize = 10.5f; setTextColor(UiKit.MUTED); setPadding(0, dp(10), 0, 0)
        })
    }

    private fun renderShiftTeam() {
        root.addView(shiftLocalBack("Назад к смене") { shiftView = "home" }, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10) })
        val teamKey = "team:${shiftInfo?.number ?: 0}"
        ensureLoaded(teamRemote, teamKey, isEmpty = { it.isEmpty() }, fetch = { ShiftApi.team(shiftInfo?.number) })
        val meta = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(12)) }
        meta.addView(TextView(this).apply { text = "Текущая смена"; textSize = 11f; setTextColor(UiKit.MUTED) }, LinearLayout.LayoutParams(0, WRAP, 1f))
        val list = teamRemote.data.orEmpty()
        if (teamRemote.state == "ready") meta.addView(TextView(this).apply { text = "${list.size} ${plural(list.size, "сотрудник", "сотрудника", "сотрудников")}"; textSize = 11f; weight(Fonts.STRONG); setTextColor(INK) })
        root.addView(meta)
        if (!remoteStatus(teamRemote, "команда", "Сервер не вернул сотрудников на текущей смене.") { ensureLoaded(teamRemote, teamKey, true, { it.isEmpty() }, { ShiftApi.team(shiftInfo?.number) }); safeRender() }) return
        list.forEach { m ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(12), dp(12), dp(12)); background = rounded(WHITE, 14, LINE) }
            row.addView(AvatarView(this).apply { bind(m.name.first().uppercaseChar().toString(), solid = false, textSp = 13f) }, LinearLayout.LayoutParams(dp(36), dp(36)).apply { rightMargin = dp(10) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply { text = m.name; textSize = 13f; weight(Fonts.STRONG); setTextColor(INK) })
            m.role?.takeIf { it.isNotBlank() }?.let { r -> col.addView(TextView(this).apply { text = r; textSize = 10.5f; setTextColor(UiKit.MUTED) }) }
            m.status?.let { st ->
                val label = when (st) {
                    "on_shift" -> "на смене"
                    "planned" -> "по табелю"
                    "off" -> "не в смене"
                    else -> st
                }
                col.addView(TextView(this).apply { text = label; textSize = 10.5f; setTextColor(UiKit.MUTED) })
            }
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            if (m.receipts != null || m.revenueRub != null) {
                val f = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
                m.receipts?.let { n -> f.addView(TextView(this).apply { text = n.toString(); textSize = 13f; weight(Fonts.BOLD); setTextColor(INK); gravity = Gravity.END }) }
                m.revenueRub?.let { n -> f.addView(TextView(this).apply { text = rub(BigDecimal(n)); textSize = 10.5f; setTextColor(UiKit.MUTED); gravity = Gravity.END }) }
                row.addView(f)
            }
            root.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
        }
        root.addView(btn("Обновить", "ghost") { ensureLoaded(teamRemote, teamKey, true, { it.isEmpty() }, { ShiftApi.team(shiftInfo?.number) }); safeRender() }, LinearLayout.LayoutParams(MATCH, dp(44)).apply { topMargin = dp(8) })
        root.addView(TextView(this).apply { text = "Без рейтингов и сравнений. Данные текущей смены."; textSize = 10.5f; setTextColor(UiKit.MUTED); setPadding(0, dp(8), 0, 0) })
    }

    /**
     * Block 15: Операции (index ops).
     * Фискальные действия выполняет Эвотор. Здесь — список и пояснение, без фейковых сумм «в кассе».
     * Прямой вызов Integration Library (pay in/out) — отдельный блок после проверки API.
     */
    private fun renderShiftOps() {
        root.addView(shiftLocalBack("Назад к смене") { shiftView = "home" }, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10) })
        val summaryKey = "summary:${shiftInfo?.number ?: 0}"
        ensureLoaded(summaryRemote, summaryKey, isEmpty = { false }, fetch = { ShiftApi.summary(shiftInfo?.number) })

        val cash = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(WHITE, 16, LINE)
        }
        cash.addView(TextView(this).apply {
            text = "Наличные в кассе"
            textSize = 10f
            setTextColor(UiKit.MUTED)
        })
        val sum = summaryRemote.data
        val bal = sum?.takeIf { summaryRemote.state == "ready" && it.sessionFound }?.cashBalanceKopecks
        val cashText = when {
            breakBusy -> "…"
            summaryRemote.state == "ready" && sum != null && sum.sessionFound && bal != null -> rub(BigDecimal(bal).movePointLeft(2))
            summaryRemote.state == "ready" && sum != null && !sum.sessionFound -> "смена не найдена"
            summaryRemote.state == "error" -> "нет данных"
            summaryRemote.state == "loading" || summaryRemote.state == "idle" -> "…"
            else -> "нет данных"
        }
        cash.addView(TextView(this).apply {
            text = cashText
            textSize = 22f
            setOnest(true)
            setTextColor(INK)
            setPadding(0, dp(4), 0, 0)
        })
        cash.addView(TextView(this).apply {
            text = "По данным Эвотора за текущую смену"
            textSize = 10.5f
            setTextColor(UiKit.MUTED)
            setPadding(0, dp(4), 0, 0)
        })
        root.addView(cash, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12) })

        data class Op(val title: String, val sub: String, val key: String)
        val ops = listOf(
            Op("Внесение", "Наличные в кассу", "in"),
            Op("Изъятие", "Выплата или изъятие наличных", "out"),
            Op("Инкассация", "Передача наличных", "collect"),
        )
        ops.forEach { op ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(14), dp(12), dp(14))
                background = rounded(WHITE, 14, LINE)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    when (op.key) {
                        "in" -> showCashOpSheet(false, false)
                        "out" -> showCashOpSheet(true, false)
                        "collect" -> showCashOpSheet(true, true)
                    }
                }
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply {
                text = op.title
                textSize = 13f
                setOnest(true)
                setTextColor(INK)
            })
            col.addView(TextView(this).apply {
                text = op.sub
                textSize = 10.5f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(2), 0, 0)
            })
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            row.addView(icon(this, R.drawable.ic_chevron_sm, 16f, UiKit.MUTED))
            root.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
        }

        root.addView(TextView(this).apply {
            text = "Фискальные операции проводит Эвотор. Внесение, изъятие и инкассация выполняются через его команды; X-отчёт доступен на штатном экране Эвотора: Меню → Касса → Кассовые отчёты."
            textSize = 10.5f
            setTextColor(UiKit.MUTED)
            setPadding(0, dp(8), 0, 0)
        })
    }

    private fun renderShiftStats() {
        root.addView(shiftLocalBack("Назад к смене") { shiftView = "home" }, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10) })
        val summaryKey = "summary:${shiftInfo?.number ?: 0}"
        ensureLoaded(summaryRemote, summaryKey, isEmpty = { false }, fetch = { ShiftApi.summary(shiftInfo?.number) })
        val ready = summaryRemote.state == "ready"
        val server = summaryRemote.data?.takeIf { ready && it.sessionFound }
        val local = OrderQueueStore.tally(this, shiftInfo?.number)
        val useServer = server?.receipts != null
        val receipts = if (useServer) server!!.receipts!! else local.receipts
        val revenue: String = if (useServer) (server!!.revenueRub?.let { rub(BigDecimal(it)) } ?: "—") else rub(local.sumRub)
        val avg: String = if (useServer) (server!!.avgRub?.let { rub(BigDecimal(it)) } ?: "—") else (local.avgRub?.let { rub(it) } ?: "—")

        val sourceLabel = when {
            useServer -> "Текущая смена · данные Эвотора/сервера"
            ready && server == null -> "Текущая смена · сервер не нашёл смену, считает этот терминал"
            summaryRemote.state == "error" -> "Текущая смена · сервер недоступен, считает этот терминал"
            else -> "Текущая смена · считает этот терминал"
        }
        root.addView(TextView(this).apply {
            text = sourceLabel
            textSize = 11f; setTextColor(UiKit.MUTED); setPadding(0, 0, 0, dp(12))
        })
        fun metric(value: String, label: String): View = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(WHITE, 14, LINE)
            addView(TextView(this@MainActivity).apply { text = value; textSize = 20f; weight(Fonts.BOLD); setTextColor(INK) })
            addView(TextView(this@MainActivity).apply { text = label; textSize = 10f; setTextColor(UiKit.MUTED); setPadding(0, dp(2), 0, 0) })
        }
        val g1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        g1.addView(metric(receipts.toString(), plural(receipts, "чек", "чека", "чеков")), LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) })
        g1.addView(metric(revenue, "выручка"), LinearLayout.LayoutParams(0, WRAP, 1f))
        root.addView(g1, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
        val g2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        g2.addView(metric(avg, "средний чек"), LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) })
        server?.drinksPct?.let { g2.addView(metric("$it%", "напитки"), LinearLayout.LayoutParams(0, WRAP, 1f)) }
            ?: g2.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        root.addView(g2, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12) })

        if (useServer && (server!!.cashKopecks != null || server.cardKopecks != null)) {
            val c = server.cashKopecks?.let { rub(BigDecimal(it).movePointLeft(2)) } ?: "—"
            val k = server.cardKopecks?.let { rub(BigDecimal(it).movePointLeft(2)) } ?: "—"
            root.addView(TextView(this).apply {
                text = "Наличные $c · безналичные $k"
                textSize = 12f; setTextColor(UiKit.INK_2); setPadding(0, 0, 0, dp(10))
            })
        }
        val hourly = server?.hourly.orEmpty()
        if (useServer && hourly.size >= 2) {
            val maxV = hourly.maxOf { it.second }.coerceAtLeast(1)
            val chart = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(14)); background = rounded(WHITE, 16, LINE) }
            chart.addView(TextView(this).apply { text = "Выручка по часам"; textSize = 13f; weight(Fonts.STRONG); setTextColor(INK); setPadding(0, 0, 0, dp(10)) })
            val bars = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM }
            hourly.forEach { (h, v) ->
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
                col.addView(View(this).apply { background = rounded(BRAND, 4, null) }, LinearLayout.LayoutParams(MATCH, dp((6 + 64.0 * v / maxV).toInt())))
                col.addView(TextView(this).apply { text = "%02d".format(h); textSize = 10f; gravity = Gravity.CENTER; setTextColor(UiKit.MUTED); setPadding(0, dp(3), 0, 0) })
                bars.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
            }
            chart.addView(bars, LinearLayout.LayoutParams(MATCH, WRAP))
            root.addView(chart, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12) })
        }
        val top = server?.top.orEmpty()
        if (useServer && top.isNotEmpty()) {
            val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(14)); background = rounded(WHITE, 16, LINE) }
            card.addView(TextView(this).apply { text = "Топ за смену"; textSize = 13f; weight(Fonts.STRONG); setTextColor(INK); setPadding(0, 0, 0, dp(6)) })
            top.take(3).forEach { (n, q) ->
                val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(5), 0, dp(5)) }
                r.addView(TextView(this).apply { text = n; textSize = 12.5f; setTextColor(INK) }, LinearLayout.LayoutParams(0, WRAP, 1f))
                r.addView(TextView(this).apply { text = q.toString(); textSize = 12.5f; weight(Fonts.STRONG); setTextColor(INK) })
                card.addView(r)
            }
            root.addView(card)
        }
        if (summaryRemote.state == "error") root.addView(TextView(this).apply {
            text = "Сервер недоступен — показаны только чеки этого терминала."
            textSize = 10.5f; setTextColor(UiKit.MUTED); setPadding(0, dp(8), 0, dp(4))
        })
        root.addView(btn("Обновить", "ghost") {
            ensureLoaded(summaryRemote, summaryKey, true, { false }, { ShiftApi.summary(shiftInfo?.number) }); safeRender()
        }, LinearLayout.LayoutParams(MATCH, dp(44)).apply { topMargin = dp(10) })
    }

    private fun renderShiftBreaks() {
        root.addView(shiftLocalBack("Назад к смене") { shiftView = "home" }, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10) })
        val key = "break:${shiftInfo?.number ?: 0}"
        ensureLoaded(breakRemote, key, isEmpty = { false }, fetch = { ShiftApi.breakState() })
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(14)); background = rounded(WHITE, 16, LINE) }
        val r = breakRemote.data
        when {
            breakRemote.state == "error" -> {
                card.addView(TextView(this).apply { text = "Не удалось загрузить: ${breakRemote.error ?: "нет связи"}"; textSize = 13f; setTextColor(INK); setPadding(0, dp(6), 0, 0) })
            }
            breakRemote.state == "loading" || breakRemote.state == "idle" -> {
                card.addView(TextView(this).apply { text = "Загрузка…"; textSize = 14f; setTextColor(UiKit.MUTED); setPadding(0, dp(6), 0, 0) })
            }
            r != null && !r.staffLinked -> {
                card.addView(TextView(this).apply { text = "Касса не привязана к сотруднику — перерыв недоступен."; textSize = 14f; setTextColor(UiKit.WARN); setPadding(0, dp(6), 0, 0) })
            }
            r != null -> {
                if (r.activeStart != null) {
                    card.addView(TextView(this).apply { text = "ПЕРЕРЫВ ИДЁТ"; textSize = 10f; weight(Fonts.SEMIBOLD); setTextColor(UiKit.MUTED); letterSpacing = 0.08f })
                    card.addView(TextView(this).apply { text = "Начало ${r.activeStart}"; textSize = 20f; weight(Fonts.BOLD); setTextColor(INK); setPadding(0, dp(6), 0, 0) })
                } else {
                    card.addView(TextView(this).apply { text = "РЕКОМЕНДАЦИЯ"; textSize = 10f; weight(Fonts.SEMIBOLD); setTextColor(UiKit.MUTED); letterSpacing = 0.08f })
                    if (r.recommendation != null) {
                        card.addView(TextView(this).apply { text = "${r.recommendation.from}–${r.recommendation.to}"; textSize = 22f; weight(Fonts.BOLD); setTextColor(INK); setPadding(0, dp(6), 0, 0) })
                        r.recommendation.reason?.let { why -> card.addView(TextView(this).apply { text = why; textSize = 12f; setTextColor(UiKit.MUTED); setPadding(0, dp(6), 0, 0) }) }
                    } else {
                        card.addView(TextView(this).apply { text = "Рекомендаций пока нет"; textSize = 15f; weight(Fonts.STRONG); setTextColor(INK); setPadding(0, dp(6), 0, 0) })
                    }
                }
                if (r.actualStart != null && r.activeStart == null) {
                    val end = r.actualEnd ?: "—"
                    val mins = r.actualMinutes?.let { " · $it мин" } ?: ""
                    card.addView(TextView(this).apply { text = "Последний перерыв: ${r.actualStart}–$end$mins"; textSize = 11f; setTextColor(UiKit.MUTED); setPadding(0, dp(8), 0, 0) })
                }
                if (r.status == "done" && r.activeStart == null && card.childCount == 1) {
                    card.addView(TextView(this).apply { text = "Перерыв завершён"; textSize = 12f; setTextColor(UiKit.MUTED); setPadding(0, dp(6), 0, 0) })
                }
            }
        }
        root.addView(card, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12) })
        val state = breakRemote.data
        if (breakRemote.state == "ready" && state?.staffLinked == true) {
            val active = state.activeStart != null
            root.addView(btn(if (active) "Завершить перерыв" else "Начать перерыв", if (active) "primary" else "ghost") {
                if (!breakBusy) {
                    breakBusy = true
                    Thread {
                        val res = if (active) ShiftApi.endBreak() else ShiftApi.startBreak()
                        runOnUiThread {
                            breakBusy = false
                            when (res) {
                                is ShiftApi.Res.Ok -> {
                                    breakRemote.data = res.value; breakRemote.state = "ready"; breakRemote.key = key
                                    toastMsg(if (active) "Перерыв завершён" else "Перерыв начат")
                                    safeRender()
                                }
                                is ShiftApi.Res.Fail -> toastMsg(res.message)
                            }
                        }
                    }.start()
                }
            }, LinearLayout.LayoutParams(MATCH, dp(52)).apply { bottomMargin = dp(8) })
        }
        if (breakRemote.state != "loading") root.addView(btn("Обновить", "ghost") {
            ensureLoaded(breakRemote, key, true, { false }, { ShiftApi.breakState() }); safeRender()
        }, LinearLayout.LayoutParams(MATCH, dp(44)))
        root.addView(TextView(this).apply {
            text = "Рекомендация рассчитывается сервером по загрузке точки. Начало и завершение перерыва фиксируются на сервере."
            textSize = 10.5f; setTextColor(UiKit.MUTED); setPadding(0, dp(12), 0, 0)
        })
    }

    /**
     * Закрытие смены: только напоминание, фискальное закрытие — штатный Эвотор.
     */
    private fun renderShiftClose() {
        root.addView(shiftLocalBack("Назад к смене") { shiftView = "home" }, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10) })
        val isOpen = shiftOpenState()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(18))
            background = rounded(WHITE, 16, LINE)
        }
        card.addView(TextView(this).apply { text = "Закрытие смены"; textSize = 18f; setOnest(true); setTextColor(INK) })
        card.addView(TextView(this).apply {
            text = "Закрытие смены проводит Эвотор: будет снят и напечатан Z-отчёт. После закрытия приём заказов недоступен до следующего открытия."
            textSize = 12.5f; setTextColor(UiKit.MUTED); setPadding(0, dp(10), 0, 0)
        })
        card.addView(TextView(this).apply {
            text = "Перед закрытием проверьте: чеки отправлены, наличные сверены, перерыв завершён."
            textSize = 12f; setTextColor(UiKit.INK_2); setPadding(0, dp(10), 0, 0)
        })
        if (isOpen == false) {
            card.addView(TextView(this).apply { text = "Смена уже закрыта."; textSize = 12f; setTextColor(UiKit.WARN); setPadding(0, dp(10), 0, 0) })
        }
        root.addView(card, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(14) })
        root.addView(TextView(this).apply {
            text = "Закрыть смену (Z-отчёт)"
            textSize = 13f; setOnest(true); gravity = Gravity.CENTER; setTextColor(WHITE)
            background = rounded(BRAND, 14, null); isClickable = true
            setOnClickListener {
                if (isOpen != true) { toastMsg("Смена не открыта или статус неизвестен"); return@setOnClickListener }
                if (shiftBusy) return@setOnClickListener
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Закрыть смену?")
                    .setMessage("Эвотор снимет Z-отчёт. После закрытия продажи будут недоступны до открытия новой смены.")
                    .setPositiveButton("Закрыть смену") { _, _ ->
                        shiftBusy = true
                        ru.sixthcup.evotor.shift.EvotorShift.closeShiftZ(this@MainActivity) { e ->
                            shiftBusy = false
                            toastMsg(e ?: "Смена закрыта, Z-отчёт напечатан")
                            loadShiftInfo()
                            summaryRemote.state = "idle"; summaryRemote.key = null
                        }
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
        }, LinearLayout.LayoutParams(MATCH, dp(52)))
    }

    // ── Очередь бариста (локально на терминале) ──

    private val queueHandler = Handler(Looper.getMainLooper())
    private val queueTick = object : Runnable {
        override fun run() {
            if (screen == Screen.QUEUE) { safeRender(); queueHandler.postDelayed(this, 30_000L) }
        }
    }
    private fun startQueueTicker() { queueHandler.removeCallbacks(queueTick); queueHandler.postDelayed(queueTick, 30_000L) }
    private fun stopQueueTicker() { queueHandler.removeCallbacks(queueTick) }

    private fun hhmm(t: Long): String = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(t))

    private fun agoText(t: Long): String {
        val min = ((System.currentTimeMillis() - t) / 60_000L).toInt().coerceAtLeast(0)
        return if (min < 1) "только что" else if (min < 60) "$min мин назад" else "${min / 60} ч назад"
    }

    /** Компактный индикатор в шапке: часы + номера «готовится», галочка + номера «готов». Пусто → нет индикатора. */
    private fun queueIndicator(): View? {
        val all = try { OrderQueueStore.load(this) } catch (_: Throwable) { emptyList() }
        val prep = QueueOps.preparing(all, OrderQueueStore.showPending(this))
        val ready = QueueOps.ready(all)
        if (prep.isEmpty() && ready.isEmpty()) return null
        fun nums(l: List<QueueOrder>): String {
            val shown = l.take(3).joinToString(" ") { it.label }
            return if (l.size > 3) "$shown +${l.size - 3}" else shown
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11), 0, dp(11), 0)
            background = rounded(WHITE, 999, LINE)
            isClickable = true
            isFocusable = true
            contentDescription = "Очередь заказов"
            setOnClickListener { screen = Screen.QUEUE; safeRender() }
        }
        fun part(res: Int, color: Int, text: String) {
            box.addView(icon(this, res, 14f, color), LinearLayout.LayoutParams(dp(14), dp(14)))
            box.addView(TextView(this).apply {
                this.text = text; textSize = 11f; weight(Fonts.STRONG); setTextColor(color); maxLines = 1
                setPadding(dp(4), 0, dp(8), 0)
            })
        }
        if (prep.isNotEmpty()) part(R.drawable.ic_clock, INK, nums(prep))
        if (ready.isNotEmpty()) part(R.drawable.ic_check, UiKit.SUCCESS, nums(ready))
        return box
    }

    /**
     * Post-pay: что бариста/гость видит сразу после закрытия чека — номер заказа и состояние карты.
     * Фискальный пайплайн Эвотора не участвует: только наш экран.
     */
    private fun renderPostPay() {
        topBar.removeAllViews()
        topBar.setPadding(dp(12), dp(10), dp(12), dp(8))
        val order = postPayOrder
        // Номер очереди выдаёт сервер при создании kitchen-заказа; до ответа — номер локальной очереди.
        val kitchen = KitchenQueue.last()
        val queueNumber = kitchen?.queueNumber ?: order?.label
        root.addView(TextView(this).apply {
            text = "ЧЕК ЗАКРЫТ"
            textSize = 10f
            letterSpacing = 0.16f
            weight(Fonts.SEMIBOLD)
            setTextColor(UiKit.MUTED)
        })
        root.addView(TextView(this).apply {
            text = queueNumber?.let { "Заказ № $it" } ?: "Заказ принят"
            textSize = 32f
            weight(Fonts.STRONG)
            letterSpacing = -0.02f
            setTextColor(INK)
            setPadding(0, dp(6), 0, 0)
        })
        if (order != null) {
            root.addView(TextView(this).apply {
                val items = order.items.joinToString(", ")
                text = if (items.length > 90) items.take(90) + "…" else items
                textSize = 11.5f
                setTextColor(UiKit.INK_2)
                setPadding(0, dp(6), 0, 0)
            })
            root.addView(TextView(this).apply {
                text = rub(order.totalRub)
                textSize = 10.5f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(4), 0, 0)
            })
        }
        if (kitchen != null) {
            root.addView(TextView(this).apply {
                text = if (kitchen.done) "Готово — можно забирать" else "Готовится у бариста"
                textSize = 11f
                weight(Fonts.SEMIBOLD)
                setTextColor(if (kitchen.done) UiKit.SUCCESS else UiKit.MUTED)
                setPadding(0, dp(6), 0, 0)
            })
        }

        val card = CardSession.get(this)?.takeIf { it.code.isNotEmpty() }
        if (card != null) {
            root.addView(buildCartLoyalty(card), LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) })
            val p = CardProgress.of(card)
            if (p.giftAvailable || p.cashbackKopecks > 0) {
                root.addView(TextView(this).apply {
                    text = when {
                        p.giftAvailable && p.kind == "code" && !CardSession.isPhoneCard(card) ->
                            "Подарок и бонусы останутся на карте: списание — по QR."
                        p.giftAvailable && CardSession.isPhoneCard(card) ->
                            "Подарок остался на карте — можно применить при следующей покупке."
                        p.giftAvailable -> "Подарок остался на карте — покажите QR на следующей покупке."
                        else -> "Бонусы на карте: ${p.cashbackKopecks / 100} ₽."
                    }
                    textSize = 10.5f
                    setTextColor(UiKit.MUTED)
                    setPadding(0, dp(8), 0, 0)
                })
            }
            if (card.identifiedBy == "PHONE") {
                root.addView(TextView(this).apply {
                    text = "Бонусы за покупку появятся в течение нескольких минут."
                    textSize = 10f
                    setTextColor(UiKit.MUTED)
                    setPadding(0, dp(6), 0, 0)
                })
            }
        } else {
            root.addView(TextView(this).apply {
                text = "Карта не привязана — чашки и бонусы не начислены."
                textSize = 10.5f
                setTextColor(UiKit.MUTED)
                setPadding(0, dp(14), 0, 0)
            })
        }

        root.addView(button("К баристе", primary = true, heightDp = 48) {
            forgetCard()
            postPayOrder = null
            screen = Screen.QUEUE
            safeRender()
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(18) })
        root.addView(TextView(this).apply {
            text = "Новый заказ"
            textSize = 12f
            weight(Fonts.SEMIBOLD)
            gravity = Gravity.CENTER
            setTextColor(INK)
            isClickable = true
            isFocusable = true
            setPadding(0, dp(14), 0, dp(8))
            setOnClickListener {
                forgetCard()
                postPayOrder = null
                screen = Screen.ORDER
                safeRender()
            }
        }, LinearLayout.LayoutParams(MATCH, WRAP))
    }

    private fun renderQueue() {
        startQueueTicker()
        topBar.setPadding(dp(12), dp(10), dp(12), dp(8))
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(closeButtonBack("К заказам") { screen = Screen.ORDER; safeRender() })
        val all = try { OrderQueueStore.load(this) } catch (_: Throwable) { emptyList() }
        val prep = QueueOps.preparing(all, OrderQueueStore.showPending(this))
        val ready = QueueOps.ready(all)
        head.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        head.addView(TextView(this).apply {
            text = "Очередь"; textSize = 16f; weight(Fonts.STRONG); setTextColor(INK)
        })
        topBar.addView(head, LinearLayout.LayoutParams(MATCH, WRAP))

        // Последний kitchen-заказ: статус приходит от бариста (poll), а не с этого терминала.
        KitchenQueue.last()?.let { k ->
            root.addView(TextView(this).apply {
                val state = if (k.done) "готов" else "в работе у бариста"
                text = "Заказ № ${k.queueNumber} · $state"
                textSize = 11f
                weight(Fonts.SEMIBOLD)
                setTextColor(if (k.done) UiKit.SUCCESS else UiKit.MUTED)
                setPadding(dp(2), dp(8), 0, 0)
            })
        }

        fun section(title: String, count: Int) {
            root.addView(TextView(this).apply {
                text = "$title · $count"; textSize = 10f; letterSpacing = 0.1f; weight(Fonts.SEMIBOLD); setTextColor(UiKit.MUTED)
                setPadding(dp(2), dp(12), 0, dp(8))
            })
        }
        fun orderRow(o: QueueOrder, isReady: Boolean) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = rounded(WHITE, 14, LINE)
            }
            row.addView(TextView(this).apply {
                text = o.label; textSize = 26f; weight(Fonts.BOLD); gravity = Gravity.CENTER
                setTextColor(
                    when {
                        isReady -> UiKit.SUCCESS
                        o.isPending -> UiKit.MUTED
                        else -> WHITE
                    },
                )
                background = rounded(if (isReady) UiKit.SUCCESS_SOFT else if (o.isPending) UiKit.SURFACE_2 else INK, 12, null)
            }, LinearLayout.LayoutParams(dp(64), dp(56)).apply { rightMargin = dp(12) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply {
                text = o.items.joinToString(", ").ifBlank { "Заказ" }
                textSize = 12.5f; weight(Fonts.SEMIBOLD); setTextColor(INK); maxLines = 3; ellipsize = TextUtils.TruncateAt.END
            })
            col.addView(TextView(this).apply {
                text = when {
                    isReady -> "Готов в ${hhmm(o.readyAt ?: o.createdAt)} · скроется через ${QueueOps.READY_TTL_MS / 60_000L} мин"
                    o.isPending -> "Ждёт оплаты · ${hhmm(o.createdAt)} (номер после чека)"
                    else -> "${hhmm(o.createdAt)} · ${agoText(o.createdAt)}"
                }
                textSize = 10f; setTextColor(UiKit.MUTED); setPadding(0, dp(3), 0, 0)
            })
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            if (!o.isPending) {
                val action = if (isReady) btn("В работу", "ghost") {
                    OrderQueueStore.reopen(this@MainActivity, o.number); safeRender()
                } else btn("Готово", "primary") {
                    OrderQueueStore.markReady(this@MainActivity, o.number); safeRender()
                }
                row.addView(action, LinearLayout.LayoutParams(WRAP, dp(48)).apply { leftMargin = dp(10) })
            }
            row.addView(TextView(this).apply {
                text = "✕"; textSize = 13f; gravity = Gravity.CENTER
                setTextColor(UiKit.MUTED); contentDescription = "Убрать из очереди"
                isClickable = true; isFocusable = true
                setPadding(dp(8), 0, dp(4), 0)
                setOnClickListener {
                    if (o.isPending) OrderQueueStore.removeById(this@MainActivity, o.id)
                    else OrderQueueStore.remove(this@MainActivity, o.number)
                    safeRender()
                }
            }, LinearLayout.LayoutParams(WRAP, dp(44)))
            root.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) })
        }

        section("В РАБОТЕ", prep.size)
        if (prep.isEmpty()) root.addView(TextView(this).apply {
            text = "Нет заказов в работе. Номер появится после подтверждения оплаты."
            textSize = 12f; setTextColor(UiKit.MUTED); setPadding(dp(2), 0, 0, dp(8))
        })
        prep.forEach { orderRow(it, false) }
        if (ready.isNotEmpty()) {
            section("ГОТОВЫ", ready.size)
            ready.forEach { orderRow(it, true) }
        }
        root.addView(TextView(this).apply {
            text = "Очередь хранится на этом терминале. Готовые заказы скрываются через ${QueueOps.READY_TTL_MS / 60_000L} мин."
            textSize = 10f; setTextColor(UiKit.MUTED); setPadding(dp(2), dp(8), 0, 0)
        })
    }

    // ───────────────────────── view-хелперы ─────────────────────────

    /**
     * `.sheet`: скругление сверху 24, скрим rgba(23,20,15,.42), на 7″/10″ — колонка ≤ 520/560 по центру.
     * Контент листа сам задаёт белый фон; подложку BottomSheet делаем прозрачной, чтобы углы были круглыми.
     */
    private fun styleSheet(dialog: BottomSheetDialog) {
        val r = dp(24).toFloat()
        dialog.window?.setDimAmount(0.42f)
        val m = Ds.mode(this)
        if (m != Ds.Mode.M5) {
            val w = dp(if (m == Ds.Mode.M10) 560 else 520)
            dialog.window?.setLayout(w, ViewGroup.LayoutParams.MATCH_PARENT)
            dialog.window?.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        }
        dialog.setOnShowListener {
            val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet) ?: return@setOnShowListener
            sheet.background = GradientDrawable().apply { setColor(WHITE); cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) }
            sheet.clipToOutline = true
        }
    }

    /** Иконка из res/drawable с цветом и размером в dp — для compound drawables. */
    private fun tinted(res: Int, color: Int, sizeDp: Int): android.graphics.drawable.Drawable {
        val d = androidx.core.content.ContextCompat.getDrawable(this, res)!!.mutate()
        androidx.core.graphics.drawable.DrawableCompat.setTint(d, color)
        d.setBounds(0, 0, dp(sizeDp), dp(sizeDp))
        return d
    }

    /** `.sheet-close`: круг 44, фон surface-2, иконка ✕ 15. */
    private fun closeButton(desc: String, onClick: () -> Unit): View = FrameLayout(this).apply {
        background = rounded(UiKit.SURFACE_2, 22, null)
        isClickable = true
        isFocusable = true
        contentDescription = desc
        addView(icon(this@MainActivity, R.drawable.ic_close, 15f, UiKit.INK_2), FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER))
        setOnClickListener { onClick() }
    }

    /** Фон с 1-dp линией сверху (`border-top: 1px solid var(--line)`). */
    private fun topBorder(color: Int): android.graphics.drawable.Drawable {
        val line = android.graphics.drawable.ColorDrawable(LINE)
        val fill = android.graphics.drawable.ColorDrawable(color)
        return android.graphics.drawable.LayerDrawable(arrayOf(line, fill)).apply { setLayerInset(1, 0, dp(1), 0, 0) }
    }

    private fun text(t: String, sp: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = t; textSize = sp; setTextColor(color); if (bold) setOnest(true)
    }

    private fun button(label: String, primary: Boolean, heightDp: Int, onClick: () -> Unit) = Button(this).apply {
        text = label; textSize = 16f; transformationMethod = null; minHeight = dp(heightDp); minimumHeight = dp(heightDp)
        if (primary) { background = rounded(BRAND, 16, BRAND); setTextColor(WHITE) } else { background = rounded(WHITE, 16, LINE); setTextColor(BRAND) }
        setOnClickListener { onClick() }
    }

    private fun banner(t: String, kind: Kind, sp: Float = 16f): TextView {
        val (bg, fg) = when (kind) {
            Kind.ERROR -> 0xFFFDECEA.toInt() to 0xFF8C1D18.toInt()
            Kind.WARN -> 0xFFFFF4D6.toInt() to 0xFF6B4700.toInt()
            Kind.INFO -> 0xFFEEF4FF.toInt() to 0xFF002FA7.toInt()
            Kind.OK -> 0xFFE6F4EC.toInt() to 0xFF1E6B4A.toInt()
        }
        return TextView(this).apply {
            text = t; textSize = sp; setTextColor(fg); background = rounded(bg, 12, null)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(8) }
        }
    }

    private fun rounded(color: Int, radiusDp: Int, stroke: Int?) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radiusDp).toFloat(); if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun rub(v: BigDecimal): String {
        val s = v.setScale(2, RoundingMode.HALF_UP)
        return (if (s.remainder(BigDecimal.ONE).signum() == 0) s.toBigInteger().toString() else s.toPlainString()) + " ₽"
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ───────────────────────── жизненный цикл ─────────────────────────

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) loadShiftInfo()
        startCardPoll()
        try {
            val f = IntentFilter().apply {
                addAction(ScannerReceiver.ACTION_INTERNAL_SCAN)
                addAction(ScannerReceiver.ACTION_SCANNED) // official Evotor barcode broadcast
            }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(scanReceiver, f, RECEIVER_NOT_EXPORTED)
            else @Suppress("UnspecifiedRegisterReceiverFlag") registerReceiver(scanReceiver, f)
        } catch (_: Throwable) {}
        // Очередь предзаказов: первый запрос сразу, дальше раз в 10 с до onPause.
        startOrdersPoll()
        // Статус kitchen-заказа (бариста отмечает «исполнен») — реже, раз в 20 с.
        startKitchenPoll()
        // Корзину могли пополнить на экране предзаказа — полоса и суммы должны обновиться.
        if (::root.isInitialized) onCartChanged()
        // Сбой скидки не теряем: причина уже в логе сервиса, кассиру — понятное сообщение.
        DiscountFailure.take(this)?.let { reason ->
            notice = DiscountFailure.cashierText(reason)
            noticeKind = Kind.WARN
            if (::root.isInitialized) safeRender()
        }
        // Drain scan that arrived while we were paused / before register.
        ScannerHub.poll()?.let { code -> handler.post { if (!isFinishing && !isDestroyed) handleScannedCode(code) } }
        // Вернулись с экрана оплаты: показываем явное подтверждение результата (состояние хранится на диске).
        if (::root.isInitialized && PendingPayment.active(this)) {
            // Вернулись с экрана оплаты Эвотор.
            val receiptProbe = try {
                Pair(true, ReceiptApi.getReceipt(this, Receipt.Type.SELL) != null)
            } catch (_: Throwable) {
                Pair(false, null)
            }
            val sellOpen = receiptProbe.second
            // Печать — единственный доступный APK признак состоявшейся продажи: отменённый
            // или аннулированный чек не печатается, поэтому PrintExtra для него не срабатывает.
            val printedAt = SaleConfirmStore.printedAt(this)
            val salePrinted = printedAt > 0L && printedAt >= PendingPayment.startedAt(this) - 1_000L
            when {
                sellOpen == true -> {
                    // Чек продажи ещё открыт — оплата отменена/не завершена, корзину оставляем.
                    cancelPendingOrder()
                    CheckoutChoice.clear(this)
                    PendingPayment.clear(this)
                    screen = Screen.ORDER
                    safeRender()
                }
                sellOpen == null -> {
                    // A-10: ошибка чтения чека — это не отмена оплаты. Не удаляем PENDING
                    // и не трогаем PendingPayment, иначе заказ потеряется при сбое ReceiptApi.
                    Log.w(TAG, "pending_probe_error keep_pending=1")
                    notice = "Не удалось проверить чек в Эвоторе. Повторите позже."
                    noticeKind = Kind.WARN
                    screen = Screen.ORDER
                    safeRender()
                }
                salePrinted -> {
                    // Чек закрыт (оплата завершена или чек аннулирован после оплаты) → очередь, корзина чистая.
                    // Предзаказ, подтянутый в этот чек, помечаем оплаченным — один раз на успешную продажу.
                    val pulledOrder = PreorderPullSession.orderId()
                    val pulledInCart = pulledOrder != null &&
                        Cart.all().any { it.cartKey.startsWith("pre:$pulledOrder:") }
                    // Kitchen-заказ создаётся в ЕДИНОЙ точке: оплата подтверждена (SELL закрыт).
                    // Состав фиксирован, продажа уже состоялась — сеть не может её откатить.
                    // Предзаказ, подтянутый в чек, в очереди уже есть: второй раз не создаём.
                    val pendingId = OrderQueueStore.pendingId(this)
                    val kitchenItems = if (pulledInCart) emptyList() else KitchenItems.fromCart(Cart.all())
                    val kitchenTotal = cartTotalRub()
                    val done = confirmPendingOrder()
                    if (pulledInCart && pulledOrder != null) {
                        // paid — только если чек реально напечатан: аннул/отмена печати не дают.
                        val printed = SaleConfirmStore.printedFor(this, pulledOrder)
                        if (PreorderPaid.shouldMarkSalePaid(printed, pulledOrder)) {
                            markPreorderPaid(pulledOrder)
                        } else {
                            Log.w(
                                TAG,
                                "preorder_paid_skipped order=${pulledOrder.take(8)} reason=no_print_signal",
                            )
                            PreorderPullSession.clear()
                        }
                        SaleConfirmStore.clear(this)
                    } else if (pulledOrder != null) {
                        // Состав предзаказа больше не в чеке — связь устарела, не тащим её дальше.
                        Log.i(TAG, "preorder_session_dropped order=${pulledOrder.take(8)}")
                        PreorderPullSession.clear()
                        SaleConfirmStore.clear(this)
                    }
                    Cart.clear()
                    // Чек закрыт: выбор льгот больше не нужен (чистим здесь, а не в сервисе скидки).
                    CheckoutChoice.clear(this)
                    PendingPayment.clear(this)
                    // Номер и состояние карты показываем сразу после оплаты (post-pay).
                    postPayOrder = done
                    screen = if (done != null) Screen.POSTPAY else Screen.QUEUE
                    // Без post-pay экрана карта больше не нужна: следующий гость начинает с чистого листа.
                    if (done == null) forgetCard()
                    // Kitchen: бариста должен увидеть заказ. Ошибка API продажу не откатывает.
                    if (pendingId != null && kitchenItems.isNotEmpty()) {
                        createKitchenOrderAsync(pendingId, kitchenItems, kitchenTotal)
                    }
                    // Чашки появятся у гостя только после poll на backend — тянем свежие данные.
                    refreshCardAsync()
                    safeRender()
                }
                else -> {
                    // Черновик исчез, но сигнала печати нет: это могла быть отмена/сброс чека в POS,
                    // а не оплата. Корзину НЕ чистим и заказ НЕ подтверждаем — иначе продажа «теряется».
                    Log.w(
                        TAG,
                        "pending_resolve sellOpen=false cartLines=${Cart.count()} reason=no_print_signal",
                    )
                    PendingPayment.clear(this)
                    notice = "Чек не подтверждён: в Эвоторе он закрыт без печати. " +
                        "Позиции сохранены — проверьте чек и повторите «В чек»."
                    noticeKind = Kind.WARN
                    screen = Screen.ORDER
                    safeRender()
                }
            }
        }
        // Каталог/цены не должны «залёживаться» на кассе, которая днями не закрывает приложение.
        // Фоновое обновление не чаще раза в 60 с (п.6 контракта) — гейт внутри loadProducts.
        if (::root.isInitialized) loadProducts(userInitiated = false)
        retryOutboxTasks()
    }

    private fun retryOutboxTasks() {
        for (task in PendingOutbox.list(this)) {
            when (task.type) {
                "mark_paid" -> task.payload.optString("orderId").takeIf { it.isNotBlank() }?.let { orderId ->
                    if (!paidInFlight.contains(orderId)) markPreorderPaid(orderId)
                }
                "kitchen" -> thread(name = "kitchen-outbox") {
                    val clientId = task.payload.optString("clientOrderId")
                    val store = task.payload.optString("storeUuid")
                    if (clientId.isBlank() || store.isBlank()) { PendingOutbox.remove(this, task.id); return@thread }
                    val created = try {
                        KitchenQueue.createWithRetry(
                            clientOrderId = clientId,
                            storeUuid = store,
                            lines = PendingOutbox.kitchenLines(task),
                            totalKopecks = task.payload.optLong("totalKopecks"),
                            queueOrderId = task.payload.optString("queueOrderId").takeIf { it.isNotBlank() && it != "null" },
                        ) { message -> Log.w(TAG, message) }
                    } catch (t: Throwable) { Log.w(TAG, "kitchen_outbox_failed", t); null }
                    if (created != null) {
                        PendingOutbox.remove(this, task.id)
                        KitchenCheckout.forget()
                        runOnUiThread { if (::root.isInitialized && !isFinishing) safeRender() }
                    } else if (!PendingOutbox.bumpAttempt(this, task.id)) {
                        Log.e(TAG, "kitchen_outbox_dead_letter task=${task.id}")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        preflightGen++
        super.onDestroy()
    }

    override fun onPause() {
        // Экран не виден — сервер больше не опрашиваем (опрос возобновится в onResume).
        stopCardPoll()
        stopOrdersPoll()
        stopKitchenPoll()
        DeviceLog.flushNow()
        try { unregisterReceiver(scanReceiver) } catch (_: Exception) {}
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        DeviceLog.info("back", JSONObject().put("screen", screen.name))
        when (screen) {
            Screen.ORDER -> {
                notice = null
                cardScreenRefreshed = CardScreenRefreshGate.onLeave()
                screen = Screen.CARD
                safeRender()
            }
            Screen.SHIFT -> { screen = Screen.ORDER; safeRender() }
            Screen.POSTPAY -> {
                forgetCard()
                postPayOrder = null
                screen = Screen.QUEUE
                safeRender()
            }
            Screen.QUEUE -> { screen = Screen.ORDER; safeRender() }
            Screen.CARD -> super.onBackPressed()
        }
    }

    private companion object {
        const val TAG = "SixthCup"
        const val GROUP_COMBOS = "@combos"
        /** Фоновое обновление каталога (onResume) — не чаще 5 мин; ручной refresh без гейта. */
        const val CATALOG_REFRESH_MS = 5 * 60 * 1000L
        /** Быстрый повтор каталога после ошибки: не ждём полные 5 мин на слабой сети. */
        const val CATALOG_RETRY_MS = 60 * 1000L
        /** Замок двойного тапа на плитку, когда сеть не нужна (FRESH кэш конфигурации). */
        const val FRESH_OPEN_LOCK_MS = 500L
        /** Лимит «можно несколько» для добавок из номенклатуры Эвотор (у них нет maxCount с backend). */
        const val EVOTOR_EXTRA_LIMIT = 99
        /**
         * Пауза перед вопросом о прерванном повторе: за это время кассир либо откроет
         * другую карточку (тогда диалог не показываем), либо экран успокоится.
         */
        const val REPEAT_INTERRUPT_DELAY_MS = 300L
        /** Опрос очереди предзаказов на главном экране (промпт 2.1: каждые 10 с). */
        const val ORDERS_POLL_MS = 10_000L
        /** Опрос статуса kitchen-заказа (бариста отмечает «исполнен» в своём приложении). */
        const val KITCHEN_POLL_MS = 20_000L
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        val BRAND = UiKit.BRAND
        val SOFT = UiKit.SOFT
        val PAGE = UiKit.PAGE
        val INK = UiKit.INK
        val HINT = UiKit.HINT
        val LINE = UiKit.LINE
        val WHITE = UiKit.WHITE
    }
}
