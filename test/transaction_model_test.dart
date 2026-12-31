import 'package:flutter_test/flutter_test.dart';
import 'package:saldovoz/domain/models/transaction_item.dart';

void main() {
  test('TransactionItem distinguishes savings modes and spendable types', () {
    const prior = TransactionItem(
      id: 1,
      type: TransactionTypes.priorSaving,
      amount: 500,
      category: 'Ahorro previo',
      description: 'Guardado antes',
      date: '2026-12-30',
    );
    const fromBalance = TransactionItem(
      id: 2,
      type: TransactionTypes.savingFromBalance,
      amount: 150,
      category: 'Ahorro de sueldo',
      description: 'Pasado del sueldo',
      date: '2026-12-30',
    );

    expect(prior.isPriorSaving, isTrue);
    expect(prior.isSavingFromBalance, isFalse);
    expect(prior.isAnySaving, isTrue);

    expect(fromBalance.isSavingFromBalance, isTrue);
    expect(fromBalance.isAnySaving, isTrue);
  });

  test('DashboardSnapshot sums totalSavingsFund separately from spendableBalance', () {
    const snapshot = DashboardSnapshot(
      allTimeIncome: 1000,
      allTimeExpense: 200,
      spendableBalance: 650,
      priorSavingsTotal: 500,
      transferredSavingsTotal: 150,
      monthlyIncome: 1000,
      monthlyExpense: 200,
      monthlyAvailableBalance: 650,
      monthlySavings: 650,
      activeDayMarkers: {},
      selectedDayTransactions: [],
      monthlyTransactions: [],
      monthlyCategorySummaries: [],
      allSavingsList: [],
    );

    expect(snapshot.spendableBalance, 650);
    expect(snapshot.totalSavingsFund, 650);
  });
}
