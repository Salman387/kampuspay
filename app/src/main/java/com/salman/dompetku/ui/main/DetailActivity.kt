package com.salman.dompetku.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.salman.dompetku.R
import com.salman.dompetku.data.Transaksi
import com.salman.dompetku.databinding.ActivityDetailBinding
import com.salman.dompetku.databinding.DialogNoteBinding
import com.salman.dompetku.databinding.ItemDetailRowBinding
import com.salman.dompetku.util.Formatters
import kotlinx.coroutines.launch

class DetailActivity : AppCompatActivity() {

    private lateinit var b: ActivityDetailBinding
    private val viewModel: DetailViewModel by viewModels()
    private var current: Transaksi? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.toolbar.setNavigationOnClickListener { finish() }
        b.btnEditNote.setOnClickListener { current?.let { showNoteDialog(it) } }
        b.btnDelete.setOnClickListener { confirmDelete() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch {
                    viewModel.message.collect { msg ->
                        if (msg != null) {
                            toast(msg)
                            viewModel.messageShown()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: DetailState) {
        when (state) {
            DetailState.Loading -> Unit
            DetailState.Gone -> finish()
            is DetailState.Ready -> bind(state.tx)
        }
    }

    private fun bind(tx: Transaksi) {
        current = tx
        val income = tx.effect > 0
        b.tvAmount.text = (if (income) "+" else "-") + Formatters.rupiah(tx.amount)
        b.tvAmount.setTextColor(
            ContextCompat.getColor(this, if (income) R.color.income else R.color.expense)
        )

        b.layoutRows.removeAllViews()
        addRow("Jenis", jenis(tx))
        addRow(if (income) "Sumber" else "Tujuan", target(tx))
        addRow("Tanggal", Formatters.tanggal(tx.createdAt))
        addRow("ID transaksi", "TRX-" + tx.id.take(8).uppercase())
        addRow("Catatan", tx.note.ifBlank { "-" })
    }

    private fun addRow(label: String, value: String) {
        val row = ItemDetailRowBinding.inflate(layoutInflater, b.layoutRows, false)
        row.tvLabel.text = label
        row.tvValue.text = value
        b.layoutRows.addView(row.root)
    }

    private fun jenis(tx: Transaksi) = when (tx.type) {
        Transaksi.TYPE_TOPUP -> "Top Up"
        Transaksi.TYPE_PAYMENT -> "Bayar"
        Transaksi.TYPE_TRANSFER_OUT -> "Kirim"
        Transaksi.TYPE_TRANSFER_IN -> "Terima"
        else -> tx.type
    }

    private fun target(tx: Transaksi) = when (tx.type) {
        Transaksi.TYPE_TRANSFER_OUT -> tx.title.removePrefix("Transfer ke ")
        Transaksi.TYPE_TRANSFER_IN -> tx.title.removePrefix("Transfer dari ")
        else -> tx.category.ifBlank { tx.title }
    }

    private fun showNoteDialog(tx: Transaksi) {
        val d = DialogNoteBinding.inflate(layoutInflater)
        d.etNote.setText(tx.note)
        MaterialAlertDialogBuilder(this)
            .setTitle("Edit catatan")
            .setView(d.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_save) { _, _ ->
                viewModel.saveNote(d.etNote.text.toString().trim())
            }
            .show()
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus transaksi ini?")
            .setMessage("Riwayat ini akan dihapus dan tidak bisa dikembalikan. Saldo tidak berubah.")
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton("Hapus") { _, _ ->
                toast("Transaksi dihapus")
                viewModel.delete()
            }
            .show()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    companion object {
        const val EXTRA_ID = "tx_id"

        fun intent(context: Context, id: String) =
            Intent(context, DetailActivity::class.java).putExtra(EXTRA_ID, id)
    }
}