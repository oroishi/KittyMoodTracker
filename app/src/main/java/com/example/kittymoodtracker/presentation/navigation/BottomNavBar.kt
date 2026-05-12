package com.example.kittymoodtracker.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState

/**
 * Описание одной вкладки нижней навигации.
 */
enum class BottomTab(val route: String, val label: String, val icon: ImageVector) {
    HOME(Routes.HOME, "Лента", Icons.AutoMirrored.Filled.List),
    CALENDAR(Routes.CALENDAR, "Календарь", Icons.Default.CalendarMonth),
    STATISTICS(Routes.STATISTICS, "Статистика", Icons.Default.Insights),
    SETTINGS(Routes.SETTINGS, "Настройки", Icons.Default.Settings);
}

/** Маршруты, на которых должен показываться [AppBottomBar]. */
val BOTTOM_TAB_ROUTES: Set<String> = BottomTab.entries.map { it.route }.toSet()

/**
 * Постоянная нижняя панель навигации.
 *
 * Поведение:
 * - Подсвечивается тот пункт, чья route присутствует в иерархии текущего destination.
 * - Повторный тап по активной вкладке — no-op (не дублирует экран в стеке).
 * - Переход на другую вкладку всегда возвращается к Home как pivot и сохраняет/
 *   восстанавливает состояние предыдущей вкладки (saveState / restoreState).
 */
@Composable
fun AppBottomBar(navController: NavController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    NavigationBar {
        BottomTab.entries.forEach { tab ->
            val selected = destination?.hierarchy?.any { it.route == tab.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (selected) return@NavigationBarItem
                    navController.navigate(tab.route) {
                        popUpTo(Routes.HOME) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, maxLines = 1, softWrap = false) }
            )
        }
    }
}
