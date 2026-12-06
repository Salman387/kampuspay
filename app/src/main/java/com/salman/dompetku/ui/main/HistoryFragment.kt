package com.salman.dompetku.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.salman.dompetku.R
import com.salman.dompetku.databinding.FragmentHistoryBinding
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class HistoryFragment : Fragment() {

    private var _b: FragmentHistoryBinding? = null
    private val b get() = _b!!
    private val viewModel: MainViewModel by activityViewModels()

    private val adapter = HistoryAdapter(
        onClick = { startActivity(DetailActivity.intent(requireContext(), it.id)) }
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentHistoryBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        b.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        b.rvHistory.adapter = adapter

        // Pulihkan pilihan terakhir saat tab dibuka lagi.
        b.etSearch.setText(viewModel.query.value)
        b.chipGroup.check(chipFor(viewModel.filter.value))

        b.etSearch.doOnTextChanged { text, _, _, _ -> viewModel.setQuery(text?.toString().orEmpty()) }
        b.chipGroup.setOnCheckedStateChangeListener { _, ids ->
            viewModel.setFilter(
                when (ids.firstOrNull()) {
                    R.id.chipTopUp -> HistoryFilter.TOPUP
                    R.id.chipTransfer -> HistoryFilter.TRANSFER
                    R.id.chipPay -> HistoryFilter.PAY
                    else -> HistoryFilter.ALL
                }
            )
        }
        b.btnSort.setOnClickListener { showSortMenu() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(viewModel.history, viewModel.loaded) { rows, loaded -> rows to loaded }
                        .collect { (rows, loaded) ->
                            adapter.submitList(rows)
                            b.progress.isVisible = !loaded
                            b.tvEmpty.isVisible = loaded && rows.isEmpty()
                        }
                }
                launch {
                    viewModel.sort.collect { b.btnSort.text = "Urutkan: ${it.label}" }
                }
            }
        }
    }

    private fun chipFor(f: HistoryFilter) = when (f) {
        HistoryFilter.ALL -> R.id.chipAll
        HistoryFilter.TOPUP -> R.id.chipTopUp
        HistoryFilter.TRANSFER -> R.id.chipTransfer
        HistoryFilter.PAY -> R.id.chipPay
    }

    private fun showSortMenu() {
        val menu = PopupMenu(requireContext(), b.btnSort)
        HistorySort.values().forEachIndexed { i, s -> menu.menu.add(0, i, i, s.label) }
        menu.setOnMenuItemClickListener {
            viewModel.setSort(HistorySort.values()[it.itemId])
            true
        }
        menu.show()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}