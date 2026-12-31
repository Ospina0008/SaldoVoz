class TransactionTypes {
  const TransactionTypes._();

  static const String expense = 'GASTO';
  static const String income = 'INGRESO';
  static const String priorSaving = 'AHORRO';
  static const String savingFromBalance = 'AHORRO_DESDE_SALDO';
}

class TransactionItem {
  const TransactionItem({
    this.id,
    required this.type,
    required this.amount,
    required this.category,
    required this.description,
    required this.date,
  });

  final int? id;
  final String type;
  final double amount;
  final String category;
  final String description;
  final String date; // ISO YYYY-MM-DD

  bool get isIncome => type.toUpperCase() == TransactionTypes.income;
  bool get isExpense => type.toUpperCase() == TransactionTypes.expense;
  bool get isPriorSaving => type.toUpperCase() == TransactionTypes.priorSaving;
  bool get isSavingFromBalance =>
      type.toUpperCase() == TransactionTypes.savingFromBalance;
  bool get isAnySaving => isPriorSaving || isSavingFromBalance;

  TransactionItem copyWith({
    int? id,
    String? type,
    double? amount,
    String? category,
    String? description,
    String? date,
  }) {
    return TransactionItem(
      id: id ?? this.id,
      type: type ?? this.type,
      amount: amount ?? this.amount,
      category: category ?? this.category,
      description: description ?? this.description,
      date: date ?? this.date,
    );
  }

  Map<String, Object?> toMap() {
    final map = <String, Object?>{
      'type': type,
      'amount': amount,
      'category': category,
      'description': description,
      'date': date,
    };
    if (id != null) {
      map['id'] = id;
    }
    return map;
  }

  factory TransactionItem.fromMap(Map<String, Object?> map) {
    return TransactionItem(
      id: (map['id'] as num?)?.toInt(),
      type: (map['type'] as String?) ?? TransactionTypes.expense,
      amount: (map['amount'] as num?)?.toDouble() ?? 0.0,
      category: (map['category'] as String?) ?? 'General',
      description: (map['description'] as String?) ?? '',
      date: (map['date'] as String?) ?? '',
    );
  }
}

class DayActivityMarker {
  const DayActivityMarker({
    required this.date,
    required this.hasIncome,
    required this.hasExpense,
    required this.hasSaving,
  });

  final String date;
  final bool hasIncome;
  final bool hasExpense;
  final bool hasSaving;

  factory DayActivityMarker.fromMap(Map<String, Object?> map) {
    return DayActivityMarker(
      date: (map['date'] as String?) ?? '',
      hasIncome: ((map['hasIncome'] as num?)?.toInt() ?? 0) == 1,
      hasExpense: ((map['hasExpense'] as num?)?.toInt() ?? 0) == 1,
      hasSaving: ((map['hasSaving'] as num?)?.toInt() ?? 0) == 1,
    );
  }
}

class CategorySummary {
  const CategorySummary({
    required this.type,
    required this.category,
    required this.totalAmount,
    required this.count,
  });

  final String type;
  final String category;
  final double totalAmount;
  final int count;

  factory CategorySummary.fromMap(Map<String, Object?> map) {
    return CategorySummary(
      type: (map['type'] as String?) ?? TransactionTypes.expense,
      category: (map['category'] as String?) ?? 'General',
      totalAmount: (map['totalAmount'] as num?)?.toDouble() ?? 0.0,
      count: (map['count'] as num?)?.toInt() ?? 0,
    );
  }
}

class DashboardSnapshot {
  const DashboardSnapshot({
    required this.allTimeIncome,
    required this.allTimeExpense,
    required this.spendableBalance,
    required this.priorSavingsTotal,
    required this.transferredSavingsTotal,
    required this.monthlyIncome,
    required this.monthlyExpense,
    required this.monthlyAvailableBalance,
    required this.monthlySavings,
    required this.activeDayMarkers,
    required this.selectedDayTransactions,
    required this.monthlyTransactions,
    required this.monthlyCategorySummaries,
    required this.allSavingsList,
  });

  final double allTimeIncome;
  final double allTimeExpense;
  final double spendableBalance;
  final double priorSavingsTotal;
  final double transferredSavingsTotal;
  final double monthlyIncome;
  final double monthlyExpense;
  final double monthlyAvailableBalance;
  final double monthlySavings;
  final Map<String, DayActivityMarker> activeDayMarkers;
  final List<TransactionItem> selectedDayTransactions;
  final List<TransactionItem> monthlyTransactions;
  final List<CategorySummary> monthlyCategorySummaries;
  final List<TransactionItem> allSavingsList;

  double get totalSavingsFund => priorSavingsTotal + transferredSavingsTotal;

  static const empty = DashboardSnapshot(
    allTimeIncome: 0.0,
    allTimeExpense: 0.0,
    spendableBalance: 0.0,
    priorSavingsTotal: 0.0,
    transferredSavingsTotal: 0.0,
    monthlyIncome: 0.0,
    monthlyExpense: 0.0,
    monthlyAvailableBalance: 0.0,
    monthlySavings: 0.0,
    activeDayMarkers: {},
    selectedDayTransactions: [],
    monthlyTransactions: [],
    monthlyCategorySummaries: [],
    allSavingsList: [],
  );
}
