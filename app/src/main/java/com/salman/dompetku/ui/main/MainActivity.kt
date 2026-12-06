package com.salman.dompetku.ui.main

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.salman.dompetku.R
import com.salman.dompetku.data.AuthRepository
import com.salman.dompetku.databinding.ActivityMainBinding
import com.salman.dompetku.ui.auth.LoginActivity
import kotlinx.coroutines.launch
import androidx.core.view.isVisible
import com.salman.dompetku.util.NetworkMonitor

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val repo = AuthRepository()
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (repo.currentUser == null) {
            goToLogin()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNav.setOnItemSelectedListener { item ->
            show(
                when (item.itemId) {
                    R.id.nav_history -> HistoryFragment()
                    R.id.nav_send -> SendFragment()
                    R.id.nav_profile -> ProfileFragment()
                    else -> HomeFragment()
                }
            )
            true
        }
        if (savedInstanceState == null) binding.bottomNav.selectedItemId = R.id.nav_home

        observeMessages()
    }

    fun navigateTo(itemId: Int) {
        binding.bottomNav.selectedItemId = itemId
    }

    fun goToLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun observeMessages() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.error.collect { msg ->
                        if (msg != null) {
                            toast(msg)
                            viewModel.errorShown()
                        }
                    }
                }
                launch {
                    viewModel.message.collect { msg ->
                        if (msg != null) {
                            toast(msg)
                            viewModel.messageShown()
                        }
                    }
                }
                launch {
                    NetworkMonitor.isOnline(this@MainActivity).collect { online ->
                        binding.tvOffline.isVisible = !online
                    }
                }
            }
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}