package com.salman.dompetku.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.salman.dompetku.data.Recipient
import com.salman.dompetku.data.TransactionRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SendEvent {
    data class Message(val text: String) : SendEvent
    data class Confirm(val to: Recipient, val amount: Long, val note: String) : SendEvent
    data class Scanned(val to: Recipient) : SendEvent
    object Done : SendEvent
}

class SendViewModel : ViewModel() {

    private val repo = TransactionRepository()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _events = Channel<SendEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val myUid: String?
        get() = FirebaseAuth.getInstance().currentUser?.uid

    /** Cari penerima (email atau ID), lalu minta konfirmasi dari layar. */
    fun prepare(input: String, amount: Long, note: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val target = input.trim()
                val to = if ("@" in target) {
                    repo.findUserByEmail(target.lowercase())
                } else {
                    repo.findUserByUid(target)
                }
                when {
                    to == null -> _events.send(SendEvent.Message("Penerima tidak terdaftar"))
                    to.uid == myUid ->
                        _events.send(SendEvent.Message("Tidak bisa mengirim ke diri sendiri"))
                    else -> _events.send(SendEvent.Confirm(to, amount, note))
                }
            } catch (e: Exception) {
                _events.send(SendEvent.Message(friendly(e)))
            } finally {
                _busy.value = false
            }
        }
    }

    /** Dipanggil setelah QR terbaca: cek siapa pemilik ID itu. */
    fun onScanned(uid: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val to = repo.findUserByUid(uid)
                when {
                    to == null ->
                        _events.send(SendEvent.Message("QR tidak dikenali atau penerima tidak terdaftar"))
                    to.uid == myUid ->
                        _events.send(SendEvent.Message("Ini QR milikmu sendiri"))
                    else -> _events.send(SendEvent.Scanned(to))
                }
            } catch (e: Exception) {
                _events.send(SendEvent.Message(friendly(e)))
            } finally {
                _busy.value = false
            }
        }
    }

    fun send(to: Recipient, amount: Long, note: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                repo.transfer(to, amount, note)
                _events.send(SendEvent.Done)
            } catch (e: Exception) {
                _events.send(SendEvent.Message(friendly(e)))
            } finally {
                _busy.value = false
            }
        }
    }

    private fun friendly(e: Exception): String = when {
        e.message?.contains("PERMISSION_DENIED") == true ->
            "Transfer ditolak. Periksa saldo dan pastikan aturan Firestore sudah di-Publish."
        else -> e.message ?: "Terjadi kesalahan"
    }
}