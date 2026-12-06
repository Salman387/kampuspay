package com.salman.dompetku.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TransactionRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val userRef
        get() = db.collection(AuthRepository.USERS)
            .document(checkNotNull(auth.currentUser) { "Belum login" }.uid)

    private val txRef
        get() = userRef.collection(COLLECTION)

    /** Daftar transaksi terbaru di atas, otomatis diperbarui saat data berubah. */
    fun observe(): Flow<List<Transaksi>> = callbackFlow {
        val reg = txRef
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                trySend(snap?.toObjects(Transaksi::class.java).orEmpty())
            }
        awaitClose { reg.remove() }
    }

    /** Saldo terbaru dari dokumen users/{uid}, diperbarui otomatis. */
    fun observeBalance(): Flow<Long> = callbackFlow {
        val reg = userRef.addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            trySend(snap?.getLong("balance") ?: 0L)
        }
        awaitClose { reg.remove() }
    }

    suspend fun add(t: Transaksi) {
        val ref = txRef.document()
        val batch = db.batch()
        batch.set(
            ref,
            hashMapOf(
                "type" to t.type,
                "title" to t.title,
                "category" to t.category,
                "amount" to t.amount,
                "note" to t.note,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(userRef, "balance", FieldValue.increment(t.effect))
        batch.commit().await()
    }

    suspend fun update(old: Transaksi, new: Transaksi) {
        val batch = db.batch()
        batch.update(
            txRef.document(old.id),
            mapOf(
                "type" to new.type,
                "title" to new.title,
                "category" to new.category,
                "amount" to new.amount,
                "note" to new.note
            )
        )
        batch.update(userRef, "balance", FieldValue.increment(new.effect - old.effect))
        batch.commit().await()
    }

    /** Satu transaksi, null kalau dokumennya tidak ada (misalnya sudah dihapus). */
    fun observeOne(id: String): Flow<Transaksi?> = callbackFlow {
        val reg = txRef.document(id).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            trySend(snap?.toObject(Transaksi::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun updateNote(id: String, note: String) {
        txRef.document(id).update("note", note).await()
    }

    /** Menghapus riwayat saja. Saldo tidak berubah. */
    suspend fun deleteHistory(id: String) {
        txRef.document(id).delete().await()
    }

    suspend fun findUserByEmail(email: String): Recipient? {
        val doc = db.collection(AuthRepository.USERS)
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull() ?: return null
        return Recipient(
            uid = doc.id,
            name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: email
        )
    }

    suspend fun findUserByUid(uid: String): Recipient? {
        val doc = db.collection(AuthRepository.USERS).document(uid).get().await()
        if (!doc.exists()) return null
        return Recipient(
            uid = doc.id,
            name = doc.getString("name")?.takeIf { it.isNotBlank() }
                ?: doc.getString("email").orEmpty().ifBlank { "Pengguna" }
        )
    }

    suspend fun transfer(to: Recipient, amount: Long, note: String) {
        val me = checkNotNull(auth.currentUser) { "Belum login" }
        require(to.uid != me.uid) { "Tidak bisa transfer ke diri sendiri" }
        val myName = me.displayName?.takeIf { it.isNotBlank() } ?: me.email.orEmpty()

        val toRef = db.collection(AuthRepository.USERS).document(to.uid)
        val batch = db.batch()

        batch.set(
            txRef.document(),
            hashMapOf(
                "type" to Transaksi.TYPE_TRANSFER_OUT,
                "title" to "Transfer ke ${to.name}",
                "category" to "Transfer",
                "amount" to amount,
                "note" to note,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(userRef, "balance", FieldValue.increment(-amount))

        batch.set(
            toRef.collection(COLLECTION).document(),
            hashMapOf(
                "type" to Transaksi.TYPE_TRANSFER_IN,
                "title" to "Transfer dari $myName",
                "category" to "Transfer",
                "amount" to amount,
                "note" to note,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(toRef, "balance", FieldValue.increment(amount))

        batch.commit().await()
    }

    companion object {
        const val COLLECTION = "transactions"
    }
}

data class Recipient(val uid: String, val name: String)