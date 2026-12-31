import 'package:path/path.dart' as p;
import 'package:sqflite/sqflite.dart';

import '../../domain/models/transaction_item.dart';

/// Servicio SQLite local compatible 100% con el archivo `voice_finance_db`
/// y la tabla `transactions` usada previamente en Android nativo (Room),
/// garantizando conservación de datos al actualizar.
class LocalDatabaseService {
  static const String _dbName = 'voice_finance_db';
  static const String _tableName = 'transactions';

  Database? _db;

  Future<Database> _getDb() async {
    if (_db != null) return _db!;
    final databasesPath = await getDatabasesPath();
    final fullPath = p.join(databasesPath, _dbName);

    _db = await openDatabase(
      fullPath,
      version: 1,
      onCreate: (db, version) async {
        await db.execute('''
          CREATE TABLE IF NOT EXISTS $_tableName (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            type TEXT NOT NULL,
            amount REAL NOT NULL,
            category TEXT NOT NULL,
            description TEXT NOT NULL,
            date TEXT NOT NULL
          )
        ''');
        await db.execute('''
          CREATE INDEX IF NOT EXISTS index_transactions_date
          ON $_tableName (date)
        ''');
      },
      onOpen: (db) async {
        // Asegura que la tabla exista incluso si el archivo estaba vacío
        await db.execute('''
          CREATE TABLE IF NOT EXISTS $_tableName (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            type TEXT NOT NULL,
            amount REAL NOT NULL,
            category TEXT NOT NULL,
            description TEXT NOT NULL,
            date TEXT NOT NULL
          )
        ''');
      },
    );
    return _db!;
  }

  Future<int> insertTransaction(TransactionItem item) async {
    final db = await _getDb();
    return db.insert(
      _tableName,
      item.toMap()..remove('id'),
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
  }

  Future<int> updateTransaction(TransactionItem item) async {
    if (item.id == null) return 0;
    final db = await _getDb();
    return db.update(
      _tableName,
      item.toMap(),
      where: 'id = ?',
      whereArgs: [item.id],
    );
  }

  Future<int> deleteTransaction(int id) async {
    final db = await _getDb();
    return db.delete(
      _tableName,
      where: 'id = ?',
      whereArgs: [id],
    );
  }

  Future<double> _queryScalarDouble(String sql, [List<Object?>? args]) async {
    final db = await _getDb();
    final rows = await db.rawQuery(sql, args);
    if (rows.isEmpty) return 0.0;
    final value = rows.first.values.first;
    return (value as num?)?.toDouble() ?? 0.0;
  }

  Future<DashboardSnapshot> loadDashboardSnapshot({
    required String yearMonth,
    required String exactDate,
  }) async {
    final db = await _getDb();
    final monthPattern = '$yearMonth%';

    final results = await Future.wait<Object?>([
      _queryScalarDouble(
        "SELECT COALESCE(SUM(amount), 0.0) FROM $_tableName WHERE type = 'INGRESO'",
      ),
      _queryScalarDouble(
        "SELECT COALESCE(SUM(amount), 0.0) FROM $_tableName WHERE type = 'GASTO'",
      ),
      _queryScalarDouble(
        '''
        SELECT COALESCE(
          SUM(CASE
            WHEN type = 'INGRESO' THEN amount
            WHEN type = 'GASTO' THEN -amount
            WHEN type = 'AHORRO_DESDE_SALDO' THEN -amount
            ELSE 0.0
          END),
          0.0
        ) FROM $_tableName
        ''',
      ),
      _queryScalarDouble(
        "SELECT COALESCE(SUM(amount), 0.0) FROM $_tableName WHERE type = 'AHORRO'",
      ),
      _queryScalarDouble(
        "SELECT COALESCE(SUM(amount), 0.0) FROM $_tableName WHERE type = 'AHORRO_DESDE_SALDO'",
      ),
      _queryScalarDouble(
        "SELECT COALESCE(SUM(amount), 0.0) FROM $_tableName WHERE type = 'INGRESO' AND date LIKE ?",
        [monthPattern],
      ),
      _queryScalarDouble(
        "SELECT COALESCE(SUM(amount), 0.0) FROM $_tableName WHERE type = 'GASTO' AND date LIKE ?",
        [monthPattern],
      ),
      _queryScalarDouble(
        '''
        SELECT COALESCE(
          SUM(CASE
            WHEN type = 'INGRESO' THEN amount
            WHEN type = 'GASTO' THEN -amount
            WHEN type = 'AHORRO_DESDE_SALDO' THEN -amount
            ELSE 0.0
          END),
          0.0
        ) FROM $_tableName WHERE date LIKE ?
        ''',
        [monthPattern],
      ),
      _queryScalarDouble(
        "SELECT COALESCE(SUM(amount), 0.0) FROM $_tableName WHERE type IN ('AHORRO', 'AHORRO_DESDE_SALDO') AND date LIKE ?",
        [monthPattern],
      ),
      db.rawQuery(
        '''
        SELECT
          date,
          MAX(CASE WHEN type = 'INGRESO' THEN 1 ELSE 0 END) AS hasIncome,
          MAX(CASE WHEN type = 'GASTO' THEN 1 ELSE 0 END) AS hasExpense,
          MAX(CASE WHEN type IN ('AHORRO', 'AHORRO_DESDE_SALDO') THEN 1 ELSE 0 END) AS hasSaving
        FROM $_tableName
        WHERE date LIKE ?
        GROUP BY date
        ''',
        [monthPattern],
      ),
      db.query(
        _tableName,
        where: 'date = ?',
        whereArgs: [exactDate],
        orderBy: 'id DESC',
      ),
      db.query(
        _tableName,
        where: 'date LIKE ?',
        whereArgs: [monthPattern],
        orderBy: 'date DESC, id DESC',
      ),
      db.rawQuery(
        '''
        SELECT
          type,
          category,
          COALESCE(SUM(amount), 0.0) AS totalAmount,
          COUNT(*) AS count
        FROM $_tableName
        WHERE date LIKE ?
        GROUP BY type, category
        ORDER BY totalAmount DESC
        ''',
        [monthPattern],
      ),
      db.query(
        _tableName,
        where: "type IN ('AHORRO', 'AHORRO_DESDE_SALDO')",
        orderBy: 'date DESC, id DESC',
      ),
    ]);

    final markersRows = results[9]! as List<Map<String, Object?>>;
    final markersMap = <String, DayActivityMarker>{
      for (final row in markersRows)
        (row['date'] as String? ?? ''): DayActivityMarker.fromMap(row),
    };

    final dayRows = results[10]! as List<Map<String, Object?>>;
    final monthRows = results[11]! as List<Map<String, Object?>>;
    final categoryRows = results[12]! as List<Map<String, Object?>>;
    final savingsRows = results[13]! as List<Map<String, Object?>>;

    return DashboardSnapshot(
      allTimeIncome: results[0]! as double,
      allTimeExpense: results[1]! as double,
      spendableBalance: results[2]! as double,
      priorSavingsTotal: results[3]! as double,
      transferredSavingsTotal: results[4]! as double,
      monthlyIncome: results[5]! as double,
      monthlyExpense: results[6]! as double,
      monthlyAvailableBalance: results[7]! as double,
      monthlySavings: results[8]! as double,
      activeDayMarkers: markersMap,
      selectedDayTransactions:
          dayRows.map(TransactionItem.fromMap).toList(growable: false),
      monthlyTransactions:
          monthRows.map(TransactionItem.fromMap).toList(growable: false),
      monthlyCategorySummaries:
          categoryRows.map(CategorySummary.fromMap).toList(growable: false),
      allSavingsList:
          savingsRows.map(TransactionItem.fromMap).toList(growable: false),
    );
  }
}
