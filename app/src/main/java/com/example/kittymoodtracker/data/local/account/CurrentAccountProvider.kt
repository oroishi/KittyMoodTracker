package com.example.kittymoodtracker.data.local.account

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Идентификатор "пустого" аккаунта (когда пользователь ещё не вошёл).
 * Все локальные данные, созданные в этом состоянии, изолируются в подкаталоге _anon
 * и в БД kitty_mood__anon.db, и могут быть либо удалены при логауте, либо
 * мигрированы в каталог реального аккаунта при первом успешном входе.
 */
const val ANON_ACCOUNT_ID = "_anon"

/**
 * Источник истины о текущем активном аккаунте. Используется всеми хранилищами
 * (Room, DataStore, файловое хранилище) при формировании имён файлов / каталогов.
 */
interface CurrentAccountProvider {
    val accountId: StateFlow<String>
    fun current(): String
}

internal class CurrentAccountProviderImpl(
    initial: String = ANON_ACCOUNT_ID
) : CurrentAccountProvider {

    private val _accountId = MutableStateFlow(initial)
    override val accountId: StateFlow<String> = _accountId.asStateFlow()
    override fun current(): String = _accountId.value

    fun set(id: String) {
        _accountId.value = id
    }
}

/**
 * Нормализует UID Firebase в безопасный фрагмент имени файла.
 * UID и так состоит из латиницы/цифр, но защищаемся от мусорных значений.
 */
fun sanitizeAccountId(raw: String?): String {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return ANON_ACCOUNT_ID
    return s.replace(Regex("[^A-Za-z0-9_-]"), "_").take(64)
}
