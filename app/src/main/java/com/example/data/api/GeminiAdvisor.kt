package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiAdvisor {
    private const val TAG = "GeminiAdvisor"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Calls Gemini 3.5 Flash to generate advice based on the user prompt.
     */
    suspend fun getRelationshipAdvice(
        prompt: String,
        loveLanguages: String = "",
        nickname: String = "",
        relationshipStyle: String = "",
        emotionalProfile: String = "",
        intimacyLevel: Int = 3
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "API Key is missing or default. Falling back to offline advice.")
            return@withContext getOfflineAdviceFallback(prompt, loveLanguages, nickname, relationshipStyle, emotionalProfile, intimacyLevel)
        }

        val systemPrompt = """
            Você é AmorAI, um terapeuta de casais e coach de intimidade e relacionamentos altamente sofisticado, gentil, moderno, empático e perspicaz.
            Seu objetivo é ajudar este casal a se conectar em um nível mais profundo, de forma saudável, divertida, provocante com elegância e com total segurança emocional.
            O usuário atual chama-se '$nickname' e sua linguagem do amor principal é '$loveLanguages'.
            
            O Perfil Dinâmico do Casal ATIVO é:
            - Estilo de Relacionamento: $relationshipStyle
            - Pilar de Conexão: $emotionalProfile
            - Nível de Intimidade Recomendado: $intimacyLevel de 5
            
            Adapte estritamente o tom da conversa (especialmente em sensualidade, romance e intensidade) e seus conselhos e sugestões de dinâmicas/atividades a esses parâmetros do casal, mantendo a fineza e a sofisticação.
            Responda de forma carinhosa, inspiradora e direta. Mantenha os conselhos práticos e elegantes. Nunca use tom vulgar, pornográfico ou invasivo.
        """.trimIndent()

        val jsonBody = JSONObject().apply {
            val contentsArray = org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "$systemPrompt\n\nPergunta do usuário:\n$prompt")
                        })
                    })
                })
            }
            put("contents", contentsArray)
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = jsonBody.toString().toRequestBody(mediaType)

        val url = "$BASE_URL?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Unsuccessful response from Gemini: ${response.code} ${response.message}")
                    return@withContext getOfflineAdviceFallback(prompt, loveLanguages, nickname, relationshipStyle, emotionalProfile, intimacyLevel)
                }

                val responseBodyStr = response.body?.string() ?: ""
                if (responseBodyStr.isEmpty()) {
                    return@withContext getOfflineAdviceFallback(prompt, loveLanguages, nickname, relationshipStyle, emotionalProfile, intimacyLevel)
                }

                val jsonResponse = JSONObject(responseBodyStr)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            val text = parts.getJSONObject(0).optString("text")
                            if (!text.isNullOrEmpty()) {
                                return@withContext text.trim()
                            }
                        }
                    }
                }
                return@withContext getOfflineAdviceFallback(prompt, loveLanguages, nickname, relationshipStyle, emotionalProfile, intimacyLevel)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API: ${e.message}", e)
            return@withContext getOfflineAdviceFallback(prompt, loveLanguages, nickname, relationshipStyle, emotionalProfile, intimacyLevel)
        }
    }

    private fun getOfflineAdviceFallback(
        prompt: String,
        loveLanguages: String,
        nickname: String,
        style: String,
        emotional: String,
        intimacy: Int
    ): String {
        val query = prompt.lowercase()
        val styleDesc = if (style.isNotEmpty()) " como um casal com perfil '$style'" else ""
        return when {
            query.contains("linguagem") || query.contains("love") || query.contains("idioma") -> {
                "Olá $nickname! Como a energia de vocês está sintonizada em '$style', e a sua linguagem do amor principal é '$loveLanguages', pequenas ações carinhosas de sintonia são ideais. Que tal testar a dinâmica complementar do pilar '$emotional' hoje mesmo para fortalecer ainda mais esse vínculo?"
            }
            query.contains("intimidade") || query.contains("fantas") || query.contains("desejo") -> {
                "Oi $nickname. Como vocês configuraram a intimidade no nível $intimacy de 5$styleDesc, sugerimos explorar de forma muito cúmplice e sem pressões. Experimentem usar os novos quizzes de intimidade e desafios sensoriais que liberamos na aba 'Jogos'!"
            }
            query.contains("distancia") || query.contains("conectar") || query.contains("rotina") -> {
                "Olá $nickname! Para combater a rotina e manter o estilo '$style' bem aquecido, o check-in de sentimentos em tempo real da aba 'Sintonia' ajuda imensamente a restabelecer a segurança e proximidade emocional."
            }
            query.contains("discuss") || query.contains("briga") || query.contains("limite") -> {
                "Olá $nickname. Todo diálogo maduro pede calma. Como o pilar do casal é '$style', recomendamos usar o chat e nossas ferramentas de cartas surpresa para expor sentimentos sensíveis com leveza e empatia."
            }
            else -> {
                "Olá $nickname! Sou AmorAI. Analisando o perfil dinâmico de vocês ($style, com pilar em $emotional e nível de intimidade $intimacy), recomendo focarem nos pequenos detalhes que mais os sintonizam hoje: um olhar focado, uma mensagem provocando com elegância ou um cafuné demorado antes de dormir! Que tal experimentar?"
            }
        }
    }
}
