package com.voicefinance.app

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import java.nio.FloatBuffer

/**
 * Motor 100% offline de OpenWakeWord sobre Android usando Microsoft ONNX Runtime.
 *
 * Implementa el pipeline exacto de 3 etapas de `dscripka/openWakeWord`:
 * 1. `melspectrogram.onnx`: [1, 1760] PCM-16 float -> frames de 32 bandas mel transformadas `(x / 10 + 2)`.
 * 2. `embedding_model.onnx`: ventana deslizante [1, 76, 32, 1] -> embedding de 96 dimensiones.
 * 3. Modelo de palabra clave (`wake_word.onnx` personalizado o `hey_jarvis_v0.1.onnx`):
 *    ventana de [1, 16, 96] embeddings -> probabilidad [0.0..1.0].
 */
class OpenWakeWordEngine(context: Context) : AutoCloseable {

    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val melSession: OrtSession
    private val embeddingSession: OrtSession
    private val wakeWordSession: OrtSession

    private val melInputName: String
    private val embeddingInputName: String
    private val wakeWordInputName: String

    val wakeWordLabel: String

    // Buffers deslizantes reutilizables para consumo mínimo de RAM y cero GC pressure
    private val previousContext = ShortArray(CONTEXT_SAMPLES)
    private val melInputFloats = FloatArray(CONTEXT_SAMPLES + CHUNK_SAMPLES)
    private val embInputFloats = FloatArray(MEL_WINDOW_FRAMES * MEL_BINS)
    private val wwInputFloats = FloatArray(EMBEDDING_WINDOW_FRAMES * EMBEDDING_DIM)

    private val melBuffer = ArrayDeque<FloatArray>(MEL_MAX_FRAMES)
    private val featureBuffer = ArrayDeque<FloatArray>(EMBEDDING_WINDOW_FRAMES + 4)
    private var processedChunks = 0

    init {
        val sessionOptions = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(1)
            setInterOpNumThreads(1)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }

        val melBytes = context.assets.open("models/melspectrogram.onnx").use { it.readBytes() }
        val embBytes = context.assets.open("models/embedding_model.onnx").use { it.readBytes() }

        val customAsset = "models/wake_word.onnx"
        val availableModels = context.assets.list("models")?.toSet().orEmpty()
        val (wwAssetPath, label) = if ("wake_word.onnx" in availableModels) {
            customAsset to "Personalizada"
        } else {
            "models/hey_jarvis_v0.1.onnx" to "Hey Jarvis"
        }
        wakeWordLabel = label
        val wwBytes = context.assets.open(wwAssetPath).use { it.readBytes() }

        melSession = env.createSession(melBytes, sessionOptions)
        embeddingSession = env.createSession(embBytes, sessionOptions)
        wakeWordSession = env.createSession(wwBytes, sessionOptions)

        melInputName = melSession.inputNames.first()
        embeddingInputName = embeddingSession.inputNames.first()
        wakeWordInputName = wakeWordSession.inputNames.first()

        reset()
    }

    fun reset() {
        previousContext.fill(0)
        melBuffer.clear()
        repeat(MEL_WINDOW_FRAMES) {
            melBuffer.addLast(FloatArray(MEL_BINS) { 1.0f })
        }
        featureBuffer.clear()
        processedChunks = 0
    }

    /**
     * Procesa exactamente 1280 muestras PCM 16-bit (80 ms a 16 kHz) y devuelve
     * la probabilidad [0.0..1.0] de la palabra de activación.
     */
    fun processChunk(pcm1280: ShortArray): Float {
        require(pcm1280.size == CHUNK_SAMPLES) {
            "OpenWakeWord requiere bloques exactos de $CHUNK_SAMPLES muestras."
        }

        // 1. Ensamblar ventana de 1760 muestras (480 de contexto previo + 1280 nuevas) en rango int16 float
        for (i in 0 until CONTEXT_SAMPLES) {
            melInputFloats[i] = previousContext[i].toFloat()
        }
        for (i in 0 until CHUNK_SAMPLES) {
            melInputFloats[CONTEXT_SAMPLES + i] = pcm1280[i].toFloat()
        }
        // Guardar las últimas 480 muestras como contexto del siguiente frame
        System.arraycopy(pcm1280, CHUNK_SAMPLES - CONTEXT_SAMPLES, previousContext, 0, CONTEXT_SAMPLES)

        // 2. Ejecutar melspectrogram.onnx
        OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(melInputFloats),
            longArrayOf(1L, (CONTEXT_SAMPLES + CHUNK_SAMPLES).toLong())
        ).use { melTensor ->
            melSession.run(mapOf(melInputName to melTensor)).use { melResult ->
                val outTensor = melResult[0] as OnnxTensor
                val fb = outTensor.floatBuffer
                val totalFloats = fb.remaining()
                val frameCount = totalFloats / MEL_BINS
                for (f in 0 until frameCount) {
                    val frame = FloatArray(MEL_BINS)
                    for (b in 0 until MEL_BINS) {
                        // Transformación oficial de openWakeWord: x / 10.0 + 2.0
                        frame[b] = fb.get() / 10.0f + 2.0f
                    }
                    melBuffer.addLast(frame)
                    if (melBuffer.size > MEL_MAX_FRAMES) {
                        melBuffer.removeFirst()
                    }
                }
            }
        }

        if (melBuffer.size < MEL_WINDOW_FRAMES) {
            return 0.0f
        }

        // 3. Ejecutar embedding_model.onnx sobre los últimos 76 frames mel [1, 76, 32, 1]
        val startIdx = melBuffer.size - MEL_WINDOW_FRAMES
        var outPos = 0
        for (f in 0 until MEL_WINDOW_FRAMES) {
            val melRow = melBuffer[startIdx + f]
            System.arraycopy(melRow, 0, embInputFloats, outPos, MEL_BINS)
            outPos += MEL_BINS
        }

        val embeddingVector = FloatArray(EMBEDDING_DIM)
        OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(embInputFloats),
            longArrayOf(1L, MEL_WINDOW_FRAMES.toLong(), MEL_BINS.toLong(), 1L)
        ).use { embTensor ->
            embeddingSession.run(mapOf(embeddingInputName to embTensor)).use { embResult ->
                val outTensor = embResult[0] as OnnxTensor
                val fb = outTensor.floatBuffer
                val toRead = minOf(EMBEDDING_DIM, fb.remaining())
                for (i in 0 until toRead) {
                    embeddingVector[i] = fb.get()
                }
            }
        }

        featureBuffer.addLast(embeddingVector)
        if (featureBuffer.size > EMBEDDING_WINDOW_FRAMES) {
            featureBuffer.removeFirst()
        }
        processedChunks++

        // Esperar calentamiento mínimo para evitar falsos positivos al arrancar
        if (processedChunks < WARMUP_CHUNKS || featureBuffer.size < EMBEDDING_WINDOW_FRAMES) {
            return 0.0f
        }

        // 4. Ejecutar clasificador de palabra clave [1, 16, 96] -> [1, 1]
        var wwPos = 0
        for (i in 0 until EMBEDDING_WINDOW_FRAMES) {
            val emb = featureBuffer[i]
            System.arraycopy(emb, 0, wwInputFloats, wwPos, EMBEDDING_DIM)
            wwPos += EMBEDDING_DIM
        }

        var score = 0.0f
        OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(wwInputFloats),
            longArrayOf(1L, EMBEDDING_WINDOW_FRAMES.toLong(), EMBEDDING_DIM.toLong())
        ).use { wwTensor ->
            wakeWordSession.run(mapOf(wakeWordInputName to wwTensor)).use { wwResult ->
                val outTensor = wwResult[0] as OnnxTensor
                val fb = outTensor.floatBuffer
                if (fb.hasRemaining()) {
                    score = fb.get()
                }
            }
        }
        return score
    }

    override fun close() {
        runCatching { wakeWordSession.close() }
        runCatching { embeddingSession.close() }
        runCatching { melSession.close() }
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val CHUNK_SAMPLES = 1_280      // 80 ms a 16 kHz
        const val CONTEXT_SAMPLES = 480      // 3 * 160 muestras de contexto STFT
        const val MEL_BINS = 32
        const val MEL_WINDOW_FRAMES = 76
        const val MEL_MAX_FRAMES = 256
        const val EMBEDDING_DIM = 96
        const val EMBEDDING_WINDOW_FRAMES = 16
        const val WARMUP_CHUNKS = 18
        const val DETECTION_THRESHOLD = 0.50f
    }
}
