package com.voicefinance.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad que representa un movimiento financiero registrado por voz o manualmente.
 *
 * Se indexa la columna `date` (formato ISO `YYYY-MM-DD`) para optimizar las consultas
 * tanto por fecha exacta como por prefijo mensual (`YYYY-MM%`).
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
 * Proyección ligera para pintar indicadores en el calendario mensual sin cargar
 * todos los registros completos de cada día en memoria.
 */
data class DayActivityMarker(
    val date: String,
    val hasIncome: Boolean,
    val hasExpense: Boolean
)
