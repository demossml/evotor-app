# IMPLEMENTATION — Combo APK, шаги A0–A3

Режим: только A1–A3 по новому контракту `sellAs = single_product`. UI, витрина,
`maybeAutoApplyCombos`, `SellLauncher` и удаление legacy-комбо **не трогались** (отдельный STEP).
Версия для этой сборки: `versionCode 197 / 5.3.38-combo-parse` — по требованию системы публикации
(196 уже занят). По ТЗ A6 bump планировался позже; combo-код в UI не подключён.

## A0 — baseline (факты)

- `app/build.gradle.kts:12-13` — `196` / `5.3.37-cache-first`.
- Backend прод **не отдаёт `combos[]`** (проверено `GET /api/devices/catalog`: у товаров нет combo-полей,
  массива нет). Реализация спит до выкладки backend; тесты — на фикстуре JSON.
- `CatalogApi` читает только известные поля: неизвестные ключи JSON игнорируются, добавление `combos` безопасно.
- `CatalogCache` хранил каталог без combos (старые файлы читаются как `combos = []`).

### Где живёт старая модель комбо (не развиваем, A1–A3 её не вызывают)

| Место | Что |
|---|---|
| `data/Combos.kt:17` | `data class Combo` (метки `#combo #drink= #food=`) |
| `data/Combos.kt:34-63` | `Combos.from()` — сборка из номенклатуры |
| `data/Combos.kt:66-88` | `Combos.tile()` — плитка «Комбо» |
| `data/Combos.kt:91-100` | `Combos.discountFor()` — скидка по группам |
| `ui/MainActivity.kt:158, 505, 636` | поле `combos`, пересборка при каталоге |
| `ui/MainActivity.kt:1510` | плитки комбо в витрине |
| `ui/MainActivity.kt:2523` | `showComboSheet` — две ноги (напиток + выпечка) |
| `ui/MainActivity.kt:2820-2849` | строки корзины с `comboGroupId`/`comboId` |
| `ui/MainActivity.kt:2937` | `comboDiscountRub()` |
| `data/Cart.kt:18, 20, 200` | `comboGroupId`, `comboId: String?`, `removeComboGroup` |
| `data/CheckoutChoice.kt:28-33` | `saveCombo`/`comboRub` |
| `integration/DiscountIntegrationService.kt:52, 82, 149, 288` | скидка комбо на чек |

Новый код в старую модель не встроен: `ComboEngine`, `Cart.addCombo`, `Cart.replaceWithCombo`
не вызываются ни из UI, ни из sell-пути (проверено grep по `app/src/main`).

## A1 — модель и парсинг

Новые файлы:
- `data/Combo.kt` — `ComboComponent`, `ComboOffer`, `isFiscalReady` (sellAs, uuid комбо, все uuid компонентов).
- `data/ComboJson.kt` — `parse`/`toJson`: нет ключа → `[]`; `sellAs != single_product` → пропуск;
  битые записи не роняют каталог; `priceRub` числом или строкой.

Изменено:
- `net/CatalogApi.kt` — `Payload.combos: List<ComboOffer> = emptyList()`, разбор `root.optJSONArray("combos")`.
- `data/CatalogCache.kt` — combos пишутся и читаются вместе с каталогом; старый кэш → пустой список.

## A2 — ComboEngine

`data/ComboEngine.kt`:
- `findAutoApply(cart, offers)` — первое `autoApply && isFiscalReady` в порядке каталога,
  полностью покрываемое корзиной (цен компонентов в контракте нет, поэтому приоритет — порядок каталога);
- `linesConsumed(cart, offer): Map<String, Int>?` — `lineId → qty`; сначала совпадение по `evotorUuid`,
  затем по `productId`.

**Отличие от формулировки ТЗ:** возвращается `Map<String, Int>`, а не `Set<String>`. Причина —
количество: если в строке 3 единицы, а комбо нужно 1, списывается 1 и остаток 2 остаётся в корзине.
При `Set` пришлось бы удалять строку целиком и терять оплаченные единицы.

## A3 — корзина

`data/Cart.kt`:
- `CartLine.comboOfferId: Int?` — **имя отличается** от ТЗ (`comboId` уже занят legacy-полем `String?`,
  используется скидкой; переиспользовать имя нельзя без риска). Строка комбо = один `productUuid` (uuid комбо).
- `addCombo(offer, qty = 1)` — одна строка `combo:<id>`; `false`, если комбо не готово фискально.
- `replaceWithCombo(consumed, offer)` — проверяет всё до изменений, уменьшает остатки, добавляет комбо.
- `toAtoms(productIdOf)` — строки-компоненты, без комбо-строк и добавок (`optionId != null`).
- JSON корзины: поле `co` (обратная совместимость — старые строки читаются без него).

## Тесты

| Файл | Тестов | Что проверено |
|---|---|---|
| `ComboParseTest` | 6 | контракт, нет ключа → empty, `sellAs` другой → пропуск, payload, неготовое комбо, roundtrip кэша |
| `ComboEngineTest` | 8 | комплект, нехватка, qty=2, частичное списание, неготовое, `autoApply=false`, match по productId, порядок каталога |
| `ComboCartTest` | 8 | одна строка/uuid, отказ неготовому, 2→1, остаток qty, атомарный отказ, atoms без комбо/добавок, JSON roundtrip, старый JSON |

Полный прогон: **717 тестов / 0 падений / 0 ошибок** (было 695).

## WHAT I DID NOT DO

- UI/витрина/`maybeAutoApplyCombos`/`showComboSheet` — не тронуты (шаги A4–A5).
- `SellLauncher`, `ReceiptValidator`, `DiscountIntegrationService`, лояльность, сканер — не менялись.
- Legacy-комбо не удалялись и не отключались; оба механизма к одной корзине не применяются,
  потому что новый путь пока нигде не вызывается.
- `versionCode` не поднимался, APK не собирался (по ТЗ — A6).
- Backend не менялся; `combos[]` в проде пока нет.
- `features.combos` не читается: флаг переключения старого/нового пути — отдельный STEP после backend.
