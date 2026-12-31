import 'dart:io';

import '../../domain/models/transaction_item.dart';
import '../services/gemini_extractor_service.dart';
import '../services/local_database_service.dart';

class FinanceRepository {
  FinanceRepository({
    required LocalDatabaseService localDb,
    required GeminiExtractorService geminiExtractor,
  })  : _localDb = localDb,
        _geminiExtractor = geminiExtractor;

  final LocalDatabaseService _localDb;
  final GeminiExtractorService _geminiExtractor;

  Future<DashboardSnapshot> getDashboardSnapshot({
    required String yearMonth,
    required String exactDate,
  }) {
    return _localDb.loadDashboardSnapshot(
      yearMonth: yearMonth,
      exactDate: exactDate,
    );
  }

  Future<int> addTransaction(TransactionItem item) {
    return _localDb.insertTransaction(item);
  }

  Future<void> updateTransaction(TransactionItem item) async {
    await _localDb.updateTransaction(item);
  }

  Future<void> deleteTransaction(int id) async {
    await _localDb.deleteTransaction(id);
  }

  /// Extrae un movimiento financiero desde el audio AAC (.m4a) grabado tras OpenWakeWord,
  /// lo inserta en SQLite y borra el archivo temporal.
  Future<TransactionItem> processRecordedVoiceFile(String filePath) async {
    final audioFile = File(filePath);
    try {
      final extracted = await _geminiExtractor.extractFromAudioFile(audioFile);
      final insertedId = await _localDb.insertTransaction(extracted);
      return extracted.copyWith(id: insertedId);
    } finally {
      try {
        if (await audioFile.exists()) {
          await audioFile.delete();
        }
      } catch (_) {
        // Ignora fallos de borrado temporal
      }
    }
  }
}
