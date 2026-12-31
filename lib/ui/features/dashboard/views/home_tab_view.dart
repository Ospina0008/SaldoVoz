import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../../../domain/models/transaction_item.dart';
import '../../../../domain/models/voice_service_status.dart';
import '../../../core/app_theme.dart';
import '../../../core/widgets/transaction_row_card.dart';

class HomeTabView extends StatelessWidget {
  const HomeTabView({
    super.key,
    required this.snapshot,
    required this.selectedMonth,
    required this.selectedDate,
    required this.voiceStatus,
    required this.onToggleWakeWord,
    required this.onRecordVoiceNow,
    required this.onSavingsBannerTap,
    required this.onQuickAdd,
    required this.onSelectDate,
    required this.onPreviousMonth,
    required this.onNextMonth,
    required this.onEditTransaction,
    required this.onDeleteTransaction,
  });

  final DashboardSnapshot snapshot;
  final DateTime selectedMonth;
  final DateTime selectedDate;
  final VoiceServiceStatus voiceStatus;
  final ValueChanged<bool> onToggleWakeWord;
  final VoidCallback onRecordVoiceNow;
  final VoidCallback onSavingsBannerTap;
  final ValueChanged<String> onQuickAdd;
  final ValueChanged<DateTime> onSelectDate;
  final VoidCallback onPreviousMonth;
  final VoidCallback onNextMonth;
  final ValueChanged<TransactionItem> onEditTransaction;
  final ValueChanged<TransactionItem> onDeleteTransaction;

  @override
  Widget build(BuildContext context) {
    final shortMonth = capitalize(
      DateFormat('MMM', 'es_ES').format(selectedMonth).replaceAll('.', ''),
    );
    final selectedDayLabel = capitalize(
      DateFormat("EEEE, d 'de' MMMM", 'es_ES').format(selectedDate),
    );

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 10, 16, 92),
      children: [
        // 1. Tarjeta Hero: Saldo para usar (Ingresos - Gastos - Traspasos al ahorro)
        _HeroSpendableCard(
          spendableBalance: snapshot.spendableBalance,
          allTimeIncome: snapshot.allTimeIncome,
          allTimeExpense: snapshot.allTimeExpense,
          totalSavingsFund: snapshot.totalSavingsFund,
          shortMonth: shortMonth,
          monthlyBalance: snapshot.monthlyAvailableBalance,
          onSavingsBannerTap: onSavingsBannerTap,
        ),
        const SizedBox(height: 12),

        // 2. Control compacto de OpenWakeWord offline + botón rápido Dictar
        _OpenWakeWordCard(
          voiceStatus: voiceStatus,
          onToggle: onToggleWakeWord,
          onRecordNow: onRecordVoiceNow,
        ),
        const SizedBox(height: 12),

        // 3. Acciones Rápidas (Gasto | Ingreso | + Ahorro)
        Row(
          children: [
            Expanded(
              child: _QuickActionPill(
                label: 'Gasto',
                icon: Icons.arrow_upward_rounded,
                accentColor: AppColors.coralExpense,
                bgColor: AppColors.coralSoft,
                borderColor: AppColors.coralBorder,
                onTap: () => onQuickAdd(TransactionTypes.expense),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: _QuickActionPill(
                label: 'Ingreso',
                icon: Icons.arrow_downward_rounded,
                accentColor: AppColors.emeraldIncome,
                bgColor: AppColors.emeraldSoft,
                borderColor: AppColors.emeraldBorder,
                onTap: () => onQuickAdd(TransactionTypes.income),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: _QuickActionPill(
                label: '+ Ahorro',
                icon: Icons.savings_rounded,
                accentColor: AppColors.goldSaving,
                bgColor: AppColors.goldSoft,
                borderColor: AppColors.goldBorder,
                onTap: () => onQuickAdd(TransactionTypes.savingFromBalance),
              ),
            ),
          ],
        ),
        const SizedBox(height: 14),

        // 4. Calendario interactivo mensual
        _InteractiveCalendarCard(
          selectedMonth: selectedMonth,
          selectedDate: selectedDate,
          activeMarkers: snapshot.activeDayMarkers,
          onSelectDate: onSelectDate,
          onPreviousMonth: onPreviousMonth,
          onNextMonth: onNextMonth,
        ),
        const SizedBox(height: 14),

        // 5. Encabezado del día seleccionado
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 4),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                selectedDayLabel,
                style: const TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 15,
                  color: AppColors.textPrimary,
                ),
              ),
              Text(
                '${snapshot.selectedDayTransactions.length} mov.',
                style: const TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  color: AppColors.textSecondary,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 10),

        // 6. Lista de movimientos del día
        if (snapshot.selectedDayTransactions.isEmpty)
          const _EmptyDayCard()
        else
          ...snapshot.selectedDayTransactions.map(
            (tx) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: TransactionRowCard(
                transaction: tx,
                onEdit: () => onEditTransaction(tx),
                onDelete: () => onDeleteTransaction(tx),
              ),
            ),
          ),
      ],
    );
  }
}

class _HeroSpendableCard extends StatelessWidget {
  const _HeroSpendableCard({
    required this.spendableBalance,
    required this.allTimeIncome,
    required this.allTimeExpense,
    required this.totalSavingsFund,
    required this.shortMonth,
    required this.monthlyBalance,
    required this.onSavingsBannerTap,
  });

  final double spendableBalance;
  final double allTimeIncome;
  final double allTimeExpense;
  final double totalSavingsFund;
  final String shortMonth;
  final double monthlyBalance;
  final VoidCallback onSavingsBannerTap;

  @override
  Widget build(BuildContext context) {
    final retainedRatio = allTimeIncome > 0
        ? (spendableBalance / allTimeIncome).clamp(0.0, 1.0)
        : 0.0;
    final monthSign = monthlyBalance >= 0 ? '+' : '';

    return Container(
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(22),
        gradient: const LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [AppColors.navyDeep, AppColors.navyMid, AppColors.navyEmerald],
        ),
        boxShadow: [
          BoxShadow(
            color: AppColors.navyDeep.withValues(alpha: 0.16),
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
            children: [
              Expanded(
                child: Text(
                  'Saldo para usar',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.86),
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.14),
                  borderRadius: BorderRadius.circular(20),
                ),
                child: Text(
                  '$shortMonth: $monthSign${formatCurrency(monthlyBalance)}',
                  style: const TextStyle(
                    color: Color(0xFFA7F3D0),
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            formatCurrency(spendableBalance),
            style: TextStyle(
              color: spendableBalance >= 0
                  ? Colors.white
                  : const Color(0xFFFECDD3),
              fontSize: 34,
              fontWeight: FontWeight.w800,
            ),
          ),
          const SizedBox(height: 12),
          ClipRRect(
            borderRadius: BorderRadius.circular(4),
            child: LinearProgressIndicator(
              value: retainedRatio,
              minHeight: 6,
              backgroundColor: Colors.white.withValues(alpha: 0.18),
              valueColor: AlwaysStoppedAnimation<Color>(
                spendableBalance >= 0
                    ? const Color(0xFF34D399)
                    : const Color(0xFFFB7185),
              ),
            ),
          ),
          const SizedBox(height: 14),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
            decoration: BoxDecoration(
              color: Colors.white.withValues(alpha: 0.09),
              borderRadius: BorderRadius.circular(14),
            ),
            child: Row(
              children: [
                Expanded(
                  child: Row(
                    children: [
                      Container(
                        width: 30,
                        height: 30,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: const Color(0xFF10B981).withValues(alpha: 0.26),
                        ),
                        child: const Icon(
                          Icons.arrow_downward_rounded,
                          color: Color(0xFF6EE7B7),
                          size: 16,
                        ),
                      ),
                      const SizedBox(width: 9),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              'Ingresos totales',
                              style: TextStyle(
                                color: Colors.white.withValues(alpha: 0.72),
                                fontSize: 11,
                              ),
                            ),
                            Text(
                              formatCurrency(allTimeIncome),
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                color: Colors.white,
                                fontWeight: FontWeight.w700,
                                fontSize: 14,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
                Container(
                  width: 1,
                  height: 28,
                  color: Colors.white.withValues(alpha: 0.18),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Row(
                    children: [
                      Container(
                        width: 30,
                        height: 30,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: const Color(0xFFF43F5E).withValues(alpha: 0.28),
                        ),
                        child: const Icon(
                          Icons.arrow_upward_rounded,
                          color: Color(0xFFFDA4AF),
                          size: 16,
                        ),
                      ),
                      const SizedBox(width: 9),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              'Gastos totales',
                              style: TextStyle(
                                color: Colors.white.withValues(alpha: 0.72),
                                fontSize: 11,
                              ),
                            ),
                            Text(
                              formatCurrency(allTimeExpense),
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                color: Colors.white,
                                fontWeight: FontWeight.w700,
                                fontSize: 14,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 10),
          Material(
            color: const Color(0xFFF59E0B).withValues(alpha: 0.18),
            borderRadius: BorderRadius.circular(12),
            clipBehavior: Clip.antiAlias,
            child: InkWell(
              onTap: onSavingsBannerTap,
              child: Padding(
                padding:
                    const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Row(
                      children: [
                        Icon(
                          Icons.savings_rounded,
                          color: Color(0xFFFCD34D),
                          size: 18,
                        ),
                        SizedBox(width: 8),
                        Text(
                          'Ahorro (aparte)',
                          style: TextStyle(
                            color: Color(0xFFFEF3C7),
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ],
                    ),
                    Row(
                      children: [
                        Text(
                          formatCurrency(totalSavingsFund),
                          style: const TextStyle(
                            color: Color(0xFFFDE68A),
                            fontSize: 13,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const Icon(
                          Icons.chevron_right_rounded,
                          color: Color(0xFFFDE68A),
                          size: 18,
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _OpenWakeWordCard extends StatelessWidget {
  const _OpenWakeWordCard({
    required this.voiceStatus,
    required this.onToggle,
    required this.onRecordNow,
  });

  final VoiceServiceStatus voiceStatus;
  final ValueChanged<bool> onToggle;
  final VoidCallback onRecordNow;

  @override
  Widget build(BuildContext context) {
    final indicatorColor = switch (voiceStatus.state) {
      VoiceServiceState.stopped => const Color(0xFF94A3B8),
      VoiceServiceState.listeningWakeWord => AppColors.emeraldIncome,
      VoiceServiceState.recordingCommand => AppColors.coralExpense,
      VoiceServiceState.processingGemini => AppColors.indigoAccent,
      VoiceServiceState.error => AppColors.goldSaving,
    };

    return Container(
      decoration: BoxDecoration(
        color: AppColors.cardSurface,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.cardOutline),
      ),
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
      child: Row(
        children: [
          Container(
            width: 38,
            height: 38,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: indicatorColor.withValues(alpha: 0.14),
            ),
            child: Icon(
              voiceStatus.isActive ? Icons.mic_rounded : Icons.mic_off_rounded,
              color: indicatorColor,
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
                    Container(
                      width: 7,
                      height: 7,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        color: indicatorColor,
                      ),
                    ),
                    const SizedBox(width: 6),
                    Expanded(
                      child: Text(
                        'OpenWakeWord · "${voiceStatus.wakeWordLabel}"',
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(
                          fontWeight: FontWeight.w700,
                          fontSize: 13,
                          color: AppColors.textPrimary,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 2),
                Text(
                  voiceStatus.message,
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: const TextStyle(
                    fontSize: 11,
                    color: AppColors.textSecondary,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 6),
          FilledButton.tonal(
            onPressed: voiceStatus.isBusy ? null : onRecordNow,
            style: FilledButton.styleFrom(
              backgroundColor: AppColors.indigoAccent.withValues(alpha: 0.12),
              foregroundColor: AppColors.indigoAccent,
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
              minimumSize: const Size(0, 34),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(10),
              ),
            ),
            child: const Text(
              'Dictar',
              style: TextStyle(fontSize: 12, fontWeight: FontWeight.w700),
            ),
          ),
          const SizedBox(width: 4),
          Switch(
            value: voiceStatus.isActive,
            onChanged: onToggle,
            activeColor: Colors.white,
            activeTrackColor: AppColors.emeraldIncome,
          ),
        ],
      ),
    );
  }
}

class _QuickActionPill extends StatelessWidget {
  const _QuickActionPill({
    required this.label,
    required this.icon,
    required this.accentColor,
    required this.bgColor,
    required this.borderColor,
    required this.onTap,
  });

  final String label;
  final IconData icon;
  final Color accentColor;
  final Color bgColor;
  final Color borderColor;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: bgColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(15),
        side: BorderSide(color: borderColor),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 8),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(icon, color: accentColor, size: 17),
              const SizedBox(width: 5),
              Text(
                label,
                style: TextStyle(
                  color: accentColor,
                  fontWeight: FontWeight.w700,
                  fontSize: 13,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _InteractiveCalendarCard extends StatelessWidget {
  const _InteractiveCalendarCard({
    required this.selectedMonth,
    required this.selectedDate,
    required this.activeMarkers,
    required this.onSelectDate,
    required this.onPreviousMonth,
    required this.onNextMonth,
  });

  final DateTime selectedMonth;
  final DateTime selectedDate;
  final Map<String, DayActivityMarker> activeMarkers;
  final ValueChanged<DateTime> onSelectDate;
  final VoidCallback onPreviousMonth;
  final VoidCallback onNextMonth;

  @override
  Widget build(BuildContext context) {
    final monthHeader = capitalize(
      DateFormat('MMMM yyyy', 'es_ES').format(selectedMonth),
    );
    final isoFormatter = DateFormat('yyyy-MM-dd');
    final now = DateTime.now();

    final firstDay = DateTime(selectedMonth.year, selectedMonth.month, 1);
    final daysInMonth =
        DateTime(selectedMonth.year, selectedMonth.month + 1, 0).day;
    final firstDayOffset = firstDay.weekday - 1; // Lunes=0 .. Domingo=6
    final totalCells = firstDayOffset + daysInMonth;
    final rows = (totalCells + 6) ~/ 7;

    const weekDays = ['L', 'M', 'X', 'J', 'V', 'S', 'D'];

    return Container(
      decoration: BoxDecoration(
        color: AppColors.cardSurface,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: AppColors.cardOutline),
      ),
      padding: const EdgeInsets.all(14),
      child: Column(
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              IconButton(
                onPressed: onPreviousMonth,
                icon: const Icon(Icons.chevron_left_rounded),
              ),
              Text(
                monthHeader,
                style: const TextStyle(
                  fontWeight: FontWeight.w700,
                  fontSize: 15,
                  color: AppColors.textPrimary,
                ),
              ),
              IconButton(
                onPressed: onNextMonth,
                icon: const Icon(Icons.chevron_right_rounded),
              ),
            ],
          ),
          const SizedBox(height: 4),
          Row(
            children: weekDays
                .map(
                  (d) => Expanded(
                    child: Text(
                      d,
                      textAlign: TextAlign.center,
                      style: const TextStyle(
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                        color: AppColors.textSecondary,
                      ),
                    ),
                  ),
                )
                .toList(),
          ),
          const SizedBox(height: 6),
          for (int row = 0; row < rows; row++)
            Row(
              children: [
                for (int col = 0; col < 7; col++)
                  Expanded(
                    child: Builder(
                      builder: (_) {
                        final dayNum = row * 7 + col - firstDayOffset + 1;
                        if (dayNum < 1 || dayNum > daysInMonth) {
                          return const AspectRatio(aspectRatio: 1);
                        }
                        final date = DateTime(
                          selectedMonth.year,
                          selectedMonth.month,
                          dayNum,
                        );
                        final iso = isoFormatter.format(date);
                        final marker = activeMarkers[iso];
                        final isSelected = date.year == selectedDate.year &&
                            date.month == selectedDate.month &&
                            date.day == selectedDate.day;
                        final isToday = date.year == now.year &&
                            date.month == now.month &&
                            date.day == now.day;

                        return AspectRatio(
                          aspectRatio: 1,
                          child: Padding(
                            padding: const EdgeInsets.all(2),
                            child: Material(
                              color: isSelected
                                  ? AppColors.navyDeep
                                  : isToday
                                      ? AppColors.emeraldSoft
                                      : Colors.transparent,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(11),
                                side: isToday && !isSelected
                                    ? BorderSide(
                                        color: AppColors.emeraldIncome
                                            .withValues(alpha: 0.6),
                                      )
                                    : BorderSide.none,
                              ),
                              clipBehavior: Clip.antiAlias,
                              child: InkWell(
                                onTap: () => onSelectDate(date),
                                child: Column(
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  children: [
                                    Text(
                                      '$dayNum',
                                      style: TextStyle(
                                        fontSize: 13,
                                        fontWeight: (isSelected ||
                                                isToday ||
                                                marker != null)
                                            ? FontWeight.w700
                                            : FontWeight.w400,
                                        color: isSelected
                                            ? Colors.white
                                            : isToday
                                                ? AppColors.emeraldIncome
                                                : AppColors.textPrimary,
                                      ),
                                    ),
                                    const SizedBox(height: 3),
                                    SizedBox(
                                      height: 6,
                                      child: Row(
                                        mainAxisAlignment:
                                            MainAxisAlignment.center,
                                        children: [
                                          if (marker?.hasIncome == true)
                                            _Dot(
                                              color: isSelected
                                                  ? const Color(0xFF6EE7B7)
                                                  : AppColors.emeraldIncome,
                                            ),
                                          if (marker?.hasExpense == true)
                                            _Dot(
                                              color: isSelected
                                                  ? const Color(0xFFFDA4AF)
                                                  : AppColors.coralExpense,
                                            ),
                                          if (marker?.hasSaving == true)
                                            _Dot(
                                              color: isSelected
                                                  ? const Color(0xFFFCD34D)
                                                  : AppColors.goldSaving,
                                            ),
                                        ],
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                        );
                      },
                    ),
                  ),
              ],
            ),
          const SizedBox(height: 8),
          const Divider(height: 1, color: AppColors.cardOutline),
          const SizedBox(height: 8),
          const Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              _LegendDot(color: AppColors.emeraldIncome, label: 'Ingreso'),
              SizedBox(width: 14),
              _LegendDot(color: AppColors.coralExpense, label: 'Gasto'),
              SizedBox(width: 14),
              _LegendDot(color: AppColors.goldSaving, label: 'Ahorro'),
            ],
          ),
        ],
      ),
    );
  }
}

class _Dot extends StatelessWidget {
  const _Dot({required this.color});

  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 4.5,
      height: 4.5,
      margin: const EdgeInsets.symmetric(horizontal: 1),
      decoration: BoxDecoration(shape: BoxShape.circle, color: color),
    );
  }
}

class _LegendDot extends StatelessWidget {
  const _LegendDot({required this.color, required this.label});

  final Color color;
  final String label;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Container(
          width: 7,
          height: 7,
          decoration: BoxDecoration(shape: BoxShape.circle, color: color),
        ),
        const SizedBox(width: 5),
        Text(
          label,
          style: const TextStyle(fontSize: 11, color: AppColors.textSecondary),
        ),
      ],
    );
  }
}

class _EmptyDayCard extends StatelessWidget {
  const _EmptyDayCard();

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 22),
      decoration: BoxDecoration(
        color: AppColors.cardSurface,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.cardOutline),
      ),
      child: const Column(
        children: [
          Text(
            'Sin movimientos en esta fecha',
            style: TextStyle(
              fontWeight: FontWeight.w700,
              fontSize: 14,
              color: AppColors.textPrimary,
            ),
          ),
          SizedBox(height: 6),
          Text(
            'Toca Gasto, Ingreso o + Ahorro, o activa OpenWakeWord para registrar por voz.',
            textAlign: TextAlign.center,
            style: TextStyle(fontSize: 12, color: AppColors.textSecondary),
          ),
        ],
      ),
    );
  }
}
