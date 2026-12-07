# IMPLEMENTATION — «В чек» → экран оплаты Эвотор

Версия: **versionCode 182 / 5.3.23-sell-pay-nav**
APK: `dist/sixthcup-evotor-5.3.23-sell-pay-nav-vc182.apk`
Baseline и разбор — `STEP-0-SELL-NAV.md`.

```
Root cause chosen: P1 (порядок navigate → состояние) + P2 (main-thread 1500 → 250 мс)
                   + STEP-4 (залипший SELL восстанавливается одним тапом)
Diff vs vc178 navigation: сам вызов startActivity(payment) не менялся;
                          добавлен жёсткий порядок и диагностика
Blocking removed: yes — 1500 мс → 250 мс, остаток номера догружается в фоне
startActivity order relative to process OK: первым действием, до PendingPayment/логов/снимков
Tests: 714 / 0
versionCode: 182
```

## Что изменено

| # | Что | Где |
|---|---|---|
| 1 | На OK первым действием — `startActivity(payment)`, затем состояние | `SellResultFlow`, `SellLauncher` |
| 2 | Логи `SC_SELL ok` → `payment_intent_started`; ошибка — `payment_intent_failed` | `SellLauncher` |
| 3 | Ожидание номера очереди 1500 → **250 мс**, поздний ответ догружается в фоне | `MainActivity.requestQueueNumberBriefly` |
| 4 | Открытый чек без оплаты: тап открывает оплату Эвотора + понятный текст | `MainActivity.sendReceipt` |
| 5 | Чек открыт, но оплата не стартовала → `ok=true` + предупреждение кассиру (не «провал») | `SellLauncher.Outcome.warning` |
| 6 | Логи `blocked_open_receipt action=resume_payment`, `resume_payment_failed` | `MainActivity` |

## Порядок на OK (как теперь)

```
future.result == OK
  → Log "SC_SELL ok"
  → activity.startActivity(NavigationApi.createIntentForSellReceiptPayment())
  → Log "SC_SELL payment_intent_started"
  → PendingPayment.set
  → Log "positions_sent/extras_written"
  → onDone(ok)
```

Печать бариста (`printDocument`) и kitchen create по-прежнему **после** возврата с оплаты
(`onResume`), между OK и навигацией их нет.

## Почему это должно чинить симптом

1. **Порядок и отсутствие блокировки.** Навигация больше не ждёт 1.5 с (и не застаёт Activity
   в фоне из-за замороженного главного потока).
2. **Восстановление.** Если первый раз экран оплаты всё же не появился, второй тап на
   «В чек» при открытом чеке **открывает оплату** (`createIntentForSellReceiptPayment`), а не
   только показывает текст «закройте чек».
3. **Диагностика.** Если навигация упала, это видно (`payment_intent_failed`) и кассир получает
   инструкцию; продажа при этом не отменяется.

## Логи приёмки

```
SC_SELL send positions=1 handler=…
SC_SELL ok
SC_SELL payment_intent_started
```

| Лог | Значение |
|---|---|
| `SC_SELL fail reason=…` | POS отказал в открытии чека |
| `SC_SELL payment_intent_failed …` | чек открыт, но экран оплаты не запустился |
| `SC_SELL blocked_open_receipt action=resume_payment` | был открытый чек — сразу открыли оплату |
| `SC_SELL resume_payment_failed …` | не удалось даже восстановить оплату |
| `queue_number_ready` / `queue_number_late` / `queue_number_skipped` | как отработал номер очереди (UI не ждёт) |

## Тесты

- `SellResultFlowTest` (обновлён): порядок `nav → state`; отказ POS не навигирует; **ошибка
  навигации ⇒ `ok=true` + warning**, состояние оплаты всё равно фиксируется.
- Полный прогон: **714 / 0**; `lintDebug` + `assembleRelease` — успешно.

## Ручной чек-лист

- [ ] Один тап «В чек» (валидная корзина) → экран оплаты POS
- [ ] При уже открытом чеке тап ведёт на оплату, текст — подсказка, а не тупик
- [ ] Оплата → возврат: очередь/слип/лояльность как в 181
- [ ] Корзина с молоком по умолчанию и без допов — не регрессировала
- [ ] `SC_SELL payment_intent_started` есть в logcat на успешной продаже

## Не тронуто

`printExtra`-сервис и слип бариста, `extras.sc`, скидки/налоги, правила uuid, upsell,
дефолты карточки, `PrintGroup` не используется.

## Если симптом останется

Если в logcat есть `payment_intent_started`, но нет строки `ActivityTaskManager: START …
evotor.intent.action.payment.SELL`, значит система блокирует запуск из фона. Следующий шаг —
проверить `shouldLockScreen = true` или запуск интента из POS-задачи; это отдельная правка по
логам, а не «наугад».
