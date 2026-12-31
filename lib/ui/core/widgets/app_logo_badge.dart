import 'package:flutter/material.dart';

import '../app_theme.dart';

/// Logo vectorial propio de SaldoVoz (billetera + moneda dorada + tendencia de crecimiento)
/// idéntico al ícono adaptativo del lanzador Android.
class AppLogoBadge extends StatelessWidget {
  const AppLogoBadge({super.key, this.size = 40});

  final double size;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(size * 0.3),
        gradient: const LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [
            AppColors.navyDeep,
            AppColors.navyEmerald,
            AppColors.emeraldIncome,
          ],
        ),
      ),
      child: CustomPaint(
        painter: _WalletCoinLogoPainter(),
      ),
    );
  }
}

class _WalletCoinLogoPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final s = size.width / 108.0;

    // Solapa superior de la billetera
    final flapPaint = Paint()..color = const Color(0xFFA7F3D0);
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTRB(30 * s, 40 * s, 76 * s, 53 * s),
        Radius.circular(5 * s),
      ),
      flapPaint,
    );

    // Moneda dorada
    final coinOuter = Paint()..color = const Color(0xFFF59E0B);
    final coinInner = Paint()..color = const Color(0xFFFCD34D);
    canvas.drawCircle(Offset(54 * s, 37 * s), 13 * s, coinOuter);
    canvas.drawCircle(Offset(54 * s, 37 * s), 10.2 * s, coinInner);

    // Símbolo $ minimalista en la moneda
    final dollarPaint = Paint()
      ..color = const Color(0xFF92400E)
      ..strokeWidth = 2.4 * s
      ..strokeCap = StrokeCap.round
      ..style = PaintingStyle.stroke;
    canvas.drawLine(Offset(54 * s, 30 * s), Offset(54 * s, 44 * s), dollarPaint);

    // Cuerpo principal blanco de la billetera
    final walletPaint = Paint()..color = Colors.white;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTRB(25 * s, 45 * s, 82 * s, 82 * s),
        Radius.circular(8 * s),
      ),
      walletPaint,
    );

    // Gráfica de crecimiento dentro de la billetera
    final chartPaint = Paint()
      ..color = AppColors.emeraldIncome
      ..strokeWidth = 3.6 * s
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round
      ..style = PaintingStyle.stroke;

    final chartPath = Path()
      ..moveTo(33 * s, 71 * s)
      ..lineTo(41 * s, 63 * s)
      ..lineTo(47 * s, 67 * s)
      ..lineTo(57 * s, 56 * s);
    canvas.drawPath(chartPath, chartPaint);

    final arrowPath = Path()
      ..moveTo(51 * s, 56 * s)
      ..lineTo(57 * s, 56 * s)
      ..lineTo(57 * s, 62 * s);
    canvas.drawPath(arrowPath, chartPaint);

    // Broche lateral esmeralda
    final claspPaint = Paint()..color = AppColors.emeraldIncome;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTRB(65 * s, 57 * s, 85 * s, 70 * s),
        Radius.circular(6 * s),
      ),
      claspPaint,
    );
    canvas.drawCircle(Offset(71.5 * s, 63.5 * s), 2.8 * s, walletPaint);
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}
