package com.salman.dompetku.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.salman.dompetku.R
import com.salman.dompetku.data.Transaksi
import com.salman.dompetku.databinding.ItemTransactionBinding
import com.salman.dompetku.util.Formatters

class TransactionAdapter(
    private val onClick: (Transaksi) -> Unit,
    private val onLongClick: (Transaksi) -> Unit
) : ListAdapter<Transaksi, TransactionAdapter.VH>(DIFF) {

    inner class VH(private val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(t: Transaksi) {
            val isIncome = t.effect > 0
            val sign = if (isIncome) "+" else "-"
            val color = if (isIncome) R.color.income else R.color.expense

            b.tvTitle.text = t.title
            b.tvDate.text = Formatters.tanggal(t.createdAt)
            b.tvAmount.text = sign + Formatters.rupiah(t.amount)
            b.tvAmount.setTextColor(ContextCompat.getColor(b.root.context, color))

            b.tvNote.text = t.note
            b.tvNote.visibility =
                if (t.note.isBlank()) android.view.View.GONE else android.view.View.VISIBLE

            b.root.setOnClickListener { onClick(t) }
            b.root.setOnLongClickListener {
                onLongClick(t)
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Transaksi>() {
            override fun areItemsTheSame(a: Transaksi, b: Transaksi) = a.id == b.id
            override fun areContentsTheSame(a: Transaksi, b: Transaksi) = a == b
        }
    }
}