# SaldoVoz — App Financiera Personal por Voz (Android + Gemini 2.5 Flash + Room)

Aplicación financiera personal nativa para Android en **Kotlin + Jetpack Compose**, diseñada con arquitectura **MVVM**, **Room Database**, grabación optimizada a **16 kHz Mono PCM-16**, corte automático por silencio (**VAD RMS 1.2s / máx 7s**), compresión **AAC (`.m4a` a 32 kbps)** al vuelo y extracción estructurada en una sola llamada con **Gemini 2.5 Flash**.

No requiere cuentas ni claves de terceros adicionales: **solo necesita tu `GEMINI_API_KEY`**.

---

## Cómo compilar y descargar el `.apk` desde GitHub Actions

1. En tu repositorio de GitHub ve a **Settings → Secrets and variables → Actions → New repository secret**.
2. Agrega el secreto:
   - **Name:** `GEMINI_API_KEY`
   - **Secret:** Tu clave de [Google AI Studio](https://aistudio.google.com/app/api-keys)
3. Ve a la pestaña **Actions → Build Android APK** (se ejecuta automáticamente al hacer `push`, o puedes darle clic a **Run workflow**).
4. Cuando termine con el check verde (`✓`), entra a la ejecución, baja a **Artifacts** y descarga **`SaldoVoz-debug-apk`**.
5. Descomprime el archivo en tu celular Android y toca `app-debug.apk` para instalar.
