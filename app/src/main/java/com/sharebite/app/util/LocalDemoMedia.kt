package com.sharebite.app.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object LocalDemoMedia {
    suspend fun save(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val folder = File(context.filesDir, "demo-photos").apply { mkdirs() }
        val file = File(folder, UUID.randomUUID().toString() + ".jpg")
        val input = context.contentResolver.openInputStream(uri) ?: error("Unable to read photo")
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        Uri.fromFile(file).toString()
    }
}
