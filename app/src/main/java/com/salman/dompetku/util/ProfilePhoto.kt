package com.salman.dompetku.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File

/** Foto profil disimpan di penyimpanan internal aplikasi, satu file per akun. */
object ProfilePhoto {

    private fun file(context: Context, uid: String) = File(context.filesDir, "profile_$uid.jpg")

    fun load(context: Context, uid: String): Bitmap? =
        file(context, uid).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    /** Dipotong persegi dari tengah, lalu diperkecil ke 512 x 512. */
    fun save(context: Context, uid: String, source: Bitmap) {
        val side = minOf(source.width, source.height)
        val cropped = Bitmap.createBitmap(
            source, (source.width - side) / 2, (source.height - side) / 2, side, side
        )
        val scaled = Bitmap.createScaledBitmap(cropped, 512, 512, true)
        file(context, uid).outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }

    fun delete(context: Context, uid: String) {
        file(context, uid).delete()
    }

    /** Membaca gambar dari galeri, diperkecil dan diputar sesuai orientasi foto. */
    fun decodeUri(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2

        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}