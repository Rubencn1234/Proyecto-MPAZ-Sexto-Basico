package com.example.proyectoappsmobiles.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

data class PickedTestFile(
    val fileName: String,
    val localPath: String
)

fun copyTestFileToInternalStorage(context: Context, uri: Uri): PickedTestFile? {
    val resolver = context.contentResolver

    val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
    } ?: "prueba_${System.currentTimeMillis()}"

    val targetDir = File(context.filesDir, "pruebas").apply {
        if (!exists()) mkdirs()
    }

    val destFile = File(targetDir, "${System.currentTimeMillis()}_$displayName")
    resolver.openInputStream(uri)?.use { input ->
        FileOutputStream(destFile).use { output ->
            input.copyTo(output)
        }
    } ?: return null

    return PickedTestFile(
        fileName = displayName,
        localPath = destFile.absolutePath
    )
}