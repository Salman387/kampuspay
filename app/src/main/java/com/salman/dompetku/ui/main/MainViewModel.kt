package com.salman.dompetku.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.salman.dompetku.data.TransactionRepository
import com.salman.dompetku.data.Transaksi
import com.salman.dompetku.util.Formatters
import com.salman.dompetku.util.TransactionNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = TransactionRepository()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** false sampai data pertama dari Firestore tiba. */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    // Untuk mendeteksi transfer masuk yang baru tiba.
    private val seenIds = HashSet<String>()
    private var firstLoad = true

    /** Eagerly: tetap dipantau selama ViewModel hidup, juga saat aplikasi di latar. */
    val transactions: StateFlow<List<Transaksi>> = repo.observe()
        .onEach {
            checkNewIncoming(it)
            _loaded.value = true
        }
        .catch {
            _error.value = it.message
            _loaded.value = true
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val balance: StateFlow<Long> = repo.observeBalance()
        .catch { _error.value = it.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private fun checkNewIncoming(list: List<Transaksi>) {
        if (firstLoad) {
            list.forEach { seenIds += it.id }
            firstLoad = false
            return
        }
        val now = System.currentTimeMillis()
        list.filter { it.id !in seenIds }.forEach { tx ->
            seenIds += tx.id
            val created = tx.createdAt?.toDate()?.time ?: return@forEach
            val isRecent = now - created < RECENT_MS
            if (tx.type == Transaksi.TYPE_TRANSFER_IN && isRecent) {
                TransactionNotifier.notifyIncoming(getApplication(), tx)
            }
        }
    }

    // --- Riwayat: cari, filter, urut ---

    private val _query = MutableStateFlow("")
    private val _filter = MutableStateFlow(HistoryFilter.ALL)
    private val _sort = MutableStateFlow(HistorySort.NEWEST)

    val query: StateFlow<String> = _query.asStateFlow()
    val filter: StateFlow<HistoryFilter> = _filter.asStateFlow()
    val sort: StateFlow<HistorySort> = _sort.asStateFlow()

    val history: StateFlow<List<HistoryRow>> =
        combine(transactions, _query, _filter, _sort) { list, q, f, s ->
            buildHistory(list, q, f, s)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(q: String) { _query.value = q }
    fun setFilter(f: HistoryFilter) { _filter.value = f }
    fun setSort(s: HistorySort) { _sort.value = s }

    // --- Pesan dan simpan ---

    fun errorShown() { _error.value = null }
    fun messageShown() { _message.value = null }

    /** old == null untuk tambah baru. Saldo tidak boleh menjadi negatif. */
    fun save(old: Transaksi?, new: Transaksi) {
        val newBalance = balance.value + new.effect - (old?.effect ?: 0L)
        if (newBalance < 0L) {
            _error.value = "Saldo tidak cukup untuk transaksi ini"
            return
        }
        viewModelScope.launch {
            try {
                if (old == null) repo.add(new) else repo.update(old, new)
                _message.value = "Transaksi disimpan"
            } catch (e: Exception) {
                _error.value = e.message ?: "Gagal menyimpan transaksi"
            }
        }
    }

    private companion object {
        const val RECENT_MS = 10 * 60 * 1000L
    }
}

private fun buildHistory(
    list: List<Transaksi>,
    query: String,
    filter: HistoryFilter,
    sort: HistorySort
): List<HistoryRow> {
    val key = query.trim().lowercase()

    val filtered = list.filter { t ->
        val typeOk = when (filter) {
            HistoryFilter.ALL -> true
            HistoryFilter.TOPUP -> t.type == Transaksi.TYPE_TOPUP
            HistoryFilter.PAY -> t.type == Transaksi.TYPE_PAYMENT
            HistoryFilter.TRANSFER ->
                t.type == Transaksi.TYPE_TRANSFER_IN || t.type == Transaksi.TYPE_TRANSFER_OUT
        }
        val textOk = key.isEmpty() ||
                t.title.lowercase().contains(key) ||
                t.note.lowercase().contains(key) ||
                t.category.lowercase().contains(key)
        typeOk && textOk
    }

    // createdAt null = baru dikirim ke server, dianggap paling baru.
    fun time(t: Transaksi) = t.createdAt?.seconds ?: Long.MAX_VALUE

    val sorted = when (sort) {
        HistorySort.NEWEST -> filtered.sortedByDescending { time(it) }
        HistorySort.OLDEST -> filtered.sortedBy { time(it) }
        HistorySort.AMOUNT_DESC -> filtered.sortedByDescending { it.amount }
        HistorySort.AMOUNT_ASC -> filtered.sortedBy { it.amount }
    }

    // Judul tanggal hanya masuk akal kalau diurut berdasarkan tanggal.
    if (sort == HistorySort.AMOUNT_DESC || sort == HistorySort.AMOUNT_ASC) {
        return sorted.map { HistoryRow.Item(it) }
    }

    val rows = mutableListOf<HistoryRow>()
    sorted.groupBy { Formatters.hari(it.createdAt) }.forEach { (label, items) ->
        rows += HistoryRow.Header(label)
        items.forEach { rows += HistoryRow.Item(it) }
    }
    return rows
}