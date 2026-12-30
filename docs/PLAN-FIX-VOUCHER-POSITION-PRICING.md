# План фикса: расчёт скидки по сертификату по позициям (как списание баллов)

**Дата:** 2026-12-30  
**APK:** `evotor-app` @ `7f646c4` (vc219, `5.3.60-certificate-price`)  
**Backend:** `sixth-cup` @ `b4aa560` (нормализация `store_uuid` уже в main; на прод должен быть выкачен)  
**Цель:** сертификат применяется → цена **каждой позиции** и итог чека меняются сразу → цены позиций в Эвоторе совпадают с экраном кассы → списание баллов (cashback), подарок, комбо и льгота предзаказа работают без регресса.

---

## 0. Аудит предыдущего плана: чего не хватало

Предыдущий план правильно указал на необходимость единого расчёта в копейках, но не закрывал задачу целиком:

1. Не были зафиксированы **точные типы данных** и сигнатуры функций, которые меняются.
2. Не было указано, что `LoyaltyPreview.of` в обычной ветке (`LoyaltyBenefit.kt:129-147`) берёт итог из `FiscalCalc.split`, а не из фактически применённых цен позиций `FiscalLines.buildWithApplied` — поэтому возможны расхождения экрана и чека.
3. Не было требования показывать **цену позиции со скидкой** в строках корзины (`MainActivity.kt:4305` показывает `line.lineTotal()` без скидки) и сверять её с суммой к оплате.
4. Не был описан **контракт `SellLauncher`**: `extrasVoucher` сейчас определяется по `split.voucherKopecks > 0` (`SellLauncher.kt:218`), а `extrasCb` — по фактическому `built.cashbackKopecks` (`:215`). Это может расходиться, если раскладка по единицам применила меньше запрошенной скидки из-за пола 1 ₽.
5. Не было защиты от регресса **работающего списания баллов**. Нужно не просто «сохранить тесты», а заморозить текущее поведение отдельным differential-тестом и переиспользовать существующий алгоритм `FiscalLines`, а не писать параллельный с другими правилами.
6. Не были перечислены все существующие точки расчёта: `DiscountCalc.compute`, `FiscalCalc.split`, `FiscalLines.buildWithApplied`, `LoyaltyPreview.of`, `DiscountIntegrationService`, `SellLauncher`, `MainActivity.currentBenefits/updateBar`.

---

## 1. Бизнес-логика (эталон)

### 1.1. Денежные единицы

- Все промежуточные расчёты скидки и цен позиций ведутся в **целых копейках** (`Long`).
- Для процентного сертификата цена единицы округляется **вверх до целого рубля**:
  `ceil(цена_руб / 100 * (100 − процент))`.
- Никаких `Double`/`Float` в денежных вычислениях.

### 1.2. Виды сертификата

Сертификат `ResolveVoucher` (`data/Voucher.kt:16-30`):

- `kind = "percent"`, `value = 1..100` — процент;
- `kind = "fixed"`, `value` — сумма в копейках (например, `30000` = 300 ₽).

База для процента — сумма чека после учёта уже выбранного подарка (как сейчас в `DiscountCalc.compute`, `DiscountCalc.kt:86-94`). Для fixed база ограничивает сумму: скидка не больше базы.

### 1.3. Округление — в пользу кассы (до целого рубля)

- `percent`: цена единицы = `ceil(цена_руб / 100 * (100 − value))` рублей,
  в копейках `ceil(unitPriceKopecks * (100 − value) / 10000) * 100`;
  скидка = `unitPriceKopecks − цена`.
  - Пример: `250 ₽ × 15% = 212.5 ₽` → цена `213 ₽` (21300 коп.), скидка `37 ₽` (3700 коп.).
  - Пример: `333 ₽ × 15% = 283.05 ₽` → цена `284 ₽` (28400 коп.), скидка `49 ₽` (4900 коп.).
  - Остаток копеек не дарится, остаётся у кассы.
- `fixed`: `discountKopecks = min(voucher.value.toLong(), baseKopecks)`.
- Общая скидка дополнительно ограничена так, чтобы после применения остался минимум **1 ₽ на единицу позиции** (см. 1.5) и минимум 1 ₽ на чек (существующий `GIFT_FISCAL_MIN_KOPECKS = 100L`, `DiscountCalc.kt:24`).

### 1.4. Взаимоисключение льгот

Сохраняем действующие правила без изменений:

- сертификат и списание баллов (`cashback`) не суммируются: при выбранном сертификате `cashbackKopecks = 0` (`Choice.normalize`, `Choice.kt:20-27`, `DiscountCalc.kt:90-94`);
- подарок и сертификат: если `voucher.stackableWithFreeCup == false`, сертификат не применяется при выбранном подарке (`VoucherCalc.allowedTogether`, `Voucher.kt:85-86`);
- льгота предзаказа перекрывает карточные правила (`FiscalCalc.split`, `FiscalDiscount.kt:52`);
- комбо — отдельная скидка, распределяется пропорционально строкам комбо (`FiscalLines.allocateCombo`, `FiscalDiscount.kt:275-294`).

### 1.5. Раскладка по позициям

Порядок единиц — порядок `Cart.all()`; внутри строки `quantity` разворачивается в единицы (как сейчас `FiscalLines.buildWithApplied:202-207`, `quantity.setScale(0, DOWN).toInt().coerceAtLeast(1)`).

Порядок распределения сохраняется как в текущем рабочем коде:

1. подарок — одна самая дешёвая подарочная единица (`freeEligible && optionId == null`) до 1 ₽;
2. сертификат — последовательно по единицам;
3. кэшбэк/баллы — последовательно по единицам;
4. комбо — пропорционально единицам группы комбо с добором остатка;
5. льгота предзаказа — последовательно;
6. страховочный остаток — последовательно.

Для каждой единицы:

```text
room      = max(0, originalPriceKopecks - currentDiscountKopecks - 100)
take      = min(room, remainingDiscountKopecks)
newPrice  = originalPriceKopecks - (currentDiscountKopecks + take)
```

Следствия:

- каждая единица позиции стоит не меньше `1.00 ₽` (100 копеек);
- если из-за пола 1 ₽ оставшуюся часть скидки применить некуда, она **не применяется** (это в пользу кассы), а не уходит в минус/на другую единицу сверх лимита;
- итоговая цена чека = сумма `finalPriceKopecks` всех единиц;
- `appliedDiscountKopecks = grossKopecks - payableKopecks`.

---

## 2. Текущий код: карта изменений

| Файл / строки | Что сейчас | Что должно стать |
|---|---|---|
| `data/Cart.kt:8-40` (`CartLine`) | `priceRub: BigDecimal`, `quantity: BigDecimal`, `freeEligible`, `optionId`, `comboGroupId` | Тип не меняем. Конвертация в копейки — в новом калькуляторе |
| `data/DiscountCalc.kt:54-69` (`voucherDiscount`) | BigDecimal-процент с `RoundingMode.DOWN` | Делегировать в целочисленную `voucherDiscountKopecks`; вернуть BigDecimal-обёртку для совместимости |
| `data/DiscountCalc.kt:71-98` (`compute`) | Считает `free`, `voucher`, `cashback`, `total` в рублях | Сохранить семантику и поля `Result`; считать через целочисленные helper'ы; **не менять правила cashback** |
| `data/FiscalDiscount.kt:14-31` (`FiscalSplit`) | Поля `gift/voucher/cashback/combo/orderBenefitKopecks` | Публичные поля сохранить без переименований |
| `data/FiscalDiscount.kt:37-99` (`FiscalCalc.split`) | Считает части скидки; для fixed/percent использует `DiscountCalc` | Оставить общую сумму/правила; использовать `voucherDiscountKopecks` для сертификата; не менять порядок и лимиты |
| `data/FiscalDiscount.kt:165-171` (`FiscalLines.Built`) | `lines`, `cashbackKopecks`, `comboKopecks` | Добавить поля с дефолтами: `giftKopecks`, `voucherKopecks`, `orderBenefitKopecks`, вычисляемые `appliedDiscountKopecks`, `payableKopecks`; старый конструктор `Built(lines, cb, combo)` должен компилироваться |
| `data/FiscalDiscount.kt:184-249` (`build/buildWithApplied`) | Сама раскладывает единицы и вызывает `allocateSequential`/`allocateCombo` | Тело перенести в `PositionDiscountCalculator.apply`; `FiscalLines` становится тонкой обёрткой |
| `data/FiscalDiscount.kt:258-294` (`allocateSequential`, `allocateCombo`) | Частные методы `FiscalLines` | Вынести в `PositionDiscountCalculator`; поведение сохранить 1:1 |
| `data/LoyaltyBenefit.kt:129-147` (`LoyaltyPreview.of`, обычная ветка) | Берёт `total/payable` из `FiscalCalc.split`, игнорируя фактический `FiscalLines.build` | При непустых `lines` использовать `FiscalLines.buildWithApplied(lines, bd)` и его фактические суммы/цены; при пустых `lines` оставить текущий fallback для старых тестов/вызовов |
| `data/LoyaltyBenefit.kt:90-127` (orderBenefit/no-card ветки) | orderBenefit уже использует `lines`; no-card — нет | Для единообразия при непустых `lines` использовать `built`; сохранить тесты льготы заказа и комбо |
| `ui/MainActivity.kt:3326-3333` (`currentBenefits`) | Уже передаёт `Cart.all()` | После фикса `LoyaltyPreview` получает фактические цены позиций |
| `ui/MainActivity.kt:3383-3399` (`saveChoice`), `3401-3420` (`logPreviewState`) | Логи выбора; сумма из `currentBenefits` | Добавить в лог `appliedKopecks`, `voucherKopecks`, `lineDiscounts`, сверить `payable` |
| `ui/MainActivity.kt:3449-3470` (`updateBar`) | Обновляет полосу корзины | Использовать `currentBenefits`; после выбора/изменения корзины обновлять и строки, и итог |
| `ui/MainActivity.kt:4267-4310` (строки корзины, `4305 text = rub(line.lineTotal())`) | Показывает полную цену строки | Показывать цену со скидкой (`final line total`) и/или старую цену + «−X ₽» из `AppliedPricing.perLine` |
| `ui/MainActivity.kt:4428-4453` (блок «К оплате») | Уже использует `currentBenefits()` | После фикса совпадает с фактическими позициями; проверить на 2+ позициях и quantity > 1 |
| `ui/MainActivity.kt:4804-4915` (`openBenefitsChooser`) | Выбор сертификата/баллов | Не менять логику выбора; после фикса цены обновляются через `saveChoice → updateBar → currentBenefits` |
| `ui/MainActivity.kt:4916-4990` (`applyVoucherChoice`) | Выбор сертификата с продлением резерва | Не менять бизнес-логику резерва; после `saveChoice` гарантировать перерисовку строк/итога |
| `ui/MainActivity.kt:5422-5500` (`openLoyaltyOrSend`, `sendChosen`) | Отправка чека | Передавать в `SellLauncher` тот же выбор; не сбрасывать сертификат при успешном применении |
| `sell/SellLauncher.kt:92-100` | `split` + `built` | Использовать `built` как единственный фактический результат |
| `sell/SellLauncher.kt:211-218` | `extrasFree = split.giftKopecks>0`, `extrasCb = built.cashbackKopecks`, `extrasVoucher = split.voucherKopecks>0` | `extrasFree = built.giftKopecks>0`, `extrasCb = built.cashbackKopecks` (как сейчас — не менять поведение баллов), `extrasVoucher = built.voucherKopecks>0`; в лог добавить `built`-суммы |
| `integration/DiscountIntegrationService.kt:93-110` | Отдельно считает `DiscountCalc.compute` + `FiscalCalc.split` | Считать `built = FiscalLines.buildWithApplied(Cart.all(), split)` и использовать фактические `built.*`; для позиций чека сохранить текущий источник `gross`/`prices`, чтобы не менять баллы |
| `data/CardSession.kt:163-233` (`extras/sc`) | Контракт `extras.sc` | **Не менять**; `cb` — фактический cashback, `voucherId` — только при `built.voucherKopecks > 0` |

---

## 3. Новый тип/модуль: `PositionDiscountCalculator`

Новый файл: `app/src/main/java/ru/sixthcup/evotor/data/PositionDiscountCalculator.kt`.

### 3.1. Типы данных

```kotlin
/** Входная единица позиции (строка корзины разворачивается по quantity). */
data class PricingLineInput(
    val lineIndex: Int,
    val productUuid: String,
    val name: String,
    val unitPriceKopecks: Long,
    val quantity: Int,
    val freeEligible: Boolean,
    val optionId: Int?,
    val comboGroupId: String?,
)

/** Результат по одной единице позиции. */
data class PricedUnit(
    val lineIndex: Int,
    val productUuid: String,
    val name: String,
    val originalPriceKopecks: Long,
    val discountKopecks: Long,
    val finalPriceKopecks: Long,
) {
    val applied: Boolean get() = discountKopecks > 0L
}

/** Агрегат по исходной строке корзины — для UI (показать цену со скидкой). */
data class LinePricing(
    val lineIndex: Int,
    val productUuid: String,
    val name: String,
    val quantity: Int,
    val originalTotalKopecks: Long,
    val discountKopecks: Long,
    val payableTotalKopecks: Long,
)

/** Полный результат расчёта одного чека. */
data class AppliedPricing(
    val units: List<PricedUnit>,
    val lines: List<LinePricing>,
    val giftKopecks: Long,
    val voucherKopecks: Long,
    val cashbackKopecks: Long,
    val comboKopecks: Long,
    val orderBenefitKopecks: Long,
    val appliedDiscountKopecks: Long,
    val grossKopecks: Long,
    val payableKopecks: Long,
    val voucherId: Int?,
    val floorApplied: Boolean,
)
```

### 3.2. Функции

```kotlin
object PositionDiscountCalculator {

    /** Целочисленная скидка сертификата; округление процента — вниз (в пользу кассы). */
    fun voucherDiscountKopecks(
        baseKopecks: Long,
        voucher: ResolveVoucher?,
        reserved: Boolean = true,
        allowed: Boolean = true,
    ): Long

    /** Развернуть CartLine в PricingLineInput так же, как сейчас FiscalLines (qty floor down, min 1). */
    fun inputsFromCart(lines: List<CartLine>): List<PricingLineInput>

    /** Раскладывает уже посчитанные части FiscalSplit по единицам; возвращает AppliedPricing. */
    fun apply(lines: List<CartLine>, split: FiscalSplit): AppliedPricing
}
```

Псевдокод `apply` (повторяет текущий `FiscalLines.buildWithApplied:187-249` и `allocateSequential/allocateCombo`):

```text
inputs = inputsFromCart(lines)
units = inputs.flatMap { input -> repeat(input.quantity) { Unit(input, price=input.unitPriceKopecks, discount=0) } }

if (split.giftApplied && split.giftKopecks > 0) {
    idx = giftUnitIndex(units, inputs) // самая дешёвая freeEligible && optionId==null
    take = min(split.giftKopecks, room(units[idx]))
    units[idx].discount += take
}
voucherApplied  = allocateSequential(units, split.voucherKopecks)
cashbackApplied = allocateSequential(units, split.cashbackKopecks)
comboApplied    = allocateCombo(units, split.comboKopecks)
orderApplied    = allocateSequential(units, split.orderBenefitKopecks)
leftover        = max(0, split.positionDiscountKopecks - (giftApplied + voucherApplied + cashbackApplied + comboApplied + orderApplied))
if (leftover > 0) allocateSequential(units, leftover)

linesPricing = group units by lineIndex:
    originalTotal = originalPriceKopecks * quantity
    discountTotal = sum(unit.discountKopecks)
    payableTotal  = originalTotal - discountTotal
```

`room(unit, minPriceKopecks = 100L) = max(0, unit.originalPriceKopecks - unit.discountKopecks - minPriceKopecks)`.

Формулы для `voucherDiscountKopecks`:

```text
if voucher == null || !reserved || !allowed || baseKopecks <= 0: return 0
raw = if voucher.kind == "percent": (baseKopecks * voucher.value) / 100  // integer floor
      else: voucher.value.toLong()
return raw.coerceIn(0L, baseKopecks)
```

---

## 4. Точные изменения по файлам

### 4.1. `data/DiscountCalc.kt`

- `voucherDiscount` (`:54-69`) — оставить сигнатуру для существующих тестов; внутри считать через `PositionDiscountCalculator.voucherDiscountKopecks` и возвращать `BigDecimal(kopecks).divide(100, 2, DOWN)`. Проверить, что старые `VoucherTest`/`DiscountCalcTest` дают те же значения.
- `compute` (`:71-98`) — сохранить возвращаемый `Result`, поля и правила `free/cashback/voucher`. Для `voucher` использовать целочисленный helper, чтобы исключить расхождение округления.
- `breakdown` (`:106-150`) — не менять правила; он остаётся для исторических тестов. Новый путь UI/POS — `FiscalLines`/`PositionDiscountCalculator`.

### 4.2. `data/FiscalDiscount.kt`

- `FiscalSplit` (`:14-31`) — **не менять** имена/типы полей.
- `FiscalCalc.split` (`:37-99`) — бизнес-правила и порядок не менять. `voucherRequested` должен браться из `PositionDiscountCalculator.voucherDiscountKopecks(...)` (или из `calc.voucher` с тем же floor — результат обязан совпадать, закрепляется тестами). `maxPosition`, `gift/voucher/cashback/combo` лимиты оставить.
- `FiscalLines.Built` (`:165-171`) — расширить с дефолтами, сохранив совместимость:

```kotlin
data class Built(
    val lines: List<FiscalLine>,
    val cashbackKopecks: Long,
    val comboKopecks: Long,
    val giftKopecks: Long = 0L,
    val voucherKopecks: Long = 0L,
    val orderBenefitKopecks: Long = 0L,
) {
    val appliedDiscountKopecks: Long
        get() = giftKopecks + voucherKopecks + cashbackKopecks + comboKopecks + orderBenefitKopecks
    val payableKopecks: Long get() = FiscalLines.payableKopecks(lines)
}
```

- `FiscalLines.buildWithApplied` (`:187-249`) — заменить ручные `Unit`/`allocateSequential`/`allocateCombo` на вызов `PositionDiscountCalculator.apply(lines, split)`, затем построить `List<FiscalLine>` так же, как сейчас:
  - полные единицы одной строкой `quantity = full`;
  - каждая скидочная единица — отдельной строкой `quantity = 1`, `unitPriceWithDiscount = finalKopecks / 100`;
  - вернуть `Built(lines = out, cashbackKopecks = applied.cashbackKopecks, comboKopecks = applied.comboKopecks, giftKopecks = applied.giftKopecks, voucherKopecks = applied.voucherKopecks, orderBenefitKopecks = applied.orderBenefitKopecks)`.
- `FiscalLines.build` (`:184-185`) и `payableKopecks` (`:252-253`) — сигнатуры не менять.
- `giftUnitIndex`, `room`, `allocateSequential`, `allocateCombo` — перенести в `PositionDiscountCalculator`, сохранив **точный порядок обхода и формулы** (это критично для регресса баллов).

### 4.3. `data/LoyaltyBenefit.kt`

- В `LoyaltyPreview.of` (`:129-147`), обычная ветка:
  ```kotlin
  val bd = FiscalCalc.split(gross, eligible, card, choice, nowSec, comboRub = comboRub)
  val grossKopecks = DiscountCalc.kopecks(gross)
  val built = if (lines.isNotEmpty()) FiscalLines.buildWithApplied(lines, bd) else null
  val appliedKopecks = if (built != null) {
      (grossKopecks - FiscalLines.payableKopecks(built.lines)).coerceAtLeast(0L)
  } else {
      bd.totalDiscountKopecks
  }
  val total = BigDecimal(appliedKopecks).divide(BigDecimal(100), 2, DOWN)
  val payable = BigDecimal((grossKopecks - appliedKopecks).coerceAtLeast(0L))
      .divide(BigDecimal(100), 2, DOWN)
  ```
  - `voucher = rub(if (built != null) built.voucherKopecks else bd.voucherKopecks)`;
  - `free = rub(if (built != null) built.giftKopecks else bd.giftKopecks)`;
  - `cashback = rub(if (built != null) built.cashbackKopecks else bd.cashbackKopecks)`;
  - `voucherTitle = voucher?.title?.takeIf { (built?.voucherKopecks ?: bd.voucherKopecks) > 0L }`;
  - `floorApplied = bd.floorApplied || (built != null && appliedKopecks < bd.totalDiscountKopecks)`.
- Ветка без карты (`:117-127`) и ветка orderBenefit (`:90-115`): для `lines.isNotEmpty()` также использовать `built` для `total/payable`, чтобы экран и чек совпадали; сохранить fallback при пустых `lines` (старые тесты).
- Не менять `Benefits.shortLabel/lines` и формат денег.

### 4.4. `ui/MainActivity.kt`

1. `currentBenefits()` (`:3326-3333`) уже передаёт `Cart.all()`; после фикса `LoyaltyPreview` возвращает фактические суммы.
2. `buildCartPanel` / строки корзины (`:4267-4310`):
   - перед отрисовкой строк получить `val pricing = PositionDiscountCalculator.apply(Cart.all(), FiscalCalc.split(...))` **или** пробросить готовый `AppliedPricing` из `currentBenefits` (лучше единый helper `currentPricing()`);
   - для строки `line` с `lineIndex` показать:
     - если `linePricing.discountKopecks > 0`: старую цену зачёркнутой/мелкой и новую `payableTotalKopecks / 100` + подпись «−X ₽»;
     - если скидки нет: `rub(line.lineTotal())` как раньше;
   - не ломать отображение комбо-строк (`buildComboCartCard`, `:3804-3909`) и подарочных строк.
3. `updateBar()` (`:3449-...`): после `currentBenefits` обновлять `cartTotalView` и `cartSubView` из `payable`/`shortLabel`; убедиться, что `saveChoice` (`:3383`) вызывает `updateBar()` и `safeRender()`.
4. `logPreviewState()` (`:3401-...`): добавить в `DeviceLog` `applied`, `voucherKopecks`, `giftKopecks`, `cashbackKopecks`, `comboKopecks`, `lineDiscounts` (список `lineIndex:discountKopecks`), `payableKopecks`, чтобы в админке видеть фактическую раскладку.
5. `applyVoucherChoice` (`:4916`): не менять логику резерва; после успешного `saveChoice` обеспечить вызов `safeRender`/`updateBar`; при `fresh == null` не оставлять ложное состояние «применён».
6. `sendChosen`/`openLoyaltyOrSend` (`:5422`/`:5470`): не менять контракт выбора; передавать `voucherId` только при фактически применённой скидке (`PositionDiscountCalculator`/`SellLauncher`).

### 4.5. `sell/SellLauncher.kt`

- `:92-100`: `split` и `built` остаются, но `built` теперь содержит `voucherKopecks/giftKopecks/orderBenefitKopecks`.
- `:211-218`:
  ```kotlin
  extrasFree = if (built.giftKopecks > 0L) 1 else 0
  extrasCb = built.cashbackKopecks              // как сейчас — не менять поведение баллов
  extrasHasOp = card.reservationId != null
  extrasVoucher = if (built.voucherKopecks > 0L) voucher?.id ?: 0 else 0
  ```
  В `Log.i`/`DeviceLog` добавить `built.voucherKopecks`, `built.giftKopecks`, `built.appliedDiscountKopecks`, `built.payableKopecks`.
- Позиции в чек формируются из `built.lines` (`:99-100`, `:121`); `Position.setPriceWithDiscountPosition` уже вызывается (`:155-156`) — менять не нужно.
- Проверить, что при `built.voucherKopecks == 0` `voucherId` не уходит в `extras.sc` (как и раньше при `split.voucherKopecks == 0`).

### 4.6. `integration/DiscountIntegrationService.kt`

- `:93-110`: сейчас отдельно `DiscountCalc.compute` + `FiscalCalc.split`; добавить построение `built = FiscalLines.buildWithApplied(Cart.all(), split)` и использовать `built.cashbackKopecks`/`built.voucherKopecks` для фактических значений. `gross`/`prices`/`receiptGross`/`cartGross` не менять, чтобы не затронуть работающие баллы.
- `:124-131` лог `fiscal_discount`: добавить `built.voucherKopecks`, `built.giftKopecks`, `built.appliedDiscountKopecks`, `built.payableKopecks`.
- `:186-214` `savePrintSnapshot`: не менять.

### 4.7. `data/CardSession.kt` и backend

- `CardSession.sc` (`:182-233`) **не менять**: `op`, `voucherId`, `cb`, `free` остаются в прежнем формате.
- Backend `sixth-cup` **не менять** в рамках этого плана: `b4aa560` уже исправляет `store_uuid` и гашение ваучера; сумма скидки сервером не пересчитывается (контракт `extras.sc` прежний).
- Условие выкладки: backend `b4aa560` должен быть на проде до smoke; иначе ваучер может не погаситься.

---

## 5. Защита от регресса списания баллов (обязательно)

### 5.1. Заморозить текущее поведение

До изменения production-кода добавить `LegacyDiscountParityTest` (тестовый helper с копией текущей реализации `FiscalLines.buildWithApplied`/`allocateSequential`/`allocateCombo`/`giftUnitIndex`). В тесте для случайных корзин и `FiscalSplit` с `voucherKopecks = 0` (только подарок/кэшбэк/комбо/orderBenefit) сравнивать:

- `lines` (список `FiscalLine`) — полностью совпадает;
- `cashbackKopecks`, `comboKopecks`, `payableKopecks` — совпадают;
- `PositionDiscountCalculator.apply` не меняет порядок единиц и округление.

Запускать 1000 случайных кейсов + все существующие тесты.

### 5.2. Не менять контракты, на которые опираются баллы

- `FiscalSplit` поля и имена (`positionDiscountKopecks`, `cashbackKopecks`, `comboKopecks`, `voucherId`, `floorApplied`).
- `DiscountCalc.Result` поля (`free`, `voucher`, `cashback`, `total`).
- `CardSession.extras/sc`: `cb` — фактический cashback; `voucherId` — только при живом voucher.
- `SellLauncher` порядок: `extrasCb = built.cashbackKopecks` (не заменять на `split`).
- `DiscountIntegrationService` и `CheckoutChoice` (выбор cashback, сумма в копейках, `Choice.normalize`).
- UI-поток списания баллов: `openBonusSpendSheet`, `BonusSpend`, `saveChoice` не переписывать по логике; только общий калькулятор раскладки.

### 5.3. Обязательные существующие тесты (должны остаться зелёными)

- `FiscalDiscountTest` (подарок, кэшбэк 100%, комбо, ваучер, пол 1 ₽, order benefit) — 282 строки.
- `DiscountCalcTest` (free/cashback/voucher/fixed/percent/floor).
- `LoyaltyBenefitTest` (предпросмотр цены, в т.ч. phone/cashback/voucher).
- `CardSessionExtrasTest` (`sc`, `op`, `cb`, `voucherId`, flat/nested extras).
- `CheckoutChoiceTest`, `Choice*`, `CartChoiceTest`, `BonusSpendTest`.
- `GiftRulesTest`, `OrderBenefitTest`, `VoucherTest`, `ClientOffersTest`.
- `PhoneCertificateFlowTest`.
- Новые: `PositionDiscountCalculatorTest`, `LegacyDiscountParityTest`, `VoucherPositionPricingTest`.

---

## 6. Новые тесты по сертификату

### 6.1. Табличные ожидания (все суммы в копейках)

| Кейс | Вход | Скидка | К оплате |
|---|---|---:|---:|
| 15% от 480 ₽ | 1 × 48000, percent 15 | 7200 | 40800 |
| 20% от 480 ₽ | 1 × 48000, percent 20 | 9600 | 38400 |
| Округление цены вверх до рубля | 1 × 33300, percent 15 | 4900 | 28400 |
| Fixed 300 ₽ | 1 × 48000, fixed 30000 | 30000 | 18000 |
| Fixed больше чека | 1 × 10000, fixed 999999 | 9900 (пол 1 ₽) | 100 |
| 2 позиции | 25000 + 15000, percent 15 | 5900 | 34100 |
| 2 единицы одной строки | 2 × 20000, percent 25 | 10000 | 30000 |
| 2 единицы, скидка 100% | 2 × 10000, percent 100 | 19800 (по 9900) | 200 |
| Подарок + несовместимый сертификат | gift eligible, stackableWithFreeCup=false | 0 | gross |
| Сертификат + баллы | choice voucher + cb | только voucher | gross - voucher |
| Пустая корзина / нет резерва | — | 0 | gross |

### 6.2. Свойства (property test)

Для 1000 случайных корзин и сертификатов проверить:

- `appliedDiscountKopecks == sum(unit.discountKopecks)`;
- `payableKopecks == grossKopecks - appliedDiscountKopecks`;
- каждая единица: `finalPriceKopecks >= 100`;
- `appliedDiscountKopecks <= requestedVoucherKopecks`;
- `sum(linePricing.payableTotalKopecks) == payableKopecks`;
- одинаковые входы → одинаковый результат.

### 6.3. Сквозной тест

`PhoneCertificateFlowTest` (расширить):
1. `suffix/select` JSON (voucher 6, 15% или 20%, `imageUrl:null`) → `CardInfo`;
2. `CardInfoJson.encode/decode`;
3. `ClientOffers.of` содержит сертификат;
4. `Choice.normalize` с voucher;
5. `CartLine` 480 ₽ → `LoyaltyPreview.of(..., lines=listOf(line))` → `payable = 408/384 ₽`;
6. `FiscalLines.buildWithApplied` → сумма `FiscalLine.unitPriceWithDiscount*quantity` = `LoyaltyPreview.payable`;
7. `CardSession.sc` → `voucherId`, `op`, `cb=0`;
8. `SellLauncher`/`extras`: `extrasVoucher` = id только при `built.voucherKopecks > 0`.

---

## 7. Ручной smoke на терминале

1. Собрать корзину 480 ₽ (например, 180 ₽ + 300 ₽).
2. 4 цифры → выбрать клиента с сертификатом 15/20%.
3. Выбрать сертификат:
   - в строке позиции цена изменилась (видно старую и новую/скидку);
   - в полосе корзины и в блоке «К оплате» сумма 408/384 ₽.
4. Изменить количество/добавить/удалить позицию → цена и скидка пересчитываются, сумма позиций = итог.
5. Проверить 2 единицы одной позиции (2 × 200 ₽) — каждая единица не дешевле 1 ₽, сумма сходится.
6. «В чек» → в Эвоторе позиции с ценами со скидкой, итог = UI; в БД `vouchers.used_at IS NOT NULL`, `loyalty_ops.voucher` заполнен, споров `voucher_invalid` нет.
7. Регресс баллов: списать 100 ₽ частично и 100% (до 1 ₽) → цена/чек/`extras.sc.cb` совпадают с прежним поведением; подарок, комбо, order benefit — без изменений.
8. В админке: **Система → Логи → источник «Касса»** — `choice_saved`, `preview_state`, `fiscal_discount`, `extras_written` с одинаковыми `gross/payable/voucher`.

---

## 8. Критерии приёмки (Definition of Done)

- [ ] Есть `PositionDiscountCalculator`; `FiscalLines.buildWithApplied` использует его, старые публичные API/поля совместимы.
- [ ] `LoyaltyPreview.of` с непустыми `lines` считает `total/payable/компоненты` из фактически применённых цен позиций.
- [ ] В корзине показывается цена позиции со скидкой; итог совпадает с `FiscalLines.payableKopecks`.
- [ ] Сертификат percent: цена единицы округляется вверх до целого рубля; fixed — в копейках; пол 1 ₽ на единицу и чек; примеры из §6.1 проходят.
- [ ] `LegacyDiscountParityTest` (1000 кейсов) подтверждает побайтовое совпадение раскладки баллов/подарка/комбо/order benefit.
- [ ] Все существующие тесты (включая `FiscalDiscountTest`, `DiscountCalcTest`, `CardSessionExtrasTest`, `LoyaltyBenefitTest`, `PhoneCertificateFlowTest`) зелёные; новые тесты добавлены.
- [ ] `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease` — успешно.
- [ ] Ручной smoke на терминале: цена позиций и итог меняются, ваучер погашен, баллы/подарок/комбо не сломаны.
- [ ] `SellLauncher` отправляет `voucherId` только при `built.voucherKopecks > 0`; `extras.cb` для баллов не изменился.

---

## 9. Порядок работ и выкладка

1. Заморозить текущее поведение: добавить `LegacyDiscountParityTest`, прогнать существующие тесты.
2. Добавить `PositionDiscountCalculator` + `PositionDiscountCalculatorTest` (табличные/property) и убедиться, что differential-тест баллов зелёный.
3. Перевести `FiscalLines`/`FiscalCalc`/`DiscountCalc` на калькулятор; прогнать все старые тесты.
4. Исправить `LoyaltyPreview`, `SellLauncher`, `DiscountIntegrationService`.
5. Добавить отображение цены позиции со скидкой в корзине и логи `applied/lineDiscounts`.
6. Добавить/расширить `PhoneCertificateFlowTest` и `VoucherPositionPricingTest`.
7. Собрать APK со следующим `versionCode` (220, `5.3.61-certificate-position-pricing`), подписать, проверить метаданные/подпись/хеш.
8. Выложить backend `b4aa560` (если ещё не на прод), затем APK, пройти smoke.
9. Откат: APK-релиз откатывается на предыдущий vc219; backend-контракт не меняется; данные/БД не мигрируются.

## 10. Риски

- **Регресс баллов** — главный риск; закрывается differential-тестом против legacy-реализации и сохранением `extras.sc.cb`/`cashbackKopecks`.
- **Расхождение UI и чека** — закрывается тем, что UI и `SellLauncher` используют один `AppliedPricing`; запрещено считать `payable` отдельно от `FiscalLines`.
- **Пол 1 ₽ / несколько единиц** — если скидка не помещается из-за пола, она уменьшается; итог считается как `gross - applied`, а не как номинальная скидка.
- **Старые сессии/старый кэш** — `CardInfoJson`, `CheckoutChoice`, `CardSession.sc` не меняем; миграция не нужна.
