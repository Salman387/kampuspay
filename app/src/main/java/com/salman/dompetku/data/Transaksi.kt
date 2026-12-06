package com.salman.dompetku.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude

data class Transaksi(
    @DocumentId val id: String = "",
    val type: String = TYPE_TOPUP,
    val title: String = "",
    val category: String = "",
    val amount: Long = 0L,
    val note: String = "",
    val createdAt: Timestamp? = null
) {
    /** Pengaruh ke saldo: positif untuk saldo masuk, negatif untuk saldo keluar. */
    @get:Exclude
    val effect: Long
        get() = if (type == TYPE_TOPUP || type == TYPE_TRANSFER_IN) amount else -amount

    companion object {
        const val TYPE_TOPUP = "topup"
        const val TYPE_PAYMENT = "payment"
        const val TYPE_TRANSFER_IN = "transfer_in"
        const val TYPE_TRANSFER_OUT = "transfer_out"
    }
}