package com.voicefinance.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicefinance.app.R
import com.voicefinance.app.data.local.CategorySummary
import com.voicefinance.app.data.local.DayActivityMarker
import com.voicefinance.app.data.local.TransactionEntity
import com.voicefinance.app.ui.FinanceDashboardUiState
import com.voicefinance.app.ui.theme.CardOutline
import com.voicefinance.app.ui.theme.CardSurface
import com.voicefinance.app.ui.theme.CoralBorder
import com.voicefinance.app.ui.theme.CoralExpense
import com.voicefinance.app.ui.theme.CoralSoft
import com.voicefinance.app.ui.theme.EmeraldBorder
import com.voicefinance.app.ui.theme.EmeraldIncome
import com.voicefinance.app.ui.theme.EmeraldSoft
import com.voicefinance.app.ui.theme.GoldBorder
import com.voicefinance.app.ui.theme.GoldSaving
import com.voicefinance.app.ui.theme.GoldSoft
import com.voicefinance.app.ui.theme.NavyDeep
import com.voicefinance.app.ui.theme.NavyEmerald
import com.voicefinance.app.ui.theme.SurfaceCanvas
import com.voicefinance.app.ui.theme.TealSaving
import com.voicefinance.app.ui.theme.TextPrimary
import com.voicefinance.app.ui.theme.TextSecondary
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class BottomTab(val title: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Default.CalendarMonth),
    SUMMARY("Resumen", Icons.Default.PieChart),
    SAVINGS("Ahorros", Icons.Default.Savings)
}

private enum class SummaryFilter(val label: String) {
    ALL("Todos"),
    INCOME("Ingresos"),
    EXPENSE("Gastos"),
    SAVING("Ahorros")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceDashboardScreen(
    uiState: FinanceDashboardUiState,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onAddTransaction: (type: String, amount: Double, category: String, description: String, date: LocalDate) -> Unit,
    onUpdateTransaction: (existing: TransactionEntity, type: String, amount: Double, category: String, description: String, date: LocalDate) -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var summaryFilter by remember { mutableStateOf(SummaryFilter.ALL) }

    var showAddDialog by remember { mutableStateOf(false) }
    var dialogInitialType by remember { mutableStateOf(TransactionEntity.TYPE_EXPENSE) }
    var transactionBeingEdited by remember { mutableStateOf<TransactionEntity?>(null) }
    var transactionPendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val activeTab = BottomTab.entries[selectedTabIndex]

    fun openAddModal(type: String) {
        dialogInitialType = type
        showAddDialog = true
    }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppLogoBadge()
                        Column {
                            Text(
                                text = "SaldoVoz",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tus finanzas y ahorros",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    CompactMonthPill(
                        yearMonth = uiState.selectedYearMonth,
                        onPrevious = onPreviousMonth,
                        onNext = onNextMonth
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceCanvas
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = CardSurface,
                tonalElevation = 0.dp
            ) {
                BottomTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldIncome,
                            selectedTextColor = EmeraldIncome,
                            indicatorColor = EmeraldSoft,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val defaultType = when (activeTab) {
                        BottomTab.SAVINGS -> TransactionEntity.TYPE_SAVING
                        else -> TransactionEntity.TYPE_EXPENSE
                    }
                    openAddModal(defaultType)
                },
                containerColor = if (activeTab == BottomTab.SAVINGS) GoldSaving else EmeraldIncome,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Registrar movimiento")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeTab) {
                BottomTab.HOME -> {
                    // 1. Tarjeta Hero del Saldo Disponible para Usar (solo Ingresos - Gastos - Traspasos al ahorro)
                    item {
                        HeroSpendableBalanceCard(
                            spendableBalance = uiState.spendableBalance,
                            allTimeIncome = uiState.allTimeIncome,
                            allTimeExpense = uiState.allTimeExpense,
                            totalSavingsFund = uiState.totalSavingsFund,
                            selectedYearMonth = uiState.selectedYearMonth,
                            monthlyBalance = uiState.availableBalance,
                            onSavingsBannerClick = { selectedTabIndex = BottomTab.SAVINGS.ordinal }
                        )
                    }

                    // 2. Acciones Rápidas (1 toque: Gasto, Ingreso, Ahorro Previo)
                    item {
                        QuickActionsRow(
                            onAddExpense = { openAddModal(TransactionEntity.TYPE_EXPENSE) },
                            onAddIncome = { openAddModal(TransactionEntity.TYPE_INCOME) },
                            onAddSaving = { openAddModal(TransactionEntity.TYPE_SAVING) }
                        )
                    }

                    // 3. Calendario Interactivo Mensual
                    item {
                        InteractiveCalendarCard(
                            yearMonth = uiState.selectedYearMonth,
                            selectedDate = uiState.selectedDate,
                            activeMarkers = uiState.activeDayMarkers,
                            onSelectDate = onSelectDate,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth
                        )
                    }

                    // 4. Cabecera del día seleccionado
                    item {
                        SelectedDayHeader(
                            selectedDate = uiState.selectedDate,
                            transactions = uiState.selectedDayTransactions
                        )
                    }

                    // 5. Movimientos del día seleccionado
                    if (uiState.selectedDayTransactions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Sin movimientos en esta fecha",
                                subtitle = "Toca Gasto, Ingreso o Ahorro arriba para registrar un movimiento en segundos."
                            )
                        }
                    } else {
                        items(
                            items = uiState.selectedDayTransactions,
                            key = { "day_${it.id}" }
                        ) { tx ->
                            TransactionRowCard(
                                transaction = tx,
                                showDateBadge = false,
                                onEditClick = { transactionBeingEdited = tx },
                                onDeleteClick = { transactionPendingDelete = tx }
                            )
                        }
                    }
                }

                BottomTab.SUMMARY -> {
                    // 1. Resumen Visual de Ingresos vs Gastos del Mes
                    item {
                        MonthlyFlowComparisonCard(
                            yearMonth = uiState.selectedYearMonth,
                            income = uiState.monthlyIncome,
                            expense = uiState.monthlyExpense,
                            monthlySavings = uiState.monthlySavings
                        )
                    }

                    // 2. Filtros rápidos
                    item {
                        SummaryFilterRow(
                            selectedFilter = summaryFilter,
                            onSelectFilter = { summaryFilter = it }
                        )
                    }

                    // 3. Desglose por Categorías
                    val filteredCategories = uiState.monthlyCategorySummaries.filter { cat ->
                        when (summaryFilter) {
                            SummaryFilter.ALL -> true
                            SummaryFilter.INCOME -> cat.type.equals(TransactionEntity.TYPE_INCOME, ignoreCase = true)
                            SummaryFilter.EXPENSE -> cat.type.equals(TransactionEntity.TYPE_EXPENSE, ignoreCase = true)
                            SummaryFilter.SAVING -> cat.type.equals(TransactionEntity.TYPE_SAVING, ignoreCase = true) ||
                                    cat.type.equals(TransactionEntity.TYPE_SAVING_FROM_BALANCE, ignoreCase = true)
                        }
                    }

                    item {
                        CategoryBreakdownCard(
                            categories = filteredCategories,
                            monthlyIncome = uiState.monthlyIncome,
                            monthlyExpense = uiState.monthlyExpense,
                            monthlySavings = uiState.monthlySavings
                        )
                    }

                    // 4. Listado completo de cada ingreso/gasto/ahorro del mes
                    val filteredTransactions = uiState.monthlyTransactions.filter { tx ->
                        when (summaryFilter) {
                            SummaryFilter.ALL -> true
                            SummaryFilter.INCOME -> tx.isIncome
                            SummaryFilter.EXPENSE -> tx.isExpense
                            SummaryFilter.SAVING -> tx.isAnySaving
                        }
                    }

                    item {
                        val headerSubtotal = when (summaryFilter) {
                            SummaryFilter.INCOME -> filteredTransactions.sumOf { it.amount }
                            SummaryFilter.EXPENSE -> -filteredTransactions.sumOf { it.amount }
                            SummaryFilter.SAVING -> filteredTransactions.sumOf { it.amount }
                            SummaryFilter.ALL -> filteredTransactions.sumOf {
                                when {
                                    it.isIncome -> it.amount
                                    it.isExpense || it.isSavingFromBalance -> -it.amount
                                    else -> 0.0
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Movimientos del mes (${filteredTransactions.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = formatCurrency(headerSubtotal),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = when {
                                    summaryFilter == SummaryFilter.SAVING -> GoldSaving
                                    headerSubtotal >= 0 -> EmeraldIncome
                                    else -> CoralExpense
                                }
                            )
                        }
                    }

                    if (filteredTransactions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Sin movimientos para este filtro",
                                subtitle = "Cambia el filtro o registra un nuevo ingreso, gasto o ahorro."
                            )
                        }
                    } else {
                        items(
                            items = filteredTransactions,
                            key = { "month_${it.id}" }
                        ) { tx ->
                            TransactionRowCard(
                                transaction = tx,
                                showDateBadge = true,
                                onEditClick = { transactionBeingEdited = tx },
                                onDeleteClick = { transactionPendingDelete = tx }
                            )
                        }
                    }
                }

                BottomTab.SAVINGS -> {
                    // 1. Hero de Dinero Ahorrado + 2 apartados: Ahorro previo vs Pasar de mi saldo
                    item {
                        SavingsOverviewSection(
                            yearMonth = uiState.selectedYearMonth,
                            totalSavingsFund = uiState.totalSavingsFund,
                            priorSavingsTotal = uiState.priorSavingsTotal,
                            transferredSavingsTotal = uiState.transferredSavingsTotal,
                            spendableBalance = uiState.spendableBalance,
                            allTimeIncome = uiState.allTimeIncome,
                            monthlyBalanceSaved = uiState.availableBalance,
                            onAddPriorSaving = { openAddModal(TransactionEntity.TYPE_SAVING) },
                            onAddSavingFromBalance = { openAddModal(TransactionEntity.TYPE_SAVING_FROM_BALANCE) }
                        )
                    }

                    // 2. Historial de todos los movimientos de ahorro
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Movimientos de ahorro (${uiState.allSavingsList.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = formatCurrency(uiState.totalSavingsFund),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = GoldSaving
                            )
                        }
                    }

                    if (uiState.allSavingsList.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Aún no tienes ahorros registrados",
                                subtitle = "Usa 'Pasar de mi saldo' para ahorrar descontando de tu sueldo, o 'Ahorro previo' para dinero que ya tenías guardado."
                            )
                        }
                    } else {
                        items(
                            items = uiState.allSavingsList,
                            key = { "sav_${it.id}" }
                        ) { savingTx ->
                            TransactionRowCard(
                                transaction = savingTx,
                                showDateBadge = true,
                                onEditClick = { transactionBeingEdited = savingTx },
                                onDeleteClick = { transactionPendingDelete = savingTx }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }

    if (showAddDialog) {
        TransactionFormDialog(
            initialDate = uiState.selectedDate,
            initialType = dialogInitialType,
            editingTransaction = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { type, amount, category, description, date ->
                onAddTransaction(type, amount, category, description, date)
                showAddDialog = false
            }
        )
    }

    transactionBeingEdited?.let { existingTx ->
        val parsedExistingDate = runCatching {
            LocalDate.parse(existingTx.date, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrDefault(uiState.selectedDate)

        TransactionFormDialog(
            initialDate = parsedExistingDate,
            initialType = existingTx.type,
            editingTransaction = existingTx,
            onDismiss = { transactionBeingEdited = null },
            onConfirm = { type, amount, category, description, date ->
                onUpdateTransaction(existingTx, type, amount, category, description, date)
                transactionBeingEdited = null
            }
        )
    }

    transactionPendingDelete?.let { txToDelete ->
        AlertDialog(
            onDismissRequest = { transactionPendingDelete = null },
            title = {
                Text(
                    text = "Eliminar movimiento",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar \"${txToDelete.category}\" por ${formatCurrency(txToDelete.amount)}?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(txToDelete)
                        transactionPendingDelete = null
                    }
                ) {
                    Text("Eliminar", color = CoralExpense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionPendingDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun AppLogoBadge() {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(NavyDeep, NavyEmerald, EmeraldIncome)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Logo SaldoVoz",
            modifier = Modifier.size(46.dp)
        )
    }
}

@Composable
private fun CompactMonthPill(
    yearMonth: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val spanishLocale = Locale("es", "ES")
    val shortMonth = yearMonth.month.getDisplayName(TextStyle.SHORT, spanishLocale)
        .replace(".", "")
        .replaceFirstChar { it.titlecase(spanishLocale) }

    Surface(
        modifier = Modifier.padding(end = 12.dp),
        shape = RoundedCornerShape(24.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardOutline)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Mes anterior",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "$shortMonth ${yearMonth.year}",
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = onNext, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Mes siguiente",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroSpendableBalanceCard(
    spendableBalance: Double,
    allTimeIncome: Double,
    allTimeExpense: Double,
    totalSavingsFund: Double,
    selectedYearMonth: YearMonth,
    monthlyBalance: Double,
    onSavingsBannerClick: () -> Unit
) {
    val spanishLocale = Locale("es", "ES")
    val shortMonth = selectedYearMonth.month.getDisplayName(TextStyle.SHORT, spanishLocale)
        .replace(".", "")
        .replaceFirstChar { it.titlecase(spanishLocale) }

    val retainedRatio = if (allTimeIncome > 0.0) {
        (spendableBalance / allTimeIncome).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(NavyDeep, Color(0xFF0E3A40), NavyEmerald)
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saldo para usar",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    val monthSign = if (monthlyBalance >= 0) "+" else ""
                    Text(
                        text = "$shortMonth: $monthSign${formatCurrency(monthlyBalance)}",
                        color = Color(0xFFA7F3D0),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = formatCurrency(spendableBalance),
                color = if (spendableBalance >= 0) Color.White else Color(0xFFFECDD3),
                fontSize = 35.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { retainedRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (spendableBalance >= 0) Color(0xFF34D399) else Color(0xFFFB7185),
                trackColor = Color.White.copy(alpha = 0.18f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Fila interna compacta: Ingresos totales vs Gastos totales
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Ingresos totales",
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Ingresos totales",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp
                        )
                        Text(
                            text = formatCurrency(allTimeIncome),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(Color.White.copy(alpha = 0.18f))
                )

                Spacer(modifier = Modifier.width(12.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF43F5E).copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Gastos totales",
                            tint = Color(0xFFFDA4AF),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Gastos totales",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp
                        )
                        Text(
                            text = formatCurrency(allTimeExpense),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Banda separada de Ahorro (no se suma al saldo para usar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                    .clickable(onClick = onSavingsBannerClick)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Savings,
                        contentDescription = null,
                        tint = Color(0xFFFCD34D),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ahorro (aparte)",
                        color = Color(0xFFFEF3C7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatCurrency(totalSavingsFund),
                        color = Color(0xFFFDE68A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Ver ahorros",
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onAddSaving: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionPill(
            modifier = Modifier.weight(1f),
            label = "Gasto",
            icon = Icons.Default.ArrowUpward,
            accentColor = CoralExpense,
            bgColor = CoralSoft,
            borderColor = CoralBorder,
            onClick = onAddExpense
        )
        QuickActionPill(
            modifier = Modifier.weight(1f),
            label = "Ingreso",
            icon = Icons.Default.ArrowDownward,
            accentColor = EmeraldIncome,
            bgColor = EmeraldSoft,
            borderColor = EmeraldBorder,
            onClick = onAddIncome
        )
        QuickActionPill(
            modifier = Modifier.weight(1f),
            label = "+ Ahorro",
            icon = Icons.Default.Savings,
            accentColor = GoldSaving,
            bgColor = GoldSoft,
            borderColor = GoldBorder,
            onClick = onAddSaving
        )
    }
}

@Composable
private fun QuickActionPill(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    accentColor: Color,
    bgColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MonthlyFlowComparisonCard(
    yearMonth: YearMonth,
    income: Double,
    expense: Double,
    monthlySavings: Double
) {
    val spanishLocale = Locale("es", "ES")
    val monthTitle = yearMonth.month.getDisplayName(TextStyle.FULL, spanishLocale)
        .replaceFirstChar { it.titlecase(spanishLocale) } + " " + yearMonth.year

    val totalVolume = (income + expense).coerceAtLeast(1.0)
    val incomeShare = (income / totalVolume).toFloat().coerceIn(0f, 1f)
    val spentPctOfIncome = if (income > 0.0) ((expense / income) * 100).toInt() else 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Flujo de $monthTitle",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )
                if (income > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (spentPctOfIncome <= 80) EmeraldSoft else CoralSoft
                    ) {
                        Text(
                            text = "Gastaste $spentPctOfIncome%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (spentPctOfIncome <= 80) EmeraldIncome else CoralExpense,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Barra apilada Ingresos vs Gastos
            if (income > 0.0 || expense > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CoralExpense.copy(alpha = 0.85f))
                ) {
                    if (incomeShare > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(incomeShare)
                                .height(10.dp)
                                .background(EmeraldIncome)
                        )
                    }
                    val expenseShare = (1f - incomeShare)
                    if (expenseShare > 0f) {
                        Spacer(modifier = Modifier.weight(expenseShare))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMetricBox(
                    modifier = Modifier.weight(1f),
                    label = "Ingresos",
                    value = formatCurrency(income),
                    color = EmeraldIncome,
                    bgColor = EmeraldSoft
                )
                MiniMetricBox(
                    modifier = Modifier.weight(1f),
                    label = "Gastos",
                    value = formatCurrency(expense),
                    color = CoralExpense,
                    bgColor = CoralSoft
                )
                MiniMetricBox(
                    modifier = Modifier.weight(1f),
                    label = "Ahorrado",
                    value = formatCurrency(monthlySavings),
                    color = GoldSaving,
                    bgColor = GoldSoft
                )
            }
        }
    }
}

@Composable
private fun MiniMetricBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color,
    bgColor: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SummaryFilterRow(
    selectedFilter: SummaryFilter,
    onSelectFilter: (SummaryFilter) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(SummaryFilter.entries) { filter ->
            val selected = selectedFilter == filter
            val activeColor = when (filter) {
                SummaryFilter.INCOME -> EmeraldIncome
                SummaryFilter.EXPENSE -> CoralExpense
                SummaryFilter.SAVING -> GoldSaving
                SummaryFilter.ALL -> NavyDeep
            }
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = filter.label,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = activeColor,
                    selectedLabelColor = Color.White,
                    containerColor = CardSurface
                )
            )
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    categories: List<CategorySummary>,
    monthlyIncome: Double,
    monthlyExpense: Double,
    monthlySavings: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Desglose por Categoría",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TextPrimary
            )

            if (categories.isEmpty()) {
                Text(
                    text = "Sin categorías registradas en este mes.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            } else {
                categories.forEach { item ->
                    val isIncome = item.type.equals(TransactionEntity.TYPE_INCOME, ignoreCase = true)
                    val isPriorSaving = item.type.equals(TransactionEntity.TYPE_SAVING, ignoreCase = true)
                    val isSavingFromBalance = item.type.equals(TransactionEntity.TYPE_SAVING_FROM_BALANCE, ignoreCase = true)
                    val denominator = when {
                        isIncome -> monthlyIncome
                        isPriorSaving || isSavingFromBalance -> monthlySavings
                        else -> monthlyExpense
                    }
                    val ratio = if (denominator > 0.0) {
                        (item.totalAmount / denominator).toFloat().coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    val pct = (ratio * 100).toInt()
                    val color = when {
                        isIncome -> EmeraldIncome
                        isSavingFromBalance -> TealSaving
                        isPriorSaving -> GoldSaving
                        else -> CoralExpense
                    }
                    val softBg = when {
                        isIncome -> EmeraldSoft
                        isSavingFromBalance -> Color(0xFFF0FDFA)
                        isPriorSaving -> GoldSoft
                        else -> CoralSoft
                    }
                    val typeLabel = when {
                        isSavingFromBalance -> "AHORRO DE SALDO"
                        isPriorSaving -> "AHORRO PREVIO"
                        else -> item.type
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(softBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIconFor(item.category, item.type),
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "${item.category} (${item.count})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = typeLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                            }
                            Text(
                                text = "${formatCurrency(item.totalAmount)} · $pct%",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = color
                            )
                        }

                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = color,
                            trackColor = softBg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsOverviewSection(
    yearMonth: YearMonth,
    totalSavingsFund: Double,
    priorSavingsTotal: Double,
    transferredSavingsTotal: Double,
    spendableBalance: Double,
    allTimeIncome: Double,
    monthlyBalanceSaved: Double,
    onAddPriorSaving: () -> Unit,
    onAddSavingFromBalance: () -> Unit
) {
    val spanishLocale = Locale("es", "ES")
    val shortMonth = yearMonth.month.getDisplayName(TextStyle.SHORT, spanishLocale)
        .replace(".", "")
        .replaceFirstChar { it.titlecase(spanishLocale) }

    val retainedPct = if (allTimeIncome > 0.0) {
        ((spendableBalance / allTimeIncome) * 100).toInt().coerceIn(0, 100)
    } else {
        0
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Tarjeta Hero de Dinero Ahorrado (SOLO ahorro, sin sumarlo con tu saldo para usar)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF92400E), GoldSaving, Color(0xFFF59E0B))
                        )
                    )
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mi Ahorro Guardado",
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = formatCurrency(totalSavingsFund),
                    color = Color.White,
                    fontSize = 35.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Cuenta de ahorro aparte · No se suma a tu sueldo para usar",
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Dos tarjetas lado a lado: Ahorro previo vs Ahorro pasado de tu saldo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GoldSoft),
                border = BorderStroke(1.dp, GoldBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Ahorro previo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GoldSaving
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(priorSavingsTotal),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "No quita del saldo",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDFA)),
                border = BorderStroke(1.dp, Color(0xFF99F6E4))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Desde mi saldo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealSaving
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(transferredSavingsTotal),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Pasado de tu sueldo",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        // Dos botones dedicados para elegir en 1 toque
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onAddSavingFromBalance,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealSaving,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Savings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Pasar de saldo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }

            Button(
                onClick = onAddPriorSaving,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldSaving,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ahorro previo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
        }

        // Tarjeta informativa separada con tu saldo disponible para usar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldSoft),
            border = BorderStroke(1.dp, EmeraldBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saldo libre para usar (por separado)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldIncome
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (allTimeIncome > 0) "$retainedPct% libre · $shortMonth: ${formatCurrency(monthlyBalanceSaved)}" else "Ingresos − Gastos − Ahorro de saldo",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Text(
                    text = formatCurrency(spendableBalance),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (spendableBalance >= 0) TextPrimary else CoralExpense
                )
            }
        }
    }
}

@Composable
private fun InteractiveCalendarCard(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    activeMarkers: Map<String, DayActivityMarker>,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val spanishLocale = Locale("es", "ES")
    val monthHeader = yearMonth.month.getDisplayName(TextStyle.FULL, spanishLocale)
        .replaceFirstChar { it.titlecase(spanishLocale) } + " " + yearMonth.year
    val isoFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    val today = remember { LocalDate.now() }

    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOffset = yearMonth.atDay(1).dayOfWeek.value - 1
    val totalCells = firstDayOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior", tint = TextPrimary)
                }
                Text(
                    text = monthHeader,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimary
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente", tint = TextPrimary)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val weekDays = listOf("L", "M", "X", "J", "V", "S", "D")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - firstDayOffset + 1
                        if (dayNumber in 1..daysInMonth) {
                            val date = yearMonth.atDay(dayNumber)
                            val isoDate = date.format(isoFormatter)
                            val marker = activeMarkers[isoDate]
                            val isSelected = date == selectedDate
                            val isToday = date == today

                            CalendarDayCell(
                                modifier = Modifier.weight(1f),
                                dayNumber = dayNumber,
                                isSelected = isSelected,
                                isToday = isToday,
                                marker = marker,
                                onClick = { onSelectDate(date) }
                            )
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = CardOutline)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendDot(color = EmeraldIncome, label = "Ingreso")
                Spacer(modifier = Modifier.width(14.dp))
                CalendarLegendDot(color = CoralExpense, label = "Gasto")
                Spacer(modifier = Modifier.width(14.dp))
                CalendarLegendDot(color = GoldSaving, label = "Ahorro")
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun CalendarDayCell(
    modifier: Modifier = Modifier,
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    marker: DayActivityMarker?,
    onClick: () -> Unit
) {
    val bgColor = when {
        isSelected -> NavyDeep
        isToday -> EmeraldSoft
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> Color.White
        isToday -> EmeraldIncome
        else -> TextPrimary
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.dp, EmeraldIncome.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                fontSize = 13.sp,
                fontWeight = if (isSelected || isToday || marker != null) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                if (marker?.hasIncome == true) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color(0xFF6EE7B7) else EmeraldIncome)
                    )
                }
                if (marker?.hasExpense == true) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color(0xFFFDA4AF) else CoralExpense)
                    )
                }
                if (marker?.hasSaving == true) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color(0xFFFCD34D) else GoldSaving)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayHeader(
    selectedDate: LocalDate,
    transactions: List<TransactionEntity>
) {
    val spanishLocale = Locale("es", "ES")
    val formatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", spanishLocale)
    val formattedDate = selectedDate.format(formatter)
        .replaceFirstChar { it.titlecase(spanishLocale) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formattedDate,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = TextPrimary
        )
        Text(
            text = "${transactions.size} mov.",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
    }
}

@Composable
private fun EmptyStateCard(
    title: String,
    subtitle: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun TransactionRowCard(
    transaction: TransactionEntity,
    showDateBadge: Boolean = false,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accentColor = when {
        transaction.isIncome -> EmeraldIncome
        transaction.isSavingFromBalance -> TealSaving
        transaction.isPriorSaving -> GoldSaving
        else -> CoralExpense
    }
    val badgeBg = when {
        transaction.isIncome -> EmeraldSoft
        transaction.isSavingFromBalance -> Color(0xFFF0FDFA)
        transaction.isPriorSaving -> GoldSoft
        else -> CoralSoft
    }
    val sign = when {
        transaction.isIncome -> "+"
        transaction.isAnySaving -> "+"
        else -> "-"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(transaction.category, transaction.type),
                    contentDescription = transaction.type,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = transaction.category,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (transaction.isAnySaving) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = if (transaction.isSavingFromBalance) "Desde saldo" else "Previo",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                val subtitle = if (showDateBadge) {
                    "${transaction.description} · ${transaction.date}"
                } else {
                    transaction.description
                }
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "$sign${formatCurrency(transaction.amount)}",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = accentColor
            )

            IconButton(
                onClick = onEditClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar movimiento",
                    tint = TextSecondary.copy(alpha = 0.8f),
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Eliminar movimiento",
                    tint = TextSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TransactionFormDialog(
    initialDate: LocalDate,
    initialType: String,
    editingTransaction: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (type: String, amount: Double, category: String, description: String, date: LocalDate) -> Unit
) {
    val isEditMode = editingTransaction != null

    fun categoriesFor(type: String): List<String> = when (type) {
        TransactionEntity.TYPE_INCOME -> listOf("Salario", "Freelance", "Ventas", "Negocio", "Regalo", "Otros")
        TransactionEntity.TYPE_SAVING -> listOf("Ahorro previo", "Alcancía", "Fondo emergencia", "Cuenta ahorros", "Inversión")
        TransactionEntity.TYPE_SAVING_FROM_BALANCE -> listOf("Ahorro de sueldo", "Meta", "Fondo emergencia", "Inversión", "Alcancía")
        else -> listOf("Alimentación", "Transporte", "Hogar", "Servicios", "Compras", "Salud", "Ocio", "Educación", "Otros")
    }

    var selectedType by remember(editingTransaction?.id, initialType) {
        mutableStateOf(editingTransaction?.type ?: initialType)
    }

    val isAnySavingSelected = selectedType == TransactionEntity.TYPE_SAVING ||
            selectedType == TransactionEntity.TYPE_SAVING_FROM_BALANCE

    val initialAmountFormatted = remember(editingTransaction?.id) {
        editingTransaction?.amount?.let { amt ->
            if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
        } ?: ""
    }

    var amountText by remember(editingTransaction?.id) { mutableStateOf(initialAmountFormatted) }
    var selectedDate by remember(editingTransaction?.id, initialDate) { mutableStateOf(initialDate) }
    var categoryText by remember(editingTransaction?.id, initialType) {
        mutableStateOf(editingTransaction?.category ?: categoriesFor(initialType).first())
    }
    var descriptionText by remember(editingTransaction?.id) {
        mutableStateOf(editingTransaction?.description ?: "")
    }

    val quickCategories = categoriesFor(selectedType)

    fun switchType(newType: String) {
        val oldDefaults = categoriesFor(selectedType)
        selectedType = newType
        if (!isEditMode || oldDefaults.any { it.equals(categoryText, ignoreCase = true) }) {
            categoryText = categoriesFor(newType).first()
        }
    }

    val accentColor = when (selectedType) {
        TransactionEntity.TYPE_INCOME -> EmeraldIncome
        TransactionEntity.TYPE_SAVING_FROM_BALANCE -> TealSaving
        TransactionEntity.TYPE_SAVING -> GoldSaving
        else -> CoralExpense
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isEditMode) {
                        when (selectedType) {
                            TransactionEntity.TYPE_SAVING_FROM_BALANCE -> "Editar Ahorro de Saldo"
                            TransactionEntity.TYPE_SAVING -> "Editar Ahorro Previo"
                            TransactionEntity.TYPE_INCOME -> "Editar Ingreso"
                            else -> "Editar Gasto"
                        }
                    } else {
                        when (selectedType) {
                            TransactionEntity.TYPE_SAVING_FROM_BALANCE -> "Pasar Saldo al Ahorro"
                            TransactionEntity.TYPE_SAVING -> "Agregar Ahorro Previo"
                            TransactionEntity.TYPE_INCOME -> "Registrar Ingreso"
                            else -> "Registrar Gasto"
                        }
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )

                // Control rápido de fecha (< YYYY-MM-DD > + Hoy)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { selectedDate = selectedDate.minusDays(1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Día anterior",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    IconButton(
                        onClick = { selectedDate = selectedDate.plusDays(1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Día siguiente",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (selectedDate != LocalDate.now()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldSoft,
                            modifier = Modifier.clickable { selectedDate = LocalDate.now() }
                        ) {
                            Text(
                                text = "Hoy",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldIncome,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Selector visual de tipo: GASTO | INGRESO | AHORRO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TypeSelectorPill(
                        modifier = Modifier.weight(1f),
                        label = "Gasto",
                        selected = selectedType == TransactionEntity.TYPE_EXPENSE,
                        activeColor = CoralExpense,
                        onClick = { switchType(TransactionEntity.TYPE_EXPENSE) }
                    )
                    TypeSelectorPill(
                        modifier = Modifier.weight(1f),
                        label = "Ingreso",
                        selected = selectedType == TransactionEntity.TYPE_INCOME,
                        activeColor = EmeraldIncome,
                        onClick = { switchType(TransactionEntity.TYPE_INCOME) }
                    )
                    TypeSelectorPill(
                        modifier = Modifier.weight(1f),
                        label = "Ahorro",
                        selected = isAnySavingSelected,
                        activeColor = if (selectedType == TransactionEntity.TYPE_SAVING_FROM_BALANCE) TealSaving else GoldSaving,
                        onClick = {
                            if (!isAnySavingSelected) {
                                switchType(TransactionEntity.TYPE_SAVING_FROM_BALANCE)
                            }
                        }
                    )
                }

                // Sub-selector claro cuando se selecciona Ahorro: Desde mi saldo vs Ahorro previo
                if (isAnySavingSelected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TypeSelectorPill(
                            modifier = Modifier.weight(1f),
                            label = "Desde mi saldo",
                            selected = selectedType == TransactionEntity.TYPE_SAVING_FROM_BALANCE,
                            activeColor = TealSaving,
                            onClick = { switchType(TransactionEntity.TYPE_SAVING_FROM_BALANCE) }
                        )
                        TypeSelectorPill(
                            modifier = Modifier.weight(1f),
                            label = "Ahorro previo",
                            selected = selectedType == TransactionEntity.TYPE_SAVING,
                            activeColor = GoldSaving,
                            onClick = { switchType(TransactionEntity.TYPE_SAVING) }
                        )
                    }

                    val isFromBalance = selectedType == TransactionEntity.TYPE_SAVING_FROM_BALANCE
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFromBalance) Color(0xFFF0FDFA) else GoldSoft,
                        border = BorderStroke(1.dp, if (isFromBalance) Color(0xFF99F6E4) else GoldBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isFromBalance) TealSaving else GoldSaving,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isFromBalance) {
                                    "Descuenta de tu Saldo para usar y lo pasa a Mi Ahorro Guardado (sin contarlo como gasto)."
                                } else {
                                    "Suma a Mi Ahorro Guardado sin descontar ni tocar tu Saldo para usar."
                                },
                                fontSize = 11.sp,
                                color = if (isFromBalance) Color(0xFF115E59) else Color(0xFF92400E)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Monto ($)") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Chips de selección rápida de categoría
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickCategories) { chipCat ->
                        val isChipSelected = categoryText.equals(chipCat, ignoreCase = true)
                        FilterChip(
                            selected = isChipSelected,
                            onClick = { categoryText = chipCat },
                            label = { Text(chipCat, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.16f),
                                selectedLabelColor = accentColor
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it },
                    label = { Text("Categoría") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    label = { Text("Descripción (opcional)") },
                    placeholder = {
                        Text(
                            when (selectedType) {
                                TransactionEntity.TYPE_SAVING_FROM_BALANCE -> "Ej. Apartado de mi sueldo"
                                TransactionEntity.TYPE_SAVING -> "Ej. Dinero ahorrado en efectivo"
                                TransactionEntity.TYPE_INCOME -> "Ej. Pago de quincena"
                                else -> "Ej. Almuerzo o transporte"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (parsedAmount > 0.0) {
                        onConfirm(selectedType, parsedAmount, categoryText, descriptionText, selectedDate)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (isEditMode) "Guardar cambios" else "Guardar",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun TypeSelectorPill(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeColor else SurfaceCanvas,
        border = if (selected) null else BorderStroke(1.dp, CardOutline)
    ) {
        Text(
            text = label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp),
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else TextSecondary
        )
    }
}

private fun categoryIconFor(category: String, type: String): ImageVector {
    val norm = category.lowercase(Locale.ROOT)
    return when {
        type.equals(TransactionEntity.TYPE_SAVING, ignoreCase = true) ||
                type.equals(TransactionEntity.TYPE_SAVING_FROM_BALANCE, ignoreCase = true) ||
                norm.contains("ahorro") || norm.contains("alcanc") || norm.contains("fondo") -> Icons.Default.Savings
        norm.contains("inversi") -> Icons.Default.TrendingUp
        norm.contains("aliment") || norm.contains("comida") || norm.contains("almuerzo") || norm.contains("restaur") -> Icons.Default.Restaurant
        norm.contains("transporte") || norm.contains("bus") || norm.contains("uber") || norm.contains("gasolina") -> Icons.Default.DirectionsBus
        norm.contains("hogar") || norm.contains("casa") || norm.contains("vivienda") || norm.contains("arriendo") -> Icons.Default.Home
        norm.contains("servicio") || norm.contains("luz") || norm.contains("agua") || norm.contains("internet") -> Icons.Default.Bolt
        norm.contains("salud") || norm.contains("farmacia") || norm.contains("médic") -> Icons.Default.LocalHospital
        norm.contains("ocio") || norm.contains("entreten") || norm.contains("cine") -> Icons.Default.Movie
        norm.contains("compra") || norm.contains("ropa") || norm.contains("super") -> Icons.Default.ShoppingBag
        norm.contains("educaci") || norm.contains("curso") || norm.contains("univers") -> Icons.Default.School
        norm.contains("salario") || norm.contains("sueldo") || norm.contains("quincena") || norm.contains("nómina") -> Icons.Default.Payments
        norm.contains("venta") || norm.contains("negocio") || norm.contains("freelance") -> Icons.Default.Storefront
        norm.contains("regalo") -> Icons.Default.CardGiftcard
        else -> Icons.Default.AccountBalanceWallet
    }
}

private fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    return format.format(amount)
}
