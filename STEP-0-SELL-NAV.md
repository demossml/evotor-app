# STEP-0 — baseline «В чек» → оплата Эвотор

Только чтение. Зафиксировано до правок (сборка 181, HEAD `b179829`).

## 1. Версия и HEAD

- versionCode **181**, versionName **5.3.22-payment-fix** (на момент baseline)
- HEAD: `b179829 feat(kitchen): create barista queue order after confirmed sale` (2026-11-22)
- последний известный рабочий APK: `dist/sixthcup-evotor-5.3.19-kitchen-queue-vc178.apk` = тот же HEAD

## 2. Точный путь

```
CTA «В чек» (нижняя панель / футер корзины)
  → showUpsellThenReceipt(card)            MainActivity
  → openLoyaltyOrSend(card)                MainActivity
  → sendChosen()                           MainActivity
  → sendReceipt(free, spend, cb, voucher)  MainActivity
      ├─ ReceiptApi.getReceipt(SELL) != null → «уже открыт» и return
      ├─ ReceiptValidator.validate
      ├─ InventoryApi.getProductByUuid (проверка номенклатуры)
      ├─ requestQueueNumberBlocking()      ← ожидание 1500 мс на main
      └─ SellLauncher.openSellReceipt(...)
           → PrintSnapshotStore.save
           → convertImplicitIntentToExplicitIntent (pre-check)
           → OpenSellReceiptCommand.process(activity, callback)
                └ callback (main handler):
                     OK → startActivity(NavigationApi.createIntentForSellReceiptPayment())
                          → PendingPayment.set → onDone(ok)
                     иначе → onDone(fail)
```

## 3. Блокировки главного потока до `process`

| Место | Длительность |
|---|---|
| `requestQueueNumberBlocking` → `CountDownLatch.await(1500 ms)` | до **1500 мс** |
| всё остальное (валидатор, поиск товаров) | десятки мс |

То есть перед открытием чека UI замирает до 1.5 с — кассир видит «нажал и ничего».

## 4. Diff с рабочим vc178

`git diff b179829..HEAD -- SellLauncher.kt MainActivity.kt` — HEAD == 178, поэтому сравнивался
рабочий каталог (180/181):

| Изменение | Влияет на навигацию? |
|---|---|
| `PrintSnapshotStore.save` перед `process` | нет (локальная запись, до process) |
| `ReceiptPrintExtraService` (Top+Summary) | нет (срабатывает при печати чека) |
| `SixthCupApp`: `DeviceServiceConnector.startInitConnections` | нет (bind сервиса оборудования) |
| `SellLauncher`: pre-check обработчика, таймаут 8 с, `SellResultFlow` | сама навигация не менялась |
| UI-редизайн (незакоммиченный): цвета/радиусы нижней панели | нет (только оформление) |

**Сам вызов `activity.startActivity(NavigationApi.createIntentForSellReceiptPayment())` идентичен
178.** Значит регресс — не в строке навигации, а в том, **когда** она выполняется (фон/фокус).

## 5. Манифест

- `git diff HEAD -- AndroidManifest.xml` — **пусто**.
- Приложение не объявляет обработчиков `evotor.intent.action.payment.SELL` (перехватить нечем).
- `printExtra`-сервис был уже в 178 (номер заказа), не сегодняшнее изменение.
- `PrintGroup` / «два указа» не используются.

## 6. Вывод STEP-0 и выбранный primary

- Навигация вызывается уже **первой** в OK-callback; печать/kitchen стоят позже.
- Единственная реальная задержка до навигации — **1.5 с block на main** и возможный уход
  нашей Activity в фон, пока POS показывает открытый чек (Android 10+ блокирует фоновые старты).
- Primary: **P1** (жёсткий порядок: navigate → состояние) + **P2** (убрать 1.5 с) +
  **STEP-4** (открытый чек без оплаты должен чиниться одним тапом, а не текстом).
- **P3** (callback не приходит) не трогаем до логов: pre-check и таймаут уже дают диагностику.
