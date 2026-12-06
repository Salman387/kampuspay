package com.salman.dompetku.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.journeyapps.barcodescanner.BarcodeCallback
import com.salman.dompetku.R
import com.salman.dompetku.databinding.FragmentSendBinding
import com.salman.dompetku.util.Formatters
import kotlinx.coroutines.launch

class SendFragment : Fragment() {

    private var _b: FragmentSendBinding? = null
    private val b get() = _b!!
    private val main: MainViewModel by activityViewModels()
    private val viewModel: SendViewModel by viewModels()

    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startScan()
            } else {
                toast("Izin kamera ditolak. Gunakan input manual.")
                _b?.toggleMode?.check(R.id.btnModeManual)
            }
        }

    private val scanCallback = BarcodeCallback { result ->
        result.text?.let { onScanResult(it) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentSendBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        b.toggleMode.check(R.id.btnModeManual)
        b.toggleMode.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            if (id == R.id.btnModeScan) {
                b.cardScan.isVisible = true
                if (hasCameraPermission()) startScan()
                else cameraPermission.launch(Manifest.permission.CAMERA)
            } else {
                stopScan()
                b.cardScan.isVisible = false
            }
        }

        b.etRecipient.doOnTextChanged { _, _, _, _ -> b.tilRecipient.helperText = null }
        b.btnSend.setOnClickListener { submit() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    main.balance.collect {
                        b.tvBalance.text = "Saldo: ${Formatters.rupiah(it)}"
                    }
                }
                launch { viewModel.busy.collect { b.btnSend.isEnabled = !it } }
                launch { viewModel.events.collect { handle(it) } }
            }
        }
    }

    // --- Kamera ---

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    private fun startScan() {
        val view = _b?.barcodeView ?: return
        view.setStatusText("Arahkan kamera ke QR KampusPay")
        view.decodeSingle(scanCallback)
        view.resume()
    }

    private fun stopScan() {
        _b?.barcodeView?.pause()
    }

    private fun onScanResult(text: String) {
        val prefix = "kampuspay:"
        if (!text.startsWith(prefix)) {
            toast("QR ini bukan QR KampusPay")
            // Beri jeda supaya QR yang sama tidak langsung terbaca berulang.
            _b?.barcodeView?.postDelayed({
                val v = _b?.barcodeView
                if (v != null && _b?.cardScan?.isVisible == true) v.decodeSingle(scanCallback)
            }, 1500)
            return
        }
        stopScan()
        viewModel.onScanned(text.removePrefix(prefix).trim())
    }

    override fun onResume() {
        super.onResume()
        if (_b?.cardScan?.isVisible == true && hasCameraPermission()) _b?.barcodeView?.resume()
    }

    override fun onPause() {
        _b?.barcodeView?.pause()
        super.onPause()
    }

    // --- Form ---

    private fun submit() {
        val recipient = b.etRecipient.text.toString().trim()
        val amount = b.etAmount.text.toString().toLongOrNull() ?: 0L
        val note = b.etNote.text.toString().trim()
        val balance = main.balance.value

        b.tilRecipient.error = if (recipient.isEmpty()) "Isi email atau ID penerima" else null
        b.tilAmount.error = when {
            amount <= 0L -> "Nominal harus lebih dari 0"
            amount > balance -> "Saldo tidak cukup"
            else -> null
        }
        if (b.tilRecipient.error != null || b.tilAmount.error != null) return

        viewModel.prepare(recipient, amount, note)
    }

    private fun handle(event: SendEvent) {
        when (event) {
            is SendEvent.Message -> {
                toast(event.text)
                // Kalau kamera sedang dipakai, lanjutkan memindai setelah pesan galat.
                if (_b?.cardScan?.isVisible == true && hasCameraPermission()) {
                    _b?.barcodeView?.postDelayed({ startScan() }, 1500)
                }
            }
            is SendEvent.Scanned -> {
                b.toggleMode.check(R.id.btnModeManual)
                b.etRecipient.setText(event.to.uid)
                b.tilRecipient.helperText = "Penerima: ${event.to.name}"
                b.tilRecipient.error = null
                b.etAmount.requestFocus()
                toast("QR terbaca. Isi nominal lalu kirim.")
            }
            is SendEvent.Confirm -> MaterialAlertDialogBuilder(requireContext())
                .setTitle("Kirim uang?")
                .setMessage("Kirim ${Formatters.rupiah(event.amount)} ke ${event.to.name}?")
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton("Kirim") { _, _ ->
                    viewModel.send(event.to, event.amount, event.note)
                }
                .show()
            SendEvent.Done -> {
                toast("Transfer berhasil")
                b.etRecipient.text?.clear()
                b.etAmount.text?.clear()
                b.etNote.text?.clear()
            }
        }
    }

    private fun toast(msg: String) {
        context?.let { Toast.makeText(it, msg, Toast.LENGTH_SHORT).show() }
    }

    override fun onDestroyView() {
        _b?.barcodeView?.pause()
        _b = null
        super.onDestroyView()
    }
}