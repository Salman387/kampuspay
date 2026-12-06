package com.salman.dompetku.ui.main

import android.content.Context
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.salman.dompetku.R
import com.salman.dompetku.data.Transaksi
import com.salman.dompetku.databinding.DialogTransactionBinding

object TransactionDialog {

    private val topUpMethods = listOf("Transfer Bank", "Minimarket", "Kartu Debit", "Loket Kampus")
    private val payCategories = listOf("Kantin", "UKT", "Fotokopi", "Parkir", "Perpustakaan", "Lainnya")

    /** old == null berarti transaksi baru dengan jenis defaultType, selain itu mengubah yang ada. */
    fun show(context: Context, old: Transaksi?, defaultType: String, onSave: (Transaksi) -> Unit) {
        val b = DialogTransactionBinding.inflate(LayoutInflater.from(context))
        val startType = old?.type ?: defaultType

        fun isPay() = b.toggleType.checkedButtonId == R.id.btnPay

        fun refreshDropdown(keep: String?) {
            val items = if (isPay()) payCategories else topUpMethods
            b.actCategory.setAdapter(
                ArrayAdapter(context, android.R.layout.simple_list_item_1, items)
            )
            b.actCategory.setText(if (keep != null && keep in items) keep else "", false)
            b.tilCategory.hint = context.getString(
                if (isPay()) R.string.hint_category_pay else R.string.hint_category_topup
            )
            b.tilCategory.error = null
        }

        b.toggleType.check(if (startType == Transaksi.TYPE_PAYMENT) R.id.btnPay else R.id.btnTopUp)
        refreshDropdown(old?.category)
        b.toggleType.addOnButtonCheckedListener { _, _, isChecked ->
            if (isChecked) refreshDropdown(null)
        }

        old?.let {
            b.etAmount.setText(it.amount.toString())
            b.etNote.setText(it.note)
        }

        val titleRes = when {
            old != null -> R.string.dialog_edit_title
            startType == Transaksi.TYPE_PAYMENT -> R.string.dialog_pay_title
            else -> R.string.dialog_topup_title
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(titleRes)
            .setView(b.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_save, null) // diatur di bawah agar tidak menutup otomatis
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val category = b.actCategory.text.toString().trim()
                val amount = b.etAmount.text.toString().toLongOrNull() ?: 0L

                b.tilCategory.error =
                    if (category.isEmpty()) context.getString(R.string.error_category_empty) else null
                b.tilAmount.error =
                    if (amount <= 0L) context.getString(R.string.error_amount_invalid) else null
                if (category.isEmpty() || amount <= 0L) return@setOnClickListener

                val type = if (isPay()) Transaksi.TYPE_PAYMENT else Transaksi.TYPE_TOPUP
                val title = if (isPay()) "Bayar $category" else "Top Up via $category"

                onSave(
                    Transaksi(
                        id = old?.id.orEmpty(),
                        type = type,
                        title = title,
                        category = category,
                        amount = amount,
                        note = b.etNote.text.toString().trim(),
                        createdAt = old?.createdAt
                    )
                )
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}