package com.sonali.aipersonalassistant.data.repository

import com.sonali.aipersonalassistant.data.model.ChatRequest
import com.sonali.aipersonalassistant.data.model.MessageRequest
import com.sonali.aipersonalassistant.data.model.PredictionResponse
import com.sonali.aipersonalassistant.data.remote.AssistantApi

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

    // Returns the assistant's reply text.
    suspend fun chat(
        message: String,
        sessionId: String
    ): String {

        val response = api.chat(
            ChatRequest(message, sessionId)
        )

        if (response.isSuccessful) {
            return response.body()?.reply?.takeIf { it.isNotBlank() }
                ?: throw Exception("Empty chat reply")
        } else {
            throw Exception("API Error: ${response.code()}")
        }
    }
}
