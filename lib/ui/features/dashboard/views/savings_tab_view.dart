import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../../../domain/models/transaction_item.dart';
import '../../../core/app_theme.dart';
import '../../../core/widgets/transaction_row_card.dart';

class SavingsTabView extends StatelessWidget {
  const SavingsTabView({
    super.key,
    required this.snapshot,
    required this.selectedMonth,
    required this.onAddPriorSaving,
    required this.onAddSavingFromBalance,
    required this.onEditTransaction,
    required this.onDeleteTransaction,
  });

  final DashboardSnapshot snapshot;
  final DateTime selectedMonth;
  final VoidCallback onAddPriorSaving;
  final VoidCallback onAddSavingFromBalance;
  final ValueChanged<TransactionItem> onEditTransaction;
  final ValueChanged<TransactionItem> onDeleteTransaction;

  @override
  Widget build(BuildContext context) {
    final shortMonth = capitalize(
      DateFormat('MMM', 'es_ES').format(selectedMonth).replaceAll('.', ''),
    );
    final retainedPct = snapshot.allTimeIncome > 0
        ? ((snapshot.spendableBalance / snapshot.allTimeIncome) * 100)
            .round()
            .clamp(0, 100)
        : 0;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 10, 16, 92),
      children: [
        // 1. Hero Dorada: Mi Ahorro Guardado (totalmente aparte del saldo para usar)
        Container(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(22),
            gradient: const LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [
                AppColors.goldDark,
                AppColors.goldSaving,
                Color(0xFFF59E0B),
              ],
            ),
            boxShadow: [
              BoxShadow(
                color: AppColors.goldSaving.withValues(alpha: 0.24),
                blurRadius: 16,
                offset: const Offset(0, 8),
              ),
            ],
          ),
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    'Mi Ahorro Guardado',
                    style: TextStyle(
                      color: Colors.white.withValues(alpha: 0.92),
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  Container(
                    width: 38,
                    height: 38,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      color: Colors.white.withValues(alpha: 0.20),
                    ),
                    child: const Icon(
                      Icons.savings_rounded,
                      color: Colors.white,
                      size: 22,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 6),
              Text(
                formatCurrency(snapshot.totalSavingsFund),
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 35,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 10),
              Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.16),
                  borderRadius: BorderRadius.circular(12),
                ),
                child: const Text(
                  'Cuenta de ahorro aparte · No se suma a tu saldo para usar',
                  style: TextStyle(
                    color: Colors.white,
                    fontSize: 11,
                    fontWeight: FontWeight.w500,
                  ),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),

        // 2. Desglose: Ahorro previo vs Desde mi saldo
        Row(
          children: [
            Expanded(
              child: _SplitSavingCard(
                title: 'Ahorro previo',
                amount: snapshot.priorSavingsTotal,
                subtitle: 'No quita del saldo',
                titleColor: AppColors.goldSaving,
                bgColor: AppColors.goldSoft,
                borderColor: AppColors.goldBorder,
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: _SplitSavingCard(
                title: 'Desde mi saldo',
                amount: snapshot.transferredSavingsTotal,
                subtitle: 'Pasado de tu sueldo',
                titleColor: AppColors.tealSaving,
                bgColor: AppColors.tealSoft,
                borderColor: AppColors.tealBorder,
              ),
            ),
          ],
        ),
        const SizedBox(height: 12),

        // 3. Dos botones dedicados en 1 toque
        Row(
          children: [
            Expanded(
              child: FilledButton.icon(
                onPressed: onAddSavingFromBalance,
                style: FilledButton.styleFrom(
                  backgroundColor: AppColors.tealSaving,
                  foregroundColor: Colors.white,
                  minimumSize: const Size(0, 50),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14),
                  ),
                ),
                icon: const Icon(Icons.savings_rounded, size: 18),
                label: const Text(
                  'Pasar de saldo',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(fontWeight: FontWeight.w700, fontSize: 13),
                ),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: FilledButton.icon(
                onPressed: onAddPriorSaving,
                style: FilledButton.styleFrom(
                  backgroundColor: AppColors.goldSaving,
                  foregroundColor: Colors.white,
                  minimumSize: const Size(0, 50),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14),
                  ),
                ),
                icon: const Icon(Icons.add_rounded, size: 18),
                label: const Text(
                  'Ahorro previo',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(fontWeight: FontWeight.w700, fontSize: 13),
                ),
              ),
            ),
          ],
        ),
        const SizedBox(height: 12),

        // 4. Referencia separada del saldo libre para usar
        Container(
          decoration: BoxDecoration(
            color: AppColors.emeraldSoft,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: AppColors.emeraldBorder),
          ),
          padding: const EdgeInsets.all(14),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text(
                      'Saldo libre para usar (por separado)',
                      style: TextStyle(
                        fontSize: 12,
                        fontWeight: FontWeight.w700,
                        color: AppColors.emeraldIncome,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      snapshot.allTimeIncome > 0
                          ? '$retainedPct% libre · $shortMonth: ${formatCurrency(snapshot.monthlyAvailableBalance)}'
                          : 'Ingresos − Gastos − Ahorro de saldo',
                      style: const TextStyle(
                        fontSize: 11,
                        color: AppColors.textSecondary,
                      ),
                    ),
                  ],
                ),
              ),
              Text(
                formatCurrency(snapshot.spendableBalance),
                style: TextStyle(
                  fontSize: 18,
                  fontWeight: FontWeight.w800,
                  color: snapshot.spendableBalance >= 0
                      ? AppColors.textPrimary
                      : AppColors.coralExpense,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),

        // 5. Historial de movimientos de ahorro
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 4),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'Movimientos de ahorro (${snapshot.allSavingsList.length})',
                style: const TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 15,
                  color: AppColors.textPrimary,
                ),
              ),
              Text(
                formatCurrency(snapshot.totalSavingsFund),
                style: const TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 14,
                  color: AppColors.goldSaving,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 10),
        if (snapshot.allSavingsList.isEmpty)
          Container(
            padding: const EdgeInsets.all(22),
            decoration: BoxDecoration(
              color: AppColors.cardSurface,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppColors.cardOutline),
            ),
            child: const Text(
              'Aún no tienes ahorros registrados. Usa "Pasar de saldo" para ahorrar descontando de tu sueldo, o "Ahorro previo" para dinero que ya tenías guardado.',
              textAlign: TextAlign.center,
              style: TextStyle(fontSize: 12, color: AppColors.textSecondary),
            ),
          )
        else
          ...snapshot.allSavingsList.map(
            (tx) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: TransactionRowCard(
                transaction: tx,
                showDateBadge: true,
                onEdit: () => onEditTransaction(tx),
                onDelete: () => onDeleteTransaction(tx),
              ),
            ),
          ),
      ],
    );
  }
}

class _SplitSavingCard extends StatelessWidget {
  const _SplitSavingCard({
    required this.title,
    required this.amount,
    required this.subtitle,
    required this.titleColor,
    required this.bgColor,
    required this.borderColor,
  });

  final String title;
  final double amount;
  final String subtitle;
  final Color titleColor;
  final Color bgColor;
  final Color borderColor;

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: BoxDecoration(
        color: bgColor,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: borderColor),
      ),
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: TextStyle(
              fontSize: 12,
              fontWeight: FontWeight.w700,
              color: titleColor,
            ),
          ),
          const SizedBox(height: 4),
          Text(
            formatCurrency(amount),
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: const TextStyle(
              fontSize: 18,
              fontWeight: FontWeight.w800,
              color: AppColors.textPrimary,
            ),
          ),
          const SizedBox(height: 2),
          Text(
            subtitle,
            style: const TextStyle(
              fontSize: 11,
              color: AppColors.textSecondary,
            ),
          ),
        ],
      ),
    );
  }
}
