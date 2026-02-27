package com.fl4me.ocdtracker.utils

import android.content.Context
import android.net.Uri
import java.io.File

object Backup {
    fun saveJsonToFile(context: Context, json: String, fileName: String = "ocd_backup.json"): Uri? {
        return try {
            val file = File(context.getExternalFilesDir(null), fileName)
            file.writeText(json)
            Uri.fromFile(file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun readJsonFromUri(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}