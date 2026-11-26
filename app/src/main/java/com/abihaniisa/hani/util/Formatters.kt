package com.abihaniisa.hani.util

import com.abihaniisa.hani.data.local.entity.PackagingLevel
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ComputedLevelBreakdown(
    val levelIndex: Int,
    val levelName: String,
    val quantityPerParent: Double,
    val cumulativeUnitsFromBatch: Double,
    val unitCost: Double
)

object Formatters {
    private val moneyFormat = DecimalFormat("#,##0.##")
    private val strictTwoDecimalFormat = DecimalFormat("#,##0.00")
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())

    fun formatMoney(amount: Double, symbol: String = "₦"): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = if (absVal % 1.0 == 0.0) {
            moneyFormat.format(absVal)
        } else {
            strictTwoDecimalFormat.format(absVal)
        }
        return if (amount < -0.004) "-$symbol$formatted" else "$symbol$formatted"
    }

    fun formatNumber(value: Double): String = moneyFormat.format(value)

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))
    fun formatTime(millis: Long): String = timeFormat.format(Date(millis))
    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    /**
     * Computes exact hierarchical unit cost at every packaging level.
     * Example: Total Purchase = ₦48,000
     * Level 1: Carton (qty = 4) -> 4 Cartons total -> ₦12,000 / Carton
     * Level 2: Pack (qty = 12 per Carton) -> 48 Packs total -> ₦1,000 / Pack
     * Level 3: Piece (qty = 10 per Pack) -> 480 Pieces total -> ₦100 / Piece
     */
    fun computePackagingBreakdown(
        totalPurchaseCost: Double,
        levels: List<PackagingLevel>
    ): List<ComputedLevelBreakdown> {
        val result = mutableListOf<ComputedLevelBreakdown>()
        var cumulativeUnits = 1.0
        levels.forEachIndexed { index, level ->
            val qty = if (level.quantityPerParent > 0.0) level.quantityPerParent else 1.0
            cumulativeUnits *= qty
            val unitCost = if (cumulativeUnits > 0.0) totalPurchaseCost / cumulativeUnits else 0.0
            result.add(
                ComputedLevelBreakdown(
                    levelIndex = index + 1,
                    levelName = level.levelName.ifBlank { "Level ${index + 1}" },
                    quantityPerParent = qty,
                    cumulativeUnitsFromBatch = cumulativeUnits,
                    unitCost = unitCost
                )
            )
        }
        return result
    }
}
