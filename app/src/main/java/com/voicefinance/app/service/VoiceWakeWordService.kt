package com.voicefinance.app.service

import ai.picovoice.porcupine.Porcupine
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.voicefinance.app.AppConfig
import com.voicefinance.app.MainActivity
import com.voicefinance.app.R
import com.voicefinance.app.VoiceFinanceApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * Foreground Service pasivo y ultra-ligero para detección offline de Wake Word con Picovoice Porcupine.
 *
 * Ciclo de vida optimizado:
 * 1. Espera de forma pasiva los frames PCM de 16 kHz evaluados en C++ por Porcupine.
 * 2. Al detectar la palabra clave:
 *    - Libera inmediatamente el AudioRecord de Porcupine.
 *    - Emite una vibración + pitido corto de confirmación.
 *    - Graba la voz en AAC (.m4a a 32 kbps) con corte rápido por silencio (VAD 1.2s / máx 7s).
 *    - Envía el archivo a Gemini 2.5 Flash, inserta el resultado en Room y elimina el archivo temporal.
 *    - Reinicia automáticamente la escucha de la palabra clave.
 * 3. Al detener el servicio, libera inmediatamente Porcupine y el micrófono para no interferir
 *    con llamadas ni notas de voz de otras aplicaciones.
 */
class VoiceWakeWordService : Service() {

    enum class ServiceState {
        STOPPED,
        LISTENING_WAKE_WORD,
        RECORDING_COMMAND,
        PROCESSING_GEMINI,
        ERROR
    }

    data class ServiceStatus(
        val state: ServiceState = ServiceState.STOPPED,
        val statusMessage: String = "Servicio detenido",
        val activeWakeWordLabel: String = AppConfig.WAKE_WORD_ASSET_FILENAME
    )

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeWordLoopJob: Job? = null

    private val voiceRecorder = OptimizedAacVoiceRecorder()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVICE) {
            stopWakeWordDetectionAndService()
            return START_NOT_STICKY
        }

        startAsMicrophoneForeground()
        startWakeWordLoopIfNeeded()
        return START_STICKY
    }

    override fun onDestroy() {
        releaseAllResources()
        serviceScope.cancel()
        _serviceStatus.value = ServiceStatus(
            state = ServiceState.STOPPED,
            statusMessage = "Escucha en segundo plano desactivada"
        )
        super.onDestroy()
    }

    private fun startAsMicrophoneForeground() {
        val notification = buildPersistentNotification(
            "Iniciando motor de voz offline..."
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID_FOREGROUND,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID_FOREGROUND, notification)
        }
    }

    private fun startWakeWordLoopIfNeeded() {
        if (wakeWordLoopJob?.isActive == true) return

        wakeWordLoopJob = serviceScope.launch {
            while (isActive) {
                var porcupine: Porcupine? = null
                var wakeRecord: AudioRecord? = null
                var wakeWordDetected = false
                var activeLabel = AppConfig.WAKE_WORD_ASSET_FILENAME

                try {
                    val accessKey = AppConfig.picovoiceAccessKey
                    require(accessKey.isNotBlank() && !accessKey.startsWith("REEMPLAZAR")) {
                        "Configura tu PICOVOICE_ACCESS_KEY en local.properties o AppConfig.kt"
                    }

                    val customKeywordFile = resolveCustomWakeWordAsset()
                    val builder = Porcupine.Builder()
                        .setAccessKey(accessKey)
                        .setSensitivity(AppConfig.WAKE_WORD_SENSITIVITY)

                    if (customKeywordFile != null) {
                        builder.setKeywordPath(customKeywordFile.absolutePath)
                        activeLabel = AppConfig.WAKE_WORD_ASSET_FILENAME
                    } else {
                        builder.setBuiltInKeyword(Porcupine.BuiltInKeyword.PORCUPINE)
                        activeLabel = "PORCUPINE (integrada)"
                    }

                    porcupine = builder.build(applicationContext)

                    // Configuración estricta: 16 kHz, Mono, PCM 16-bit
                    val sampleRate = porcupine.sampleRate // 16_000 Hz
                    val frameLength = porcupine.frameLength // 512 samples
                    val minBuffer = AudioRecord.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(frameLength * 2 * 4)

                    wakeRecord = createAudioRecord16kMono(sampleRate, minBuffer)
                    check(wakeRecord.state == AudioRecord.STATE_INITIALIZED) {
                        "Micrófono ocupado por otra aplicación o sin permisos."
                    }

                    wakeRecord.startRecording()
                    updateStatus(
                        state = ServiceState.LISTENING_WAKE_WORD,
                        message = "Escuchando palabra clave ($activeLabel)",
                        wakeWordLabel = activeLabel
                    )

                    val pcmFrame = ShortArray(frameLength)
                    while (isActive && !wakeWordDetected) {
                        val readCount = wakeRecord.read(pcmFrame, 0, frameLength)
                        if (readCount == frameLength) {
                            val keywordIndex = porcupine.process(pcmFrame)
                            if (keywordIndex >= 0) {
                                wakeWordDetected = true
                            }
                        } else if (readCount < 0) {
                            throw IllegalStateException("Error de lectura en AudioRecord ($readCount)")
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Throwable) {
                    val errorMsg = e.message ?: "Error en motor de detección de voz"
                    updateStatus(
                        state = ServiceState.ERROR,
                        message = errorMsg,
                        wakeWordLabel = activeLabel
                    )
                    showTransientFeedbackNotification(
                        title = "Aviso del servicio de voz",
                        message = errorMsg
                    )
                    // Si falta la AccessKey o es inválida, esperamos antes de reintentar para no consumir CPU
                    delay(5_000L)
                } finally {
                    // Liberamos SIEMPRE el micrófono y Porcupine antes de grabar el comando o al pausar
                    runCatching {
                        if (wakeRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                            wakeRecord.stop()
                        }
                    }
                    runCatching { wakeRecord?.release() }
                    runCatching { porcupine?.delete() }
                }

                // Si salimos del loop interno por detección de Wake Word, capturamos y procesamos el comando
                if (wakeWordDetected && isActive) {
                    handleWakeWordTriggered(activeLabel)
                }
            }
        }
    }

    /**
     * Ejecuta el flujo completo tras detectar la palabra clave:
     * Vibración/pitido -> Grabación AAC 32kbps con VAD -> Gemini 2.5 Flash -> Room DB -> Borrado temporal.
     */
    private suspend fun handleWakeWordTriggered(activeLabel: String) {
        val tempAudioFile = File(cacheDir, "voice_cmd_${System.currentTimeMillis()}.m4a")
        try {
            triggerHapticAndBeepFeedback()
            // Breve pausa de 120 ms para que el pitido no se cuele en la grabación
            delay(120L)

            updateStatus(
                state = ServiceState.RECORDING_COMMAND,
                message = "Grabando movimiento... (corte automático al detectar silencio)",
                wakeWordLabel = activeLabel
            )

            val recordingOutcome = voiceRecorder.recordCommandToM4a(tempAudioFile).getOrThrow()

            if (!recordingOutcome.speechDetected) {
                showTransientFeedbackNotification(
                    title = "Sin voz detectada",
                    message = "No se escuchó ningún comando tras la palabra de activación."
                )
                return
            }

            updateStatus(
                state = ServiceState.PROCESSING_GEMINI,
                message = "Analizando audio con Gemini 2.5 Flash...",
                wakeWordLabel = activeLabel
            )

            val app = application as VoiceFinanceApplication
            val extractedEntity = app.geminiExtractor
                .extractTransactionFromAudio(recordingOutcome.audioFile)
                .getOrThrow()

            app.database.transactionDao().insertTransaction(extractedEntity)

            val sign = if (extractedEntity.isIncome) "+" else "-"
            val formattedAmount = String.format(Locale.US, "$%.2f", extractedEntity.amount)
            showTransientFeedbackNotification(
                title = "${extractedEntity.type} registrado ($sign$formattedAmount)",
                message = "${extractedEntity.category}: ${extractedEntity.description} (${extractedEntity.date})"
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Throwable) {
            showTransientFeedbackNotification(
                title = "No se pudo registrar el movimiento",
                message = e.message ?: "Error de red o audio ambiguo. Reintentando escucha."
            )
        } finally {
            // Eliminación garantizada del archivo temporal .m4a
            runCatching {
                if (tempAudioFile.exists()) {
                    tempAudioFile.delete()
                }
            }
        }
    }

    /**
     * Copia el archivo `.ppn` desde `assets/` al almacenamiento privado si existe y es un binario válido.
     * Si el usuario aún no ha colocado su archivo `.ppn`, devuelve `null` para usar la keyword integrada.
     */
    private fun resolveCustomWakeWordAsset(): File? {
        return runCatching {
            assets.open(AppConfig.WAKE_WORD_ASSET_FILENAME).use { input ->
                val bytes = input.readBytes()
                // Un modelo .ppn real de Picovoice pesa varios KB; ignoramos placeholders de texto vacíos
                if (bytes.size < 256) return null
                val outFile = File(filesDir, AppConfig.WAKE_WORD_ASSET_FILENAME)
                outFile.writeBytes(bytes)
                outFile
            }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord16kMono(sampleRate: Int, bufferSizeInBytes: Int): AudioRecord {
        return AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSizeInBytes
        )
    }

    /**
     * Emite una vibración corta (120 ms) y un pitido discreto al detectar la Wake Word.
     */
    private fun triggerHapticAndBeepFeedback() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (vibrator.hasVibrator()) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(120L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            }
        }

        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
        }
    }

    private fun stopWakeWordDetectionAndService() {
        releaseAllResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releaseAllResources() {
        wakeWordLoopJob?.cancel()
        wakeWordLoopJob = null
    }

    private fun updateStatus(
        state: ServiceState,
        message: String,
        wakeWordLabel: String
    ) {
        _serviceStatus.value = ServiceStatus(
            state = state,
            statusMessage = message,
            activeWakeWordLabel = wakeWordLabel
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID_FOREGROUND, buildPersistentNotification(message))
    }

    private fun buildPersistentNotification(contentText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, VoiceWakeWordService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val pendingStop = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID_FOREGROUND)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingOpen)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Apagar escucha",
                pendingStop
            )
            .build()
    }

    private fun showTransientFeedbackNotification(title: String, message: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_EVENTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify(NOTIFICATION_ID_FEEDBACK, notification)
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val foregroundChannel = NotificationChannel(
            CHANNEL_ID_FOREGROUND,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }

        val eventsChannel = NotificationChannel(
            CHANNEL_ID_EVENTS,
            "Confirmaciones y Avisos de Voz",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Muestra el resumen del gasto o ingreso registrado por voz"
        }

        nm.createNotificationChannels(listOf(foregroundChannel, eventsChannel))
    }

    companion object {
        const val ACTION_START_SERVICE = "com.voicefinance.app.action.START_WAKE_WORD"
        const val ACTION_STOP_SERVICE = "com.voicefinance.app.action.STOP_WAKE_WORD"

        private const val CHANNEL_ID_FOREGROUND = "voice_wake_word_foreground"
        private const val CHANNEL_ID_EVENTS = "voice_finance_events"
        private const val NOTIFICATION_ID_FOREGROUND = 1001
        private const val NOTIFICATION_ID_FEEDBACK = 1002

        private val _serviceStatus = MutableStateFlow(ServiceStatus())
        val serviceStatus: StateFlow<ServiceStatus> = _serviceStatus.asStateFlow()

        fun startService(context: Context) {
            val intent = Intent(context, VoiceWakeWordService::class.java).apply {
                action = ACTION_START_SERVICE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, VoiceWakeWordService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }
    }
}
