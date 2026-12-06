package com.salman.dompetku.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.salman.dompetku.R
import com.salman.dompetku.databinding.ActivityLoginBinding
import com.salman.dompetku.ui.main.MainActivity
import com.salman.dompetku.util.Validators

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sesi tersimpan: kalau sudah login, langsung ke halaman utama.
        if (viewModel.isLoggedIn) {
            goToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        viewModel.state.observe(this) { render(it) }
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()

        binding.tilEmail.error = when {
            email.isEmpty() -> getString(R.string.error_email_empty)
            !Validators.isValidEmail(email) -> getString(R.string.error_email_invalid)
            else -> null
        }
        binding.tilPassword.error =
            if (password.isEmpty()) getString(R.string.error_password_empty) else null

        if (binding.tilEmail.error != null || binding.tilPassword.error != null) return
        viewModel.login(email, password)
    }

    private fun render(state: AuthState) {
        val loading = state is AuthState.Loading
        binding.progress.visibility = if (loading) android.view.View.VISIBLE else android.view.View.GONE
        binding.btnLogin.text = if (loading) "" else getString(R.string.action_login)
        binding.btnLogin.isEnabled = !loading
        binding.btnGoRegister.isEnabled = !loading

        when (state) {
            is AuthState.Success -> goToMain()
            is AuthState.Error -> {
                Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
                viewModel.consumeState()
            }
            else -> Unit
        }
    }

    private fun goToMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
