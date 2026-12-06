package com.salman.dompetku.util

import android.util.Patterns

object Validators {
    const val MIN_PASSWORD = 6

    fun isValidEmail(email: String): Boolean =
        Patterns.EMAIL_ADDRESS.matcher(email).matches()
}
