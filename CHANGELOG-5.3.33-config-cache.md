# CHANGELOG 5.3.33 — cache-first для конфигурации товара (vc 192, этап A)

Основание: `docs/RESEARCH-CACHING.md`, этап A.

Версия: `versionCode = 192`, `versionName = "5.3.33-config-cache"`.

## Что изменено

Только `MainActivity.openProduct` (≈1542–1700). Правила безопасности, чеки, печать,
`SellLauncher`, `sendReceipt`, предзаказы, `showItemSheet` — не тронуты.

1. **До сети читаем локальный кэш.**
   `ProductConfigCache.load(this, storeUuid, backendId)` (файл
   `product_config_<store>_<productId>.json`, TTL 24 ч).
   Если запись свежая:
   - `pendingConfig = cached` → лист сразу строится полным (объёмы / молоко / добавки /
     обязательный выбор — `optionsFor()` читает `pendingConfigFor`);
   - `silentAddByUuid = !cached.hasChoices`;
   - панель диагностики: `phase=DONE, fromCache=true, configPresent=true` + счётчики;
   - лог: `config_cache_preloaded product=<id> volumes=N`.

2. **Лист / добавление по кэшу.**
   - товар с выбором варианта → `openProductLegacy(..., "config_cache_hit", allowDirectAdd=false)`;
   - товар без выбора, но кэш подтверждает отсутствие схем → сразу в корзину
     (`allowDirectAdd = !cached.hasChoices`) — как это было после ответа сервера.

3. **Сеть — фоном** (как раньше, thread `"product-config"`, 5 с / 10 с):
   - ответ **совпал** с кэшем → лист не пересобирается, лог `config_unchanged`;
   - ответ **другой** → `ProductConfigCache.save` + `rebuildItemSheet` (если лист открыт);
   - ошибка сети, кэш есть → лист остаётся из кэша, плашка «используются сохранённые данные»,
     лог `config_cache_used ageMs=…`;
   - решение уже принято по кэшу (лист открыт или позиция добавлена) → повторный
     `openProductLegacy` не вызывается (`product_open … cache_only`), чтобы не добавить
     вторую порцию.

4. **Кэша нет и сети нет** → прежнее поведение: `ProductConfigGuard.CONFIG_UNAVAILABLE`,
   продажа блокируется.

## Новые метки в логах

| Метка | Смысл |
|---|---|
| `config_cache_preloaded product=N volumes=K` | кэш прочитан до сети, лист строится сразу |
| `config_unchanged product=<uuid>` | сервер вернул то же, что в кэше — без пересборки |
| `config_cache_used product=N ageMs=…` | сеть недоступна, показываем кэш |
| `product_open <uuid> config_cache_hit cache_only` | решение уже принято по кэшу |

## Проверки

- `:app:testDebugUnitTest` — **686 тестов, 0 падений**;
- `:app:lintDebug` — успешно;
- `:app:assembleRelease` — успешно.

## APK

- `dist/sixthcup-evotor-5.3.33-config-cache-vc192.apk`
- копия: `~/Desktop/sixthcup-evotor-5.3.33-config-cache-vc192.apk`
- versionCode **192**, versionName `5.3.33-config-cache`, подпись SHA-256
  `3b9c4ed3cc64ae2ff93d8c0053ec34ce47bf2644a6f99edf28736424ba729b18`

## Приёмка на кассе

1. Открыть капучино один раз с сетью (кэш заполнится), затем выключить Wi-Fi и открыть снова —
   лист должен открыться **сразу и полностью** (объёмы, молоко, добавки), в логе
   `config_cache_preloaded`.
2. С включённой сетью — лист открывается сразу, без «дорисовывания»; при неизменной
   конфигурации в логе `config_unchanged`.
3. Товар, который ни разу не открывался, без сети — по-прежнему блокировка
   «Нет схемы с сервера — продажа заблокирована».
