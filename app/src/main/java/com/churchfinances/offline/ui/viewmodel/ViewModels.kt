package com.churchfinances.offline.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.churchfinances.offline.data.repository.OfflineFinanceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class AppEntryViewModel(
    private val repository: OfflineFinanceRepository
) : ViewModel() {
    val hasProfile = repository.observeChurchProfile()
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}

class AppEntryViewModelFactory(
    private val repository: OfflineFinanceRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return AppEntryViewModel(repository) as T
    }
}
