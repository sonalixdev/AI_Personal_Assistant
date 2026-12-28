package com.sonali.aipersonalassistant.data.model

import com.google.gson.annotations.SerializedName

data class ChatRequest(
    @SerializedName("message")
    val message: String,
    @SerializedName("session_id")
    val sessionId: String
)
