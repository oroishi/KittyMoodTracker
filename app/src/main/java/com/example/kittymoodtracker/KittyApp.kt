package com.example.kittymoodtracker

import android.app.Application
import coil.Coil
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.example.kittymoodtracker.data.local.account.ANON_ACCOUNT_ID
import com.example.kittymoodtracker.data.local.account.LegacyDataMigrator
import com.example.kittymoodtracker.data.local.account.sanitizeAccountId
import com.example.kittymoodtracker.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class KittyApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Настраиваем Coil: добавляем VideoFrameDecoder для превью видео
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .components {
                    add(VideoFrameDecoder.Factory())
                }
                .crossfade(true)
                .build()
        )

        // Однократная миграция «one-DB-for-all» -> per-account.
        // Делаем синхронно, чтобы AppContainer уже строился над переименованной БД.
        // Операция дешёвая: только переименования файлов и копирование DataStore.
        runBlocking { LegacyDataMigrator.migrateIfNeeded(this@KittyApp) }

        container = AppContainer(this)

        // Если пользователь повторно открыл приложение и FirebaseAuth восстановил
        // сессию, текущий accountId уже выставлен в инициализаторе AppContainer.
        // Дополнительно слушаем выход/смену в фоне (на случай удалённого инвалидации
        // токена и т.п.).
        appScope.launch {
            container.authRepository.currentUser.collect { profile ->
                val target = sanitizeAccountId(profile?.uid)
                val current = container.sessionManager.current().accountId
                if (target == current) return@collect
                if (profile == null && current != ANON_ACCOUNT_ID) {
                    // Внешний логаут (например, инвалидация токена) — закрываем scope,
                    // но данные не стираем: при следующем входе тем же UID они доступны.
                    container.sessionManager.signOut(wipeLocalData = false)
                } else if (profile != null) {
                    container.sessionManager.switchTo(profile.uid)
                }
            }
        }
    }
}
