# 5.3.20-upsell-switch (versionCode 179)

Общий рубильник рекомендаций из админки. Базовый выбор добавок в карточке товара
(молоко / сироп / сахар / добавки / «без добавок») не затронут.

## Что изменено

| # | Что | Где |
|---|---|---|
| 1 | Контракт каталога читает `upsell: { "enabled": false }` (и плоский `upsellEnabled: false`) | `net/CatalogApi.kt` → `UpsellPolicy` |
| 2 | Флаг переживает перезапуск и офлайн-режим | `data/CatalogCache.kt` (запись/чтение `upsell`) |
| 3 | При `enabled=false` не рисуется трек «ДОБАВИТЬ К ЗАКАЗУ» в корзине | `ui/MainActivity.kt` (`buildCartPanel`) |
| 4 | При `enabled=false` лист «Что-то к напитку?» перед оплатой пропускается, сразу лояльность/чек | `ui/MainActivity.kt` (`showUpsellThenReceipt`) |
| 5 | Диагностика: `logcat -s SixthCup` пишет `upsell_disabled — рекомендации выключены в админке` | `ui/MainActivity.kt` |

Обратная совместимость: нет блока `upsell` в ответе и нет поля в кэше — рекомендации
включены, поведение прежнее. Старый APK на новый backend просто игнорирует флаг (пока
не обновится), поэтому backend должен не только ставить флаг, но и не отдавать списки.

## Тесты

- `CatalogPayloadParseTest`: нет блока → включено; `{enabled:false}` → выключено и добавки
  карточки на месте; плоский `upsellEnabled:false`.
- `CatalogCacheTest`: флаг сохраняется и читается из кэша.
- Прогон: `./gradlew :app:testDebugUnitTest --tests '*CatalogPayloadParseTest' --tests '*CatalogCacheTest'` — зелёный.

## Что осталось за пределами APK

Backend и админка — см. `docs/UPSELL-SWITCHES-TZ.md` (контракт, UI, миграция с `#upsell`).
Пока backend не отдаёт `upsell.enabled=false`, на кассе ничего не меняется.
