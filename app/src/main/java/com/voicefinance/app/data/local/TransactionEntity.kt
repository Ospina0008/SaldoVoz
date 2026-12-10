package com.voicefinance.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad que representa un movimiento financiero local.
 *
 * Tipos soportados:
 * - "INGRESO": Dinero que entra al saldo disponible para usar.
 * - "GASTO": Dinero que sale del saldo disponible para usar.
 * - "AHORRO": Ahorro previo (suma a Mi Ahorro Guardado SIN quitar del saldo para usar).
 * - "AHORRO_DESDE_SALDO": Traspaso al ahorro (QUITA del saldo para usar y SUMA a Mi Ahorro Guardado, sin contarse como gasto).
 */
@Entity(
    tableName = "transactions",
    indices = [Index(value = ["date"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String,
    val amount: Double,
    val category: String,
    val description: String,
    val date: String         // Formato ISO estricto: YYYY-MM-DD
) {
    val isIncome: Boolean
        get() = type.equals(TYPE_INCOME, ignoreCase = true)

    val isExpense: Boolean
        get() = type.equals(TYPE_EXPENSE, ignoreCase = true)

    val isPriorSaving: Boolean
        get() = type.equals(TYPE_SAVING, ignoreCase = true)

    val isSavingFromBalance: Boolean
        get() = type.equals(TYPE_SAVING_FROM_BALANCE, ignoreCase = true)

    val isAnySaving: Boolean
        get() = isPriorSaving || isSavingFromBalance

    companion object {
        const val TYPE_EXPENSE = "GASTO"
        const val TYPE_INCOME = "INGRESO"
        const val TYPE_SAVING = "AHORRO"
        const val TYPE_SAVING_FROM_BALANCE = "AHORRO_DESDE_SALDO"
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
