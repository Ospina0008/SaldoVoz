# SaldoVoz — Flutter + OpenWakeWord + Gemini AI

Aplicación financiera personal migrada completamente a **Flutter** con arquitectura **MVVM** (`ChangeNotifier` + `Repository` + `Services`), detección offline de palabra de activación con **OpenWakeWord (ONNX Runtime)** 100% gratis y sin cuentas, base de datos local **SQLite (`sqflite`)** compatible con tus registros previos y compilación automática de APK firmado en GitHub Actions.

---

## Características
- **Saldo para usar separado del ahorro:** Muestra en Inicio tu saldo disponible (*Ingresos totales − Gastos totales − Traspasos al ahorro*) sin mezclar el ahorro previo.
- **Dos modos de ahorro independientes:**
  - **Pasar de saldo (`AHORRO_DESDE_SALDO`):** Descuenta de tu saldo para usar y lo pasa a *Mi Ahorro Guardado* sin contarlo como gasto.
  - **Ahorro previo (`AHORRO`):** Suma a *Mi Ahorro Guardado* sin tocar ni descontar de tu saldo para usar.
- **Edición completa y borrado seguro:** Toca cualquier movimiento o su ícono de lápiz (`✎`) para editar tipo, monto, categoría, descripción o fecha.
- **OpenWakeWord 100% offline y gratis:** Ejecuta localmente los 3 modelos ONNX (`melspectrogram.onnx` → `embedding_model.onnx` → `hey_jarvis_v0.1.onnx` o tu `wake_word.onnx` personalizado) en un `Foreground Service` nativo de Android, graba con VAD RMS a 16 kHz en AAC `.m4a` (32 kbps) y extrae el movimiento con **Gemini 3.8 Flash**.
- **Actualización sin pérdida de datos:** Comparte el mismo `applicationId`, la misma firma fija (`android/app/saldovoz-debug.keystore`) y el mismo archivo SQLite (`voice_finance_db`).

---

## Personalizar tu palabra de activación (Opcional)
Por defecto GitHub Actions descarga automáticamente los modelos oficiales de **OpenWakeWord v0.5.1** con la palabra clave **`Hey Jarvis`**.

Si entrenas tu propia palabra clave en español con OpenWakeWord (Google Colab), solo coloca tu archivo `.onnx` en:
```text
android/app/src/main/assets/models/wake_word.onnx
```
El motor `OpenWakeWordEngine.kt` la detectará y cargará automáticamente en lugar de `hey_jarvis_v0.1.onnx`.
