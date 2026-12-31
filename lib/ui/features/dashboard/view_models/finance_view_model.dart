import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:intl/intl.dart';

import '../../../../data/repositories/finance_repository.dart';
import '../../../../data/services/wake_word_channel_service.dart';
import '../../../../domain/models/transaction_item.dart';
import '../../../../domain/models/voice_service_status.dart';
import '../../../core/app_theme.dart';

class FinanceViewModel extends ChangeNotifier {
  FinanceViewModel({
    required FinanceRepository repository,
    required WakeWordChannelService wakeWordService,
  })  : _repository = repository,
        _wakeWordService = wakeWordService;

  final FinanceRepository _repository;
  final WakeWordChannelService _wakeWordService;

  final DateFormat _monthFormat = DateFormat('yyyy-MM');
  final DateFormat _isoDateFormat = DateFormat('yyyy-MM-dd');

  DateTime _selectedMonth = DateTime(DateTime.now().year, DateTime.now().month);
  DateTime _selectedDate = DateTime.now();
  DashboardSnapshot _snapshot = DashboardSnapshot.empty;
  VoiceServiceStatus _voiceStatus = const VoiceServiceStatus();
  bool _isLoading = true;
  String? _snackMessage;

  StreamSubscription<Map<String, dynamic>>? _wakeWordSub;

  DateTime get selectedMonth => _selectedMonth;
  DateTime get selectedDate => _selectedDate;
  DashboardSnapshot get snapshot => _snapshot;
  VoiceServiceStatus get voiceStatus => _voiceStatus;
  bool get isLoading => _isLoading;
  String? get snackMessage => _snackMessage;

  void consumeSnackMessage() {
    _snackMessage = null;
  }

  Future<void> initialize() async {
    _listenToWakeWordEvents();
    await _syncInitialVoiceStatus();
    await refresh();
  }

  void _listenToWakeWordEvents() {
    _wakeWordSub?.cancel();
    _wakeWordSub = _wakeWordService.events.listen(
      (event) {
        final type = event['event'] as String?;
        if (type == 'status') {
          _voiceStatus = VoiceServiceStatus(
            state: VoiceServiceStatus.parseState(event['state'] as String?),
            message: (event['message'] as String?) ?? _voiceStatus.message,
            wakeWordLabel: (event['wakeWordLabel'] as String?) ??
                _voiceStatus.wakeWordLabel,
          );
          notifyListeners();
        } else if (type == 'audioRecorded') {
          final path = event['filePath'] as String?;
          if (path != null && path.isNotEmpty) {
            _handleCapturedVoiceFile(path);
          }
        }
      },
      onError: (_) {
        // Ignora errores transitorios del canal si la plataforma no es Android
      },
    );
  }

  Future<void> _syncInitialVoiceStatus() async {
    try {
      final statusMap = await _wakeWordService.getCurrentStatus();
      if (statusMap.isNotEmpty) {
        _voiceStatus = VoiceServiceStatus(
          state: VoiceServiceStatus.parseState(statusMap['state'] as String?),
          message:
              (statusMap['message'] as String?) ?? 'OpenWakeWord apagado',
          wakeWordLabel:
              (statusMap['wakeWordLabel'] as String?) ?? 'Hey Jarvis',
        );
      }
    } catch (_) {
      // Plataforma sin servicio nativo
    }
  }

  Future<void> _handleCapturedVoiceFile(String filePath) async {
    _voiceStatus = _voiceStatus.copyWith(
      state: VoiceServiceState.processingGemini,
      message: 'Analizando audio con Gemini AI...',
    );
    notifyListeners();

    try {
      final saved = await _repository.processRecordedVoiceFile(filePath);
      await refresh();

      final sign = saved.isExpense ? '-' : '+';
      final title = '${saved.type} guardado ($sign${formatCurrency(saved.amount)})';
      final body = '${saved.category}: ${saved.description} (${saved.date})';

      _snackMessage = '$title · ${saved.category}';
      await _wakeWordService.showResultNotification(
        title: title,
        message: body,
      );
    } catch (e) {
      final msg = e.toString().replaceFirst('Bad state: ', '').replaceFirst('Invalid argument(s): ', '');
      _snackMessage = 'Voz: $msg';
      try {
        await _wakeWordService.showResultNotification(
          title: 'No se pudo registrar el movimiento',
          message: msg,
        );
      } catch (_) {}
    } finally {
      await _syncInitialVoiceStatus();
      notifyListeners();
    }
  }

  Future<void> refresh() async {
    final yearMonth = _monthFormat.format(_selectedMonth);
    final exactDate = _isoDateFormat.format(_selectedDate);
    _snapshot = await _repository.getDashboardSnapshot(
      yearMonth: yearMonth,
      exactDate: exactDate,
    );
    _isLoading = false;
    notifyListeners();
  }

  Future<void> selectDate(DateTime date) async {
    _selectedDate = DateTime(date.year, date.month, date.day);
    final targetMonth = DateTime(date.year, date.month);
    if (targetMonth.year != _selectedMonth.year ||
        targetMonth.month != _selectedMonth.month) {
      _selectedMonth = targetMonth;
    }
    await refresh();
  }

  Future<void> previousMonth() async {
    _selectedMonth = DateTime(_selectedMonth.year, _selectedMonth.month - 1);
    _selectedDate = DateTime(_selectedMonth.year, _selectedMonth.month, 1);
    await refresh();
  }

  Future<void> nextMonth() async {
    _selectedMonth = DateTime(_selectedMonth.year, _selectedMonth.month + 1);
    final now = DateTime.now();
    if (_selectedMonth.year == now.year && _selectedMonth.month == now.month) {
      _selectedDate = DateTime(now.year, now.month, now.day);
    } else {
      _selectedDate = DateTime(_selectedMonth.year, _selectedMonth.month, 1);
    }
    await refresh();
  }

  Future<void> addTransaction({
    required String type,
    required double amount,
    required String category,
    required String description,
    required DateTime date,
  }) async {
    if (amount <= 0) return;
    final cleanCategory = category.trim().isEmpty
        ? _defaultCategoryFor(type)
        : category.trim();
    final cleanDescription = description.trim().isEmpty
        ? _defaultDescriptionFor(type)
        : description.trim();

    await _repository.addTransaction(
      TransactionItem(
        type: type,
        amount: amount,
        category: cleanCategory,
        description: cleanDescription,
        date: _isoDateFormat.format(date),
      ),
    );
    await refresh();
  }

  Future<void> updateTransaction({
    required TransactionItem existing,
    required String type,
    required double amount,
    required String category,
    required String description,
    required DateTime date,
  }) async {
    if (amount <= 0 || existing.id == null) return;
    final cleanCategory = category.trim().isEmpty
        ? _defaultCategoryFor(type)
        : category.trim();
    final cleanDescription = description.trim().isEmpty
        ? _defaultDescriptionFor(type)
        : description.trim();

    await _repository.updateTransaction(
      existing.copyWith(
        type: type,
        amount: amount,
        category: cleanCategory,
        description: cleanDescription,
        date: _isoDateFormat.format(date),
      ),
    );
    await refresh();
  }

  Future<void> deleteTransaction(TransactionItem item) async {
    if (item.id == null) return;
    await _repository.deleteTransaction(item.id!);
    await refresh();
  }

  Future<void> toggleWakeWord(bool enable) async {
    try {
      if (enable) {
        final started = await _wakeWordService.startWakeWordService();
        if (!started) {
          _snackMessage =
              'Se necesita permiso de micrófono para activar OpenWakeWord.';
          notifyListeners();
        }
      } else {
        await _wakeWordService.stopWakeWordService();
      }
    } catch (e) {
      _snackMessage = 'Error al cambiar OpenWakeWord: $e';
      notifyListeners();
    }
  }

  Future<void> recordVoiceNow() async {
    try {
      final started = await _wakeWordService.recordCommandNow();
      if (!started) {
        _snackMessage = 'Concede permiso de micrófono para dictar por voz.';
        notifyListeners();
      }
    } catch (e) {
      _snackMessage = 'No se pudo iniciar la grabación: $e';
      notifyListeners();
    }
  }

  String _defaultCategoryFor(String type) {
    switch (type) {
      case TransactionTypes.priorSaving:
        return 'Ahorro previo';
      case TransactionTypes.savingFromBalance:
        return 'Ahorro de sueldo';
      case TransactionTypes.income:
        return 'Salario';
      default:
        return 'General';
    }
  }

  String _defaultDescriptionFor(String type) {
    switch (type) {
      case TransactionTypes.priorSaving:
        return 'Dinero ahorrado previamente';
      case TransactionTypes.savingFromBalance:
        return 'Pasado desde saldo para usar';
      case TransactionTypes.income:
        return 'Ingreso registrado';
      default:
        return 'Gasto registrado';
    }
  }

  @override
  void dispose() {
    _wakeWordSub?.cancel();
    super.dispose();
  }
}
