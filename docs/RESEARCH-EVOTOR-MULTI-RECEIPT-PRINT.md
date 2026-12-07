# RESEARCH-EVOTOR-MULTI-RECEIPT-PRINT.md

Исследование по официальной документации Эвотор и исходникам `evotor/integration-library`.
Дата обращения к источникам: **2026-11-26**. Ветка библиотеки: `master`/`develop` (GitHub).
Проверок на живом терминале не было — всё ниже только по документации и коду SDK.

---

## 0. Executive summary

- **A + B достижимо официальными средствами.** A — штатный фискальный чек POS, в который приложение
  впечатывает свои строки через `printExtra` (номер заказа, маска карты, бонусы). B — отдельный
  нефискальный слип через `PrinterService.printDocument(...)` на встроенном принтере.
- **C как отдельный тип документа не существует.** Талон с номером — это ещё один вызов
  `printDocument`. Физически три отрезка получить можно, но «третий чек» — это тот же механизм, что B,
  а не отдельная сущность платформы.
- **Три независимых фискальных документа одной продажи — нет.** `PrintGroup` позволяет разделить чек
  на несколько документов, «как фискальных, так и нефискальных», но это не документированный способ
  выдать гостю и кухне по полноценному фискальному чеку; в `PrintGroup.Type` всего три значения
  (`CASH_RECEIPT`, `INVOICE`, `STRING_UTII`), и как именно помечается нефискальная группа — в доках
  не описано.
- **Печатные группы для кухни в проде — рискованно:** если событие обрабатывают несколько приложений,
  «пользователь каждый раз вручную выбирает необходимое приложение». Для кофейни это лишний шаг
  кассира на каждой продаже.
- **«Крупный номер» официальным текстом не сделать:** `PrintableText` — это только строка, без размера
  шрифта, выравнивания и жирности (подтверждено исходником). Крупный номер — только как
  `PrintableImage` (отрендеренный Bitmap).
- **Внешний кухонный принтер — вне SDK.** `printDocument` работает только со встроенным принтером:
  «Печать возможна только на встроенном принтере».
- **Рекомендация для 6.7:** A = POS-чек + `printExtra`; B = `printDocument` после подтверждённой
  оплаты; C = шапка слипа B (или второй `printDocument`, если нужен отдельный отрезок).
  Печатные группы не использовать.

---

## 1. Таблица механизмов

| Механизм | Официальный? | Фискальный? | Отдельный документ? | Источник |
|---|---|---|---|---|
| `printExtra` (`evo.v2.receipt.sell.printExtra.REQUIRED`) | Да, Java SDK | **Да** (печатается внутри кассового чека) | Нет, это часть чека | [1] developer.evotor.ru/docs/doc_java_receipt_print.html |
| `PrinterService.printDocument(...)` | Да, Java SDK (devices-commons) | **Нет** (произвольные данные на ленте) | Да, отдельный отрезок | [2] doc_java_bill_printer.html; [3] README_printer.md |
| `PrintGroupRequiredEvent` (печатные группы) | Да, Java SDK | Заявлено «как фискальных, так и нефискальных» | Да, несколько групп в одной продаже | [4] doc_java_receipt_printgroups_division.html |
| `SetExtra` (JSON в чек) | Да, Java SDK | Нет, это данные чека | Нет | [5] doc_java_receipt_extras.html |
| `PrintSellReceiptCommand` | Да, Java SDK | Да (печать чека продажи) | Да, но это отдельный фискальный документ | [6] `PrintSellReceiptCommand.kt` |
| `PrintUnprintedDocumentCommand` | Да, Java SDK | Да | Нет, допечатка прерванного | [7] doc_java_finish_print.html |
| Внешний kitchen-принтер (ESC/POS, драйверы) | **Нет в SDK** | Нет | Да | маркет/вендоры, не Эвотор SDK |

---

## 2. Сценарий «клиентский чек» (A)

### 2.1 Что официально разрешено

Приложение может печатать произвольные данные **внутри** кассового чека продажи/возврата/покупки
и точно указывать место. Цитата: «Ваше приложение может печатать произвольные данные внутри
кассовых чеков… Вы также можете точно указать в какой части чека будут напечатаны данные» [1].

### 2.2 Разрешение и манифест

```xml
<uses-permission android:name="ru.evotor.permission.receipt.printExtra.SET" />
```
То же разрешение нужно и для `printDocument` [1][2].

Служба-наследник `IntegrationService` с intent-фильтром:

```xml
<action android:name="evo.v2.receipt.sell.printExtra.REQUIRED" />
<!-- также: payback / buy / buyback, и в новых версиях — correction.income/outcome -->
```
Список констант: `PrintExtraRequiredEvent.NAME_SELL_RECEIPT` и др. [8].

### 2.3 Куда именно можно вставить текст

Пакет `ru.evotor.framework.receipt.print_extras` — ровно пять мест (исчерпывающе) [9][10]:

| Класс | Куда печатает | Параметр |
|---|---|---|
| `PrintExtraPlacePrintGroupTop` | Сверху чека: после клише, **до** текста «Кассовый чек» | `printGroupId` (можно `null` — дефолтная группа) |
| `PrintExtraPlacePrintGroupHeader` | Верхняя часть чека: **после** «Кассовый чек», до имени пользователя | `printGroupId` |
| `PrintExtraPlacePrintGroupSummary` | Низ чека: после итога и списка оплат, **до** «всего оплачено» | `printGroupId` |
| `PrintExtraPlacePositionFooter` | Сразу после конкретной позиции, **до** списка её модификаторов | `positionUuid` |
| `PrintExtraPlacePositionAllSubpositionsFooter` | После позиции и **всех** её модификаторов | `positionUuid` |

Для 6.7 это означает: номер заказа и маску карты логично ставить в `PrintGroupTop` (раньше
«Кассового чека» — гость видит первым), бонусы/подарок — в `PrintGroupSummary`, а состав напитка
(молоко/сироп) — в `PositionFooter`/`PositionAllSubpositionsFooter` по uuid позиции.

### 2.4 Что можно печатать

`IPrintable` — три типа [2][11][12]:

- `PrintableText(String)` — **только текст**. В исходнике один конструктор с одним полем `text`;
  размера шрифта, выравнивания, жирности, переноса строк в API нет.
- `PrintableBarcode(String, BarcodeType)` — `CODE39`, `EAN8`, `EAN13`, `UPCA`, **`QR_CODE`**.
- `PrintableImage(Bitmap)` — картинка; единственный официальный способ сделать «крупный номер»
  (рендер текста в Bitmap).

Ограничения:

- «Пустые элементы в массиве `IPrintable` приведут к исключению» [1].
- Ширина строки и бумаги — через `getAllowableSymbolsLineLength(deviceId)` и
  `getAllowablePixelLineLength(deviceId)` [2].
- Максимальная длина `PrintableText` в документации **не указана — не подтверждено**.
- Многострочный текст: явного контракта нет; на практике обычно передают `\n`, но это
  **не подтверждено** документацией.

### 2.5 Попадает ли текст в ОФД

- В официальном формате документа продажи (`pos-docs/02-SELL.json`) **нет** полей `printExtra` [13].
  Там есть `extras` («Поля с дополнительной информацией… Эвотор определяет, какие дополнительные
  поля необходимо вернуть») и `extraKeys` у позиции.
- Прямого утверждения «текст `printExtra` не уходит в ОФД» в документации **нет — не подтверждено**.
- Практический вывод, требующий юридической проверки: `printExtra` — это вёрстка бумажного чека,
  а не фискальный реквизит; фискальные реквизиты формирует ККТ. Нельзя выдавать произвольный текст
  за реквизит (см. §6).

### 2.6 Итог по A

A реализуется: фискальный чек печатает POS, приложение добавляет свои строки через `printExtra`.
Ограничение: нет шрифтов/размеров — «крупный номер» только картинкой.

---

## 3. Сценарий «слип бариста» (B)

### 3.1 Что официально разрешено

`PrinterService.printDocument(int deviceId, PrinterDocument doc)` печатает массив `IPrintable`
на чековой ленте [2][3]. Это отдельный вызов, не связанный с фискализацией: принтер используется
для «печати произвольных данных (текста, изображений, штрихкодов или QR-кодов) на чековой ленте» [2].

### 3.2 Как вызывать

1. В `onCreate` Application/Activity: `DeviceServiceConnector.startInitConnections(getApplicationContext())`
   (асинхронно).
2. `DeviceServiceConnector.getPrinterService()` — сервис, не `null`; при недоступности —
   `ServiceNotConnectedException`.
3. `printDocument(Constants.DEFAULT_DEVICE_INDEX, new PrinterDocument(...))`.
4. **Не в главном потоке**: иначе `DeviceServiceOperationOnMainThreadException` [2][3].
5. Только встроенный принтер: «вместо номера устройства всегда передавайте константу
   `ru.evotor.devices.commons.Constants.DEFAULT_DEVICE_INDEX`» [2].

### 3.3 Фискальность

- Печать идёт через сервис оборудования, а не через ККТ: кассовых реквизитов (ФН, ФД, ФПД, «КАССОВЫЙ ЧЕК»)
  документ не содержит и в ФН не регистрируется — это **следует из назначения API** [2][3].
- Явной юридической формулировки «документ нефискальный» в docs **нет — не подтверждено**.
  На слипе стоит явно печатать «НЕ ФИСКАЛЬНЫЙ ДОКУМЕНТ / ТАЛОН» (см. §6).

### 3.4 Блокирует ли оплату

- Документация **не регламентирует** одновременность с печатью фискального чека: сказано только
  «не в главном потоке» и «операции с удалённым сервисом могут занимать длительное время» [2][3].
- `printDocument` синхронный (void + исключения), но фоновый поток обязателен.
- Рекомендация (не из docs): вызывать **после** успешного ответа POS о печати чека, чтобы не
  конкурировать за принтер с ККТ. Это инженерное решение, **не подтверждено** документацией.

### 3.5 Модели 5 / 7.2 / 10

- Официально: «Все модели смарт-терминалов оборудованы встроенным принтером чеков» [2].
- Различий по моделям для `printDocument` в документации **не описано — не подтверждено**.
  Нужна проверка на конкретном парке (как минимум ширина ленты и `getAllowablePixelLineLength`).

### 3.6 Итог по B

B реализуется официально: `printDocument` с текстом/картинкой. Цены и лояльность просто не печатаем.
Крупный номер — `PrintableImage`.

---

## 4. Печатные группы — применимость к кухне

### 4.1 Что заявлено

«Обрабатывая это событие, приложения могут разделить соответствующий чек на несколько документов
(**как фискальных, так и нефискальных**). Также, вы можете выбирать какие данные будет содержать
тот или иной документ» [4].

Событие рассылается «каждый раз перед печатью чека покупки, продажи или возврата» [4].
Обработчик — `PrintGroupRequiredEventProcessor`, результат — `PrintGroupRequiredEventResult`
со списком `SetPrintGroup(printGroup, paymentPurposeIds, positionUuids)` [4][14].
Печатаются группы, у которых `shouldPrintReceipt = true` [4][15].

### 4.2 Что смущает

1. **Типы групп:** `PrintGroup.Type` = `CASH_RECEIPT` («Кассовый чек, напечатанный средствами ККМ»),
   `INVOICE` («квитанция»), `STRING_UTII` («ЕНВД чек, напечатанный строками») [15].
   Отдельного `NON_FISCAL` **нет**. Как именно оформить нефискальный слип кухни — в docs
   **не описано — не подтверждено**.
2. **Ручной выбор приложения:** «если на смарт-терминале установлено несколько приложений, которые
   могут обработать событие, пользователь каждый раз вручную выбирает необходимое приложение» [4].
   Для кассы на потоке это неприемлемо.
3. **Количество физических бумаг** при разделении на две `CASH_RECEIPT`-группы в docs **не описано**.
   Ожидаемо это два фискальных документа (два ФД), но это **не подтверждено** и юридически спорно
   для одной продажи одному юрлицу.
4. Группы применимы только к чекам покупки/продажи/возврата [4].

### 4.3 Ответ

Печатные группы — **не** инструмент «фискальный гостю + слип на кухню». Документированный сценарий —
разные юрлица/платежи внутри одной продажи. Для кухни правильнее `printDocument`.

---

## 5. Рекомендуемая архитектура для 6.7

### 5.1 Минимум железа (только встроенный принтер)

```
Оплата в POS
   │
   ├─ фискальный чек (POS)  ── printExtra:
   │     PrintGroupTop     → «ЗАКАЗ № 47», маска карты, «+120 бонусов»
   │     PrintGroupSummary → подарок/кэшбэк, если нужно
   │
   ├─ printDocument #1 (нефискальный слип бариста):
   │     PrintableImage  → крупный номер заказа
   │     PrintableText   → «КАПУЧИНО 350 мл», «молоко: овсяное», «сироп: карамель»
   │     (без цен, без лояльности, «НЕ ФИСКАЛЬНЫЙ ДОКУМЕНТ»)
   │
   └─ printDocument #2 (опционально, талон C):
         PrintableImage/PrintableText → только номер
```

- A = фискальный чек с `printExtra` (фискальность остаётся за POS/ККТ).
- B = один `printDocument`; цены не печатаются по составу документа.
- C = либо шапка B, либо второй `printDocument` (тот же API, отдельного типа «талон» нет).
- Порядок: `printDocument` — после подтверждённой печати чека; каждая печать — в фоновом потоке.

### 5.2 Внешний кухонный принтер

- В integration-library внешних принтеров **нет**: `printDocument` только на встроенном [2].
- Внешний ESC/POS — это драйвер/приложение вендора (СОФТ-Центр и аналоги) или маркет-приложение
  Эвотор. Это **не SDK Эвотор**, интеграция будет через свой сокет/файл/сервис вендора, и
  официальных гарантий платформы на это нет.
- Нужен внешний принтер, если: слипы должны печататься на кухне (а не у кассы), нужна другая ширина/
  скорость, или нужен отрыв без участия кассира. Тогда B уходит на внешний принтер, а C остаётся
  на встроенном.

---

## 6. Риски 54-ФЗ / ОФД

1. **Нельзя имитировать фискальный чек.** Нефискальный слип не должен содержать «КАССОВЫЙ ЧЕК»,
   ФН/ФД/ФПД, сумму расчёта, признак расчёта, QR ОФД. Иначе он визуально неотличим от чека.
2. **`printExtra` — не фискальный реквизит.** Это дополнительная печать; переносить туда обязательные
   реквизиты (наименование, цена, налог) нельзя — их печатает ККТ.
3. **Разделение одной продажи на несколько фискальных чеков** без нескольких юрлиц/платежей —
   юридически спорно; в docs этот сценарий не описан (**не подтверждено**).
4. **ОФД:** официального утверждения, что `printExtra` не попадает в ОФД, нет. В формате документа
   (`02-SELL.json`) полей `printExtra` нет [13]; фискальные реквизиты формирует ККТ. Перед
   использованием персональных данных (маска карты, бонусы) на бумаге нужна проверка у бухгалтера/
   юриста — **не подтверждено**.
5. **Номер очереди 6.7 ≠ `receipt_number` ККТ.** В `02-SELL.json` есть `number` и
   `DOCUMENT_CLOSE_FPRINT.receiptNumber` — это номера фискального документа [13]. Номер заказа 6.7
   нельзя печатать как «номер чека» рядом с ФД; подписывайте явно: «Заказ № 47».

---

## 7. Связь с лояльностью (`SetExtra`)

- `SetExtra(JSONObject)` записывает произвольный JSON в чек; доступен при открытии чека,
  применении скидки, изменении позиций, а также в результатах событий `printExtra`/`printGroup` [5][16].
- В документе `02-SELL.json` это поле `extras`; оно возвращается приложению по его токену [13].
- `Position.ExtraKey(identity, appId, description)`: `description` в формате документа помечено как
  «Текстовое описание, которое печатается на чеке» [13]. Это второй (позиционный) способ вывести
  текст, привязанный к позиции; отдельной статьи в docs нет — **частично подтверждено**.
- `SetExtra` — это **данные**, не печать: чтобы что-то появилось на бумаге, нужен `printExtra`
  (или `ExtraKey.description`).
- В облако документов Эвотор уходит сформированный документ с `extras`; текст `printExtra` в нём
  не описан (**не подтверждено**).

### 7.1 Что нельзя

- Печатать бонусы как «скидку» в фискальных реквизитах, если скидки не было в расчёте.
- Класть номер заказа в `receipt_number`.
- Рассчитывать, что `SetExtra` сам что-то напечатает.

---

## 8. Что нельзя сделать по документации

1. Официально получить **три независимых фискальных чека** одной продажи.
2. Задать **размер шрифта / выравнивание / жирность** для `PrintableText` (только текст или картинка).
3. Печатать через `PrinterService` на **внешнем** принтере.
4. Узнать из docs **максимальную длину** `PrintableText` и гарантии по многострочности.
5. Подтвердить, что текст `printExtra` **не попадает в ОФД** (утверждения нет).
6. Подтвердить, как именно помечать **нефискальную печатную группу** (в `PrintGroup.Type` нет
   соответствующего значения).
7. Подтвердить одинаковое поведение `printDocument`/`printExtra` на 5 / 7.2 / 10 (общая фраза
   «все модели» есть, различий и матрицы совместимости нет).
8. Напечатать «копию» фискального чека командой: `PrintUnprintedDocumentCommand` — только допечатка
   прерванного документа [7], не копия.

---

## 9. Ссылки

Все страницы открывались 2026-11-26.

1. Печать внутри кассового чека — https://developer.evotor.ru/docs/doc_java_receipt_print.html
2. Работа с принтером чеков — https://developer.evotor.ru/docs/doc_java_bill_printer.html
3. README_printer.md — https://github.com/evotor/integration-library/blob/master/Read_me_files/README_printer.md
4. Разделение чека на печатные группы — https://developer.evotor.ru/docs/doc_java_receipt_printgroups_division.html
5. Создание дополнительных полей в чеке — https://developer.evotor.ru/docs/doc_java_receipt_extras.html
6. `PrintSellReceiptCommand.kt` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/framework/core/action/command/print_receipt_command/PrintSellReceiptCommand.kt
7. Допечать фискального документа — https://developer.evotor.ru/docs/doc_java_finish_print.html
8. `PrintExtraRequiredEvent.kt` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/framework/core/action/event/receipt/print_extra/PrintExtraRequiredEvent.kt
9. Пакет `print_extras` — https://developer.evotor.ru/integration-library/ru/evotor/framework/receipt/print_extras/package-summary.html
10. `PrintExtraPlaceType` — https://developer.evotor.ru/integration-library/ru/evotor/framework/receipt/print_extras/PrintExtraPlaceType.html
11. `PrintableText.java` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/devices/commons/printer/printable/PrintableText.java
12. `PrintableBarcode.BarcodeType` — https://developer.evotor.ru/integration-library/ru/evotor/devices/commons/printer/printable/PrintableBarcode.BarcodeType.html
13. Формат документа SELL — https://github.com/evotor/documentation-api/blob/master/pos-docs/02-SELL.json
14. `SetPrintGroup.kt` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/framework/core/action/event/receipt/changes/receipt/SetPrintGroup.kt
15. `PrintGroup.java` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/framework/receipt/PrintGroup.java
16. `SetExtra.kt` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/framework/core/action/event/receipt/changes/receipt/SetExtra.kt
17. `PrinterService.java` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/devices/commons/services/PrinterService.java
18. `PrintExtraPlacePositionFooter.kt` — https://github.com/evotor/integration-library/blob/master/src/main/java/ru/evotor/framework/receipt/print_extras/PrintExtraPlacePositionFooter.kt
