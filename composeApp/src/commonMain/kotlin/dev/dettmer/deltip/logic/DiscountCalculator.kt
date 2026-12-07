package dev.dettmer.deltip.logic

import dev.dettmer.deltip.model.CalculationResult
import dev.dettmer.deltip.model.PercentDirection
import kotlin.math.round

object DiscountCalculator {
    /** `discount` ist immer der positive Prozentbetrag; die Richtung entscheidet, ob er ab- oder draufgerechnet wird. */
    fun calculate(
        price: Double,
        percent: Double,
        direction: PercentDirection = PercentDirection.DOWN,
    ): CalculationResult {
        val amount = round(price * percent / 100 * 100) / 100
        val signed = if (direction == PercentDirection.UP) amount else -amount
        val finalPrice = round((price + signed) * 100) / 100
        return CalculationResult(original = price, discount = amount, finalPrice = finalPrice)
    }
}
