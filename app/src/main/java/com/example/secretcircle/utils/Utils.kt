package com.example.secretcircle.utils

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.fragment.app.Fragment
import java.io.File
import java.io.FileOutputStream

object FileUtils {
    fun getFileFromUri(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val ext = getMimeExtension(context, uri)
            val tempFile = File.createTempFile("upload_", ext, context.cacheDir)
            val outputStream = FileOutputStream(tempFile)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getMimeExtension(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri) ?: return ".bin"
        return when {
            mime.startsWith("audio") -> ".m4a"
            mime.startsWith("video") -> ".mp4"
            else -> ".bin"
        }
    }
}

fun Fragment.showToast(msg: String) {
    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
}

fun Context.showToast(msg: String) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}

fun String.toDisplayTime(secondsLeft: Int): String {
    return String.format("%02d:%02d", secondsLeft / 60, secondsLeft % 60)
}
