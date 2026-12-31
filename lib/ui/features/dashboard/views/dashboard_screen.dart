import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../../../domain/models/transaction_item.dart';
import '../../../core/app_theme.dart';
import '../../../core/widgets/app_logo_badge.dart';
import '../view_models/finance_view_model.dart';
import 'home_tab_view.dart';
import 'savings_tab_view.dart';
import 'summary_tab_view.dart';
import 'transaction_form_dialog.dart';

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key, required this.viewModel});

  final FinanceViewModel viewModel;

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  int _selectedTabIndex = 0;

  Future<void> _openCreateDialog(String initialType) async {
    final result = await showDialog<TransactionFormResult>(
      context: context,
      builder: (_) => TransactionFormDialog(
        initialDate: widget.viewModel.selectedDate,
        initialType: initialType,
      ),
    );
    if (result != null) {
      await widget.viewModel.addTransaction(
        type: result.type,
        amount: result.amount,
        category: result.category,
        description: result.description,
        date: result.date,
      );
    }
  }

  Future<void> _openEditDialog(TransactionItem existing) async {
    DateTime parsedDate = widget.viewModel.selectedDate;
    try {
      parsedDate = DateFormat('yyyy-MM-dd').parseStrict(existing.date);
    } catch (_) {}

    final result = await showDialog<TransactionFormResult>(
      context: context,
      builder: (_) => TransactionFormDialog(
        initialDate: parsedDate,
        initialType: existing.type,
        editingTransaction: existing,
      ),
    );
    if (result != null) {
      await widget.viewModel.updateTransaction(
        existing: existing,
        type: result.type,
        amount: result.amount,
        category: result.category,
        description: result.description,
        date: result.date,
      );
    }
  }

  Future<void> _confirmDelete(TransactionItem item) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: AppColors.cardSurface,
        title: const Text(
          'Eliminar movimiento',
          style: TextStyle(fontWeight: FontWeight.w700),
        ),
        content: Text(
          '¿Seguro que deseas eliminar "${item.category}" por ${formatCurrency(item.amount)}?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(false),
            child: const Text('Cancelar'),
          ),
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(true),
            child: const Text(
              'Eliminar',
              style: TextStyle(
                color: AppColors.coralExpense,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
        ],
      ),
    );
    if (confirmed == true) {
      await widget.viewModel.deleteTransaction(item);
    }
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.viewModel,
      builder: (context, _) {
        final vm = widget.viewModel;
        final snack = vm.snackMessage;
        if (snack != null) {
          WidgetsBinding.instance.addPostFrameCallback((_) {
            if (!mounted) return;
            vm.consumeSnackMessage();
            ScaffoldMessenger.of(context).showSnackBar(
              SnackBar(
                content: Text(snack),
                behavior: SnackBarBehavior.floating,
              ),
            );
          });
        }

        final shortMonth = capitalize(
          DateFormat('MMM yyyy', 'es_ES')
              .format(vm.selectedMonth)
              .replaceAll('.', ''),
        );

        return Scaffold(
          appBar: AppBar(
            titleSpacing: 16,
            title: const Row(
              children: [
                AppLogoBadge(size: 38),
                SizedBox(width: 10),
                Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'SaldoVoz',
                      style: TextStyle(
                        fontWeight: FontWeight.w800,
                        fontSize: 18,
                        color: AppColors.textPrimary,
                      ),
                    ),
                    Text(
                      'Flutter · OpenWakeWord',
                      style: TextStyle(
                        fontSize: 11,
                        color: AppColors.textSecondary,
                      ),
                    ),
                  ],
                ),
              ],
            ),
            actions: [
              Container(
                margin: const EdgeInsets.only(right: 12),
                decoration: BoxDecoration(
                  color: AppColors.cardSurface,
                  borderRadius: BorderRadius.circular(24),
                  border: Border.all(color: AppColors.cardOutline),
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    IconButton(
                      onPressed: vm.previousMonth,
                      visualDensity: VisualDensity.compact,
                      constraints:
                          const BoxConstraints(minWidth: 30, minHeight: 30),
                      padding: EdgeInsets.zero,
                      icon: const Icon(Icons.chevron_left_rounded, size: 18),
                    ),
                    Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 4),
                      child: Text(
                        shortMonth,
                        style: const TextStyle(
                          fontWeight: FontWeight.w600,
                          fontSize: 12,
                          color: AppColors.textPrimary,
                        ),
                      ),
                    ),
                    IconButton(
                      onPressed: vm.nextMonth,
                      visualDensity: VisualDensity.compact,
                      constraints:
                          const BoxConstraints(minWidth: 30, minHeight: 30),
                      padding: EdgeInsets.zero,
                      icon: const Icon(Icons.chevron_right_rounded, size: 18),
                    ),
                  ],
                ),
              ),
            ],
          ),
          body: vm.isLoading
              ? const Center(child: CircularProgressIndicator())
              : IndexedStack(
                  index: _selectedTabIndex,
                  children: [
                    HomeTabView(
                      snapshot: vm.snapshot,
                      selectedMonth: vm.selectedMonth,
                      selectedDate: vm.selectedDate,
                      voiceStatus: vm.voiceStatus,
                      onToggleWakeWord: vm.toggleWakeWord,
                      onRecordVoiceNow: vm.recordVoiceNow,
                      onSavingsBannerTap: () =>
                          setState(() => _selectedTabIndex = 2),
                      onQuickAdd: _openCreateDialog,
                      onSelectDate: vm.selectDate,
                      onPreviousMonth: vm.previousMonth,
                      onNextMonth: vm.nextMonth,
                      onEditTransaction: _openEditDialog,
                      onDeleteTransaction: _confirmDelete,
                    ),
                    SummaryTabView(
                      snapshot: vm.snapshot,
                      selectedMonth: vm.selectedMonth,
                      onEditTransaction: _openEditDialog,
                      onDeleteTransaction: _confirmDelete,
                    ),
                    SavingsTabView(
                      snapshot: vm.snapshot,
                      selectedMonth: vm.selectedMonth,
                      onAddPriorSaving: () =>
                          _openCreateDialog(TransactionTypes.priorSaving),
                      onAddSavingFromBalance: () =>
                          _openCreateDialog(TransactionTypes.savingFromBalance),
                      onEditTransaction: _openEditDialog,
                      onDeleteTransaction: _confirmDelete,
                    ),
                  ],
                ),
          bottomNavigationBar: NavigationBar(
            selectedIndex: _selectedTabIndex,
            backgroundColor: AppColors.cardSurface,
            indicatorColor: AppColors.emeraldSoft,
            elevation: 0,
            onDestinationSelected: (idx) =>
                setState(() => _selectedTabIndex = idx),
            destinations: const [
              NavigationDestination(
                icon: Icon(Icons.calendar_month_outlined),
                selectedIcon: Icon(
                  Icons.calendar_month_rounded,
                  color: AppColors.emeraldIncome,
                ),
                label: 'Inicio',
              ),
              NavigationDestination(
                icon: Icon(Icons.pie_chart_outline_rounded),
                selectedIcon: Icon(
                  Icons.pie_chart_rounded,
                  color: AppColors.emeraldIncome,
                ),
                label: 'Resumen',
              ),
              NavigationDestination(
                icon: Icon(Icons.savings_outlined),
                selectedIcon: Icon(
                  Icons.savings_rounded,
                  color: AppColors.emeraldIncome,
                ),
                label: 'Ahorros',
              ),
            ],
          ),
          floatingActionButton: FloatingActionButton(
            backgroundColor: _selectedTabIndex == 2
                ? AppColors.goldSaving
                : AppColors.emeraldIncome,
            foregroundColor: Colors.white,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
            ),
            onPressed: () {
              final defaultType = _selectedTabIndex == 2
                  ? TransactionTypes.savingFromBalance
                  : TransactionTypes.expense;
              _openCreateDialog(defaultType);
            },
            child: const Icon(Icons.add_rounded),
          ),
        );
      },
    );
  }
}
