package com.salman.dompetku.ui.main

import android.content.Context
import android.view.LayoutInflater
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.salman.dompetku.databinding.DialogMyQrBinding

object MyQrDialog {

    fun show(context: Context, uid: String, name: String) {
        val b = DialogMyQrBinding.inflate(LayoutInflater.from(context))
        b.ivQr.setImageBitmap(
            BarcodeEncoder().encodeBitmap("kampuspay:$uid", BarcodeFormat.QR_CODE, 720, 720)
        )
        b.tvName.text = name

        MaterialAlertDialogBuilder(context)
            .setTitle("QR KampusPay saya")
            .setView(b.root)
            .setPositiveButton("Tutup", null)
            .show()
    }
}