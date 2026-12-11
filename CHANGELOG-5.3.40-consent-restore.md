# 5.3.40-consent-restore (versionCode 199)

Возвращено согласие гостя на обработку телефона — как условие **полного** телефонного
пути. Поиск по 4 цифрам остался без галочки.

## Поведение

| Согласие | 4 цифры | 10–11 цифр |
|---|---|---|
| не стоит | поиск по суффиксу | сообщение про галочку, HTTP не уходит |
| стоит | поиск по суффиксу | lookup → карточка или выпуск карты |

- Галочка сверху шита, сбрасывается при каждом открытии и для каждого гостя.
- Согласие проверяется перед сетевым вызовом: без него полный lookup не уходит.
- «Создать карту» — **только кнопкой**, авто-выпуска после lookup-miss нет.
- Второй чекбокс из экрана создания убран: используется верхний. Сняли галочку до
  нажатия «Создать» — блок, ошибка на чекбоксе и скролл к нему.
- QR, предзаказ, бонусы и суффиксный select не менялись.

## Код

- `data/PhoneConsent.kt` — правило `fullLookupAllowed` / `createAllowed` + текст.
- `ui/MainActivity.kt` — чекбокс в `showPhoneCardSheet`, гейт в `searchFull`,
  `renderCreate` без собственного чекбокса.
- `CustomersApi.CONSENT_MESSAGE` удалён (сообщение теперь одно — `PhoneConsent.MESSAGE`).

## Проверка

- `:app:testDebugUnitTest` — `PhoneConsentTest` (3) + прежние тесты.
- `:app:assembleRelease` — ключ 6.7 Coffee.
- APK: `dist/sixthcup-evotor-5.3.40-consent-restore-vc199.apk`.

## Не менялось

Backend, `resolve`, суффиксные маршруты, `SellLauncher`, `ReceiptValidator`,
`DiscountIntegrationService`, сканер, комбо.
