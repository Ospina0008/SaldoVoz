package com.voicefinance.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    /**
     * Total de ingresos del mes seleccionado (ej. yearMonth = "2026-11").
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = 'INGRESO'
          AND date LIKE :yearMonth || '%'
        """
    )
    fun observeMonthlyIncome(yearMonth: String): Flow<Double>

    /**
     * Total de gastos del mes seleccionado (ej. yearMonth = "2026-11").
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = 'GASTO'
          AND date LIKE :yearMonth || '%'
        """
    )
    fun observeMonthlyExpense(yearMonth: String): Flow<Double>

    /**
     * Balance disponible / ahorrado del mes seleccionado (Ingresos - Gastos).
     */
    @Query(
        """
        SELECT COALESCE(
            SUM(CASE WHEN type = 'INGRESO' THEN amount ELSE -amount END),
            0.0
        )
        FROM transactions
        WHERE date LIKE :yearMonth || '%'
        """
    )
    fun observeMonthlyAvailableBalance(yearMonth: String): Flow<Double>

    /**
     * Dinero total ahorrado acumulado en todo el historial (Todos los Ingresos - Todos los Gastos).
     */
    @Query(
        """
        SELECT COALESCE(
            SUM(CASE WHEN type = 'INGRESO' THEN amount ELSE -amount END),
            0.0
        )
        FROM transactions
        """
    )
    fun observeAllTimeSavedMoney(): Flow<Double>

    /**
     * Total acumulado en la categoría explícita "Ahorro" (o "Inversión").
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE category LIKE '%Ahorro%' OR category LIKE '%Inversi%'
        """
    )
    fun observeDedicatedSavingsFund(): Flow<Double>

    /**
     * Lista reactiva de movimientos filtrados por una fecha exacta (YYYY-MM-DD).
     */
    @Query(
        """
        SELECT *
        FROM transactions
        WHERE date = :exactDate
        ORDER BY id DESC
        """
    )
    fun observeTransactionsByDate(exactDate: String): Flow<List<TransactionEntity>>

    /**
     * Lista completa de todos los ingresos y gastos del mes seleccionado.
     */
    @Query(
        """
        SELECT *
        FROM transactions
        WHERE date LIKE :yearMonth || '%'
        ORDER BY date DESC, id DESC
        """
    )
    fun observeMonthlyTransactions(yearMonth: String): Flow<List<TransactionEntity>>

    /**
     * Resumen agrupado por categoría de cada ingreso y gasto del mes seleccionado.
     */
    @Query(
        """
        SELECT 
            type,
            category,
            COALESCE(SUM(amount), 0.0) AS totalAmount,
            COUNT(*) AS count
        FROM transactions
        WHERE date LIKE :yearMonth || '%'
        GROUP BY type, category
        ORDER BY totalAmount DESC
        """
    )
    fun observeMonthlyCategorySummaries(yearMonth: String): Flow<List<CategorySummary>>

    /**
     * Devuelve los días del mes que tienen al menos un movimiento para mostrar
     * indicadores visuales en el calendario interactivo.
     */
    @Query(
        """
        SELECT 
            date,
            MAX(CASE WHEN type = 'INGRESO' THEN 1 ELSE 0 END) AS hasIncome,
            MAX(CASE WHEN type = 'GASTO' THEN 1 ELSE 0 END) AS hasExpense
        FROM transactions
        WHERE date LIKE :yearMonth || '%'
        GROUP BY date
        """
    )
    fun observeActiveDaysInMonth(yearMonth: String): Flow<List<DayActivityMarker>>
}
