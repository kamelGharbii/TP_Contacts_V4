package com.example.contactsv4.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copie les photos sélectionnées depuis la galerie ou la caméra vers le stockage
 * interne de l'application (`filesDir/contacts_photos`), garantissant leur persistance
 * après redémarrage de l'appareil.
 */
object ImageStorageHelper {

    private const val PHOTOS_DIR = "contacts_photos"

    suspend fun copyUriToInternalStorage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, PHOTOS_DIR).apply {
                    if (!exists()) mkdirs()
                }
                val destFile = File(dir, "contact_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destFile.absolutePath
            }.getOrNull()
        }

    fun createTempCameraFile(context: Context): File {
        val dir = File(context.cacheDir, "camera_tmp").apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "capture_${UUID.randomUUID()}.jpg")
    }

    /**
     * Décode une image depuis le disque en rééchantillonnant sa taille pour éviter
     * les erreurs de mémoire (OutOfMemoryError) avec les photos haute résolution.
     */
    fun decodeSampledBitmapFromFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        return runCatching {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) return null

            var inSampleSize = 1
            if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            BitmapFactory.decodeFile(path, decodeOptions)
        }.getOrNull()
    }
}
