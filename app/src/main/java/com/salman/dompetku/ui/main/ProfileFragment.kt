package com.salman.dompetku.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.salman.dompetku.R
import com.salman.dompetku.data.AuthRepository
import com.salman.dompetku.databinding.DialogEditNameBinding
import com.salman.dompetku.databinding.FragmentProfileBinding
import com.salman.dompetku.util.ProfilePhoto
import com.salman.dompetku.util.ThemePrefs
import kotlinx.coroutines.launch
import com.salman.dompetku.util.TransactionNotifier

class ProfileFragment : Fragment() {

    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!
    private val repo = AuthRepository()

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val ctx = context ?: return@registerForActivityResult
            if (uri != null) ProfilePhoto.decodeUri(ctx, uri)?.let { savePhoto(it) }
        }

    private val takePhoto =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            if (bitmap != null) savePhoto(bitmap)
        }

    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) takePhoto.launch(null)
            else toast("Izin kamera ditolak. Pilih foto dari galeri.")
        }

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val ctx = context ?: return@registerForActivityResult
            TransactionNotifier.setEnabled(ctx, granted)
            if (!granted) {
                _b?.switchNotif?.isChecked = false
                toast("Izin notifikasi ditolak. Aktifkan lewat Pengaturan HP.")
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _b = FragmentProfileBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        bindUser()
        showPhoto()

        b.cardPhoto.setOnClickListener { showPhotoMenu() }
        b.rowEdit.setOnClickListener { showEditProfile() }
        b.rowQr.setOnClickListener {
            repo.currentUser?.let { MyQrDialog.show(requireContext(), it.uid, displayName()) }
        }
        b.rowAbout.setOnClickListener { showAbout() }
        b.btnLogout.setOnClickListener { confirmLogout() }

        b.switchNotif.isChecked = TransactionNotifier.isEnabled(requireContext()) &&
                TransactionNotifier.canPost(requireContext())
        b.switchNotif.setOnCheckedChangeListener { _, checked ->
            val ctx = requireContext()
            when {
                !checked -> TransactionNotifier.setEnabled(ctx, false)
                TransactionNotifier.canPost(ctx) -> TransactionNotifier.setEnabled(ctx, true)
                else -> notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        b.rowNotif.setOnClickListener { b.switchNotif.toggle() }

        // Atur posisi saklar dulu, baru pasang pendengarnya.
        b.switchDark.isChecked = isNight()
        b.switchDark.setOnCheckedChangeListener { _, checked ->
            ThemePrefs.setDark(requireContext(), checked)
        }
        b.rowDark.setOnClickListener { b.switchDark.toggle() }
    }

    private fun isNight() =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

    private fun displayName(): String {
        val user = repo.currentUser
        return user?.displayName?.takeIf { it.isNotBlank() } ?: user?.email.orEmpty()
    }

    private fun bindUser() {
        val name = displayName()
        b.tvName.text = name
        b.tvEmail.text = repo.currentUser?.email.orEmpty()
        b.tvInitial.text = name.take(1).uppercase()
    }

    // --- Foto ---

    private fun showPhoto() {
        val uid = repo.currentUser?.uid ?: return
        val bitmap = ProfilePhoto.load(requireContext(), uid)
        b.ivPhoto.setImageBitmap(bitmap)
        b.ivPhoto.isVisible = bitmap != null
        b.tvInitial.isVisible = bitmap == null
    }

    private fun savePhoto(bitmap: android.graphics.Bitmap) {
        val ctx = context ?: return
        val uid = repo.currentUser?.uid ?: return
        ProfilePhoto.save(ctx, uid, bitmap)
        if (_b != null) showPhoto()
    }

    private fun showPhotoMenu() {
        val hasPhoto = b.ivPhoto.isVisible
        val items = mutableListOf("Ambil foto", "Pilih dari galeri")
        if (hasPhoto) items += "Hapus foto"

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Foto profil")
            .setItems(items.toTypedArray()) { _, which ->
                when (which) {
                    0 -> openCamera()
                    1 -> pickImage.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                    else -> {
                        repo.currentUser?.let { ProfilePhoto.delete(requireContext(), it.uid) }
                        showPhoto()
                    }
                }
            }
            .show()
    }

    private fun openCamera() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) takePhoto.launch(null) else cameraPermission.launch(Manifest.permission.CAMERA)
    }

    // --- Edit profil ---

    private fun showEditProfile() {
        val d = DialogEditNameBinding.inflate(layoutInflater)
        d.etName.setText(repo.currentUser?.displayName.orEmpty())

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit profil")
            .setView(d.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_save, null) // diatur di bawah agar tidak menutup otomatis
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = d.etName.text.toString().trim()
                if (name.isEmpty()) {
                    d.tilName.error = getString(R.string.error_name_empty)
                    return@setOnClickListener
                }
                saveName(name)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun saveName(name: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repo.updateName(name)
                if (_b != null) bindUser()
                toast("Profil diperbarui")
            } catch (e: Exception) {
                toast(
                    if (e.message?.contains("PERMISSION_DENIED") == true)
                        "Gagal menyimpan. Pastikan aturan Firestore terbaru sudah di-Publish."
                    else e.message ?: "Gagal memperbarui profil"
                )
            }
        }
    }

    // --- Tentang dan keluar ---

    private fun showAbout() {
        val ctx = requireContext()
        val version = try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        } catch (e: Exception) {
            "1.0"
        }
        val appName = getString(R.string.app_name)

        MaterialAlertDialogBuilder(ctx)
            .setTitle("Tentang $appName")
            .setMessage(
                "$appName adalah e-wallet simulasi.\n" +
                        "Versi $version\n\n" +
                        "Saldo dan transaksi hanya simulasi, bukan uang asli.\n" +
                        "Dibuat untuk UAS Mobile Programming dengan Kotlin dan Firebase."
            )
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_confirm_title)
            .setMessage(R.string.logout_confirm_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_logout_confirm) { _, _ ->
                repo.logout()
                (requireActivity() as MainActivity).goToLogin()
            }
            .show()
    }

    private fun toast(msg: String) {
        context?.let { Toast.makeText(it, msg, Toast.LENGTH_SHORT).show() }
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}