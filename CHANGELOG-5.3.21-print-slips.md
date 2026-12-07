# 5.3.21-print-slips (versionCode 180)

Печать после продажи: строки на фискальном чеке клиента + отдельный нефискальный слип бариста.
Основание и ограничения платформы — `docs/RESEARCH-EVOTOR-MULTI-RECEIPT-PRINT.md`.

## Что сделано

| # | Что | Где |
|---|---|---|
| 1 | `printExtra` разделён на Top (номер, маска карты, выбор) и Summary (лояльность) | `integration/ReceiptPrintExtraService.kt`, `data/SalePrintStore.kt` |
| 2 | Маска карты: только последние 2 цифры короткого кода, QR/телефон не печатаются | `data/SalePrintStore.kt` (`CardMask`) |
| 3 | Слип бариста: модель + переносы + отступы модификаторов, без цен | `data/BaristaSlip.kt` |
| 4 | Крупный номер заказа — Bitmap (`PrintableImage`) | `print/BaristaSlipPrinter.kt` |
| 5 | Печать слипа на встроенном принтере в фоне, ошибки не откатывают продажу | `print/BaristaSlipPrinter.kt` |
| 6 | Снимок состава до открытия чека (корзина после оплаты уже пуста), TTL 2 мин | `data/PrintSnapshotStore.kt`, `sell/SellLauncher.kt` |
| 7 | Слип печатается после kitchen create и берёт его номер; иначе — номер из снимка | `ui/MainActivity.kt` |
| 8 | Локальные выключатели печати + BuildConfig-флаги | `data/PrintFlags.kt`, `ui/MainActivity.kt`, `app/build.gradle.kts` |
| 9 | Инициализация сервиса оборудования один раз на процесс | `SixthCupApp.kt` |

## Не тронуто

`extras.sc`, `DiscountIntegrationService` (кроме записи `cardMask` в снимок печати),
`FiscalCalc`/`FiscalLines`, конфигурация товара, upsell, сканер, каталог.

## Тесты

- `BaristaSlipTest` — пометка «нефискальный», номер/время, модификаторы, отсутствие цен, переносы.
- `PrintSnapshotStoreTest` — round-trip снимка, TTL, битый JSON.
- `ReceiptPrintTextTest` — Top/Summary, маска карты, прежние примеры печати.
- Полный прогон: **702 теста, 0 падений**; `lintDebug` + `assembleRelease` — успешно.

## APK

`dist/sixthcup-evotor-5.3.21-print-slips-vc180.apk`
