package com.voicefinance.app.data.remote

import com.google.gson.annotations.SerializedName

/**
 * Payload de petición para `models/gemini-2.5-flash:generateContent`.
 */
data class GeminiGenerateContentRequest(
    @SerializedName("system_instruction")
    val systemInstruction: GeminiContent,
    @SerializedName("contents")
    val contents: List<GeminiContent>,
    @SerializedName("generationConfig")
    val generationConfig: GeminiGenerationConfig
)

data class GeminiContent(
    @SerializedName("role")
    val role: String? = null,
    @SerializedName("parts")
    val parts: List<GeminiPart>
)

data class GeminiPart(
    @SerializedName("text")
    val text: String? = null,
    @SerializedName("inline_data")
    val inlineData: GeminiInlineData? = null
)

data class GeminiInlineData(
    @SerializedName("mime_type")
    val mimeType: String,
    @SerializedName("data")
    val base64Data: String
)

data class GeminiGenerationConfig(
    @SerializedName("temperature")
    val temperature: Double = 0.1,
    @SerializedName("responseMimeType")
    val responseMimeType: String = "application/json",
    @SerializedName("responseSchema")
    val responseSchema: GeminiSchema
)

/**
 * Definición recursiva del esquema OpenAPI 3.0 para Structured Outputs de Gemini.
 */
data class GeminiSchema(
    @SerializedName("type")
    val type: String,
    @SerializedName("description")
    val description: String? = null,
    @SerializedName("enum")
    val enumValues: List<String>? = null,
    @SerializedName("properties")
    val properties: Map<String, GeminiSchema>? = null,
    @SerializedName("required")
    val required: List<String>? = null
)

/**
 * Respuesta devuelta por Gemini API.
 */
data class GeminiGenerateContentResponse(
    @SerializedName("candidates")
    val candidates: List<GeminiCandidate>?
)

data class GeminiCandidate(
    @SerializedName("content")
    val content: GeminiContent?
)

/**
 * DTO tipado garantizado por el `responseSchema` de Gemini.
 */
data class ExtractedTransactionDto(
    @SerializedName("isValidTransaction")
    val isValidTransaction: Boolean,
    @SerializedName("type")
    val type: String,
    @SerializedName("amount")
    val amount: Double,
    @SerializedName("category")
    val category: String,
    @SerializedName("description")
    val description: String,
    @SerializedName("date")
    val date: String
)
