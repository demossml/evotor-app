# CHANGELOG 5.3.35 — «Нет схемы с сервера» на части позиций (vc 194)

Основание: диагноз в `docs/RESEARCH-CACHING.md` / ответ от 2026-11-29.
Версия: `versionCode = 194`, `versionName = "5.3.35-config-no-schemes"`.

## Причина

Сообщение «Нет схемы с сервера — продажа заблокирована» выдавалось не из-за отсутствия
схемы, а потому что `ProductConfigGuard.appliesTo` **отвергал уже полученную конфигурацию**,
если в ней нет молока/добавок/выбора, а объёмы не привязаны к `evotorUuid` терминала
(`configErrors: ["links"]`). KDoc метода при этом говорил обратное.

Дополнительно `ProductConfigCache.save` не сохранял «пустые» конфигурации, поэтому в офлайне
для таких позиций кэша не было вовсе.

## Изменения

1. **`data/ProductConfigGuard.kt` — `appliesTo`**
   Конфигурация применяется, если совпал `productId` карточки, **даже если схем нет**.
   Убрано `return false` для конфигураций без схем.
2. **`data/ProductConfigGuard.kt` — `blockers`**
   Если схем нет вообще (`milk == null && additions == null && choice == null`) — блокеров нет.
   «Объём не опознан» в этом случае больше не выдаётся (объём без схемы ничего не ограничивает).
   Проверки `required`-схем и повреждённых схем не тронуты.
3. **`data/ProductConfigCache.kt` — `save`**
   Сохраняются и конфигурации без схем (авторитетный ответ сервера «схем нет») → офлайн
   позиция больше не блокируется из-за отсутствия файла кэша.
4. **Диагностика**
   - `ProductConfigCache`: `config_cache_miss reason=no_file|parse_failed|stale|read_failed`;
   - `MainActivity`: `config_not_applied reason=no_links source=server|cache product=N`.

Что **не** менялось: обязательное молоко/выбор, повреждённые схемы, блок при полном отсутствии
конфигурации и кэша (`CONFIG_UNAVAILABLE` с `needsConfig=true`), этап A (cache-first),
чеки, печать, `SellLauncher`.

## Тесты

- `ProductConfigGuardTest` — новые: только объёмы + совпавший `productId` → применяется,
  блокеров нет; без/с чужим `productId` → не применяется; конфигурация со схемами и
  несовпавшим `productId` → не применяется; со схемами и совпавшим объёмом → применяется.
- `ConfigDiagnosticsTest`: тест «config without schemes never blocks the catalog path»
  переписан под новое (корректное) поведение: `appliesTo == true` и `blockers == []`.
- Итог: **690 тестов, 0 падений**; `lintDebug` и `assembleRelease` — успешно.

## APK

- `dist/sixthcup-evotor-5.3.35-config-no-schemes-vc194.apk`
- копия: `~/Desktop/sixthcup-evotor-5.3.35-config-no-schemes-vc194.apk`
- versionCode **194**, versionName `5.3.35-config-no-schemes`, подпись SHA-256
  `3b9c4ed3cc64ae2ff93d8c0053ec34ce47bf2644a6f99edf28736424ba729b18`

## Приёмка

1. Позиции, которые раньше показывали «Нет схемы с сервера» при наличии конфигурации без схем,
   открываются и продаются.
2. Позиции с реальными схемами (молоко/добавки, обязательный выбор) — блокировки как раньше.
3. Офлайн: позиция, открытая хотя бы раз онлайн, без сети больше не блокируется из-за
   «пустой» конфигурации.
