# SaldoVoz — App de Finanzas Personales y Ahorros (Android Nativo)

Aplicación nativa para Android 100% offline construida con **Kotlin**, **Jetpack Compose**, **MVVM** y **Room Database**. No requiere cuentas, internet ni claves de API.

## Características Principales
- **Inicio y Calendario Interactivo:** Balance disponible del mes, ingresos vs gastos, acceso rápido en 1 toque (*Gasto*, *Ingreso*, *+ Ahorro*) y calendario mensual con indicadores visuales por día.
- **Resumen Mensual:** Flujo visual *Ingresos vs Gastos*, desglose por categorías con íconos y porcentajes, y lista filtrable de todos los movimientos.
- **Ahorros (Previos y por Balance):**
  - **Ahorro Previo / Independiente:** Permite registrar dinero que ya tenías ahorrado **sin descontar ni alterar tus ingresos del mes**.
  - **Ahorro de tus Ingresos:** Mantiene el cálculo automático de lo que ahorras cada mes (*Ingresos − Gastos*) y el acumulado histórico.
  - **Dinero Total Ahorrado:** Suma ambos para mostrar tu ahorro total real.
- **Logo propio:** Ícono adaptativo vectorial de billetera, moneda dorada y gráfica de crecimiento financiero.

## Compilación automática del APK
Cada `push` a `main` compila automáticamente **`SaldoVoz-debug-apk`** en **GitHub Actions → Build Android APK** sin configuración adicional.
