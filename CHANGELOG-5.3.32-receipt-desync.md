# CHANGELOG 5.3.32 — рассинхрон «позиция уже в чеке, а чек пустой» (vc 191)

Основание: `docs/RESEARCH-ALREADY-IN-RECEIPT.md` (коммит `b6dca7b`).

Версия: `versionCode = 191`, `versionName = "5.3.32-receipt-desync"`.

## P0 — пустой черновик чека больше не блокирует продажу

`MainActivity.sendReceipt` (было ~4631–4644):

- читаем черновик и **его состав**: `ReceiptApi.getReceipt(SELL)?.getPositions()`.
- `positions > 0` → прежнее поведение, но текст уточнён:
  «В Эвоторе уже открыт чек **с позициями**. Закройте его и повторите.»
  Лог: `receipt_precheck blocked reason=open_receipt_filled positions=N`.
- `positions == 0` → **не блокируем**: позиции уходят в `OpenSellReceiptCommand`
  (команда принимает список изменений и дополняет открытый чек).
  Лог: `receipt_precheck empty_draft=true positions=0`.

Важно: в integration-library v0.6.27 `positions` объявлен **функцией**
(`getPositions()`), а не свойством — иначе Kotlin не компилирует обращение.

## P2 — тексты «уже в чеке» → «уже в корзине»

Речь о состоянии **корзины приложения**, а не фискального чека:

- `data/PreorderPull.kt` — «Позиции уже в корзине: …», «Уже в корзине: …»;
- `ui/orders/OrderDetailActivity.kt` — заголовок диалога «Позиции уже в корзине»;
- `ui/MainActivity.kt` — «В корзине уже N порц. …», маркер «предзаказ в корзине» /
  «заказ N в корзине»;
- тесты `PreorderPullTest` обновлены под новые тексты.

## P1 — защита от ложного «продано»

`MainActivity.onResume` (блок `PendingPayment.active`):

Раньше исчезновение черновика (`getReceipt == null`) считалось фактом оплаты: корзина
очищалась, заказ подтверждался, создавался kitchen-заказ.

Теперь успех требует **сигнала печати**:

- `SaleConfirmStore.markPrinted` всегда пишет `printed_at` (раньше при продаже без
  предзаказа стор просто очищался) → новый `SaleConfirmStore.printedAt(ctx)`;
- `PendingPayment.startedAt(ctx)` — момент открытия чека на оплату;
- условие успеха: `printedAt > 0 && printedAt >= startedAt - 1000`.

Если черновик исчез, а печати не было:

- корзина **не чистится**, заказ **не подтверждается**, kitchen-заказ не создаётся;
- лог: `pending_resolve sellOpen=false cartLines=N reason=no_print_signal`;
- кассиру: «Чек не подтверждён: в Эвоторе он закрыт без печати. Позиции сохранены —
  проверьте чек и повторите «В чек».»

⚠️ Ограничение: если на кассе продажи идут **без печати** (только электронный чек),
сигнала `PrintExtra` не будет — корзина останется, кассир очистит её вручную.
Это осознанный выбор в пользу «не потерять продажу»; проверить на терминале.

## P3 — уменьшение гонки

`SellLauncher.openSellReceipt` — непосредственно перед `OpenSellReceiptCommand.process(...)`
черновик читается повторно (после ожидания номера очереди):

- `receipt_race_detected positions=N` — черновик появился и в нём есть позиции;
- `receipt_race_empty_draft positions=0` — появился пустой черновик (не блокируем).

Поведение не меняется — только диагностика.

## Что не трогали

`P4` (единый `ReceiptSession`) не делали. Бизнес-логика предзаказов (кроме текстов),
`extras`, скидки, печать номеров, `PrintGroup` — без изменений. Существующие проверки
безопасности (`ReceiptValidator`, проверка номенклатуры, номер очереди) сохранены.

## Проверки

- `:app:testDebugUnitTest` — **686 тестов, 0 падений**;
- `:app:lintDebug` — успешно;
- `:app:assembleRelease` — успешно.

## APK

- `dist/sixthcup-evotor-5.3.32-receipt-desync-vc191.apk`
- копия: `~/Desktop/sixthcup-evotor-5.3.32-receipt-desync-vc191.apk`
- versionCode **191**, versionName `5.3.32-receipt-desync`
- подпись (debug) SHA-256 `3b9c4ed3cc64ae2ff93d8c0053ec34ce47bf2644a6f99edf28736424ba729b18`

## Новые метки в логах

| Метка | Где | Смысл |
|---|---|---|
| `receipt_precheck empty_draft=true positions=0` | MainActivity | пустой черновик, отправляем позиции |
| `receipt_precheck blocked reason=open_receipt_filled positions=N` | MainActivity | в черновике есть позиции, блокируем |
| `pending_resolve sellOpen=false cartLines=N reason=no_print_signal` | MainActivity | черновик закрыт без печати — корзину сохранили |
| `receipt_race_detected positions=N` / `receipt_race_empty_draft positions=0` | SellLauncher | гонка между проверкой и открытием чека |

## Что проверить на кассе

1. Пустой черновик в Эвоторе → «В чек» → позиции должны уйти, чек заполниться
   (в логе `receipt_precheck empty_draft=true`).
2. Обычная продажа с нуля → чек → оплата → возврат: корзина очищается, номер и
   post-pay экран как раньше.
3. Отмена черновика вручную → вернуться в кассу: корзина **не** очищается,
   в логе `pending_resolve … reason=no_print_signal`.
4. Предзаказ: повторное «В чек» → «Позиции уже в корзине: …», дублей нет.
