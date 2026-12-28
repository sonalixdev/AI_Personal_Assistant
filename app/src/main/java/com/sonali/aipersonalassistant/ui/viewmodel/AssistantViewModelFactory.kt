package com.sonali.aipersonalassistant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.sonali.aipersonalassistant.data.repository.AssistantRepository

class AssistantViewModelFactory(
    private val repository: AssistantRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(AssistantViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AssistantViewModel(repository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
