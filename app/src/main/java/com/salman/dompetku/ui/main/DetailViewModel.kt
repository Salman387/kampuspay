package com.salman.dompetku.ui.main

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salman.dompetku.data.TransactionRepository
import com.salman.dompetku.data.Transaksi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailState {
    object Loading : DetailState
    data class Ready(val tx: Transaksi) : DetailState
    object Gone : DetailState
}

class DetailViewModel(handle: SavedStateHandle) : ViewModel() {

    private val repo = TransactionRepository()
    private val id: String = checkNotNull(handle.get<String>(DetailActivity.EXTRA_ID))

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val state: StateFlow<DetailState> = repo.observeOne(id)
        .map<Transaksi?, DetailState> { tx ->
            if (tx == null) DetailState.Gone else DetailState.Ready(tx)
        }
        .catch {
            _message.value = it.message ?: "Gagal memuat transaksi"
            emit(DetailState.Gone)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailState.Loading)

    fun saveNote(note: String) {
        viewModelScope.launch {
            try {
                repo.updateNote(id, note)
                _message.value = "Catatan disimpan"
            } catch (e: Exception) {
                _message.value = e.message ?: "Gagal menyimpan catatan"
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            try {
                repo.deleteHistory(id)
            } catch (e: Exception) {
                _message.value = e.message ?: "Gagal menghapus transaksi"
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }
}