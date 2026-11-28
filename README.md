# VozFinanzas AI — MVP Android Nativo (Wake Word + Gemini 2.5 Flash + Room)

Aplicación financiera personal para Android activada por voz en segundo plano, diseñada con arquitectura **MVVM**, **Jetpack Compose**, **Picovoice Porcupine** (100% offline en C++), codificación de audio **AAC (`.m4a` a 32 kbps)** con corte rápido por silencio (**VAD RMS**) y extracción estructurada en una sola llamada con **Gemini 2.5 Flash**.

---

## 1. Configuración Rápida (Claves y Archivo `.ppn`)

### A. ¿Dónde colocar la API Key de Gemini y la AccessKey de Picovoice?

**Opción 1 (Recomendada — fuera de control de versiones):**
Crea o edita el archivo `local.properties` en la raíz del proyecto (puedes guiarte de `local.properties.example`) y agrega:

```properties
sdk.dir=C:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
GEMINI_API_KEY=AIzaSyTuClaveDeGeminiAqui
PICOVOICE_ACCESS_KEY=TuAccessKeyDePicovoiceConsoleAqui
```

El script `app/build.gradle.kts` inyecta automáticamente ambas claves en `BuildConfig.GEMINI_API_KEY` y `BuildConfig.PICOVOICE_ACCESS_KEY`.

**Opción 2 (Directo en código para pruebas rápidas):**
Abre `app/src/main/java/com/voicefinance/app/AppConfig.kt` y reemplaza las constantes de respaldo:

```kotlin
private const val FALLBACK_GEMINI_API_KEY = "REEMPLAZAR_CON_TU_GEMINI_API_KEY"
private const val FALLBACK_PICOVOICE_ACCESS_KEY = "REEMPLAZAR_CON_TU_PICOVOICE_ACCESS_KEY"
```

---

### B. ¿Dónde colocar el archivo `.ppn` de la palabra de activación?

1. Entra a [Picovoice Console](https://console.picovoice.ai/), entrena tu palabra de activación personalizada en español (ej. *"Hola Finanzas"*) y descarga el modelo para plataforma **Android (`.ppn`)**.
2. Renombra el archivo descargado a **`wake_word.ppn`** (o cambia `WAKE_WORD_ASSET_FILENAME` en `AppConfig.kt`).
3. Colócalo exactamente en la carpeta de assets del módulo `app`:

```text
app/src/main/assets/wake_word.ppn
```

> **Modo de prueba inmediato:** Si aún no colocas el archivo `wake_word.ppn` en `app/src/main/assets/`, `VoiceWakeWordService` hace *fallback* automático a la palabra integrada **`PORCUPINE`** para que puedas compilar y probar la app de inmediato.

---

## 2. Estructura Modular del Proyecto

```text
VoiceFinanceApp/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── assets/
        │   └── wake_word.ppn                  <-- Coloca aquí tu modelo Picovoice
        └── java/com/voicefinance/app/
            ├── AppConfig.kt                   <-- Parámetros de claves, audio 16kHz y VAD
            ├── VoiceFinanceApplication.kt     <-- Contenedor ligero de dependencias
            ├── MainActivity.kt                <-- Permisos RECORD_AUDIO / POST_NOTIFICATIONS
            ├── data/
            │   ├── local/
            │   │   ├── TransactionEntity.kt   <-- Entidad Room indexada por fecha ISO
            │   │   ├── TransactionDao.kt      <-- Flows reactivos mensuales y por día
            │   │   └── AppDatabase.kt         <-- Singleton SQLite Room
            │   └── remote/
            │       ├── GeminiDtos.kt          <-- Modelos JSON y OpenAPI Schema
            │       ├── GeminiApiService.kt    <-- Endpoint gemini-2.5-flash:generateContent
            │       └── GeminiFinanceExtractor.kt <-- Structured Outputs + Fecha actual
            ├── service/
            │   ├── OptimizedAacVoiceRecorder.kt  <-- AudioRecord 16kHz + VAD RMS + AAC 32kbps
            │   └── VoiceWakeWordService.kt       <-- Foreground Service + Porcupine C++
            └── ui/
                ├── FinanceViewModel.kt        <-- Estado MVVM con SharingStarted.WhileSubscribed
                ├── screens/
                │   └── FinanceDashboardScreen.kt <-- Resumen, Switch y Calendario Interactivo
                └── theme/
                    └── Theme.kt               <-- Paleta Material 3 financiera
```

---

## 3. Optimizaciones de Batería, RAM y Datos Implementadas

1. **Captura estricta a 16 kHz, Mono, PCM 16-bit (`AudioRecord`):** Reduce a menos de la mitad el consumo de CPU y memoria frente a 44.1 kHz estéreo, coincidiendo exactamente con la frecuencia nativa de Porcupine (`16000 Hz`).
2. **VAD por amplitud RMS en tiempo real (`OptimizedAacVoiceRecorder.kt`):** Calcula la energía RMS de cada ventana de 512 muestras sin asignaciones en el *heap*. Corta y libera el micrófono inmediatamente tras **1.2 segundos de silencio continuo** después de hablar (o a los **7 segundos** máximo, o a los **3.5 segundos** si el usuario no habló tras la wake word).
3. **Compresión Hardware AAC (`.m4a`) a 32 kbps al vuelo:** Codifica los buffers PCM directamente mediante `MediaCodec` (`MIMETYPE_AUDIO_AAC`) y `MediaMuxer` (`MUXER_OUTPUT_MPEG_4`) sin crear archivos `.wav` intermedios. Un comando típico de 3 a 5 segundos ocupa solo **~12 a 20 KB**.
4. **Cero tareas periódicas en segundo plano:** No utiliza `WorkManager`, alarmas ni *polling*. El servicio permanece pasivo procesando frames de Porcupine, y Room solo mantiene activas las consultas `Flow` cuando la interfaz está visible (`SharingStarted.WhileSubscribed(5_000)`).
