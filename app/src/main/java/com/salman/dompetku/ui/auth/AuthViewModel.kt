package com.salman.dompetku.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.salman.dompetku.R
import com.salman.dompetku.data.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    data class Error(@StringRes val messageRes: Int) : AuthState()
}

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _state = MutableLiveData<AuthState>(AuthState.Idle)
    val state: LiveData<AuthState> = _state

    val isLoggedIn: Boolean
        get() = repo.isLoggedIn

    fun login(email: String, password: String) {
        run { repo.login(email, password) }
    }

    fun register(name: String, email: String, password: String) {
        run { repo.register(name, email, password) }
    }

    /** Dipanggil setelah Activity selesai menampilkan Error supaya tidak muncul lagi saat layar diputar. */
    fun consumeState() {
        if (_state.value !is AuthState.Loading) _state.value = AuthState.Idle
    }

    private fun run(block: suspend () -> Unit) {
        if (_state.value is AuthState.Loading) return
        _state.value = AuthState.Loading
        viewModelScope.launch {
            try {
                block()
                _state.value = AuthState.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = AuthState.Error(mapError(e))
            }
        }
    }

    private fun mapError(e: Exception): Int = when (e) {
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> R.string.error_login_failed
        is FirebaseAuthUserCollisionException -> R.string.error_email_taken
        is FirebaseAuthWeakPasswordException -> R.string.error_weak_password
        is FirebaseNetworkException -> R.string.error_network
        is FirebaseTooManyRequestsException -> R.string.error_too_many_requests
        else -> R.string.error_unknown
    }
}
