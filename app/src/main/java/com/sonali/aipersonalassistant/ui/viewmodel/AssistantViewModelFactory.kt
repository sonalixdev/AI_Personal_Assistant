package com.sonali.aipersonalassistant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.sonali.aipersonalassistant.data.local.ChatStore
import com.sonali.aipersonalassistant.data.repository.AssistantRepository

class AssistantViewModelFactory(
    private val repository: AssistantRepository,
    private val chatStore: ChatStore
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(AssistantViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AssistantViewModel(repository, chatStore) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
