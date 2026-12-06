package com.salman.dompetku

import android.app.Application
import com.salman.dompetku.util.ThemePrefs
import com.salman.dompetku.util.TransactionNotifier

class DompetKuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemePrefs.apply(this)
        TransactionNotifier.createChannel(this)
    }
}