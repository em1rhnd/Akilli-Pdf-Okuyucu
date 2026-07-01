package com.example.myapplication

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class GeminiRepository {

    companion object {
        private const val API_KEY = "Kendi API Key'iniz"
        private const val GEMINI_MODEL = "gemini-2.5-flash"
        private const val TAG = "GEMINI_REPO"
    }

    @Volatile
    private var isRequestInProgress = false

    private val service: GeminiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiService::class.java)
    }

    private fun buildRequest(prompt: String) = GeminiRequest(
        contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))
    )

    private fun parseResponse(response: GeminiResponse): String {
        return response.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text
            ?: "Yanıt alınamadı."
    }

    suspend fun ozetle(metin: String): Result<String> {
        if (isRequestInProgress) {
            Log.w(TAG, "Özetleme isteği engellendi: Önceki işlem henüz bitmedi.")
            return Result.failure(Exception("Lütfen önceki işlemin bitmesini bekleyin."))
        }

        return try {
            isRequestInProgress = true
            val prompt = """
                Aşağıdaki metni bir üniversite öğrencisinin anlayacağı şekilde özetle.
                Madde işaretleri (•) kullan, maksimum 5 madde, Türkçe yaz.
                
                Metin: $metin
            """.trimIndent()

            val response = service.generateContent(GEMINI_MODEL, API_KEY, buildRequest(prompt))
            Result.success(parseResponse(response))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            isRequestInProgress = false
        }
    }

    suspend fun acikla(metin: String): Result<String> {
        if (isRequestInProgress) {
            Log.w(TAG, "Açıklama isteği engellendi: Önceki işlem henüz bitmedi.")
            return Result.failure(Exception("Lütfen önceki işlemin bitmesini bekleyin."))
        }

        return try {
            isRequestInProgress = true
            val prompt = """
                Aşağıdaki kavramı veya metni günlük hayattan somut bir örnekle, 
                çok basit ve anlaşılır şekilde açıkla. Maksimum 3 cümle, Türkçe yaz.
                
                Kavram/Metin: $metin
            """.trimIndent()

            val response = service.generateContent(GEMINI_MODEL, API_KEY, buildRequest(prompt))
            Result.success(parseResponse(response))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            isRequestInProgress = false
        }
    }

    suspend fun quizUret(metin: String): Result<String> {
        if (isRequestInProgress) {
            Log.w(TAG, "Quiz isteği engellendi: Önceki işlem henüz bitmedi.")
            return Result.failure(Exception("Lütfen önceki işlemin bitmesini bekleyin."))
        }

        return try {
            isRequestInProgress = true
            val prompt = """
                Aşağıdaki metne göre 3 adet çoktan seçmeli soru üret.
                Her soru için 4 şık olsun (A, B, C, D). Doğru cevabı da belirt.
                Türkçe yaz. Format şöyle olsun:
                
                SORU 1: [soru metni]
                A) [şık]
                B) [şık]
                C) [şık]
                D) [şık]
                CEVAP: [doğru şık harfi]
                
                Metin: $metin
            """.trimIndent()

            val response = service.generateContent(GEMINI_MODEL, API_KEY, buildRequest(prompt))
            Result.success(parseResponse(response))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            isRequestInProgress = false
        }
    }


    suspend fun cevir(metin: String): Result<String> {
        if (isRequestInProgress) {
            Log.w(TAG, "Çeviri isteği engellendi: Önceki işlem henüz bitmedi.")
            return Result.failure(Exception("Lütfen önceki işlemin bitmesini bekleyin."))
        }

        return try {
            isRequestInProgress = true

            val prompt = """
                Aşağıdaki metni eğer İngilizce ise Türkçe'ye, Türkçe ise İngilizce'ye çevir.
                Sadece çeviri sonucunu döndür, ekstra açıklama, giriş veya selamlaşma cümlesi ekleme.
                
                Metin: $metin
            """.trimIndent()

            val response = service.generateContent(GEMINI_MODEL, API_KEY, buildRequest(prompt))
            Result.success(parseResponse(response))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            isRequestInProgress = false
        }
    }
}