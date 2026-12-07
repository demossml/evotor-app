# IMPLEMENTATION — Milk V1: финальный APK

**Код менялся: да.** Причина — найден UI-баг: секция «Молоко» скрывалась при бесплатном
«Обычном», из-за чего платные альтернативы были недоступны (сервер V1 убрал их из добавок).

## Версия и APK

| | Значение |
|---|---|
| versionCode | **195** (было 194) |
| versionName | **5.3.36-milk-v1-compat** |
| APK | `dist/sixthcup-evotor-5.3.36-milk-v1-compat-vc195.apk` |
| Тот же файл | `app/build/outputs/apk/release/app-release.apk` |
| Размер | 6 204 134 байт |
| SHA-256 APK | `fe91dac69a18c1d3e4d38e44bf1a20870b722f7e2bf7e1b2c21035fc5952d6da` |
| Подпись | `CN=6.7 Coffee, OU=POS, O=6.7 Coffee, L=Yekaterinburg, C=RU` (release-ключ, sha256 сертификата `b51713e9…778c1a7d`) |

`aapt2 dump badging`: `versionCode='195' versionName='5.3.36-milk-v1-compat'`.

## Изменённые файлы

- `app/src/main/java/ru/sixthcup/evotor/ui/OptionPicker.kt` — удалён `milkHidden`, секция молока
  больше не фильтруется; при редактировании восстанавливается ранее выбранное молоко.
- `app/src/main/java/ru/sixthcup/evotor/ui/SheetSections.kt` — `forOpts(...)` (единый вход секций).
- `app/src/test/java/ru/sixthcup/evotor/ui/ConfigSheetRenderTest.kt` — 4 новых теста:
  фикстуры A (капучино), B (американо paid/необязательное), C (milk=null), дубли молока.
- `app/build.gradle.kts` — 195 / `5.3.36-milk-v1-compat`.

Отчёты: `docs/PHASE-0-MILK-APK-BASELINE.md`, `PHASE-1-MILK-APK-COMPAT.md`,
`PHASE-2-MILK-ADDITIONS.md`, `CHANGELOG-5.3.36-milk-v1-compat.md`.

## Проверка

- `:app:testDebugUnitTest` — **694 теста / 0 падений / 0 ошибок**, 86 классов (было 690).
- `:app:assembleRelease` — BUILD SUCCESSFUL, подпись release-ключом.
- Поведение чека не менялось: free/`sendToReceipt=false` строк не создают, платное молоко —
  отдельная позиция по uuid и цене номенклатуры.

## Состояние прода (факт на момент сборки)

- Капучино (productId 4/5/6): `milk.required=true`, 5 опций × 3 объёма; добавки молоко не содержат.
- Американо (productId 1/2/3): `milk=null` — ветка «до деплоя»; секция появится, когда сервер
  начнёт отдавать схему.
- Две опции капучино (productId 63, 65) отсутствуют в `products[]` каталога → «нет в кассе»;
  это данные номенклатуры/связей точки, не APK.

## Чего не делал

- backend, URL `/configuration`, `ProductConfigApi`/парсер, `DrinkConfig`, `ReceiptValidator`,
  `SheetToppings`, печать, оплата, debug-панель — не менялись;
- `git commit` / `git push` / публикация APK — по команде владельца не выполнялись.
