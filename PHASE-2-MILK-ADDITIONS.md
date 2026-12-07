# PHASE 2 — Добавки vs молоко

Цель: молочный товар не должен показываться и фискалиться вторым способом, если сервер уже
отдал его в схеме молока. Второй дедуп на клиенте не изобретаем — доверяем серверу.

## Факт по проду

`GET /products/4/configuration` (Капучино): в `milk` 5 опций (free + 4 платных, productId 63–66),
в `additions` 24 опции на объём; пересечение `milk ∩ additions` по `productId` — **пусто**.
Сервер уже убрал молоко из добавок.

## Клиент

[ConfigOptsMapper.all](../app/src/main/java/ru/sixthcup/evotor/ui/ConfigOptsMapper.kt:90) кладёт
в `extra` только добавки, у которых `groupKey` не `milk`; сами молочные опции строятся
исключительно из `cfg.milk`. Секция «Добавки» не получает заголовок «Молоко» повторно.

## Тест

[ConfigSheetRenderTest](../app/src/test/java/ru/sixthcup/evotor/ui/ConfigSheetRenderTest.kt):
`milk is not duplicated in the additions section` —

- секции листа ровно `Объём · Молоко · Сироп · Сахар · Добавки`, «Молоко» один раз;
- ни одна подпись из `milk` не встречается среди сиропов/сахара/добавок.

## Изменения кода

Нет. `SheetToppings`, merge каталога и `DrinkConfig` не трогались.
