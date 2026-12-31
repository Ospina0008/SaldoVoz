import 'package:flutter/material.dart';

import '../../../domain/models/transaction_item.dart';
import '../app_theme.dart';

class TransactionRowCard extends StatelessWidget {
  const TransactionRowCard({
    super.key,
    required this.transaction,
    required this.onEdit,
    required this.onDelete,
    this.showDateBadge = false,
  });

  final TransactionItem transaction;
  final VoidCallback onEdit;
  final VoidCallback onDelete;
  final bool showDateBadge;

  @override
  Widget build(BuildContext context) {
    final Color accentColor;
    final Color badgeBg;
    final String sign;

    if (transaction.isIncome) {
      accentColor = AppColors.emeraldIncome;
      badgeBg = AppColors.emeraldSoft;
      sign = '+';
    } else if (transaction.isSavingFromBalance) {
      accentColor = AppColors.tealSaving;
      badgeBg = AppColors.tealSoft;
      sign = '+';
    } else if (transaction.isPriorSaving) {
      accentColor = AppColors.goldSaving;
      badgeBg = AppColors.goldSoft;
      sign = '+';
    } else {
      accentColor = AppColors.coralExpense;
      badgeBg = AppColors.coralSoft;
      sign = '-';
    }

    final subtitle = showDateBadge
        ? '${transaction.description} · ${transaction.date}'
        : transaction.description;

    return Material(
      color: AppColors.cardSurface,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: const BorderSide(color: AppColors.cardOutline),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onEdit,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 11),
          child: Row(
            children: [
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: badgeBg,
                  borderRadius: BorderRadius.circular(12),
                ),
                child: Icon(
                  categoryIconFor(transaction.category, transaction.type),
                  color: accentColor,
                  size: 20,
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Flexible(
                          child: Text(
                            transaction.category,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(
                              fontWeight: FontWeight.w700,
                              fontSize: 14,
                              color: AppColors.textPrimary,
                            ),
                          ),
                        ),
                        if (transaction.isAnySaving) ...[
                          const SizedBox(width: 6),
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 6,
                              vertical: 1.5,
                            ),
                            decoration: BoxDecoration(
                              color: badgeBg,
                              borderRadius: BorderRadius.circular(6),
                            ),
                            child: Text(
                              transaction.isSavingFromBalance
                                  ? 'Desde saldo'
                                  : 'Previo',
                              style: TextStyle(
                                fontSize: 10,
                                fontWeight: FontWeight.w700,
                                color: accentColor,
                              ),
                            ),
                          ),
                        ],
                      ],
                    ),
                    const SizedBox(height: 2),
                    Text(
                      subtitle,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(
                        fontSize: 12,
                        color: AppColors.textSecondary,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 6),
              Text(
                '$sign${formatCurrency(transaction.amount)}',
                style: TextStyle(
                  fontWeight: FontWeight.w800,
                  fontSize: 14,
                  color: accentColor,
                ),
              ),
              IconButton(
                onPressed: onEdit,
                tooltip: 'Editar',
                visualDensity: VisualDensity.compact,
                constraints: const BoxConstraints(minWidth: 32, minHeight: 32),
                padding: EdgeInsets.zero,
                icon: const Icon(
                  Icons.edit_outlined,
                  size: 17,
                  color: AppColors.textSecondary,
                ),
              ),
              IconButton(
                onPressed: onDelete,
                tooltip: 'Eliminar',
                visualDensity: VisualDensity.compact,
                constraints: const BoxConstraints(minWidth: 32, minHeight: 32),
                padding: EdgeInsets.zero,
                icon: const Icon(
                  Icons.delete_outline_rounded,
                  size: 18,
                  color: AppColors.textSecondary,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
