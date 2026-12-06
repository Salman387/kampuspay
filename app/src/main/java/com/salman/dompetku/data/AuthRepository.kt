package com.salman.dompetku.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.google.firebase.auth.UserProfileChangeRequest

/**
 * Satu-satunya tempat yang bicara langsung ke Firebase untuk urusan akun.
 * Dokumen profil disimpan di koleksi "users/{uid}".
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val isLoggedIn: Boolean
        get() = auth.currentUser != null

    suspend fun login(email: String, password: String) {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: return
        // Jaga-jaga: akun ada tetapi dokumen profil gagal dibuat saat registrasi.
        ensureProfile(user.uid, user.displayName.orEmpty(), email)
    }

    suspend fun register(name: String, email: String, password: String) {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: return

        // Simpan nama ke profil Auth supaya user.displayName tidak kosong.
        val update = UserProfileChangeRequest.Builder()
            .setDisplayName(name)
            .build()
        user.updateProfile(update).await()

        createProfile(user.uid, name, email)
    }

    fun logout() {
        auth.signOut()
    }

    /** Ubah nama di profil Auth sekaligus di dokumen users/{uid}. */
    suspend fun updateName(name: String) {
        val user = checkNotNull(auth.currentUser) { "Belum login" }
        val update = UserProfileChangeRequest.Builder().setDisplayName(name).build()
        user.updateProfile(update).await()
        db.collection(USERS).document(user.uid).update("name", name).await()
    }

    private suspend fun ensureProfile(uid: String, name: String, email: String) {
        val doc = db.collection(USERS).document(uid)
        if (!doc.get().await().exists()) {
            createProfile(uid, name, email)
        }
    }

    private suspend fun createProfile(uid: String, name: String, email: String) {
        val profile = hashMapOf(
            "name" to name,
            "email" to email,
            "balance" to 0L, // saldo simulasi, satuan rupiah
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection(USERS).document(uid).set(profile).await()
    }

    companion object {
        const val USERS = "users"
    }
}
