package com.salman.dompetku.ui.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.salman.dompetku.R
import com.salman.dompetku.data.Transaksi
import com.salman.dompetku.databinding.ItemHistoryHeaderBinding
import com.salman.dompetku.databinding.ItemTransactionBinding
import com.salman.dompetku.util.Formatters

class HistoryAdapter(
    private val onClick: (Transaksi) -> Unit
) : ListAdapter<HistoryRow, RecyclerView.ViewHolder>(DIFF) {

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is HistoryRow.Header -> TYPE_HEADER
        is HistoryRow.Item -> TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderVH(ItemHistoryHeaderBinding.inflate(inflater, parent, false))
        } else {
            ItemVH(ItemTransactionBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is HistoryRow.Header -> (holder as HeaderVH).bind(row)
            is HistoryRow.Item -> (holder as ItemVH).bind(row.tx)
        }
    }

    inner class HeaderVH(private val b: ItemHistoryHeaderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(h: HistoryRow.Header) {
            b.tvHeader.text = h.label
        }
    }

    inner class ItemVH(private val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(t: Transaksi) {
            val isIncome = t.effect > 0
            val sign = if (isIncome) "+" else "-"
            val color = if (isIncome) R.color.income else R.color.expense

            b.tvTitle.text = t.title
            b.tvDate.text = "${Formatters.jam(t.createdAt)} · Berhasil"
            b.tvAmount.text = sign + Formatters.rupiah(t.amount)
            b.tvAmount.setTextColor(ContextCompat.getColor(b.root.context, color))

            b.tvNote.text = t.note
            b.tvNote.visibility = if (t.note.isBlank()) View.GONE else View.VISIBLE

            b.root.setOnClickListener { onClick(t) }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1

        private val DIFF = object : DiffUtil.ItemCallback<HistoryRow>() {
            override fun areItemsTheSame(a: HistoryRow, b: HistoryRow) = when {
                a is HistoryRow.Header && b is HistoryRow.Header -> a.label == b.label
                a is HistoryRow.Item && b is HistoryRow.Item -> a.tx.id == b.tx.id
                else -> false
            }

            override fun areContentsTheSame(a: HistoryRow, b: HistoryRow) = a == b
        }
    }
}