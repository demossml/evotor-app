# IMPLEMENTATION — BUG A/B/C: оплата, дефолты sheet, отладочная панель

Версия: **versionCode 181 / 5.3.22-payment-fix**.
APK: `dist/sixthcup-evotor-5.3.22-payment-fix-vc181.apk` (подпись та же, ставится поверх 180).

Кода печати не удалял: `printExtra` и слип бариста на месте. Восстановлен предсказуемый путь
в оплату и убраны все места, где касса могла «молчать».

---

## BUG A — не открывался экран оплаты

### Найденная причина (не догадка)

`OpenSellReceiptCommand.process(...)` в integration-library:

```java
List<ComponentName> componentNameList =
    IntegrationManagerImpl.convertImplicitIntentToExplicitIntent(NAME, activity.getApplicationContext());
if (componentNameList == null || componentNameList.isEmpty()) {
    return;               // ← callback НЕ вызывается
}
```

Если POS не зарегистрировал обработчик `evo.v2.receipt.sell.openReceipt` (или список пуст),
`process()` просто выходит. В приложении это выглядело так: `sendingReceipt = true`, ни экрана
оплаты, ни сообщения — ровно симптом «чек как будто уходит, оплата не появляется».

Печать между OK и `NavigationApi` не стояла и не стоит: снимок для слипа сохраняется **до**
`process()`, сам слип печатается только после возврата с оплаты.

### До / после

**Было:**

```
save choice + snapshot
OpenSellReceiptCommand.process(...)
  └ callback:
      OK      → PendingPayment.set → startActivity(NavigationApi…) → log → onDone(true)
      не OK   → clear → onDone(false)
      нет callback (пустой список обработчиков / POS завис) → НИЧЕГО
```

**Стало:**

```
save choice + snapshot
pre-check: convertImplicitIntentToExplicitIntent(...)
  └ пусто → SC_SELL blocked reason=no_open_receipt_handler → onDone(false, текст)   (blockedBeforeSend)
timeout 8 с (main handler) → SC_SELL no_callback → onDone(false, текст)             (кнопка разблокирована)
OpenSellReceiptCommand.process(...)
  └ callback (ровно один раз, AtomicBoolean):
      OK      → PendingPayment.set
                navigate(): log «SC_SELL ok → payment navigation»
                            startActivity(NavigationApi.createIntentForSellReceiptPayment())
                onDone(true)
      не OK   → clear stores → SC_SELL fail reason=… → onDone(false)
      exception при navigate → onDone(false, «Чек открыт, но экран оплаты не запустился (…)»)
```

Ключевое: `SellResultFlow.outcome(...)` — единая точка, где решается «OK ⇒ переход на оплату».
Никакой печати, снимков и сети внутри неё нет.

### Логи

```
adb logcat -s SC_SELL SC_PRINT
```

Ожидаемо на успешной продаже:

```
SC_SELL send positions=2 handler=ru.evotor/.MainActivity
SC_SELL ok → payment navigation
```

Диагностика, если оплата не открылась:

| Лог | Что значит |
|---|---|
| `SC_SELL blocked reason=empty_cart` | корзина пуста |
| `SC_SELL blocked reason=receipt_already_open` | в POS уже открыт чек продажи |
| `SC_SELL blocked reason=validator issues=N` | валидатор корзины/схем |
| `SC_SELL blocked reason=missing_terminal count=N` | товара нет в номенклатуре терминала |
| `SC_SELL blocked reason=no_open_receipt_handler` | POS не принимает `openReceipt` |
| `SC_SELL no_callback timeout_ms=8000` | POS не ответил на открытие чека |
| `SC_SELL fail reason=…` | POS вернул отказ |
| `SC_SELL exception …` | исключение при сборке/отправке |

Скриншот перехода на оплату снять не могу — эмулятора Evotor POS здесь нет; вместо него
в отчёте зафиксированы точки лога и код пути.

---

## BUG B — дефолты в карточке товара

| Группа | Было | Стало |
|---|---|---|
| Молоко | предвыбор только при `isDefault` или `required + zeroOption` | + любой бесплатный `zeroOption` («Обычное молоко») |
| Сироп / сахар | аналогично | бесплатный «Без …» предвыбирается |
| Добавки | обязательные zero/default отмечались, остальные — пусто | без изменений: «ничего не выбрано» = без допов |
| Обязательная схема без цены (корица) | только `isDefault` | `isDefault` → вариант «Без …» (по границе слова) |

Правила:

- `ToppingRules.defaultOf` — добавлено последнее правило `zeroOption && sellable`.
- `ChoiceDefaults.pick` — сохранённый выбор → `isDefault` → «Без …».
- Платная обязательная опция **не** предвыбирается никогда (в чек попала бы сумма, которую гость
  не выбирал).
- «В чек» активна, если обязательная группа закрыта дефолтом: проверено тестом
  `ToppingRules.blockers(...) == empty`.

Файлы: `data/ToppingRules.kt`, `data/ChoiceDefaults.kt`, `ui/OptionPicker.kt`.

---

## BUG C — отладочные строки на sheet

- `ConfigSheetDebug.SHOW_CONFIG_SHEET` (const `true` в debug) удалён.
- Теперь `ConfigSheetDebug.enabled(context) = BuildConfig.DEBUG && DebugFlags.configSheet(context)`.
- По умолчанию **выключено**; включается только скрытым флагом:
  «Ещё → Сервис · каталог / карта → Отладка: панель конфигурации» (пункт есть только в debug).
- В release панель недоступна всегда.

Файлы: `ui/ConfigSheetDebug.kt`, `data/DebugFlags.kt`, `ui/MainActivity.kt`.

---

## Тесты

`./gradlew :app:testDebugUnitTest` — **714 тестов, 0 падений**.
`lintDebug` + `assembleRelease` — успешно.

Новые:

- `SellResultFlowTest` — на OK переход на оплату вызывается ровно один раз; отказ POS и исключение
  навигации не выглядят успехом.
- `ChoiceDefaultsTest` — приоритет сохранённого выбора / `isDefault` / «Без …»; «Безкофеиновый»
  не считается «без».
- `ToppingRulesTest` — бесплатное молоко предвыбирается без `isDefault`, платное обязательное — нет,
  blockers пусты при закрытой дефолтом группе.

---

## Ручной чек-лист на терминале

- [ ] «В чек» → появляется экран оплаты POS (logcat: `SC_SELL ok → payment navigation`)
- [ ] Отмена оплаты → корзина на месте, можно повторить
- [ ] Капучино открывается с «Обычное» молоком и без допов, «В чек» активна сразу
- [ ] Корица: предвыбрано «Без корицы», если сервер не дал default
- [ ] Панель Request·HTTP·Body не показывается (в debug — только после включения в «Ещё»)
- [ ] Продажа без карты/с картой → чек + слип бариста как в 5.3.21
- [ ] Ошибка принтера не влияет на оплату

## Не тронуто

`extras.sc`, `DiscountIntegrationService`/скидки, налоги, правила uuid, upsell, каталог,
`PrintGroup` не используется, `printDocument` не на UI-потоке.
