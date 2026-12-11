# 6.7 Coffee — APK кассы Эвотор

Пакет `ru.sixthcup.evotor`, App UUID `151071e8-88a4-44f6-b71a-b17c559f9b7d`.
APK — интерфейс поверх терминала Эвотор. Не касса: суммы, налоги, фискализацию и оплату
считает и выполняет Эвотор.

## Связанный репозиторий (разрабатывается параллельно)

`/Users/dmitrijsuvalov/Downloads/sixth-cup` — backend + админка + PWA + экран бариста
(`git@github.com:demossml/sixth-cup.git`). Это **отдельный** репозиторий; связь между ними —
только HTTP-контракт, общих пакетов и симлинков нет.

| Источник истины | Где |
|---|---|
| Каталог кассы, фото, группы, combo | `sixth-cup/docs/DEVICE-CATALOG-API.md` |
| Объёмы / молоко / добавки | `sixth-cup/docs/PRODUCT-CONFIGURATION-SCHEMES.md` |
| Комбо (`sellAs = single_product`) | `sixth-cup/docs/COMBOS.md` |
| Очередь бариста | `sixth-cup/docs/BARISTA-QUEUE.md` |
| Требования к кассе со стороны APK | `BACKEND-API.md` (этот репозиторий) |
| Что backend уже умеет | `sixth-cup/backend/src/modules/devices/routes.ts` |

## Auth

- Секретов в APK нет. `Authorization` подставляет Evotor Cloud по маске
  `https://app\.67coffee\.ru/api/.*` из кабинета.
- Касса добавляет `X-Evotor-Store-Uuid`, `X-Evotor-Device-UUID`,
  `X-App-Version-Code`, `X-App-Version-Name` (`net/DeviceHeaders.kt`).
- Без UUID точки device-запрос не уходит (`net/DeviceAuthPolicy.kt`).

## Сборка и проверки

```bash
./gradlew :app:testDebugUnitTest          # unit-тесты (JVM, без терминала)
./gradlew :app:assembleDebug -PAPI_BASE_URL=https://app.67coffee.ru
```

Перед выпуском: `versionCode` +1 в `app/build.gradle.kts`, отчёт в корне репозитория
(`CHANGELOG-<version>.md` + `IMPLEMENTATION-*.md`) в стиле предыдущих.

## Правила изменений

1. **Контракт аддитивный.** Новые поля JSON — необязательные; отсутствие ключа = старое
   поведение. Старые APK игнорируют неизвестные ключи, новые возможности включаются
   флагами `features.*` (пример: `features.combos`, `features.serverCatalog`).
2. **Порядок выкладки: backend → APK.** Новая сборка кассы не должна зависеть от
   невыложенного backend; код читает данные, а не догадывается.
3. **Sell-путь трогать осторожно.** `SellLauncher` + `ReceiptPlan` + `ReceiptValidator` —
   единственная точка фискализации. Позиция без реального UUID номенклатуры блокирует чек
   целиком (частичной продажи нет).
4. **Тесты на чистых объектах.** Логика вынесена из Activity в `data/` и покрыта
   unit-тестами; новая логика — туда же, а не в `MainActivity`.
5. **Кэш — не истина.** `CatalogCache`/`ProductConfigCache` ускоряют UI; отсутствие данных
   показывать как «загрузка/ошибка», не выдумывать содержимое.

## Текущее состояние комбо (важно при параллельной работе)

- Backend отдаёт `combos[]` и `features.combos` в `/api/devices/catalog`; админка умеет
  создавать комбо.
- APK 5.3.38 (197) сделал только A1–A3: `ComboJson`, `ComboOffer`, `ComboEngine`,
  `Cart.addCombo`/`replaceWithCombo`. **UI и sell-путь их не вызывают.**
- Legacy-комбо (метки `#combo/#drink/#food` + `DiscountIntegrationService`) продолжает
  работать. Два механизма одновременно к одной корзине не применять.
- Следующие шаги — A4–A6: подключение витрины/листа и выбор пути по флагу.

## Чего не делать

- Не фискализировать второй чек и не создавать товар Эвотора на каждый sync.
- Не считать на бэкенде состояние ККТ/остаток наличных; не отдавать демо-данные.
- Не менять контракт `/api/devices/*` ломающим образом — на точках живут старые APK.
