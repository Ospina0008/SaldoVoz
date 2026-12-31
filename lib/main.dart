import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'data/repositories/finance_repository.dart';
import 'data/services/gemini_extractor_service.dart';
import 'data/services/local_database_service.dart';
import 'data/services/wake_word_channel_service.dart';
import 'ui/core/app_theme.dart';
import 'ui/features/dashboard/view_models/finance_view_model.dart';
import 'ui/features/dashboard/views/dashboard_screen.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await initializeDateFormatting('es_ES');

  final localDb = LocalDatabaseService();
  final geminiExtractor = GeminiExtractorService();
  final repository = FinanceRepository(
    localDb: localDb,
    geminiExtractor: geminiExtractor,
  );
  final wakeWordService = WakeWordChannelService();

  final viewModel = FinanceViewModel(
    repository: repository,
    wakeWordService: wakeWordService,
  );
  await viewModel.initialize();

  runApp(SaldoVozApp(viewModel: viewModel));
}

class SaldoVozApp extends StatelessWidget {
  const SaldoVozApp({super.key, required this.viewModel});

  final FinanceViewModel viewModel;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'SaldoVoz',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.lightTheme,
      locale: const Locale('es', 'ES'),
      supportedLocales: const [Locale('es', 'ES'), Locale('en', 'US')],
      localizationsDelegates: const [
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      home: DashboardScreen(viewModel: viewModel),
    );
  }
}
