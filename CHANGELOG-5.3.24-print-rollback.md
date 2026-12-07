# 5.3.24-print-rollback (versionCode 183)

Откат всего, что связано с печатью/«тремя чеками», до состояния рабочего HEAD (`b179829`,
сборка 178). Оставлены только дефолты карточки (молоко/«без …») и несвязанные правки.

APK: `dist/sixthcup-evotor-5.3.24-print-rollback-vc183.apk`

## Что откачено (удалено/возвращено к HEAD)

| Было в 180–182 | Сейчас |
|---|---|
| Слип бариста: `BaristaSlip`, `BaristaSlipPrinter`, `printDocument`, Bitmap-номер | удалено |
| Снимок состава для слипа `PrintSnapshotStore` | удалено |
| `PrintFlags` + пункты меню «Печать: …», BuildConfig `PRINT_*` | удалено |
| `ReceiptPrintExtraService`: Top + Summary, маска карты, выключатель | возвращён HEAD: только `ЗАКАЗ №` через PrintExtra |
| `SalePrintStore`: `cardMask`, `topLines/summaryLines` | возвращён HEAD |
| `DiscountIntegrationService`: запись `cardMask` | возвращён HEAD |
| `SixthCupApp`: `DeviceServiceConnector.startInitConnections` | возвращён HEAD |
| `SellLauncher` / `SellResultFlow` / пред-проверка/таймаут | возвращён HEAD (как в 178) |
| `MainActivity`: recovery оплаты, `Outcome.warning`, логи `SC_SELL` | убрано |
| Ожидание номера очереди 250 мс | возвращено 1500 мс (как в 178) |
| `ConfigSheetDebug`/`DebugFlags` (панель по флагу) | возвращён HEAD |

## Что оставлено сознательно

- **Дефолты карточки** (не связано с чеками):
  - `ToppingRules.defaultOf` — бесплатный `zeroOption` («Обычное молоко») предвыбирается;
  - `ChoiceDefaults` + `OptionPicker` — вариант «Без …» предвыбирается для схемы без цены;
  - тесты `ToppingRulesTest`, `ChoiceDefaultsTest`.
- Upsell-выключатель (5.3.20) — к чекам не относится.
- UI-редизайн (цвета/радиусы), который был в рабочей копии до печати.
- Фикс `ConcurrentHashMap.newKeySet()` → API-safe set (нужен для `lintDebug`).

## Проверка

- `:app:testDebugUnitTest` — **695 тестов, 0 падений**
- `lintDebug`, `assembleRelease` — успешно
- versionCode 183 (ставится поверх 182, подпись та же)

## Установка

```bash
adb install -r dist/sixthcup-evotor-5.3.24-print-rollback-vc183.apk
```

Ожидаемое поведение: как в 178 — «В чек» передаёт позиции и открывает оплату Эвотора,
слип бариста и вторая печать отсутствуют.

## Исторические документы

`IMPLEMENTATION-EVOTOR-PRINT-APK-REPORT.md`, `IMPLEMENTATION-SELL-PAYMENT-FIX-REPORT.md`,
`IMPLEMENTATION-SELL-PAYMENT-NAV-REPORT.md`, `STEP-0-SELL-NAV.md`,
`CHANGELOG-5.3.21…/22…/23…` описывают откатанные версии — оставлены как история, не как текущее состояние.
