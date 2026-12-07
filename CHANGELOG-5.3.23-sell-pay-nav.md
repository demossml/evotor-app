# 5.3.23-sell-pay-nav (versionCode 182)

«В чек» должен открывать экран оплаты Эвотора с первого тапа; если чек уже открыт без оплаты —
тап восстанавливает переход, а не показывает тупиковый текст.

## Что изменено

- **Порядок на OK:** `startActivity(NavigationApi.createIntentForSellReceiptPayment())` —
  первым действием, затем `PendingPayment`, логи, снимки (`SellResultFlow`, `SellLauncher`).
- **Убрана заморозка UI:** ожидание номера очереди 1500 → **250 мс**, остаток догружается
  в фоне до печати (`requestQueueNumberBriefly`).
- **Залипший чек:** если `ReceiptApi.getReceipt(SELL) != null`, тап открывает оплату этого
  чека (`blocked_open_receipt action=resume_payment`), текст — подсказка.
- **Ошибка навигации:** чек открыт ⇒ продажа не считается провалом; кассир видит
  предупреждение (`Outcome.warning`), состояние оплаты фиксируется.
- **Логи:** `SC_SELL ok`, `payment_intent_started`, `payment_intent_failed`, `fail reason=…`.

## Не тронуто

`printExtra`/слип бариста, `extras.sc`, скидки, налоги, uuid-правила, дефолты карточки,
`PrintGroup` не используется, `printDocument` — только после оплаты.

## Тесты и сборка

- `:app:testDebugUnitTest` — **714 / 0** (обновлён `SellResultFlowTest`);
- `lintDebug`, `assembleRelease` — успешно;
- APK: `dist/sixthcup-evotor-5.3.23-sell-pay-nav-vc182.apk`.

Разбор baseline — `STEP-0-SELL-NAV.md`, итог — `IMPLEMENTATION-SELL-PAYMENT-NAV-REPORT.md`.
