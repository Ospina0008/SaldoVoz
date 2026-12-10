package com.voicefinance.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    /**
     * Total de ingresos del mes seleccionado (NO incluye ahorros previos).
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
     * Total de gastos del mes seleccionado.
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
     * Balance disponible del mes seleccionado (Ingresos del mes - Gastos del mes).
     * Los movimientos de tipo 'AHORRO' no quitan ni alteran este balance.
     */
    @Query(
        """
        SELECT COALESCE(
            SUM(CASE
                WHEN type = 'INGRESO' THEN amount
                WHEN type = 'GASTO' THEN -amount
                ELSE 0.0
            END),
            0.0
        )
        FROM transactions
        WHERE date LIKE :yearMonth || '%'
        """
    )
    fun observeMonthlyAvailableBalance(yearMonth: String): Flow<Double>

    /**
     * Total histórico de todos los ingresos registrados (sin filtro de mes).
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = 'INGRESO'
        """
    )
    fun observeAllTimeIncome(): Flow<Double>

    /**
     * Total histórico de todos los gastos registrados (sin filtro de mes).
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = 'GASTO'
        """
    )
    fun observeAllTimeExpense(): Flow<Double>

    /**
     * Ahorro por balance histórico (Todos los Ingresos - Todos los Gastos).
     */
    @Query(
        """
        SELECT COALESCE(
            SUM(CASE
                WHEN type = 'INGRESO' THEN amount
                WHEN type = 'GASTO' THEN -amount
                ELSE 0.0
            END),
            0.0
        )
        FROM transactions
        """
    )
    fun observeAllTimeBalanceSaved(): Flow<Double>

    /**
     * Dinero ahorrado previo / independiente (tipo 'AHORRO') que NO quita dinero del Ingreso.
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = 'AHORRO'
        """
    )
    fun observeIndependentSavingsTotal(): Flow<Double>

    /**
     * Total de aportes independientes de ahorro registrados en el mes seleccionado.
     */
    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = 'AHORRO'
          AND date LIKE :yearMonth || '%'
        """
    )
    fun observeMonthlyIndependentSavings(yearMonth: String): Flow<Double>

    /**
     * Historial completo de todos los ahorros previos/independientes agregados.
     */
    @Query(
        """
        SELECT *
        FROM transactions
        WHERE type = 'AHORRO'
        ORDER BY date DESC, id DESC
        """
    )
    fun observeAllIndependentSavings(): Flow<List<TransactionEntity>>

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
     * Lista completa de todos los movimientos del mes seleccionado.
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
     * Resumen agrupado por tipo y categoría del mes seleccionado.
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
     * Indicadores por día para el calendario interactivo (Ingreso, Gasto, Ahorro).
     */
    @Query(
        """
        SELECT 
            date,
            MAX(CASE WHEN type = 'INGRESO' THEN 1 ELSE 0 END) AS hasIncome,
            MAX(CASE WHEN type = 'GASTO' THEN 1 ELSE 0 END) AS hasExpense,
            MAX(CASE WHEN type = 'AHORRO' THEN 1 ELSE 0 END) AS hasSaving
        FROM transactions
        WHERE date LIKE :yearMonth || '%'
        GROUP BY date
        """
    )
    fun observeActiveDaysInMonth(yearMonth: String): Flow<List<DayActivityMarker>>
}
