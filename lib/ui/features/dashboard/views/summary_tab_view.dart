import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../../../domain/models/transaction_item.dart';
import '../../../core/app_theme.dart';
import '../../../core/widgets/transaction_row_card.dart';

enum SummaryFilter { all, income, expense, saving }

class SummaryTabView extends StatefulWidget {
  const SummaryTabView({
    super.key,
    required this.snapshot,
    required this.selectedMonth,
    required this.onEditTransaction,
    required this.onDeleteTransaction,
  });

  final DashboardSnapshot snapshot;
  final DateTime selectedMonth;
  final ValueChanged<TransactionItem> onEditTransaction;
  final ValueChanged<TransactionItem> onDeleteTransaction;

  @override
  State<SummaryTabView> createState() => _SummaryTabViewState();
}

class _SummaryTabViewState extends State<SummaryTabView> {
  SummaryFilter _filter = SummaryFilter.all;

  @override
  Widget build(BuildContext context) {
    final snapshot = widget.snapshot;
    final monthTitle = capitalize(
      DateFormat('MMMM yyyy', 'es_ES').format(widget.selectedMonth),
    );

    final filteredCategories = snapshot.monthlyCategorySummaries.where((cat) {
      switch (_filter) {
        case SummaryFilter.all:
          return true;
        case SummaryFilter.income:
          return cat.type == TransactionTypes.income;
        case SummaryFilter.expense:
          return cat.type == TransactionTypes.expense;
        case SummaryFilter.saving:
          return cat.type == TransactionTypes.priorSaving ||
              cat.type == TransactionTypes.savingFromBalance;
      }
    }).toList();

    final filteredTransactions = snapshot.monthlyTransactions.where((tx) {
      switch (_filter) {
        case SummaryFilter.all:
          return true;
        case SummaryFilter.income:
          return tx.isIncome;
        case SummaryFilter.expense:
          return tx.isExpense;
        case SummaryFilter.saving:
          return tx.isAnySaving;
      }
    }).toList();

    double subtotal = 0.0;
    for (final tx in filteredTransactions) {
      if (_filter == SummaryFilter.income || _filter == SummaryFilter.saving) {
        subtotal += tx.amount;
      } else if (_filter == SummaryFilter.expense) {
        subtotal -= tx.amount;
      } else {
        if (tx.isIncome) {
          subtotal += tx.amount;
        } else if (tx.isExpense || tx.isSavingFromBalance) {
          subtotal -= tx.amount;
        }
      }
    }

    final totalFlow =
        (snapshot.monthlyIncome + snapshot.monthlyExpense).clamp(1.0, double.infinity);
    final incomeShare = (snapshot.monthlyIncome / totalFlow).clamp(0.0, 1.0);
    final spentPct = snapshot.monthlyIncome > 0
        ? ((snapshot.monthlyExpense / snapshot.monthlyIncome) * 100).round()
        : 0;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 10, 16, 92),
      children: [
        // 1. Flujo mensual
        Container(
          decoration: BoxDecoration(
            color: AppColors.cardSurface,
            borderRadius: BorderRadius.circular(18),
            border: Border.all(color: AppColors.cardOutline),
          ),
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    'Flujo de $monthTitle',
                    style: const TextStyle(
                      fontWeight: FontWeight.w700,
                      fontSize: 16,
                      color: AppColors.textPrimary,
                    ),
                  ),
                  if (snapshot.monthlyIncome > 0)
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 8,
                        vertical: 4,
                      ),
                      decoration: BoxDecoration(
                        color: spentPct <= 80
                            ? AppColors.emeraldSoft
                            : AppColors.coralSoft,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Text(
                        'Gastaste $spentPct%',
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                          color: spentPct <= 80
                              ? AppColors.emeraldIncome
                              : AppColors.coralExpense,
                        ),
                      ),
                    ),
                ],
              ),
              if (snapshot.monthlyIncome > 0 || snapshot.monthlyExpense > 0) ...[
                const SizedBox(height: 12),
                ClipRRect(
                  borderRadius: BorderRadius.circular(6),
                  child: SizedBox(
                    height: 10,
                    child: Row(
                      children: [
                        if (incomeShare > 0)
                          Expanded(
                            flex: (incomeShare * 1000).round().clamp(1, 1000),
                            child: Container(color: AppColors.emeraldIncome),
                          ),
                        if (1 - incomeShare > 0)
                          Expanded(
                            flex:
                                ((1 - incomeShare) * 1000).round().clamp(1, 1000),
                            child: Container(
                              color:
                                  AppColors.coralExpense.withValues(alpha: 0.85),
                            ),
                          ),
                      ],
                    ),
                  ),
                ),
              ],
              const SizedBox(height: 12),
              Row(
                children: [
                  Expanded(
                    child: _MiniMetricBox(
                      label: 'Ingresos',
                      value: formatCurrency(snapshot.monthlyIncome),
                      color: AppColors.emeraldIncome,
                      bgColor: AppColors.emeraldSoft,
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: _MiniMetricBox(
                      label: 'Gastos',
                      value: formatCurrency(snapshot.monthlyExpense),
                      color: AppColors.coralExpense,
                      bgColor: AppColors.coralSoft,
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: _MiniMetricBox(
                      label: 'Ahorrado',
                      value: formatCurrency(snapshot.monthlySavings),
                      color: AppColors.goldSaving,
                      bgColor: AppColors.goldSoft,
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),

        // 2. Filtros rápidos
        SizedBox(
          height: 40,
          child: ListView(
            scrollDirection: Axis.horizontal,
            children: SummaryFilter.values.map((f) {
              final selected = _filter == f;
              final label = switch (f) {
                SummaryFilter.all => 'Todos',
                SummaryFilter.income => 'Ingresos',
                SummaryFilter.expense => 'Gastos',
                SummaryFilter.saving => 'Ahorros',
              };
              final activeColor = switch (f) {
                SummaryFilter.income => AppColors.emeraldIncome,
                SummaryFilter.expense => AppColors.coralExpense,
                SummaryFilter.saving => AppColors.goldSaving,
                SummaryFilter.all => AppColors.navyDeep,
              };
              return Padding(
                padding: const EdgeInsets.only(right: 8),
                child: ChoiceChip(
                  label: Text(label),
                  selected: selected,
                  selectedColor: activeColor,
                  backgroundColor: AppColors.cardSurface,
                  labelStyle: TextStyle(
                    color: selected ? Colors.white : AppColors.textPrimary,
                    fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
                  ),
                  onSelected: (_) => setState(() => _filter = f),
                ),
              );
            }).toList(),
          ),
        ),
        const SizedBox(height: 12),

        // 3. Desglose por Categorías
        Container(
          decoration: BoxDecoration(
            color: AppColors.cardSurface,
            borderRadius: BorderRadius.circular(18),
            border: Border.all(color: AppColors.cardOutline),
          ),
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text(
                'Desglose por Categoría',
                style: TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 15,
                  color: AppColors.textPrimary,
                ),
              ),
              const SizedBox(height: 12),
              if (filteredCategories.isEmpty)
                const Text(
                  'Sin categorías registradas en este mes.',
                  style: TextStyle(
                    fontSize: 13,
                    color: AppColors.textSecondary,
                  ),
                )
              else
                ...filteredCategories.map((cat) {
                  final isIncome = cat.type == TransactionTypes.income;
                  final isFromBalance =
                      cat.type == TransactionTypes.savingFromBalance;
                  final isPriorSaving =
                      cat.type == TransactionTypes.priorSaving;

                  final denom = isIncome
                      ? snapshot.monthlyIncome
                      : (isFromBalance || isPriorSaving)
                          ? snapshot.monthlySavings
                          : snapshot.monthlyExpense;
                  final ratio = denom > 0
                      ? (cat.totalAmount / denom).clamp(0.0, 1.0)
                      : 1.0;
                  final pct = (ratio * 100).round();

                  final color = isIncome
                      ? AppColors.emeraldIncome
                      : isFromBalance
                          ? AppColors.tealSaving
                          : isPriorSaving
                              ? AppColors.goldSaving
                              : AppColors.coralExpense;
                  final softBg = isIncome
                      ? AppColors.emeraldSoft
                      : isFromBalance
                          ? AppColors.tealSoft
                          : isPriorSaving
                              ? AppColors.goldSoft
                              : AppColors.coralSoft;
                  final typeLabel = isFromBalance
                      ? 'AHORRO DE SALDO'
                      : isPriorSaving
                          ? 'AHORRO PREVIO'
                          : cat.type;

                  return Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: Column(
                      children: [
                        Row(
                          children: [
                            Container(
                              width: 30,
                              height: 30,
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                color: softBg,
                              ),
                              child: Icon(
                                categoryIconFor(cat.category, cat.type),
                                size: 16,
                                color: color,
                              ),
                            ),
                            const SizedBox(width: 8),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    '${cat.category} (${cat.count})',
                                    maxLines: 1,
                                    overflow: TextOverflow.ellipsis,
                                    style: const TextStyle(
                                      fontWeight: FontWeight.w600,
                                      fontSize: 13,
                                      color: AppColors.textPrimary,
                                    ),
                                  ),
                                  Text(
                                    typeLabel,
                                    style: TextStyle(
                                      fontSize: 10,
                                      fontWeight: FontWeight.w700,
                                      color: color,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            Text(
                              '${formatCurrency(cat.totalAmount)} · $pct%',
                              style: TextStyle(
                                fontWeight: FontWeight.w700,
                                fontSize: 13,
                                color: color,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 6),
                        ClipRRect(
                          borderRadius: BorderRadius.circular(3),
                          child: LinearProgressIndicator(
                            value: ratio,
                            minHeight: 6,
                            backgroundColor: softBg,
                            valueColor: AlwaysStoppedAnimation<Color>(color),
                          ),
                        ),
                      ],
                    ),
                  );
                }),
            ],
          ),
        ),
        const SizedBox(height: 14),

        // 4. Listado de movimientos del mes
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 4),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'Movimientos del mes (${filteredTransactions.length})',
                style: const TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 15,
                  color: AppColors.textPrimary,
                ),
              ),
              Text(
                formatCurrency(subtotal),
                style: TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 14,
                  color: _filter == SummaryFilter.saving
                      ? AppColors.goldSaving
                      : subtotal >= 0
                          ? AppColors.emeraldIncome
                          : AppColors.coralExpense,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 10),
        if (filteredTransactions.isEmpty)
          Container(
            padding: const EdgeInsets.all(22),
            decoration: BoxDecoration(
              color: AppColors.cardSurface,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppColors.cardOutline),
            ),
            child: const Text(
              'Sin movimientos registrados en este mes para el filtro seleccionado.',
              textAlign: TextAlign.center,
              style: TextStyle(fontSize: 12, color: AppColors.textSecondary),
            ),
          )
        else
          ...filteredTransactions.map(
            (tx) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: TransactionRowCard(
                transaction: tx,
                showDateBadge: true,
                onEdit: () => widget.onEditTransaction(tx),
                onDelete: () => widget.onDeleteTransaction(tx),
              ),
            ),
          ),
      ],
    );
  }
}

class _MiniMetricBox extends StatelessWidget {
  const _MiniMetricBox({
    required this.label,
    required this.value,
    required this.color,
    required this.bgColor,
  });

  final String label;
  final String value;
  final Color color;
  final Color bgColor;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: bgColor,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            label,
            maxLines: 1,
            style:
                const TextStyle(fontSize: 11, color: AppColors.textSecondary),
          ),
          const SizedBox(height: 2),
          Text(
            value,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(
              fontSize: 13,
              fontWeight: FontWeight.w800,
              color: color,
            ),
          ),
        ],
      ),
    );
  }
}
