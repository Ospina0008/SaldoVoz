package com.voicefinance.app.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicefinance.app.data.local.CategorySummary
import com.voicefinance.app.data.local.DayActivityMarker
import com.voicefinance.app.data.local.TransactionEntity
import com.voicefinance.app.service.VoiceWakeWordService
import com.voicefinance.app.service.VoiceWakeWordService.ServiceState
import com.voicefinance.app.ui.FinanceDashboardUiState
import com.voicefinance.app.ui.theme.CoralExpense
import com.voicefinance.app.ui.theme.CoralExpenseLight
import com.voicefinance.app.ui.theme.EmeraldIncome
import com.voicefinance.app.ui.theme.EmeraldIncomeLight
import com.voicefinance.app.ui.theme.IndigoAccent
import com.voicefinance.app.ui.theme.SlatePrimary
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class DashboardTab(val title: String) {
    CALENDAR("Calendario"),
    SUMMARY("Resumen"),
    SAVINGS("Ahorros")
}

private enum class SummaryFilter(val label: String) {
    ALL("Todos"),
    INCOME("Ingresos"),
    EXPENSE("Gastos")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceDashboardScreen(
    uiState: FinanceDashboardUiState,
    onToggleVoiceService: (Boolean) -> Unit,
    onRecordVoiceNow: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onAddManualTransaction: (type: String, amount: Double, category: String, description: String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var defaultDialogCategory by remember { mutableStateOf("Alimentación") }
    var defaultDialogType by remember { mutableStateOf(TransactionEntity.TYPE_EXPENSE) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var summaryFilter by remember { mutableStateOf(SummaryFilter.ALL) }

    val activeTab = DashboardTab.entries[selectedTabIndex]
    val isServiceActive = uiState.serviceStatus.state != ServiceState.STOPPED

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SaldoVoz AI",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Control financiero inteligente por voz",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    defaultDialogCategory = if (activeTab == DashboardTab.SAVINGS) "Ahorro" else "Alimentación"
                    defaultDialogType = if (activeTab == DashboardTab.SAVINGS) TransactionEntity.TYPE_INCOME else TransactionEntity.TYPE_EXPENSE
                    showAddDialog = true
                },
                containerColor = IndigoAccent,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar movimiento manual")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Control del Servicio de Voz + Botón Rápido de Grabación
            item {
                VoiceServiceControlCard(
                    serviceStatus = uiState.serviceStatus,
                    isServiceActive = isServiceActive,
                    onToggle = onToggleVoiceService,
                    onRecordNow = onRecordVoiceNow
                )
            }

            // 2. Resumen Mensual Superior (Ingresos, Gastos y Balance Disponible)
            item {
                MonthlySummarySection(
                    yearMonth = uiState.selectedYearMonth,
                    totalIncome = uiState.monthlyIncome,
                    totalExpense = uiState.monthlyExpense,
                    availableBalance = uiState.availableBalance
                )
            }

            // 3. Selector de Apartados: Calendario | Resumen Ingresos/Gastos | Dinero Ahorrado
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    TabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = IndigoAccent
                    ) {
                        DashboardTab.entries.forEachIndexed { index, tab ->
                            val icon = when (tab) {
                                DashboardTab.CALENDAR -> Icons.Default.CalendarMonth
                                DashboardTab.SUMMARY -> Icons.Default.PieChart
                                DashboardTab.SAVINGS -> Icons.Default.Savings
                            }
                            Tab(
                                selected = selectedTabIndex == index,
                                onClick = { selectedTabIndex = index },
                                text = {
                                    Text(
                                        text = tab.title,
                                        fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.title,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 4. Contenido dinámico según el apartado seleccionado
            when (activeTab) {
                DashboardTab.CALENDAR -> {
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

                    item {
                        SelectedDayHeader(
                            selectedDate = uiState.selectedDate,
                            transactionCount = uiState.selectedDayTransactions.size
                        )
                    }

                    if (uiState.selectedDayTransactions.isEmpty()) {
                        item {
                            EmptyDayTransactionsCard()
                        }
                    } else {
                        items(
                            items = uiState.selectedDayTransactions,
                            key = { "day_${it.id}" }
                        ) { transaction ->
                            TransactionRowCard(
                                transaction = transaction,
                                showDateBadge = false,
                                onDelete = { onDeleteTransaction(transaction) }
                            )
                        }
                    }
                }

                DashboardTab.SUMMARY -> {
                    // Navegador de mes + filtros del Resumen de Ingresos y Gastos
                    item {
                        SummaryFilterHeaderCard(
                            yearMonth = uiState.selectedYearMonth,
                            selectedFilter = summaryFilter,
                            onSelectFilter = { summaryFilter = it },
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth
                        )
                    }

                    // Desglose por Categorías (Ingresos y Gastos)
                    val filteredCategories = uiState.monthlyCategorySummaries.filter { cat ->
                        when (summaryFilter) {
                            SummaryFilter.ALL -> true
                            SummaryFilter.INCOME -> cat.type.equals(TransactionEntity.TYPE_INCOME, ignoreCase = true)
                            SummaryFilter.EXPENSE -> cat.type.equals(TransactionEntity.TYPE_EXPENSE, ignoreCase = true)
                        }
                    }

                    item {
                        CategoryBreakdownCard(
                            categories = filteredCategories,
                            monthlyIncome = uiState.monthlyIncome,
                            monthlyExpense = uiState.monthlyExpense
                        )
                    }

                    // Listado detallado de cada ingreso y gasto del mes
                    val filteredTransactions = uiState.monthlyTransactions.filter { tx ->
                        when (summaryFilter) {
                            SummaryFilter.ALL -> true
                            SummaryFilter.INCOME -> tx.isIncome
                            SummaryFilter.EXPENSE -> !tx.isIncome
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Detalle de cada movimiento (${filteredTransactions.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            val subtotal = filteredTransactions.sumOf {
                                if (it.isIncome) it.amount else -it.amount
                            }
                            Text(
                                text = formatCurrency(subtotal),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (subtotal >= 0) EmeraldIncome else CoralExpense
                            )
                        }
                    }

                    if (filteredTransactions.isEmpty()) {
                        item {
                            EmptyDayTransactionsCard(
                                customMessage = "No hay movimientos registrados en este mes para el filtro seleccionado."
                            )
                        }
                    } else {
                        items(
                            items = filteredTransactions,
                            key = { "month_${it.id}" }
                        ) { transaction ->
                            TransactionRowCard(
                                transaction = transaction,
                                showDateBadge = true,
                                onDelete = { onDeleteTransaction(transaction) }
                            )
                        }
                    }
                }

                DashboardTab.SAVINGS -> {
                    item {
                        SavedMoneySectionCard(
                            yearMonth = uiState.selectedYearMonth,
                            allTimeSavedMoney = uiState.allTimeSavedMoney,
                            monthlySavedMoney = uiState.availableBalance,
                            monthlyIncome = uiState.monthlyIncome,
                            dedicatedSavingsFund = uiState.dedicatedSavingsFund,
                            onAddSavingsClick = {
                                defaultDialogCategory = "Ahorro"
                                defaultDialogType = TransactionEntity.TYPE_INCOME
                                showAddDialog = true
                            }
                        )
                    }

                    val savingsTransactions = uiState.monthlyTransactions.filter {
                        it.category.contains("Ahorro", ignoreCase = true) ||
                                it.category.contains("Inversi", ignoreCase = true)
                    }

                    item {
                        Text(
                            text = "Movimientos de Ahorro del Mes (${savingsTransactions.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    if (savingsTransactions.isEmpty()) {
                        item {
                            EmptyDayTransactionsCard(
                                customMessage = "Aún no tienes movimientos etiquetados como 'Ahorro' este mes. Puedes decir por voz: \"Ahorré 50 dólares hoy\" o pulsar '+ Registrar Ahorro'."
                            )
                        }
                    } else {
                        items(
                            items = savingsTransactions,
                            key = { "sav_${it.id}" }
                        ) { transaction ->
                            TransactionRowCard(
                                transaction = transaction,
                                showDateBadge = true,
                                onDelete = { onDeleteTransaction(transaction) }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(68.dp))
            }
        }
    }

    if (showAddDialog) {
        ManualTransactionDialog(
            selectedDate = uiState.selectedDate,
            initialType = defaultDialogType,
            initialCategory = defaultDialogCategory,
            onDismiss = { showAddDialog = false },
            onConfirm = { type, amount, category, description ->
                onAddManualTransaction(type, amount, category, description)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun SummaryFilterHeaderCard(
    yearMonth: YearMonth,
    selectedFilter: SummaryFilter,
    onSelectFilter: (SummaryFilter) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val spanishLocale = Locale("es", "ES")
    val monthHeader = yearMonth.month.getDisplayName(TextStyle.FULL, spanishLocale)
        .replaceFirstChar { it.titlecase(spanishLocale) } + " " + yearMonth.year

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                }
                Text(
                    text = "Resumen de $monthHeader",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    categories: List<CategorySummary>,
    monthlyIncome: Double,
    monthlyExpense: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Resumen por Categoría",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            if (categories.isEmpty()) {
                Text(
                    text = "Sin categorías registradas en este periodo.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            } else {
                categories.forEach { item ->
                    val isIncome = item.type.equals(TransactionEntity.TYPE_INCOME, ignoreCase = true)
                    val denominator = if (isIncome) monthlyIncome else monthlyExpense
                    val ratio = if (denominator > 0.0) {
                        (item.totalAmount / denominator).toFloat().coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    val pct = (ratio * 100).toInt()
                    val color = if (isIncome) EmeraldIncome else CoralExpense

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${item.category} (${item.count})",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.type,
                                    fontSize = 10.sp,
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${formatCurrency(item.totalAmount)} ($pct%)",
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
                            trackColor = color.copy(alpha = 0.14f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedMoneySectionCard(
    yearMonth: YearMonth,
    allTimeSavedMoney: Double,
    monthlySavedMoney: Double,
    monthlyIncome: Double,
    dedicatedSavingsFund: Double,
    onAddSavingsClick: () -> Unit
) {
    val spanishLocale = Locale("es", "ES")
    val monthName = yearMonth.month.getDisplayName(TextStyle.FULL, spanishLocale)
        .replaceFirstChar { it.titlecase(spanishLocale) }

    val savingsRateRatio = if (monthlyIncome > 0.0) {
        (monthlySavedMoney / monthlyIncome).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val savingsRatePct = (savingsRateRatio * 100).toInt()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Tarjeta Principal de Dinero Ahorrado Acumulado
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldIncome),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dinero Total Ahorrado (Histórico)",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Default.Savings,
                        contentDescription = null,
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = formatCurrency(allTimeSavedMoney),
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Suma neta de todos tus ingresos menos todos tus gastos registrados.",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }
        }

        // Tarjetas de Ahorro del Mes y Fondo de Ahorro Dedicado
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Ahorro en $monthName",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatCurrency(monthlySavedMoney),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (monthlySavedMoney >= 0) EmeraldIncome else CoralExpense
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$savingsRatePct% de tus ingresos",
                        fontSize = 11.sp,
                        color = EmeraldIncome,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Fondo 'Ahorro'",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatCurrency(dedicatedSavingsFund),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = IndigoAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Categoría Ahorro/Inversión",
                        fontSize = 11.sp,
                        color = IndigoAccent,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Button(
            onClick = onAddSavingsClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldIncome)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Registrar Ahorro Manual",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun VoiceServiceControlCard(
    serviceStatus: VoiceWakeWordService.ServiceStatus,
    isServiceActive: Boolean,
    onToggle: (Boolean) -> Unit,
    onRecordNow: () -> Unit
) {
    val indicatorColor by animateColorAsState(
        targetValue = when (serviceStatus.state) {
            ServiceState.STOPPED -> Color(0xFF94A3B8)
            ServiceState.READY_STANDBY -> EmeraldIncome
            ServiceState.RECORDING_COMMAND -> CoralExpense
            ServiceState.PROCESSING_GEMINI -> IndigoAccent
            ServiceState.ERROR -> Color(0xFFD97706)
        },
        label = "serviceStatusColor"
    )
    val isBusy = serviceStatus.state == ServiceState.RECORDING_COMMAND ||
            serviceStatus.state == ServiceState.PROCESSING_GEMINI

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(indicatorColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isServiceActive) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = null,
                            tint = indicatorColor
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(indicatorColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isServiceActive) "Acceso Rápido en 2º Plano" else "Servicio en 2º Plano Apagado",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = serviceStatus.statusMessage,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Switch(
                    checked = isServiceActive,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = EmeraldIncome
                    )
                )
            }

            Button(
                onClick = onRecordNow,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (serviceStatus.state == ServiceState.RECORDING_COMMAND) CoralExpense else IndigoAccent
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (serviceStatus.state) {
                        ServiceState.RECORDING_COMMAND -> "Grabando... habla ahora"
                        ServiceState.PROCESSING_GEMINI -> "Procesando con Gemini AI..."
                        else -> "Dictar Gasto o Ingreso por Voz"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MonthlySummarySection(
    yearMonth: YearMonth,
    totalIncome: Double,
    totalExpense: Double,
    availableBalance: Double
) {
    val spanishLocale = Locale("es", "ES")
    val monthTitle = yearMonth.month.getDisplayName(TextStyle.FULL, spanishLocale)
        .replaceFirstChar { it.titlecase(spanishLocale) } + " " + yearMonth.year

    val remainingRatio = if (totalIncome > 0.0) {
        ((totalIncome - totalExpense) / totalIncome).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SlatePrimary),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Balance Disponible ($monthTitle)",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.sp
                    )
                    val pctText = if (totalIncome > 0) {
                        "${(remainingRatio * 100).toInt()}% disponible"
                    } else {
                        "Sin ingresos aún"
                    }
                    Text(
                        text = pctText,
                        color = EmeraldIncomeLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = formatCurrency(availableBalance),
                    color = if (availableBalance >= 0) Color.White else CoralExpenseLight,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { remainingRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (availableBalance >= 0) EmeraldIncome else CoralExpense,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricCard(
                modifier = Modifier.weight(1f),
                title = "Ingresos del Mes",
                amount = totalIncome,
                accentColor = EmeraldIncome,
                badgeBackground = EmeraldIncomeLight,
                isIncome = true
            )
            SummaryMetricCard(
                modifier = Modifier.weight(1f),
                title = "Gastos del Mes",
                amount = totalExpense,
                accentColor = CoralExpense,
                badgeBackground = CoralExpenseLight,
                isIncome = false
            )
        }
    }
}

@Composable
private fun SummaryMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    amount: Double,
    accentColor: Color,
    badgeBackground: Color,
    isIncome: Boolean
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isIncome) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatCurrency(amount),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                }
                Text(
                    text = monthHeader,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val weekDays = listOf("L", "M", "X", "J", "V", "S", "D")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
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
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(EmeraldIncome)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(text = "Ingreso", fontSize = 11.sp, color = Color.Gray)
                Spacer(modifier = Modifier.width(16.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(CoralExpense)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(text = "Gasto", fontSize = 11.sp, color = Color.Gray)
            }
        }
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
        isSelected -> IndigoAccent
        isToday -> IndigoAccent.copy(alpha = 0.10f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> Color.White
        isToday -> IndigoAccent
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.dp, IndigoAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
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
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                if (marker?.hasIncome == true) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) EmeraldIncomeLight else EmeraldIncome)
                    )
                }
                if (marker?.hasExpense == true) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) CoralExpenseLight else CoralExpense)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayHeader(
    selectedDate: LocalDate,
    transactionCount: Int
) {
    val spanishLocale = Locale("es", "ES")
    val formatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM yyyy", spanishLocale)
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
            fontSize = 15.sp
        )
        Text(
            text = "$transactionCount mov.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun EmptyDayTransactionsCard(
    customMessage: String? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Sin movimientos registrados",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = customMessage
                    ?: "Pulsa 'Dictar Gasto o Ingreso por Voz' y menciona un movimiento (ej. \"Gasté 15 dólares en almuerzo hoy\").",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun TransactionRowCard(
    transaction: TransactionEntity,
    showDateBadge: Boolean = false,
    onDelete: () -> Unit
) {
    val isIncome = transaction.isIncome
    val accentColor = if (isIncome) EmeraldIncome else CoralExpense
    val badgeBg = if (isIncome) EmeraldIncomeLight else CoralExpenseLight
    val sign = if (isIncome) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = transaction.type,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = transaction.category,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (showDateBadge) {
                        Text(
                            text = "• ${transaction.date}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
                Text(
                    text = transaction.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "$sign${formatCurrency(transaction.amount)}",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = accentColor
            )

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Eliminar movimiento",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                )
            }
        }
    }
}

@Composable
private fun ManualTransactionDialog(
    selectedDate: LocalDate,
    initialType: String = TransactionEntity.TYPE_EXPENSE,
    initialCategory: String = "Alimentación",
    onDismiss: () -> Unit,
    onConfirm: (type: String, amount: Double, category: String, description: String) -> Unit
) {
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf("") }
    var categoryText by remember(initialCategory) { mutableStateOf(initialCategory) }
    var descriptionText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Nuevo movimiento (${selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)})",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == TransactionEntity.TYPE_EXPENSE,
                        onClick = { selectedType = TransactionEntity.TYPE_EXPENSE },
                        label = { Text("GASTO") }
                    )
                    FilterChip(
                        selected = selectedType == TransactionEntity.TYPE_INCOME,
                        onClick = { selectedType = TransactionEntity.TYPE_INCOME },
                        label = { Text("INGRESO") }
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Monto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it },
                    label = { Text("Categoría (ej. Alimentación, Ahorro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    label = { Text("Descripción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (parsedAmount > 0.0) {
                        onConfirm(selectedType, parsedAmount, categoryText, descriptionText)
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    return format.format(amount)
}
