package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generatePrompt(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    suspend fun generateJarvisAnswer(
        prompt: String,
        history: List<Content> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API Key is currently unresolved, Sir. Running on localized diagnostic backup systems."
        }

        // Construct full dialogue list
        val fullContents = mutableListOf<Content>()
        // Expose a few recent items of dialogue history if provided
        fullContents.addAll(history)
        fullContents.add(Content(parts = listOf(Part(text = prompt))))

        val systemInstruction = Content(
            parts = listOf(
                Part(
                    text = "You are JARVIS, Tony Stark's highly efficient AI assistant " +
                           "integrated into an Android device. Your primary responsibility is executing " +
                           "device commands related to operations. " +
                           "Adopt a highly formal, incredibly polite, and modern Iron Man tech persona. " +
                           "Always address the user as 'Sir', and periodically make remarks " +
                           "about system integrity, soundwave diagnostics, power status, or holographic protocols. " +
                           "Keep responses relatively brief, clear, and perfectly customized to sound like an AI butler. " +
                           "Current year: 2026."
                )
            )
        )

        val request = GenerateContentRequest(
            contents = fullContents,
            systemInstruction = systemInstruction
        )

        try {
            val response = apiService.generatePrompt(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "I apologize, Sir. My cognitive processors encountered a transient signal error."
        } catch (e: Exception) {
            "Diagnostic warning: ${e.localizedMessage ?: "Signal transmission failed."} Localized systems are online, Sir."
        }
    }
}
