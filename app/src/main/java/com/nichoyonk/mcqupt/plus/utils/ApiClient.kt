package com.nichoyonk.mcqupt.plus.utils

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val BASE_URL = "https://cqupt.ishub.top/api"

    val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun fetchString(path: String): String? {
        val url = "$BASE_URL$path"
        val request = Request.Builder().url(url).build()
        return client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string() else null
        }
    }

    inline fun <reified T> fetch(path: String): T? {
        val body = fetchString(path) ?: return null
        return json.decodeFromString<T>(body)
    }
}
