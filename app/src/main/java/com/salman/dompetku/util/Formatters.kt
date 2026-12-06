package com.salman.dompetku.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

object Formatters {
    private val localeId = Locale("id", "ID")

    /** 150000 -> "Rp150.000" */
    fun rupiah(amount: Long): String =
        NumberFormat.getCurrencyInstance(localeId).apply {
            maximumFractionDigits = 0
        }.format(amount)

    /** Timestamp -> "11 Nov 2026, 14:30" */
    fun tanggal(ts: Timestamp?): String {
        if (ts == null) return "Menyimpan..."
        return SimpleDateFormat("dd MMM yyyy, HH:mm", localeId).format(ts.toDate())
    }

    /** Timestamp -> "4 November 2026" (untuk judul kelompok) */
    fun hari(ts: Timestamp?): String =
        SimpleDateFormat("d MMMM yyyy", localeId).format(ts?.toDate() ?: java.util.Date())

    /** Timestamp -> "09.12" */
    fun jam(ts: Timestamp?): String =
        if (ts == null) "Menyimpan..." else SimpleDateFormat("HH.mm", localeId).format(ts.toDate())
}