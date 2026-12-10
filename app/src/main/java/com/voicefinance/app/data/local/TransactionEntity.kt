package com.voicefinance.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad que representa un movimiento financiero local.
 *
 * Tipos soportados:
 * - "INGRESO": Dinero que entra en el mes.
 * - "GASTO": Dinero que sale en el mes.
 * - "AHORRO": Ahorro previo o independiente (suma al total ahorrado SIN alterar ingresos ni gastos).
 */
@Entity(
    tableName = "transactions",
    indices = [Index(value = ["date"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String,        // "GASTO", "INGRESO" o "AHORRO"
    val amount: Double,
    val category: String,
    val description: String,
    val date: String         // Formato ISO estricto: YYYY-MM-DD
) {
    val isIncome: Boolean
        get() = type.equals(TYPE_INCOME, ignoreCase = true)

    val isExpense: Boolean
        get() = type.equals(TYPE_EXPENSE, ignoreCase = true)

    val isSaving: Boolean
        get() = type.equals(TYPE_SAVING, ignoreCase = true)

    companion object {
        const val TYPE_EXPENSE = "GASTO"
        const val TYPE_INCOME = "INGRESO"
        const val TYPE_SAVING = "AHORRO"
    }
}

/**
 * Proyección ligera para pintar indicadores de color en el calendario mensual.
 */
data class DayActivityMarker(
    val date: String,
    val hasIncome: Boolean,
    val hasExpense: Boolean,
    val hasSaving: Boolean
)

/**
 * Resumen agrupado por tipo y categoría para el apartado de Resumen.
 */
data class CategorySummary(
    val type: String,
    val category: String,
    val totalAmount: Double,
    val count: Int
)
