package com.example.identificador

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.util.concurrent.TimeUnit

data class ProductResponse(
    val product_code: String,
    val brand: String,
    val model: String,
    val confidence: Float?
)

data class AssistantResponse(
    val conversation_id: String,
    val intent: String,
    @SerializedName("refined_text") val refinedText: String,
    val products: List<ProductResponse>,              // recomendaciones
    val detected_products: List<ProductResponse> = emptyList() // ✅ NUEVO
)

interface ApiService {
    @Multipart
    @POST("/assistant/analyze")
    suspend fun analyze(
        @Part images: List<MultipartBody.Part>,
        @Part audio: MultipartBody.Part?,
        @Part("text") text: RequestBody?
    ): AssistantResponse
}

object RetrofitClient {
    private const val BASE_URL = "http://192.168.1.5:8000/"

    val api: ApiService by lazy {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()
            .create(ApiService::class.java)
    }
}