package com.sonali.aipersonalassistant.data.remote

import com.sonali.aipersonalassistant.data.model.ChatRequest
import com.sonali.aipersonalassistant.data.model.ChatResponse
import com.sonali.aipersonalassistant.data.model.MessageRequest
import com.sonali.aipersonalassistant.data.model.PredictionResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AssistantApi {

    @POST("predict")
    suspend fun predictIntent(
        @Body request: MessageRequest
    ): Response<PredictionResponse>

    @POST("chat")
    suspend fun chat(
        @Body request: ChatRequest
    ): Response<ChatResponse>
}
