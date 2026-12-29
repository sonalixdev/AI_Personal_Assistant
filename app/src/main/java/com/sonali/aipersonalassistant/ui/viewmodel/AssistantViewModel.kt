package com.sonali.aipersonalassistant.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonali.aipersonalassistant.data.local.SavedChat
import com.sonali.aipersonalassistant.data.model.ChatMessage
import com.sonali.aipersonalassistant.data.repository.AssistantRepository
import com.sonali.aipersonalassistant.data.repository.ChatHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ChatUiState(
    val chatId: String,
    val messages: List<ChatMessage> = emptyList(),
    val isReplying: Boolean = false,
    val isRestoring: Boolean = false
)

@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val repository: AssistantRepository,
    private val historyRepository: ChatHistoryRepository
) : ViewModel() {

    // Most recently updated first.
    private val _history = MutableStateFlow<List<SavedChat>>(emptyList())
    val history: StateFlow<List<SavedChat>> = _history

    private val _uiState =
        MutableStateFlow(ChatUiState(chatId = newChatId(), isRestoring = true))
    val uiState: StateFlow<ChatUiState> = _uiState

    // Requests waiting for a reply, by chat ID.
    private val pendingReplies = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch { repository.wakeServer() }

        viewModelScope.launch {
            _history.value = historyRepository.loadAll()
            openChat(_history.value.firstOrNull()?.sessionId ?: newChatId())
        }
    }

    fun startNewChat() {
        if (!_uiState.value.isRestoring) openChat(newChatId())
    }

    fun openChat(chatId: String) {
        _uiState.value = ChatUiState(
            chatId = chatId,
            messages = messagesOf(chatId),
            isReplying = chatId in pendingReplies
        )
    }

    fun deleteChat(chatId: String) {

        // Otherwise a late reply would bring the chat back.
        pendingReplies.remove(chatId)?.cancel()

        _history.value = _history.value.filter { it.sessionId != chatId }
        if (_uiState.value.chatId == chatId) startNewChat()

        viewModelScope.launch { historyRepository.delete(chatId) }
    }

    fun sendMessage(message: String) {

        val state = _uiState.value
        if (message.isBlank() || state.isReplying || state.isRestoring) return

        // The reply belongs to this chat, even if another one is open when it arrives.
        val chatId = state.chatId

        val request = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                addMessage(chatId, ChatMessage(message, true))

                val reply = repository.chat(message, chatId)

                pendingReplies -= chatId
                addMessage(chatId, ChatMessage(reply, false))

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                // The chat shows a friendly message, so log the real cause for debugging.
                Log.e("AssistantViewModel", "Chat request failed", e)

                pendingReplies -= chatId
                addMessage(
                    chatId,
                    ChatMessage(
                        "Sorry, something went wrong. Please try again.",
                        false
                    )
                )
            }
        }

        pendingReplies[chatId] = request
        request.start()
    }

    private suspend fun addMessage(chatId: String, message: ChatMessage) {

        val chat = SavedChat(chatId, messagesOf(chatId) + message)
        _history.value = listOf(chat) + _history.value.filter { it.sessionId != chatId }

        if (_uiState.value.chatId == chatId) openChat(chatId)

        historyRepository.save(chat)
    }

    private fun messagesOf(chatId: String): List<ChatMessage> =
        _history.value.find { it.sessionId == chatId }?.messages.orEmpty()

    private fun newChatId() = UUID.randomUUID().toString()
}
