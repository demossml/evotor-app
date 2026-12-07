# 5.3.22-payment-fix (versionCode 181)

Три бага после сборки print-slips: молчаливый путь в оплату Эвотора, дефолты молока/«без допов»
в карточке и отладочная панель на листе товара. Печать не удалена и не стоит на пути оплаты.

## BUG A — экран оплаты

- Причина: `OpenSellReceiptCommand.process()` при пустом списке обработчиков **не вызывает callback**
  (`convertImplicitIntentToExplicitIntent` → empty → return). Касса оставалась с `sendingReceipt=true`
  без экрана оплаты и без сообщения.
- Добавлено: пред-проверка обработчика `openReceipt`, таймаут «нет ответа» 8 с, единая точка
  `SellResultFlow.outcome` (OK ⇒ только `NavigationApi.createIntentForSellReceiptPayment()`).
- Логи `SC_SELL`: `send`, `ok → payment navigation`, `fail`, `blocked reason=…`, `no_callback`.

## BUG B — дефолты sheet

- `ToppingRules.defaultOf`: `isDefault` → обязательный zero-option → **любой** zero-option.
  «Обычное молоко» и «Без сиропа» предвыбираются, в чек не идут.
- `ChoiceDefaults.pick`: сохранённый выбор → `isDefault` → «Без …» (по границе слова).
- Платная обязательная опция не предвыбирается.

## BUG C — отладка

- `ConfigSheetDebug.SHOW_CONFIG_SHEET` больше не константа `true`.
- Панель по умолчанию выключена; включается только в debug через «Ещё → Сервис» (`DebugFlags`).

## Тесты и сборка

- `:app:testDebugUnitTest` — **714 / 0**;
- `lintDebug`, `assembleRelease` — успешно;
- APK: `dist/sixthcup-evotor-5.3.22-payment-fix-vc181.apk`.

Подробности и до/после порядка вызовов — `IMPLEMENTATION-SELL-PAYMENT-FIX-REPORT.md`.
