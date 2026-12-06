package com.spamshield.mobile.data

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/** Retrofit interface for the SpamShield FastAPI backend (all paths relative to .../api/v1/). */
interface SpamShieldApi {
    @POST("predict")
    suspend fun predict(@Body request: PredictRequest): PredictResponse

    @POST("predict/compare")
    suspend fun compare(@Body request: PredictRequest): CompareResponse

    @GET("health")
    suspend fun health(): Map<String, Any?>
}

object ApiClient {
    // Generous timeouts: a serverless backend can take a few seconds to wake up on the first request.
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun create(baseUrl: String): SpamShieldApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpamShieldApi::class.java)

    /**
     * Accepts what a person would type ("https://my-app.vercel.app", "10.0.2.2:8417", ...) and
     * returns a valid Retrofit base URL that ends in /api/v1/.
     */
    fun normalizeBaseUrl(raw: String): String {
        var url = raw.trim()
        if (url.isEmpty()) return url
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://$url"
        if (!url.endsWith("/")) url += "/"
        if (!url.contains("/api/")) url += "api/v1/"
        return url
    }
}
