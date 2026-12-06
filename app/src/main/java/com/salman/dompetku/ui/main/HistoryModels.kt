package com.salman.dompetku.ui.main

import com.salman.dompetku.data.Transaksi

sealed class HistoryRow {
    data class Header(val label: String) : HistoryRow()
    data class Item(val tx: Transaksi) : HistoryRow()
}

enum class HistoryFilter { ALL, TOPUP, TRANSFER, PAY }

enum class HistorySort(val label: String) {
    NEWEST("Terbaru"),
    OLDEST("Terlama"),
    AMOUNT_DESC("Nominal terbesar"),
    AMOUNT_ASC("Nominal terkecil")
}