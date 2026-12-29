package com.sonali.aipersonalassistant.data.repository

import com.sonali.aipersonalassistant.data.local.ChatStore
import com.sonali.aipersonalassistant.data.local.SavedChat
import javax.inject.Inject
import javax.inject.Singleton

// Saved conversations. Hides how they are stored from the ViewModel.
@Singleton
class ChatHistoryRepository @Inject constructor(
    private val chatStore: ChatStore
) {

    // Most recently updated first.
    suspend fun loadAll(): List<SavedChat> = chatStore.loadAll()

    suspend fun save(chat: SavedChat) = chatStore.save(chat)

    suspend fun delete(chatId: String) = chatStore.delete(chatId)
}
