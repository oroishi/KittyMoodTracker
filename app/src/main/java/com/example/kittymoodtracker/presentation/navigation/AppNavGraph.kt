package com.example.kittymoodtracker.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.kittymoodtracker.di.AppContainer
import com.example.kittymoodtracker.presentation.auth.ForgotPasswordScreen
import com.example.kittymoodtracker.presentation.auth.ForgotPasswordViewModel
import com.example.kittymoodtracker.presentation.auth.LoginScreen
import com.example.kittymoodtracker.presentation.auth.LoginViewModel
import com.example.kittymoodtracker.presentation.auth.RegisterScreen
import com.example.kittymoodtracker.presentation.auth.RegisterViewModel
import com.example.kittymoodtracker.presentation.calendar.CalendarScreen
import com.example.kittymoodtracker.presentation.calendar.CalendarViewModel
import com.example.kittymoodtracker.presentation.entry.EntryEditScreen
import com.example.kittymoodtracker.presentation.entry.EntryEditViewModel
import com.example.kittymoodtracker.presentation.entry.EntryViewScreen
import com.example.kittymoodtracker.presentation.entry.EntryViewViewModel
import com.example.kittymoodtracker.presentation.home.HomeScreen
import com.example.kittymoodtracker.presentation.home.HomeViewModel
import com.example.kittymoodtracker.presentation.pin.PinLockScreen
import com.example.kittymoodtracker.presentation.search.SearchScreen
import com.example.kittymoodtracker.presentation.search.SearchViewModel
import com.example.kittymoodtracker.presentation.settings.SettingsScreen
import com.example.kittymoodtracker.presentation.settings.SettingsViewModel
import com.example.kittymoodtracker.presentation.splash.SplashScreen
import com.example.kittymoodtracker.presentation.splash.SplashViewModel
import com.example.kittymoodtracker.presentation.statistics.StatisticsScreen
import com.example.kittymoodtracker.presentation.statistics.StatisticsViewModel
import com.example.kittymoodtracker.presentation.viewmodel.AppViewModelFactory

@Composable
fun AppNavGraph(container: AppContainer) {
    val navController = rememberNavController()
    val factory = AppViewModelFactory(container)
    val settingsState by container.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = com.example.kittymoodtracker.domain.repository.AppSettings()
    )

    // Текущий destination нужен и для подсветки вкладки, и для решения,
    // показывать ли bottomBar (только на основных вкладках).
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in BOTTOM_TAB_ROUTES

    Scaffold(
        bottomBar = {
            if (showBottomBar) AppBottomBar(navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                val vm: SplashViewModel = viewModel(factory = factory)
                val state by vm.state.collectAsStateWithLifecycle()
                SplashScreen(
                    state = state,
                    onNavigate = { dest ->
                        navController.navigate(dest) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    },
                    onLoginClick = { navController.navigate(Routes.LOGIN) },
                    onRegisterClick = { navController.navigate(Routes.REGISTER) }
                )
            }

            composable(Routes.LOGIN) {
                val vm: LoginViewModel = viewModel(factory = factory)
                LoginScreen(
                    viewModel = vm,
                    onAuthorized = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    },
                    onGoToRegister = {
                        navController.navigate(Routes.REGISTER) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onForgotPassword = { email ->
                        navController.navigate(Routes.forgotPassword(email))
                    }
                )
            }

            composable(
                route = Routes.FORGOT_PASSWORD,
                arguments = listOf(navArgument("email") {
                    type = NavType.StringType
                    defaultValue = ""
                })
            ) { entry ->
                val email = entry.arguments?.getString("email").orEmpty()
                val vm: ForgotPasswordViewModel = viewModel(factory = factory)
                ForgotPasswordScreen(
                    viewModel = vm,
                    initialEmail = email,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.REGISTER) {
                val vm: RegisterViewModel = viewModel(factory = factory)
                RegisterScreen(
                    viewModel = vm,
                    onRegistered = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onGoToLogin = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(Routes.REGISTER) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(factory = factory)
                HomeScreen(
                    viewModel = vm,
                    onAddEntry = { navController.navigate(Routes.entryEdit()) },
                    onOpenEntry = { id -> navController.navigate(Routes.entryView(id)) },
                    onOpenSearch = { navController.navigate(Routes.SEARCH) }
                )
            }

            composable(
                route = Routes.ENTRY_EDIT,
                arguments = listOf(navArgument("id") {
                    type = NavType.StringType
                    defaultValue = ""
                })
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val vm: EntryEditViewModel = viewModel(factory = factory)
                EntryEditScreen(
                    entryId = id.ifBlank { null },
                    viewModel = vm,
                    accountFiles = container.currentAccountFiles(),
                    onDone = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.ENTRY_VIEW,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("id") ?: return@composable
                val vm: EntryViewViewModel = viewModel(factory = factory)
                EntryViewScreen(
                    entryId = id,
                    viewModel = vm,
                    onEdit = { navController.navigate(Routes.entryEdit(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CALENDAR) {
                val vm: CalendarViewModel = viewModel(factory = factory)
                CalendarScreen(
                    viewModel = vm,
                    onOpenEntry = { id -> navController.navigate(Routes.entryView(id)) }
                )
            }

            composable(Routes.STATISTICS) {
                val vm: StatisticsViewModel = viewModel(factory = factory)
                StatisticsScreen(viewModel = vm)
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(
                    viewModel = vm,
                    onSignedOut = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.SEARCH) {
                val vm: SearchViewModel = viewModel(factory = factory)
                SearchScreen(
                    viewModel = vm,
                    onOpenEntry = { id -> navController.navigate(Routes.entryView(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PIN_LOCK) {
                PinLockScreen(
                    correctPin = settingsState.pinCode,
                    onUnlocked = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.PIN_LOCK) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
