package com.sonali.aipersonalassistant.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonali.aipersonalassistant.data.model.ChatMessage
import com.sonali.aipersonalassistant.data.repository.AssistantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class AssistantViewModel(
    private val repository: AssistantRepository
) : ViewModel() {

    // Identifies this conversation to the backend. Lives as long as the on-screen messages.
    private val sessionId = UUID.randomUUID().toString()

    private val _messages =
        MutableStateFlow<List<ChatMessage>>(emptyList())

    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    fun sendMessage(message: String) {

        if (message.isBlank() || _loading.value) return

        addMessage(ChatMessage(message, true))

        viewModelScope.launch {

            _loading.value = true

            try {
                val reply = repository.chat(message, sessionId)

                addMessage(
                    ChatMessage(
                        reply,
                        false
                    )
                )

            } catch (e: Exception) {

                // The chat shows a friendly message, so log the real cause for debugging.
                Log.e("AssistantViewModel", "Chat request failed", e)

                addMessage(
                    ChatMessage(
                        "Sorry, something went wrong. Please try again.",
                        false
                    )
                )

            } finally {
                _loading.value = false
            }
        }
    }

    private fun addMessage(message: ChatMessage) {
        _messages.value = _messages.value + message
    }
}
