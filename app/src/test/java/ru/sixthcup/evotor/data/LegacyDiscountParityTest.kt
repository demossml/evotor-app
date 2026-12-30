package ru.sixthcup.evotor.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Random

/**
 * Заморозка текущего поведения списания баллов/подарка/комбо/льготы заказа.
 * Новый PositionDiscountCalculator обязан давать тот же результат, что старая
 * реализация FiscalLines.buildWithApplied, иначе регресс баллов на проде.
 */
class LegacyDiscountParityTest {

    private data class LegacyUnit(
        val lineIndex: Int,
        val priceKopecks: Long,
        val comboGroupId: String?,
    ) {
        var discount: Long = 0L
    }

    private fun legacyRoom(unit: LegacyUnit): Long =
        (unit.priceKopecks - unit.discount - DiscountCalc.GIFT_FISCAL_MIN_KOPECKS).coerceAtLeast(0L)

    private fun legacyAllocateSequential(units: List<LegacyUnit>, amount: Long): Long {
        if (amount <= 0L) return 0L
        var remaining = amount
        for (unit in units) {
            if (remaining <= 0L) break
            val take = minOf(legacyRoom(unit), remaining)
            if (take <= 0L) continue
            unit.discount += take
            remaining -= take
        }
        return amount - remaining
    }

    private fun legacyAllocateCombo(units: List<LegacyUnit>, amount: Long): Long {
        if (amount <= 0L) return 0L
        val comboUnits = units.filter { it.comboGroupId != null }
        val targets = comboUnits.ifEmpty { units }
        var remaining = amount
        val weight = targets.sumOf { it.priceKopecks }
        if (weight > 0L) {
            targets.forEachIndexed { index, unit ->
                if (remaining <= 0L) return@forEachIndexed
                val share = if (index == targets.lastIndex) remaining else amount * unit.priceKopecks / weight
                val take = minOf(legacyRoom(unit), share.coerceAtLeast(0L), remaining)
                if (take <= 0L) return@forEachIndexed
                unit.discount += take
                remaining -= take
            }
        }
        if (remaining > 0L) remaining -= legacyAllocateSequential(targets, remaining)
        if (remaining > 0L) remaining -= legacyAllocateSequential(units, remaining)
        return amount - remaining
    }

    private fun legacyGiftUnitIndex(prices: List<Long>, lines: List<CartLine>): Int? {
        var best: Int? = null
        var bestPrice = Long.MAX_VALUE
        var offset = 0
        lines.forEach { line ->
            val qty = line.quantity.setScale(0, RoundingMode.DOWN).toInt().coerceAtLeast(1)
            if (line.freeEligible && line.optionId == null) {
                for (k in 0 until qty) {
                    val i = offset + k
                    if (i < prices.size && prices[i] < bestPrice) {
                        bestPrice = prices[i]
                        best = i
                    }
                }
            }
            offset += qty
        }
        return best
    }

    private fun legacyBuild(lines: List<CartLine>, split: FiscalSplit): FiscalLines.Built {
        val plain = lines.map {
            FiscalLine(
                productUuid = it.productUuid,
                name = it.name,
                quantity = it.quantity,
                unitPrice = it.priceRub,
                unitPriceWithDiscount = null,
                recipe = it.recipe,
                comboGroupId = it.comboGroupId,
            )
        }
        if (split.positionDiscountKopecks <= 0L) return FiscalLines.Built(plain, 0L, 0L)
        val units = ArrayList<LegacyUnit>()
        lines.forEachIndexed { idx, line ->
            val qty = line.quantity.setScale(0, RoundingMode.DOWN).toInt().coerceAtLeast(1)
            val priceKopecks = DiscountCalc.kopecks(line.priceRub)
            repeat(qty) { units.add(LegacyUnit(idx, priceKopecks, line.comboGroupId)) }
        }
        if (units.isEmpty()) return FiscalLines.Built(plain, 0L, 0L)
        var giftApplied = 0L
        if (split.giftApplied && split.giftKopecks > 0L) {
            val giftIdx = legacyGiftUnitIndex(units.map { it.priceKopecks }, lines)
            if (giftIdx != null) {
                val unit = units[giftIdx]
                val take = minOf(split.giftKopecks, legacyRoom(unit))
                unit.discount += take
                giftApplied = take
            }
        }
        val voucherApplied = legacyAllocateSequential(units, split.voucherKopecks)
        val cashbackApplied = legacyAllocateSequential(units, split.cashbackKopecks)
        val comboApplied = legacyAllocateCombo(units, split.comboKopecks)
        val orderApplied = legacyAllocateSequential(units, split.orderBenefitKopecks)
        val accounted = giftApplied + voucherApplied + cashbackApplied + comboApplied + orderApplied
        val leftover = (split.positionDiscountKopecks - accounted).coerceAtLeast(0L)
        if (leftover > 0L) legacyAllocateSequential(units, leftover)
        val out = ArrayList<FiscalLine>(plain.size + 2)
        lines.forEachIndexed { idx, _ ->
            val lineUnits = units.filter { it.lineIndex == idx }
            val full = lineUnits.filter { it.discount == 0L }.size
            if (full > 0) out.add(plain[idx].copy(quantity = BigDecimal(full)))
            lineUnits.filter { it.discount > 0L }.forEach { u ->
                val discounted = u.priceKopecks - u.discount
                out.add(
                    plain[idx].copy(
                        quantity = BigDecimal.ONE,
                        unitPriceWithDiscount = BigDecimal(discounted).divide(BigDecimal(100), 2, RoundingMode.DOWN),
                    ),
                )
            }
        }
        return FiscalLines.Built(out, cashbackApplied, comboApplied)
    }

    @Test
    fun `cashback gift combo and order benefit allocation matches legacy exactly`() {
        val rnd = Random(20261230L)
        repeat(1000) {
            val count = 1 + rnd.nextInt(4)
            val lines = (0 until count).map { i ->
                val priceKopecks = 100 + rnd.nextInt(30000)
                CartLine(
                    productUuid = "p$i",
                    name = "Item $i",
                    priceRub = BigDecimal(priceKopecks).divide(BigDecimal(100), 2, RoundingMode.DOWN),
                    quantity = BigDecimal(1 + rnd.nextInt(3)),
                    freeEligible = rnd.nextBoolean(),
                    optionId = if (rnd.nextInt(5) == 0) 7 else null,
                    comboGroupId = if (rnd.nextInt(3) == 0) "g${rnd.nextInt(2)}" else null,
                )
            }
            val giftApplied = rnd.nextInt(4) == 0
            val giftKopecks = if (giftApplied) rnd.nextInt(5000).toLong() else 0L
            val cashback = rnd.nextInt(5000).toLong()
            val combo = rnd.nextInt(2000).toLong()
            val order = rnd.nextInt(2000).toLong()
            val split = FiscalSplit(
                positionDiscountKopecks = giftKopecks + cashback + combo + order,
                receiptDiscountKopecks = 0L,
                giftApplied = giftApplied,
                voucherId = null,
                floorApplied = false,
                giftKopecks = giftKopecks,
                voucherKopecks = 0L,
                cashbackKopecks = cashback,
                comboKopecks = combo,
                orderBenefitKopecks = order,
            )
            val legacy = legacyBuild(lines, split)
            val current = FiscalLines.buildWithApplied(lines, split)
            assertEquals(legacy.lines, current.lines)
            assertEquals(legacy.cashbackKopecks, current.cashbackKopecks)
            assertEquals(legacy.comboKopecks, current.comboKopecks)
            assertEquals(FiscalLines.payableKopecks(legacy.lines), current.payableKopecks)
        }
    }
}
