# 5.3.26-rollback-print (versionCode 185)

Откат попытки «второй чек» (5.3.25 / 184) к состоянию 5.3.24 / 183.

## Что сделано

- Исходники восстановлены из `snapshots/vc183-rollback-src.tar.gz`.
- Удалены файлы слипа бариста: `data/BaristaSlip.kt`, `data/PrintFlags.kt`,
  `print/BaristaSlipPrinter.kt`, `BaristaSlipTest.kt`.
- `MainActivity`, `SellLauncher`, `ReceiptPrintExtraService`, `SalePrintStore`,
  `DiscountIntegrationService`, `SixthCupApp` — как в 183 (путь продажи идентичен).
- versionCode **185**, чтобы APK встал на кассу обычным обновлением (без `-d`).

## Что осталось (как в 183)

- Дефолты карточки: «Обычное молоко» и «Без …» предвыбираются.
- Выключатель рекомендаций (upsell) и UI-редизайн из рабочей копии.
- Печать `ЗАКАЗ №` на фискальном чеке через `printExtra` — как было.

## Артефакт

`dist/sixthcup-evotor-5.3.26-rollback-vc185.apk`

Установка поверх 184:

```bash
adb install -r dist/sixthcup-evotor-5.3.26-rollback-vc185.apk
```

Резервный путь — точная копия 183: `adb install -r -d dist/sixthcup-evotor-5.3.24-print-rollback-vc183.apk`.

## Проверка

- `:app:testDebugUnitTest` — 695 / 0
- `lintDebug`, `assembleRelease` — успешно

Документы `IMPLEMENTATION-BARISTA-SLIP-SAFE-REPORT.md` и `CHANGELOG-5.3.25-barista-slip.md`
описывают отменённую сборку 184 — оставлены как история.
