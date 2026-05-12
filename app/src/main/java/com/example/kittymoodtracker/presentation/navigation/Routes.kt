package com.example.kittymoodtracker.presentation.navigation

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot?email={email}"
    fun forgotPassword(email: String = "") = "forgot?email=$email"
    const val MAIN = "main"
    const val HOME = "home"
    const val ENTRY_EDIT = "entry/edit?id={id}"
    fun entryEdit(id: String? = null) = "entry/edit?id=${id ?: ""}"
    const val ENTRY_VIEW = "entry/view/{id}"
    fun entryView(id: String) = "entry/view/$id"
    const val CALENDAR = "calendar"
    const val STATISTICS = "statistics"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val PIN_LOCK = "pin_lock"
}
