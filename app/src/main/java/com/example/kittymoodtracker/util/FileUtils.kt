package com.example.kittymoodtracker.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.kittymoodtracker.data.local.account.AccountFiles
import java.io.File

/**
 * Все методы, создающие новые файлы, теперь требуют [AccountFiles] —
 * каталог конкретного аккаунта. Это гарантирует, что вложения, аудио,
 * импорты и т.д. одного аккаунта не попадают в каталог другого.
 */
object FileUtils {

    fun newImageFile(files: AccountFiles): File =
        File(files.imagesDir(), "img_${System.currentTimeMillis()}.jpg")

    fun newVideoFile(files: AccountFiles): File =
        File(files.videosDir(), "vid_${System.currentTimeMillis()}.mp4")

    fun fileProviderUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

    fun copyToInternal(
        context: Context,
        files: AccountFiles,
        source: Uri,
        prefix: String = "file"
    ): File {
        val ext = context.contentResolver.getType(source)
            ?.substringAfterLast('/', "bin") ?: "bin"
        val dest = File(files.importsDir(), "${prefix}_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(source)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        return dest
    }

    fun queryName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }
    } catch (_: Throwable) { null }
}
