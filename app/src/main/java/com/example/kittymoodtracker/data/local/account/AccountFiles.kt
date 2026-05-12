package com.example.kittymoodtracker.data.local.account

import android.content.Context
import java.io.File

/**
 * Физический корень "personal data" одного аккаунта во внутреннем хранилище.
 * Все файлы, относящиеся к данным пользователя (вложения, аудиозаписи, экспорты, импорты),
 * должны записываться через эти каталоги, а не напрямую в context.filesDir.
 */
class AccountFiles(
    private val context: Context,
    val accountId: String
) {
    fun root(): File =
        File(context.filesDir, "accounts/$accountId").apply { mkdirs() }

    fun imagesDir(): File = subdir("images")
    fun videosDir(): File = subdir("videos")
    fun audioDir(): File = subdir("audio")
    fun importsDir(): File = subdir("imports")
    fun exportsDir(): File = subdir("exports")

    private fun subdir(name: String): File =
        File(root(), name).apply { mkdirs() }
}
