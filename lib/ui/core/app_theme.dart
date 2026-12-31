import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../../domain/models/transaction_item.dart';

class AppColors {
  const AppColors._();

  static const Color navyDeep = Color(0xFF0B1F2A);
  static const Color navyMid = Color(0xFF0E3A40);
  static const Color navyEmerald = Color(0xFF065F46);

  static const Color emeraldIncome = Color(0xFF059669);
  static const Color emeraldSoft = Color(0xFFECFDF5);
  static const Color emeraldBorder = Color(0xFFA7F3D0);

  static const Color coralExpense = Color(0xFFE11D48);
  static const Color coralSoft = Color(0xFFFFF1F2);
  static const Color coralBorder = Color(0xFFFECDD3);

  static const Color goldSaving = Color(0xFFD97706);
  static const Color goldDark = Color(0xFF92400E);
  static const Color goldSoft = Color(0xFFFFFBEB);
  static const Color goldBorder = Color(0xFFFDE68A);

  static const Color tealSaving = Color(0xFF0D9488);
  static const Color tealSoft = Color(0xFFF0FDFA);
  static const Color tealBorder = Color(0xFF99F6E4);

  static const Color indigoAccent = Color(0xFF4F46E5);

  static const Color surfaceCanvas = Color(0xFFF4F6FA);
  static const Color cardSurface = Color(0xFFFFFFFF);
  static const Color cardOutline = Color(0xFFE2E8F0);
  static const Color textPrimary = Color(0xFF0F172A);
  static const Color textSecondary = Color(0xFF64748B);
}

class AppTheme {
  const AppTheme._();

  static ThemeData get lightTheme {
    return ThemeData(
      useMaterial3: true,
      scaffoldBackgroundColor: AppColors.surfaceCanvas,
      colorScheme: const ColorScheme.light(
        primary: AppColors.emeraldIncome,
        onPrimary: Colors.white,
        secondary: AppColors.goldSaving,
        onSecondary: Colors.white,
        tertiary: AppColors.coralExpense,
        surface: AppColors.cardSurface,
        onSurface: AppColors.textPrimary,
        outline: AppColors.cardOutline,
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: AppColors.surfaceCanvas,
        foregroundColor: AppColors.textPrimary,
        elevation: 0,
        scrolledUnderElevation: 0,
      ),
    );
  }
}

final NumberFormat _currencyFormatter = NumberFormat.currency(
  locale: 'en_US',
  symbol: r'$',
  decimalDigits: 2,
);

String formatCurrency(double amount) => _currencyFormatter.format(amount);

String capitalize(String text) {
  if (text.isEmpty) return text;
  return text[0].toUpperCase() + text.substring(1);
}

IconData categoryIconFor(String category, String type) {
  final norm = category.toLowerCase();
  if (type == TransactionTypes.priorSaving ||
      type == TransactionTypes.savingFromBalance ||
      norm.contains('ahorro') ||
      norm.contains('alcanc') ||
      norm.contains('fondo')) {
    return Icons.savings_rounded;
  }
  if (norm.contains('inversi')) return Icons.trending_up_rounded;
  if (norm.contains('aliment') ||
      norm.contains('comida') ||
      norm.contains('almuerzo') ||
      norm.contains('restaur')) {
    return Icons.restaurant_rounded;
  }
  if (norm.contains('transporte') ||
      norm.contains('bus') ||
      norm.contains('uber') ||
      norm.contains('gasolina')) {
    return Icons.directions_bus_rounded;
  }
  if (norm.contains('hogar') ||
      norm.contains('casa') ||
      norm.contains('vivienda') ||
      norm.contains('arriendo')) {
    return Icons.home_rounded;
  }
  if (norm.contains('servicio') ||
      norm.contains('luz') ||
      norm.contains('agua') ||
      norm.contains('internet')) {
    return Icons.bolt_rounded;
  }
  if (norm.contains('salud') ||
      norm.contains('farmacia') ||
      norm.contains('médic')) {
    return Icons.local_hospital_rounded;
  }
  if (norm.contains('ocio') ||
      norm.contains('entreten') ||
      norm.contains('cine')) {
    return Icons.movie_rounded;
  }
  if (norm.contains('compra') ||
      norm.contains('ropa') ||
      norm.contains('super')) {
    return Icons.shopping_bag_rounded;
  }
  if (norm.contains('educaci') ||
      norm.contains('curso') ||
      norm.contains('univers')) {
    return Icons.school_rounded;
  }
  if (norm.contains('salario') ||
      norm.contains('sueldo') ||
      norm.contains('quincena') ||
      norm.contains('nómina')) {
    return Icons.payments_rounded;
  }
  if (norm.contains('venta') ||
      norm.contains('negocio') ||
      norm.contains('freelance')) {
    return Icons.storefront_rounded;
  }
  if (norm.contains('regalo')) return Icons.card_giftcard_rounded;
  return Icons.account_balance_wallet_rounded;
}
