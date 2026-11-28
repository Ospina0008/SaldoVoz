package com.voicefinance.app.data.remote

import android.util.Base64
import com.google.gson.Gson
import com.voicefinance.app.AppConfig
import com.voicefinance.app.data.local.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Cliente remoto que envía el clip de audio AAC (.m4a) directamente a `gemini-2.5-flash`
 * y obtiene en una sola llamada el JSON estructurado conforme al esquema financiero.
 */
class GeminiFinanceExtractor(
    private val gson: Gson = Gson()
) {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val apiService: GeminiApiService = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(GeminiApiService::class.java)

    /**
     * Esquema JSON estricto (Structured Outputs) que obliga a Gemini a responder
     * únicamente con los campos requeridos por `TransactionEntity`.
     */
    private val transactionResponseSchema = GeminiSchema(
        type = "OBJECT",
        description = "Datos estructurados de una transacción financiera personal extraída por voz.",
        properties = mapOf(
            "isValidTransaction" to GeminiSchema(
                type = "BOOLEAN",
                description = "True si el audio contiene un movimiento financiero comprensible con monto; False si es silencio, ruido o no menciona dinero."
            ),
            "type" to GeminiSchema(
                type = "STRING",
                description = "Tipo de movimiento financiero: GASTO si salió dinero o compra/pago; INGRESO si entró dinero, cobro, salario o venta.",
                enumValues = listOf(TransactionEntity.TYPE_EXPENSE, TransactionEntity.TYPE_INCOME)
            ),
            "amount" to GeminiSchema(
                type = "NUMBER",
                description = "Monto numérico positivo de la transacción (ej. 25.50)."
            ),
            "category" to GeminiSchema(
                type = "STRING",
                description = "Categoría corta en español (ej. Alimentación, Transporte, Hogar, Salud, Ocio, Salario, Ventas, Servicios, Otros)."
            ),
            "description" to GeminiSchema(
                type = "STRING",
                description = "Resumen breve y limpio del concepto mencionado por el usuario."
            ),
            "date" to GeminiSchema(
                type = "STRING",
                description = "Fecha exacta del movimiento en formato ISO YYYY-MM-DD."
            )
        ),
        required = listOf(
            "isValidTransaction",
            "type",
            "amount",
            "category",
            "description",
            "date"
        )
    )

    /**
     * Envía el archivo de audio `.m4a` a Gemini 2.5 Flash e inyecta la fecha actual del dispositivo
     * para resolver expresiones relativas ("hoy", "ayer", "el martes pasado").
     */
    suspend fun extractTransactionFromAudio(audioFile: File): Result<TransactionEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apiKey = AppConfig.geminiApiKey
                require(apiKey.isNotBlank() && !apiKey.startsWith("REEMPLAZAR")) {
                    "Configura tu GEMINI_API_KEY en local.properties o AppConfig.kt"
                }

                if (!audioFile.exists() || audioFile.length() < 256L) {
                    throw IllegalArgumentException("El archivo de audio está vacío o es demasiado corto.")
                }

                val audioBytes = audioFile.readBytes()
                val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)

                val today = LocalDate.now()
                val isoToday = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val spanishLocale = Locale("es", "ES")
                val dayOfWeekName = today.dayOfWeek.getDisplayName(TextStyle.FULL, spanishLocale)

                // Construimos una tabla de referencia de los últimos 7 días para máxima precisión temporal
                val recentDaysReference = (0L..7L).joinToString(separator = ", ") { daysAgo ->
                    val refDate = today.minusDays(daysAgo)
                    val refDayName = refDate.dayOfWeek.getDisplayName(TextStyle.FULL, spanishLocale)
                    val label = when (daysAgo) {
                        0L -> "hoy ($refDayName)"
                        1L -> "ayer ($refDayName)"
                        2L -> "anteayer ($refDayName)"
                        else -> "$refDayName pasado"
                    }
                    "$label = ${refDate.format(DateTimeFormatter.ISO_LOCAL_DATE)}"
                }

                val systemPrompt = """
                    Eres un asistente experto en finanzas personales.
                    Tu única tarea es escuchar el audio del usuario y extraer los datos de la transacción financiera en JSON.
                    
                    CONTEXTO TEMPORAL DEL DISPOSITIVO:
                    - Fecha actual del dispositivo: $isoToday ($dayOfWeekName).
                    - Referencia rápida de fechas recientes: $recentDaysReference.
                    
                    REGLAS ESTRICTAS:
                    1. Si el usuario no menciona ninguna fecha explícita, usa "$isoToday".
                    2. Si menciona una fecha relativa ("hoy", "ayer", "anteayer", "el martes pasado", etc.), resuélvela exactamente al formato ISO YYYY-MM-DD usando el contexto temporal anterior.
                    3. Clasifica como "GASTO" compras, pagos, salidas de dinero ("gasté", "pagué", "compré", "me costó").
                    4. Clasifica como "INGRESO" cobros, sueldos, depósitos, entradas de dinero ("recibí", "me pagaron", "cobré", "ingresé", "gané").
                    5. Asigna una categoría concisa en español (Alimentación, Transporte, Vivienda, Servicios, Salud, Entretenimiento, Educación, Compras, Salario, Negocios, Ahorro, Otros). Si el usuario dice "ahorré" o "guardé para ahorro", usa la categoría "Ahorro".
                    6. Si el audio es solo ruido, silencio o no contiene ningún monto financiero identificable, devuelve isValidTransaction = false y amount = 0.
                """.trimIndent()

                val request = GeminiGenerateContentRequest(
                    systemInstruction = GeminiContent(
                        parts = listOf(GeminiPart(text = systemPrompt))
                    ),
                    contents = listOf(
                        GeminiContent(
                            role = "user",
                            parts = listOf(
                                GeminiPart(
                                    inlineData = GeminiInlineData(
                                        mimeType = "audio/mp4",
                                        base64Data = base64Audio
                                    )
                                ),
                                GeminiPart(
                                    text = "Extrae la transacción financiera de este audio siguiendo el esquema JSON."
                                )
                            )
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(
                        temperature = 0.1,
                        responseMimeType = "application/json",
                        responseSchema = transactionResponseSchema
                    )
                )

                val candidateModels = listOf(
                    "gemini-3.8-flash",
                    "gemini-flash-latest",
                    "gemini-2.5-flash"
                )

                var response = apiService.generateStructuredTransaction(
                    model = candidateModels.first(),
                    apiKey = apiKey,
                    request = request
                )

                for (fallbackModel in candidateModels.drop(1)) {
                    if (response.isSuccessful || response.code() != 404) break
                    response = apiService.generateStructuredTransaction(
                        model = fallbackModel,
                        apiKey = apiKey,
                        request = request
                    )
                }

                if (!response.isSuccessful) {
                    val errorBody = response.errorBody()?.string()?.take(250).orEmpty()
                    throw IllegalStateException("Error HTTP ${response.code()} de Gemini API: $errorBody")
                }

                val rawJson = response.body()
                    ?.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull { !it.text.isNullOrBlank() }
                    ?.text
                    ?: throw IllegalStateException("Gemini devolvió una respuesta vacía.")

                val dto = gson.fromJson(rawJson, ExtractedTransactionDto::class.java)
                    ?: throw IllegalStateException("No se pudo deserializar el JSON de Gemini.")

                if (!dto.isValidTransaction || dto.amount <= 0.0) {
                    throw IllegalArgumentException("No se detectó un monto o movimiento financiero válido en el audio.")
                }

                val normalizedType = if (dto.type.equals(TransactionEntity.TYPE_INCOME, ignoreCase = true)) {
                    TransactionEntity.TYPE_INCOME
                } else {
                    TransactionEntity.TYPE_EXPENSE
                }

                val validatedDate = runCatching {
                    LocalDate.parse(dto.date.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
                        .format(DateTimeFormatter.ISO_LOCAL_DATE)
                }.getOrDefault(isoToday)

                TransactionEntity(
                    type = normalizedType,
                    amount = dto.amount,
                    category = dto.category.trim().ifBlank { "General" },
                    description = dto.description.trim().ifBlank { "Movimiento por voz" },
                    date = validatedDate
                )
            }
        }
}
