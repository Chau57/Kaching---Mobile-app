package com.chulo.kaching.util

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageUtils {
    suspend fun loadBitmapFromUri(context: Context, uri: Uri): ImageBitmap? {
        return withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT < 28) {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri).asImageBitmap()
                } else {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source).asImageBitmap()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }
    
    // Save to internal storage to persist permission access easily
    suspend fun saveImageToInternalStorage(context: Context, uri: Uri): String? {
         return withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val filename = "profile_picture.jpg"
                val outputStream = context.openFileOutput(filename, Context.MODE_PRIVATE)
                inputStream.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }
                context.getFileStreamPath(filename).absolutePath
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }
    
    suspend fun loadProfileImage(context: Context): ImageBitmap? {
        return withContext(Dispatchers.IO) {
             try {
                val filename = "profile_picture.jpg"
                val file = context.getFileStreamPath(filename)
                if (file.exists()) {
                     if (Build.VERSION.SDK_INT < 28) {
                        @Suppress("DEPRECATION")
                        android.graphics.BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else {
                        val source = ImageDecoder.createSource(file)
                        ImageDecoder.decodeBitmap(source).asImageBitmap()
                    }
                } else {
                    null
                }
             } catch (e: Exception) {
                 null
             }
        }
    }
}
