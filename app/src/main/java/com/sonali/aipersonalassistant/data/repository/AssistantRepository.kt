package com.sonali.aipersonalassistant.data.repository

import com.sonali.aipersonalassistant.data.model.ChatRequest
import com.sonali.aipersonalassistant.data.model.MessageRequest
import com.sonali.aipersonalassistant.data.model.PredictionResponse
import com.sonali.aipersonalassistant.data.remote.AssistantApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import retrofit2.Response

class AssistantRepository(
    private val api: AssistantApi
) {

    suspend fun predictIntent(
        message: String
    ): PredictionResponse {

        val response = api.predictIntent(
            MessageRequest(message)
        )

        if (response.isSuccessful) {
            return response.body()
                ?: throw Exception("Empty API response")
        } else {
            throw Exception("API Error: ${response.code()}")
        }
    }

    // Starts waking the server early, so the first message is answered sooner.
    suspend fun wakeServer() {
        try {
            api.health()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Only a head start. Sending a message reports any real problem.
        }
    }

    // Returns the assistant's reply text.
    suspend fun chat(
        message: String,
        sessionId: String
    ): String {

        val response = retryWhileUnavailable {
            api.chat(ChatRequest(message, sessionId))
        }

        if (response.isSuccessful) {
            return response.body()?.reply?.takeIf { it.isNotBlank() }
                ?: throw Exception("Empty chat reply")
        } else {
            throw Exception("API Error: ${response.code()}")
        }
    }

    // The host answers 502, 503 or 504 while the server is starting or restarting.
    // The backend also uses 502 for AI service errors, which are not retried. Only
    // responses that came from the backend itself have the origin header.
    private suspend fun <T> retryWhileUnavailable(
        request: suspend () -> Response<T>
    ): Response<T> {

        for (waitSeconds in RETRY_WAITS) {
            val response = request()
            val cameFromBackend = response.headers()[ORIGIN_HEADER] != null
            if (response.code() !in UNAVAILABLE_CODES || cameFromBackend) return response
            delay(waitSeconds * 1000L)
        }
        return request()
    }

    private companion object {
        const val ORIGIN_HEADER = "x-render-origin-server"
        val UNAVAILABLE_CODES = 502..504
        val RETRY_WAITS = listOf(2, 5, 10, 15, 20)
    }
}
