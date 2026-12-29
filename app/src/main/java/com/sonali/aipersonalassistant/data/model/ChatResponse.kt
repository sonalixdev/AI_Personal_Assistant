package com.sonali.aipersonalassistant.data.model

import com.google.gson.annotations.SerializedName

data class ChatResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("message")
    val message: String?,
    @SerializedName("reply")
    val reply: String?,
    @SerializedName("session_id")
    val sessionId: String?
)
