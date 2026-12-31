package com.voicefinance.app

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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Foreground Service de Android para SaldoVoz (Flutter) que ejecuta OpenWakeWord 100% offline.
 *
 * - Escucha pasiva de bloques de 80 ms (1280 muestras @ 16 kHz Mono PCM-16) en C++ (ONNX Runtime).
 * - Al detectar la palabra clave ("Hey Jarvis" o `wake_word.onnx` personalizado) o recibir
 *   disparo manual ("Grabar ahora"):
 *   1. Libera el AudioRecord de OpenWakeWord.
 *   2. Vibra + pitido corto.
 *   3. Graba el comando en AAC (.m4a a 32 kbps) con VAD RMS (1.2s silencio / 7s máx).
 *   4. Entrega la ruta del `.m4a` a Flutter por EventChannel para enviarlo a Gemini y guardar en SQLite.
 *   5. Reinicia automáticamente la escucha de OpenWakeWord si estaba activa.
 */
class WakeWordForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mainLoopJob: Job? = null
    private val voiceRecorder = OptimizedAacVoiceRecorder()

    private val manualRecordRequested = AtomicBoolean(false)
    private val keepWakeWordRunning = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                keepWakeWordRunning.set(false)
                manualRecordRequested.set(false)
                mainLoopJob?.cancel()
                mainLoopJob = null
                emitStatus("STOPPED", "OpenWakeWord apagado", currentWakeWordLabel)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_RECORD_NOW -> {
                startAsForeground("Preparando grabación de voz...")
                if (keepWakeWordRunning.get() && mainLoopJob?.isActive == true) {
                    // Interrumpimos el loop de escucha actual para grabar de inmediato
                    manualRecordRequested.set(true)
                } else {
                    launchSingleShotRecording()
                }
                return START_STICKY
            }

            else -> {
                keepWakeWordRunning.set(true)
                startAsForeground("Iniciando OpenWakeWord offline...")
                startWakeWordLoopIfNeeded()
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        keepWakeWordRunning.set(false)
        mainLoopJob?.cancel()
        serviceScope.cancel()
        emitStatus("STOPPED", "OpenWakeWord apagado", currentWakeWordLabel)
        super.onDestroy()
    }

    private fun startAsForeground(contentText: String) {
        val notification = buildPersistentNotification(contentText)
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

    private fun launchSingleShotRecording() {
        if (mainLoopJob?.isActive == true) return
        mainLoopJob = serviceScope.launch {
            try {
                captureVoiceAndNotifyFlutter(currentWakeWordLabel)
            } finally {
                if (!keepWakeWordRunning.get()) {
                    emitStatus("STOPPED", "Grabación finalizada", currentWakeWordLabel)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    private fun startWakeWordLoopIfNeeded() {
        if (mainLoopJob?.isActive == true) return

        mainLoopJob = serviceScope.launch {
            var engine: OpenWakeWordEngine? = null
            try {
                engine = OpenWakeWordEngine(applicationContext)
                currentWakeWordLabel = engine.wakeWordLabel

                while (isActive && keepWakeWordRunning.get()) {
                    var wakeRecord: AudioRecord? = null
                    var triggered = false

                    try {
                        val sampleRate = OpenWakeWordEngine.SAMPLE_RATE
                        val chunkSamples = OpenWakeWordEngine.CHUNK_SAMPLES
                        val minBuf = AudioRecord.getMinBufferSize(
                            sampleRate,
                            AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT
                        ).coerceAtLeast(chunkSamples * 2 * 4)

                        wakeRecord = createAudioRecord16kMono(sampleRate, minBuf)
                        check(wakeRecord.state == AudioRecord.STATE_INITIALIZED) {
                            "Micrófono ocupado o sin permisos."
                        }

                        engine.reset()
                        wakeRecord.startRecording()

                        emitStatus(
                            "LISTENING_WAKE_WORD",
                            "Escuchando \"${engine.wakeWordLabel}\" (OpenWakeWord offline)",
                            engine.wakeWordLabel
                        )

                        val chunkBuffer = ShortArray(chunkSamples)
                        while (isActive && keepWakeWordRunning.get() && !triggered) {
                            if (manualRecordRequested.compareAndSet(true, false)) {
                                triggered = true
                                break
                            }

                            val read = readExactChunk(wakeRecord, chunkBuffer)
                            if (read == chunkSamples) {
                                val score = engine.processChunk(chunkBuffer)
                                if (score >= OpenWakeWordEngine.DETECTION_THRESHOLD) {
                                    triggered = true
                                }
                            } else if (read < 0) {
                                throw IllegalStateException("Error de lectura del micrófono ($read)")
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Throwable) {
                        val msg = e.message ?: "Error en OpenWakeWord"
                        emitStatus("ERROR", msg, currentWakeWordLabel)
                        delay(4_000L)
                    } finally {
                        runCatching {
                            if (wakeRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                                wakeRecord.stop()
                            }
                        }
                        runCatching { wakeRecord?.release() }
                    }

                    if (triggered && isActive) {
                        captureVoiceAndNotifyFlutter(engine.wakeWordLabel)
                        // Pequeño enfriamiento antes de reanudar OpenWakeWord
                        delay(600L)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Throwable) {
                emitStatus(
                    "ERROR",
                    e.message ?: "No se pudieron cargar los modelos ONNX de OpenWakeWord",
                    currentWakeWordLabel
                )
            } finally {
                runCatching { engine?.close() }
            }
        }
    }

    private fun readExactChunk(record: AudioRecord, dest: ShortArray): Int {
        var offset = 0
        while (offset < dest.size) {
            val read = record.read(dest, offset, dest.size - offset)
            if (read <= 0) return read
            offset += read
        }
        return offset
    }

    private suspend fun captureVoiceAndNotifyFlutter(wakeWordLabel: String) {
        val tempAudioFile = File(cacheDir, "oww_cmd_${System.currentTimeMillis()}.m4a")
        try {
            triggerHapticAndBeep()
            delay(130L)

            emitStatus(
                "RECORDING_COMMAND",
                "Grabando tu movimiento... (corte automático al detectar silencio)",
                wakeWordLabel
            )

            val outcome = voiceRecorder.recordCommandToM4a(tempAudioFile).getOrThrow()
            if (!outcome.speechDetected) {
                runCatching { tempAudioFile.delete() }
                showFeedbackNotification(
                    applicationContext,
                    "Sin voz detectada",
                    "No se escuchó ningún movimiento. Di \"$wakeWordLabel\" de nuevo."
                )
                return
            }

            emitStatus(
                "PROCESSING_GEMINI",
                "Analizando audio con Gemini AI...",
                wakeWordLabel
            )

            // Enviamos la ruta del archivo .m4a a Flutter para que Gemini lo procese y guarde en SQLite
            dispatchEventToFlutter(
                mapOf(
                    "event" to "audioRecorded",
                    "filePath" to outcome.audioFile.absolutePath,
                    "durationMs" to outcome.durationMs
                )
            )
            // Damos un respiro para que Flutter procese el audio antes de reanudar el micrófono
            delay(1_200L)
        } catch (ce: CancellationException) {
            runCatching { tempAudioFile.delete() }
            throw ce
        } catch (e: Throwable) {
            runCatching { tempAudioFile.delete() }
            emitStatus("ERROR", e.message ?: "Error al grabar comando", wakeWordLabel)
            delay(2_000L)
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord16kMono(sampleRate: Int, bufferBytes: Int): AudioRecord {
        return AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferBytes
        )
    }

    private fun triggerHapticAndBeep() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(120L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        runCatching {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                .startTone(ToneGenerator.TONE_PROP_BEEP, 110)
        }
    }

    private fun emitStatus(state: String, message: String, wakeWordLabel: String) {
        currentState = state
        currentMessage = message
        currentWakeWordLabel = wakeWordLabel

        if (state != "STOPPED") {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID_FOREGROUND, buildPersistentNotification(message))
        }

        dispatchEventToFlutter(
            mapOf(
                "event" to "status",
                "state" to state,
                "message" to message,
                "wakeWordLabel" to wakeWordLabel
            )
        )
    }

    private fun buildPersistentNotification(contentText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val recordIntent = Intent(this, WakeWordForegroundService::class.java).apply {
            action = ACTION_RECORD_NOW
        }
        val pendingRecord = PendingIntent.getService(
            this, 1, recordIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, WakeWordForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val pendingStop = PendingIntent.getService(
            this, 2, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID_FOREGROUND)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("SaldoVoz · OpenWakeWord")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingOpen)
            .addAction(android.R.drawable.ic_btn_speak_now, "Grabar", pendingRecord)
            .addAction(android.R.drawable.ic_media_pause, "Apagar", pendingStop)
            .build()
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val fgChannel = NotificationChannel(
            CHANNEL_ID_FOREGROUND,
            "OpenWakeWord en segundo plano",
            NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) }

        val eventsChannel = NotificationChannel(
            CHANNEL_ID_EVENTS,
            "Movimientos registrados por voz",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        nm.createNotificationChannels(listOf(fgChannel, eventsChannel))
    }

    companion object {
        const val ACTION_START = "com.voicefinance.app.action.OWW_START"
        const val ACTION_RECORD_NOW = "com.voicefinance.app.action.OWW_RECORD_NOW"
        const val ACTION_STOP = "com.voicefinance.app.action.OWW_STOP"

        private const val CHANNEL_ID_FOREGROUND = "saldovoz_oww_foreground"
        private const val CHANNEL_ID_EVENTS = "saldovoz_oww_events"
        private const val NOTIFICATION_ID_FOREGROUND = 2001
        private const val NOTIFICATION_ID_FEEDBACK = 2002

        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        var eventListener: ((Map<String, Any?>) -> Unit)? = null

        @Volatile
        var currentState: String = "STOPPED"

        @Volatile
        var currentMessage: String = "OpenWakeWord apagado"

        @Volatile
        var currentWakeWordLabel: String = "Hey Jarvis"

        fun currentStatusMap(): Map<String, Any?> = mapOf(
            "event" to "status",
            "state" to currentState,
            "message" to currentMessage,
            "wakeWordLabel" to currentWakeWordLabel
        )

        fun dispatchEventToFlutter(payload: Map<String, Any?>) {
            mainHandler.post {
                eventListener?.invoke(payload)
            }
        }

        fun showFeedbackNotification(context: Context, title: String, message: String) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val eventsChannel = NotificationChannel(
                CHANNEL_ID_EVENTS,
                "Movimientos registrados por voz",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(eventsChannel)

            val notification = NotificationCompat.Builder(context, CHANNEL_ID_EVENTS)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            nm.notify(NOTIFICATION_ID_FEEDBACK, notification)
        }

        fun startService(context: Context) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun recordNow(context: Context) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_RECORD_NOW
            }
            context.startForegroundService(intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
