package com.fl4me.ocdtracker.navigation

sealed class Screen(val route: String, val title: String) {
    object Obsessions : Screen("obsessions", "Obsessions")
    object Add : Screen("add", "Add/Edit Obsession")
    object Results : Screen("results", "Daily Results")
    object Calendar : Screen("calendar", "Calendar")
    object Statistics : Screen("statistics", "Statistics")
    object ObsessionDetails: Screen("obsessionDetails/{obsessionId}", "Obsession Details") {
        fun withId(id: Int): String = "obsessionDetails/$id"
    }
    object About : Screen("about", "About")
    object Settings : Screen("settings", "Settings")
    object Notifications : Screen("notifications", "Notifications")
    object DateAndTime : Screen("date and time", "Date and Time")
    object BackupAndRestore : Screen("backup and restore", "Backup and Restore")
}