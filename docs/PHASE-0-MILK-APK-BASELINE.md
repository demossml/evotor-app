# PHASE 0 — Baseline: молоко в APK (read-only)

Дата: 2026-12-04. Код не менялся. Прод-backend опрошен `GET /api/devices/products/{id}/configuration`
(productId 1–6, store `20261017-AD69-40F0-80D2-3C027B1A4BF8`).

## 1. Версия

| | Значение | Где |
|---|---|---|
| versionCode | **194** | [app/build.gradle.kts](../app/build.gradle.kts:12) |
| versionName | **5.3.35-config-no-schemes** | [app/build.gradle.kts](../app/build.gradle.kts:13) |

## 2. Путь данных «молоко»

| Этап | Код |
|---|---|
| HTTP `GET /api/devices/products/{id}/configuration?storeUuid=…` | [ProductConfigApi.fetch](../app/src/main/java/ru/sixthcup/evotor/net/ProductConfigApi.kt:54) |
| Разбор `milk` | [ProductConfigApi.parseMilk](../app/src/main/java/ru/sixthcup/evotor/net/ProductConfigApi.kt:213), [parseMilkOptions](../app/src/main/java/ru/sixthcup/evotor/net/ProductConfigApi.kt:230) |
| Модель | [ProductConfig.kt](../app/src/main/java/ru/sixthcup/evotor/data/ProductConfig.kt:74) — `MilkConfig(required, byProductId)`, `MilkScheme(schemeId, options)`, `MilkOption(..., isFree, isDefault, sendToReceipt, available)` |
| Привязка схемы к объёму | [ProductConfigGuard.milkScheme](../app/src/main/java/ru/sixthcup/evotor/data/ProductConfigGuard.kt:35) через `VolumeResolver` (uuid → productId → размер → имя) |
| Обязательность группы | [ProductConfigGuard.blockers](../app/src/main/java/ru/sixthcup/evotor/data/ProductConfigGuard.kt:100) (только при `milk.required == true`) |
| Опции окна | [ConfigOptsMapper.milk](../app/src/main/java/ru/sixthcup/evotor/ui/ConfigOptsMapper.kt:20): `zeroOption = isFree`, `required = cfg.milk.required`, цена — из номенклатуры Эвотор (`priceOf`), не из JSON |
| Секции окна | [SheetSections.headers](../app/src/main/java/ru/sixthcup/evotor/ui/SheetSections.kt:22); рисует [OptionPicker.render](../app/src/main/java/ru/sixthcup/evotor/ui/OptionPicker.kt:322) |
| Выбор по умолчанию | [ToppingRules.defaultOf](../app/src/main/java/ru/sixthcup/evotor/data/ToppingRules.kt:48): `isDefault` → обязательный zero → любой zero |
| Сборка чека | [DrinkConfig.receiptLines](../app/src/main/java/ru/sixthcup/evotor/data/DrinkConfig.kt:56) → [CartLines.of](../app/src/main/java/ru/sixthcup/evotor/data/CartLines.kt:20); zero-option и `sendToReceipt=false` строк не создают |
| Валидатор чека | [ReceiptValidator](../app/src/main/java/ru/sixthcup/evotor/data/ReceiptValidator.kt:53): строки `fromMilkScheme` не сверяются с добавками каталога |

## 3. Фактический ответ прода (V1)

`/products/4/configuration` (Капучино 200 мл) — **вложенная** форма, не `selectionRequired/options[]`:

```json
"milk": {
  "required": true,
  "byProductId": {
    "4": {"schemeId": 1, "options": [
      {"id": 7, "productId": null, "label": "Обычное молоко", "evotorUuid": null,
       "isDefault": true, "isFree": true, "sendToReceipt": false, "available": true},
      {"id": 8, "productId": 63, "label": "Кокосовое молоко", "evotorUuid": "1f0a…", "isFree": false, "sendToReceipt": true, "available": true},
      {"id": 9, "productId": 64, "label": "Молоко миндальное", "evotorUuid": "1cef…", "isFree": false, "sendToReceipt": true, "available": true},
      {"id": 10, "productId": 65, "label": "Молоко безлактозное", "evotorUuid": "820a…", "isFree": false, "sendToReceipt": true, "available": true},
      {"id": 11, "productId": 66, "label": "Молоко кокосовое", "evotorUuid": "98ff…", "isFree": false, "sendToReceipt": true, "available": true}
    ]}
  }
}
```

Сводка по каталогу (тот же store):

| Товар | `/configuration` milk | Добавки |
|---|---|---|
| Американо 200/300/400 (productId 1/2/3) | **null** | 84 опции, молока среди них нет |
| Капучино 200/300/400 (productId 4/5/6) | required=true, 5 опций × 3 объёма | 72 опции, `milk ∩ additions = ∅` (сервер дедупит) |

Форма `{selectionRequired, options[]}` встречается только во **встроенном в каталог** поле
`products[].config.milk` (V1). APK это поле не читает: [CatalogProduct](../app/src/main/java/ru/sixthcup/evotor/data/InventoryRepository.kt:12)
не содержит `config`, конфигурация всегда берётся из `/configuration` (и кэша).

## 4. Что уже соответствует контракту

- `milk == null` (Американо сейчас) → секции молока нет; парсер и маппер возвращают `null`, падений нет.
- `required` парсится; при `true` без выбранного молока `ProductConfigGuard`/`ToppingRules` блокируют «В чек»;
  при `false` — не блокируют.
- `isFree` → `zeroOption`: опция видна и предвыбрана, но в строки чека не попадает.
- Платное молоко с uuid → отдельная строка чека по uuid каталога; без uuid/цены каталога — недоступно.
- Добавки с `groupKey = milk` не попадают в секцию «Добавки» ([ConfigOptsMapper.all](../app/src/main/java/ru/sixthcup/evotor/ui/ConfigOptsMapper.kt:90)).

## 5. Найденные расхождения (для PHASE 1)

1. **Секция «Молоко» скрывается, если в схеме есть бесплатное «Обычное»**
   ([OptionPicker.kt:165](../app/src/main/java/ru/sixthcup/evotor/ui/OptionPicker.kt:165), `:220`, `:333`).
   На проде у Капучино платные альтернативы есть **только** в схеме молока (сервер убрал их из добавок),
   поэтому касса не даёт выбрать ни одну из них. Это нарушает правило «milk != null → секция есть».
2. **Две платные опции молока отсутствуют в `products[]` каталога**
   (productId 63 «Кокосовое молоко», 65 «Молоко безлактозное»). Касса показывает их как «нет в кассе»
   (цена неизвестна) — это данные номенклатуры/связей точки, APK обойти не может.
3. **Американо: `milk = null` на проде** — ветка «старое американо до деплоя backend». Кода это не требует;
   секция появится, когда сервер начнёт отдавать `milk` для этих productId.
