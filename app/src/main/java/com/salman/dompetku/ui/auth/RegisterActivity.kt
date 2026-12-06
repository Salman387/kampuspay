package com.salman.dompetku.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.salman.dompetku.R
import com.salman.dompetku.databinding.ActivityRegisterBinding
import com.salman.dompetku.ui.main.MainActivity
import com.salman.dompetku.util.Validators

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.btnGoLogin.setOnClickListener { finish() }

        viewModel.state.observe(this) { render(it) }
    }

    private fun attemptRegister() {
        val name = binding.etName.text?.toString().orEmpty().trim()
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirm.text?.toString().orEmpty()

        binding.tilName.error =
            if (name.isEmpty()) getString(R.string.error_name_empty) else null
        binding.tilEmail.error = when {
            email.isEmpty() -> getString(R.string.error_email_empty)
            !Validators.isValidEmail(email) -> getString(R.string.error_email_invalid)
            else -> null
        }
        binding.tilPassword.error = when {
            password.isEmpty() -> getString(R.string.error_password_empty)
            password.length < Validators.MIN_PASSWORD -> getString(R.string.error_password_short)
            else -> null
        }
        binding.tilConfirm.error =
            if (confirm != password) getString(R.string.error_password_mismatch) else null

        val hasError = listOf(
            binding.tilName, binding.tilEmail, binding.tilPassword, binding.tilConfirm
        ).any { it.error != null }
        if (hasError) return

        viewModel.register(name, email, password)
    }

    private fun render(state: AuthState) {
        val loading = state is AuthState.Loading
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnRegister.text = if (loading) "" else getString(R.string.action_register)
        binding.btnRegister.isEnabled = !loading
        binding.btnGoLogin.isEnabled = !loading

        when (state) {
            is AuthState.Success -> {
                // Firebase otomatis login setelah akun dibuat.
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
            is AuthState.Error -> {
                Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
                viewModel.consumeState()
            }
            else -> Unit
        }
    }
}
