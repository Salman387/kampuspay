package com.salman.dompetku.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.salman.dompetku.R
import com.salman.dompetku.data.AuthRepository
import com.salman.dompetku.data.Transaksi
import com.salman.dompetku.databinding.FragmentHomeBinding
import com.salman.dompetku.databinding.ViewQuickActionBinding
import com.salman.dompetku.util.Formatters
import kotlinx.coroutines.launch
import com.salman.dompetku.util.ProfilePhoto

class HomeFragment : Fragment() {

    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!
    private val viewModel: MainViewModel by activityViewModels()

    private val adapter = TransactionAdapter(
        onClick = { startActivity(DetailActivity.intent(requireContext(), it.id)) },
        onLongClick = { }
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentHomeBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        val user = AuthRepository().currentUser
        val name = user?.displayName?.takeIf { it.isNotBlank() } ?: user?.email.orEmpty()
        b.tvGreeting.text = getString(R.string.main_greeting, name.substringBefore(" "))
        b.tvInitial.text = name.take(1).uppercase()
        user?.uid?.let { uid ->
            ProfilePhoto.load(requireContext(), uid)?.let { photo ->
                b.ivAvatar.setImageBitmap(photo)
                b.ivAvatar.isVisible = true
                b.tvInitial.isVisible = false
            }
        }

        b.rvRecent.layoutManager = LinearLayoutManager(requireContext())
        b.rvRecent.adapter = adapter

        addAction(R.drawable.ic_topup, "Top Up") { showForm(Transaksi.TYPE_TOPUP) }
        addAction(R.drawable.ic_send, "Kirim") { goTo(R.id.nav_send) }
        addAction(R.drawable.ic_qr, "Scan QR") { goTo(R.id.nav_send) }
        addAction(R.drawable.ic_pay, "Bayar") { showForm(Transaksi.TYPE_PAYMENT) }
        b.tvSeeAll.setOnClickListener { goTo(R.id.nav_history) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.transactions.collect { list ->
                        adapter.submitList(list.take(3))
                        b.tvEmpty.isVisible = list.isEmpty()
                    }
                }
                launch {
                    viewModel.balance.collect { b.tvBalance.text = Formatters.rupiah(it) }
                }
            }
        }
    }

    private fun addAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
        val item = ViewQuickActionBinding.inflate(layoutInflater, b.layoutActions, false)
        item.ivIcon.setImageResource(icon)
        item.tvLabel.text = label
        item.root.setOnClickListener { onClick() }
        b.layoutActions.addView(item.root)
    }

    private fun showForm(type: String) =
        TransactionDialog.show(requireContext(), null, type) { viewModel.save(null, it) }

    private fun goTo(itemId: Int) = (requireActivity() as MainActivity).navigateTo(itemId)

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}