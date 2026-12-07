# 5.3.27-head-rollback (versionCode 186)

Полный откат к коду HEAD `b179829` — тому состоянию, из которого собран рабочий APK 178
(`5.3.19-kitchen-queue`). Предыдущие «откаты» сохраняли незакоммиченные правки рабочей копии
(редизайн UI, upsell, дефолты), которых в рабочем 178 не было — теперь они убраны.

## Что сделано

- `git checkout HEAD -- app/src app/build.gradle.kts docs/CATALOG-TOPPINGS-UPSELL.md`:
  весь код, ресурсы и тесты снова как в 178.
- Удалены оставшиеся новые файлы (`ChoiceDefaults.kt`, его тест и т. п.).
- Единственные отличия от HEAD:
  - `versionCode 186` / `versionName 5.3.27-head-rollback` (чтобы APK встал поверх 184/185);
  - `paidInFlight` создаётся через `Collections.newSetFromMap(...)` вместо
    `ConcurrentHashMap.newKeySet()` (API 24 при minSdk 23 — без этого падает `lintDebug`;
    поведение то же).

## Чего в этой сборке НЕТ

- никаких слипов, `printDocument`, `PrintSnapshot`, флагов печати;
- никаких изменений `SellLauncher` / `sendReceipt` / номера очереди / `printExtra`;
- дефолтов «Обычное молоко» / «Без …» и upsell-флага — они были в откатанной рабочей копии.

Печатается **один фискальный чек** штатным POS, как в 178.

## Артефакт

`dist/sixthcup-evotor-5.3.27-head-rollback-vc186.apk`

```bash
adb install -r dist/sixthcup-evotor-5.3.27-head-rollback-vc186.apk
```

Альтернатива — точный APK 178: `dist/sixthcup-evotor-5.3.19-kitchen-queue-vc178.apk`
(ставится только с `-d`, versionCode меньше).

## Проверка

- `:app:testDebugUnitTest` — 683 / 0
- `lintDebug`, `assembleRelease` — успешно

## Если чек всё равно не уходит

Код теперь бит-в-бит как в рабочем 178. Значит причина вне APK:
1. в POS висит незакрытый чек продажи — закройте/аннулируйте его в Эвоторе;
2. обновился EvotorPOS;
3. нет связи с backend (номер очереди/лояльность не мешают оплате, но проверить стоит).

Диагностика: `adb logcat -s SellLauncher IntegrationManager ActivityTaskManager`.
