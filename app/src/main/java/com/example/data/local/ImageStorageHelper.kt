package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ImageStorageHelper {

    fun createCameraPhotoFile(context: Context): File {
        val dir = File(context.filesDir, "meal_photos").apply { mkdirs() }
        return File(dir, "scan_${System.currentTimeMillis()}.jpg")
    }

    suspend fun copyUriToInternalStorage(context: Context, sourceUri: Uri): Uri? =
        withContext(Dispatchers.IO) {
            if (sourceUri.scheme == "file" && sourceUri.path?.contains("meal_photos") == true) {
                return@withContext sourceUri
            }
            return@withContext try {
                val destFile = createCameraPhotoFile(context)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                Uri.fromFile(destFile)
            } catch (_: Exception) {
                sourceUri
            }
        }
}
