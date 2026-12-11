# 5.3.38-combo-parse (versionCode 197)

Сборка поверх 5.3.37-cache-first. Поведение кассы для кассира не меняется:
серверный `combos[]` пока только читается и кэшируется, UI/чек его не используют
(по ТЗ это шаги A1–A3; A4–A6 — после выкладки backend).

## Что внутри

1. **Парсинг `combos[]`** из `/api/devices/catalog` (`ComboJson`): нет ключа → пустой список;
   `sellAs != single_product` пропускается; битая запись не роняет каталог.
2. **Модель** `ComboOffer` / `ComboComponent` + `isFiscalReady`.
3. **Офлайн-кэш:** combos сохраняются и восстанавливаются вместе с каталогом; старый кэш → пусто.
4. **Расчёт** `ComboEngine` (auto-apply, потребление компонентов) и **корзина**:
   `CartLine.comboOfferId`, `Cart.addCombo`, `Cart.replaceWithCombo`, `Cart.toAtoms`.
   Ни один из этих методов пока не вызывается из UI или sell-пути.

## Не менялось

Витрина, `showComboSheet`, legacy-комбо (метки Эвотор + скидка), `SellLauncher`,
`ReceiptValidator`, `DiscountIntegrationService`, лояльность, сканер, backend.

## Проверка

- `:app:testDebugUnitTest` — **717 / 0 падений** (22 новых теста комбо).
- Release-подпись 6.7 Coffee, `aapt2`: `versionCode='197' versionName='5.3.38-combo-parse'`.
