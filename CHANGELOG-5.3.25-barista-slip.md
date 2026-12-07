# 5.3.25-barista-slip (versionCode 184)

Второй документ после продажи: нефискальный слип бариста. Путь продажи/оплаты не изменялся
относительно отката 5.3.24 (183).

## Что добавлено

- `data/BaristaSlip.kt` — модель и текст слипа (номер, позиции, модификаторы; без цен).
- `print/BaristaSlipPrinter.kt` — `printDocument` на встроенном принтере, фон, крупный номер
  картинкой, ошибки только в лог.
- Вызов только после закрытия чека: kitchen callback или `onResume` (перед `Cart.clear()`).
- `data/PrintFlags.kt` — локальный выключатель «Ещё → Слип бариста» (по умолчанию включён).

## Чего нет

- Никаких изменений в `SellLauncher`, `sendReceipt`, номере очереди, `printExtra`,
  `SalePrintStore`, `DiscountIntegrationService`, `SixthCupApp` — как в 183.
- `PrintGroup` не используется, второй фискальный чек не создаётся.

## Тесты

- `BaristaSlipTest` (8 тестов): пометка «нефискальный», номер/время, модификаторы, отсутствие цен, переносы.
- Полный прогон: **703 / 0**; `lintDebug` + `assembleRelease` — успешно.

## APK и откат

- Новый: `dist/sixthcup-evotor-5.3.25-barista-slip-vc184.apk`
- Откат: `adb install -r -d dist/sixthcup-evotor-5.3.24-print-rollback-vc183.apk`
  и исходники из `snapshots/vc183-rollback-src.tar.gz`

Подробности — `IMPLEMENTATION-BARISTA-SLIP-SAFE-REPORT.md`.
