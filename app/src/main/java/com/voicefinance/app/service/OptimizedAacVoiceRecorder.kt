package com.voicefinance.app.service

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import com.voicefinance.app.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Grabador de voz altamente optimizado que cumple las reglas estrictas de recursos:
 * 1. Captura a 16 kHz, Mono (1 canal), PCM 16-bit.
 * 2. Detección de actividad de voz (VAD) por amplitud RMS en tiempo real:
 *    - Corta inmediatamente tras 1.2 segundos de silencio continuo después de detectar voz.
 *    - Duración máxima estricta de 7.0 segundos.
 * 3. Codificación hardware al vuelo en AAC (.m4a) a 32 kbps mediante MediaCodec + MediaMuxer
 *    (archivos de ~12-20 KB, sin generar archivos .wav intermedios).
 */
class OptimizedAacVoiceRecorder {

    data class RecordingOutcome(
        val audioFile: File,
        val durationMs: Long,
        val speechDetected: Boolean
    )

    @SuppressLint("MissingPermission")
    suspend fun recordCommandToM4a(outputFile: File): Result<RecordingOutcome> =
        withContext(Dispatchers.IO) {
            var audioRecord: AudioRecord? = null
            var codec: MediaCodec? = null
            var muxer: MediaMuxer? = null
            var muxerStarted = false

            runCatching {
                if (outputFile.exists()) {
                    outputFile.delete()
                }

                val sampleRate = AppConfig.AUDIO_SAMPLE_RATE // 16_000 Hz
                val channelConfig = AudioFormat.CHANNEL_IN_MONO
                val audioFormat = AudioFormat.ENCODING_PCM_16BIT

                // Frame de 32 ms a 16 kHz = 512 muestras (1024 bytes)
                val frameSampleCount = 512
                val minBufferBytes = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
                    .coerceAtLeast(frameSampleCount * 2 * 4)

                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    sampleRate,
                    channelConfig,
                    audioFormat,
                    minBufferBytes
                )

                check(audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
                    "No se pudo inicializar AudioRecord a 16 kHz Mono PCM-16."
                }

                // Configuración del codificador hardware AAC-LC a 32 kbps
                val format = MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    sampleRate,
                    1
                ).apply {
                    setInteger(
                        MediaFormat.KEY_AAC_PROFILE,
                        MediaCodecInfo.CodecProfileLevel.AACObjectLC
                    )
                    setInteger(MediaFormat.KEY_BIT_RATE, AppConfig.AAC_BITRATE_BPS) // 32_000 bps
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 8192)
                }

                codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                    configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    start()
                }

                muxer = MediaMuxer(
                    outputFile.absolutePath,
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                )

                val pcmShorts = ShortArray(frameSampleCount)
                val pcmBytes = ByteArray(frameSampleCount * 2)
                val bufferInfo = MediaCodec.BufferInfo()
                var trackIndex = -1
                var totalSamplesRead = 0L

                var speechDetected = false
                val recordingStartMs = System.currentTimeMillis()
                var lastSpeechTimestampMs = recordingStartMs

                audioRecord?.startRecording()

                var inputDone = false
                while (coroutineContext.isActive && !inputDone) {
                    val nowMs = System.currentTimeMillis()
                    val elapsedMs = nowMs - recordingStartMs

                    val samplesRead = audioRecord?.read(pcmShorts, 0, frameSampleCount) ?: -1
                    if (samplesRead > 0) {
                        val rms = computeRms(pcmShorts, samplesRead)
                        if (rms >= AppConfig.VAD_RMS_SPEECH_THRESHOLD) {
                            speechDetected = true
                            lastSpeechTimestampMs = nowMs
                        }

                        // Condiciones de parada del VAD:
                        // 1) Ya habló y hubo >= 1.2s de silencio continuo.
                        // 2) No habló nada durante los primeros 3.5s tras la wake word.
                        // 3) Se alcanzó el límite máximo de 7.0s.
                        val silenceSinceSpeechMs = nowMs - lastSpeechTimestampMs
                        val shouldStopByVadSilence =
                            speechDetected && silenceSinceSpeechMs >= AppConfig.VAD_SILENCE_STOP_MS
                        val shouldStopByNoSpeechTimeout =
                            !speechDetected && elapsedMs >= AppConfig.INITIAL_SPEECH_TIMEOUT_MS
                        val shouldStopByMaxDuration =
                            elapsedMs >= AppConfig.MAX_RECORDING_MS

                        val isLastFrame = shouldStopByVadSilence ||
                                shouldStopByNoSpeechTimeout ||
                                shouldStopByMaxDuration

                        // Convertimos ShortArray (PCM 16-bit Little Endian) a ByteArray sin allocs extra
                        ByteBuffer.wrap(pcmBytes)
                            .order(ByteOrder.LITTLE_ENDIAN)
                            .asShortBuffer()
                            .put(pcmShorts, 0, samplesRead)

                        val byteCount = samplesRead * 2
                        val presentationTimeUs = (totalSamplesRead * 1_000_000L) / sampleRate
                        totalSamplesRead += samplesRead

                        val activeCodec = codec!!
                        val inputBufferIndex = activeCodec.dequeueInputBuffer(10_000)
                        if (inputBufferIndex >= 0) {
                            val inputBuffer = activeCodec.getInputBuffer(inputBufferIndex)
                            inputBuffer?.clear()
                            inputBuffer?.put(pcmBytes, 0, byteCount)
                            val flags = if (isLastFrame) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                            activeCodec.queueInputBuffer(
                                inputBufferIndex,
                                0,
                                byteCount,
                                presentationTimeUs,
                                flags
                            )
                        }

                        // Drenar frames AAC codificados hacia el archivo .m4a
                        val drainResult = drainEncoder(
                            codec = activeCodec,
                            muxer = muxer!!,
                            bufferInfo = bufferInfo,
                            currentTrackIndex = trackIndex,
                            muxerStarted = muxerStarted
                        )
                        trackIndex = drainResult.trackIndex
                        muxerStarted = drainResult.muxerStarted

                        if (isLastFrame) {
                            inputDone = true
                        }
                    } else if (elapsedMs >= AppConfig.MAX_RECORDING_MS) {
                        inputDone = true
                    }
                }

                // Drenado final por si quedaron paquetes pendientes en el hardware encoder
                codec?.let { activeCodec ->
                    val drainResult = drainEncoder(
                        codec = activeCodec,
                        muxer = muxer!!,
                        bufferInfo = bufferInfo,
                        currentTrackIndex = trackIndex,
                        muxerStarted = muxerStarted,
                        waitForEos = true
                    )
                    trackIndex = drainResult.trackIndex
                    muxerStarted = drainResult.muxerStarted
                }

                val totalDurationMs = System.currentTimeMillis() - recordingStartMs
                RecordingOutcome(
                    audioFile = outputFile,
                    durationMs = totalDurationMs,
                    speechDetected = speechDetected
                )
            }.also {
                // Liberación garantizada del hardware de audio y codificadores
                runCatching {
                    if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord?.stop()
                    }
                }
                runCatching { audioRecord?.release() }
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                runCatching {
                    if (muxerStarted) {
                        muxer?.stop()
                    }
                }
                runCatching { muxer?.release() }
            }
        }

    private data class DrainState(
        val trackIndex: Int,
        val muxerStarted: Boolean
    )

    private fun drainEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        currentTrackIndex: Int,
        muxerStarted: Boolean,
        waitForEos: Boolean = false
    ): DrainState {
        var trackIdx = currentTrackIndex
        var started = muxerStarted
        var eosAttempts = 0

        while (true) {
            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, if (waitForEos) 10_000 else 0)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!waitForEos || ++eosAttempts > 5) break
                }

                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!started) {
                        trackIdx = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        started = true
                    }
                }

                outputIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outputIndex)
                    if (encodedData != null) {
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size > 0 && started && trackIdx >= 0) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIdx, encodedData, bufferInfo)
                        }
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return DrainState(trackIndex = trackIdx, muxerStarted = started)
    }

    /**
     * Cálculo ligero O(N) sin asignaciones de memoria de la amplitud RMS del frame PCM.
     */
    private fun computeRms(samples: ShortArray, length: Int): Double {
        if (length <= 0) return 0.0
        var sumSquares = 0.0
        for (i in 0 until length) {
            val sample = samples[i].toDouble()
            sumSquares += sample * sample
        }
        return sqrt(sumSquares / length)
    }
}
