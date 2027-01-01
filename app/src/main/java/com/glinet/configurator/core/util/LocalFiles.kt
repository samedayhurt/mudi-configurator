package com.glinet.configurator.core.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

/** Reads files the user picked with the system file picker. */
class LocalFiles @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun open(uri: String): InputStream =
        context.contentResolver.openInputStream(Uri.parse(uri)) ?: throw IOException("Cannot open the selected file")

    fun readText(uri: String, maxBytes: Int = 256 * 1024): String = open(uri).use { input ->
        val bytes = input.readBytes()
        if (bytes.size > maxBytes) throw IOException("The file is too large to be a VPN configuration")
        bytes.decodeToString()
    }

    fun displayName(uri: String): String {
        val parsed = Uri.parse(uri)
        return context.contentResolver.query(parsed, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?: parsed.lastPathSegment.orEmpty()
    }
}
