package com.example.kittymoodtracker.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.kittymoodtracker.di.AppContainer
import com.example.kittymoodtracker.presentation.auth.ForgotPasswordViewModel
import com.example.kittymoodtracker.presentation.auth.LoginViewModel
import com.example.kittymoodtracker.presentation.auth.RegisterViewModel
import com.example.kittymoodtracker.presentation.calendar.CalendarViewModel
import com.example.kittymoodtracker.presentation.entry.EntryEditViewModel
import com.example.kittymoodtracker.presentation.entry.EntryViewViewModel
import com.example.kittymoodtracker.presentation.home.HomeViewModel
import com.example.kittymoodtracker.presentation.search.SearchViewModel
import com.example.kittymoodtracker.presentation.settings.SettingsViewModel
import com.example.kittymoodtracker.presentation.splash.SplashViewModel
import com.example.kittymoodtracker.presentation.statistics.StatisticsViewModel

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        SplashViewModel::class.java -> SplashViewModel(
            container.authRepository,
            container.settingsRepository,
            container.syncEntries
        ) as T
        LoginViewModel::class.java -> LoginViewModel(container.authRepository) as T
        RegisterViewModel::class.java -> RegisterViewModel(container.authRepository) as T
        ForgotPasswordViewModel::class.java -> ForgotPasswordViewModel(container.authRepository) as T
        HomeViewModel::class.java -> HomeViewModel(
            container.getEntries,
            container.deleteEntry,
            container.syncEntries,
            container.authRepository
        ) as T
        EntryEditViewModel::class.java -> EntryEditViewModel(
            container.getEntry,
            container.saveEntry,
            container.authRepository,
            container.searchEntries
        ) as T
        EntryViewViewModel::class.java -> EntryViewViewModel(
            container.getEntry,
            container.deleteEntry
        ) as T
        CalendarViewModel::class.java -> CalendarViewModel(container.getEntries) as T
        StatisticsViewModel::class.java -> StatisticsViewModel(container.entryRepository) as T
        SettingsViewModel::class.java -> SettingsViewModel(
            container.settingsRepository,
            container.authRepository,
            container.entryRepository,
            container.syncEntries,
            accountFilesProvider = { container.currentAccountFiles() }
        ) as T
        SearchViewModel::class.java -> SearchViewModel(container.searchEntries) as T
        else -> throw IllegalArgumentException("Unknown VM: ${modelClass.name}")
    }
}
