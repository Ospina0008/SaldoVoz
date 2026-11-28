package com.voicefinance.app

/**
 * Configuración centralizada del MVP.
 *
 * Las claves se inyectan de forma segura desde `local.properties` a través de `BuildConfig`.
 * Para pruebas rápidas también puedes reemplazar las constantes de respaldo (`FALLBACK_*`).
 */
object AppConfig {

    private const val FALLBACK_GEMINI_API_KEY = "REEMPLAZAR_CON_TU_GEMINI_API_KEY"
    private const val FALLBACK_PICOVOICE_ACCESS_KEY = "REEMPLAZAR_CON_TU_PICOVOICE_ACCESS_KEY"

    val geminiApiKey: String
        get() = BuildConfig.GEMINI_API_KEY.ifBlank { FALLBACK_GEMINI_API_KEY }

    val picovoiceAccessKey: String
        get() = BuildConfig.PICOVOICE_ACCESS_KEY.ifBlank { FALLBACK_PICOVOICE_ACCESS_KEY }

    /**
     * Nombre del archivo .ppn personalizado dentro de `app/src/main/assets/`.
     * Si el archivo no existe en assets, el servicio hace fallback automático
     * a la palabra clave integrada `PORCUPINE` para facilitar pruebas inmediatas.
     */
    const val WAKE_WORD_ASSET_FILENAME = "wake_word.ppn"
    const val WAKE_WORD_SENSITIVITY = 0.65f

    // Reglas estrictas de optimización de audio y VAD
    const val AUDIO_SAMPLE_RATE = 16_000
    const val AAC_BITRATE_BPS = 32_000
    const val VAD_SILENCE_STOP_MS = 1_200L
    const val MAX_RECORDING_MS = 7_000L
    const val INITIAL_SPEECH_TIMEOUT_MS = 3_500L

    /**
     * Umbral RMS sobre PCM 16-bit [-32768..32767] para distinguir voz humana del ruido piso.
     */
    const val VAD_RMS_SPEECH_THRESHOLD = 450.0
}
