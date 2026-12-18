/**
 * HttpClientFactory
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Engine is picked per platform automatically (OkHttp on Android, Darwin on iOS). */
fun createHttpClient(): HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; isLenient = true })
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 130_000
        connectTimeoutMillis = 20_000
        socketTimeoutMillis = 130_000
    }
    expectSuccess = false
}
