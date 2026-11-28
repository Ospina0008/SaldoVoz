package com.voicefinance.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad que representa un movimiento financiero registrado por voz o manualmente.
 */
@Entity(
    tableName = "transactions",
    indices = [Index(value = ["date"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String,        // "GASTO" o "INGRESO"
    val amount: Double,
    val category: String,
    val description: String,
    val date: String         // Formato ISO estricto: YYYY-MM-DD
) {
    val isIncome: Boolean
        get() = type.equals(TYPE_INCOME, ignoreCase = true)

    companion object {
        const val TYPE_EXPENSE = "GASTO"
        const val TYPE_INCOME = "INGRESO"
    }
}

/**
 * Proyección ligera para pintar indicadores en el calendario mensual.
 */
data class DayActivityMarker(
    val date: String,
    val hasIncome: Boolean,
    val hasExpense: Boolean
)

/**
 * Resumen agrupado por tipo y categoría para el apartado de Resumen de Ingresos y Gastos.
 */
data class CategorySummary(
    val type: String,
    val category: String,
    val totalAmount: Double,
    val count: Int
)
