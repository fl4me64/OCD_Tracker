package com.fl4me.ocdtracker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.fl4me.ocdtracker.data.DataStoreManager
import com.fl4me.ocdtracker.navigation.Screen
import com.fl4me.ocdtracker.ui.components.AppDrawer
import com.fl4me.ocdtracker.ui.screens.*
import com.fl4me.ocdtracker.ui.theme.AppTheme
import com.fl4me.ocdtracker.ui.theme.OCDTrackerTheme
import com.fl4me.ocdtracker.viewmodel.*
import com.fl4me.ocdtracker.work.scheduleMidnightReset
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Use experimental APIs from Material 3
@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        scheduleMidnightReset(this)

        createNotificationChannel()

        // Allows the app content to draw behind system bars
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val dataStoreManager = remember { DataStoreManager(context) }

            // Create an OcdViewModel
            val ocdViewModel: OcdViewModel = viewModel()

            val settingsViewModel: SettingsViewModel = viewModel()
            val selectedTheme by settingsViewModel.theme.collectAsState()

            // Set up a launcher to request the notification permission and handle the result
            // Sets up the "how to ask" and "what to do after asking" logic
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if(isGranted) {
                    Log.d("Notification permission", "Granted")
                } else {
                    Log.d("Notification permission", "Denied")
                }
            }

            // Check if the device is running Android 13+ and if the notification permission is NOT already granted
            LaunchedEffect(Unit) {
                if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            // Hold the selected theme at the app level
            var currentTheme by remember { mutableStateOf(AppTheme.SYSTEM_DEFAULT) }

            // Seed mock obsessions
            /*LaunchedEffect(Unit) {
                ocdViewModel.seedMockObsessions()
                // Wait a bit, or collect after seeding obsessions to then seed daily results
                snapshotFlow { ocdViewModel.ocdEntries.value }
                    .filter { it.isNotEmpty() }
                    .take(1)
                    .collect {
                        if (ocdViewModel.allDailyResults.value.isEmpty()) {
                            ocdViewModel.seedMockDailyResults()
                        }
                    }
            }*/

            // Seed mock daily results data once
            /*LaunchedEffect(ocdViewModel.ocdEntries.value) {
                val obsessions = ocdViewModel.ocdEntries.value
                val results = ocdViewModel.allDailyResults.value

                if (ocdViewModel.ocdEntries.value.isNotEmpty() && ocdViewModel.allDailyResults.value.isEmpty()) {
                    ocdViewModel.seedMockDailyResults()
                }
            }*/

            // Initialize a NavController
            val navController = rememberNavController()

            // Navigate to DailyResultsScreen
            LaunchedEffect(Unit) {
                val navigateTo = intent?.getStringExtra("navigate_to")
                if(navigateTo == "daily_results") {
                    navController.navigate(Screen.Results.route) {
                        popUpTo(Screen.Obsessions.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }

            // Create a remembered state to control whether the navigation drawer is open or closed
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

            // Provide a scope for launching coroutines for UI events
            val scope = rememberCoroutineScope()

            // Return a Compose state that holds the current navigation back stack entry (current screen)
            val navBackStackEntry by navController.currentBackStackEntryAsState()

            // Get the current destination object from the back stack entry
            val currentDestination = navBackStackEntry?.destination

            // Get the route string from the current destination
            val currentRoute = currentDestination?.route

            var hasUnsavedChanges by remember { mutableStateOf(false) }
            var showGlobalDiscardDialog by remember { mutableStateOf(false) }
            var pendingNavigationRoute by remember { mutableStateOf<String?>(null) }

            OCDTrackerTheme(appTheme = selectedTheme) {
                if(showGlobalDiscardDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            showGlobalDiscardDialog = false
                            pendingNavigationRoute = null
                        },
                        title = { Text("Discard changes?") },
                        text = { Text("You have unsaved changes. Are you sure you want to discard them?") },
                        confirmButton = {
                            TextButton(onClick = {
                                showGlobalDiscardDialog = false
                                hasUnsavedChanges = false

                                val route = pendingNavigationRoute
                                pendingNavigationRoute = null

                                if(route != null && route != currentRoute) {
                                    navController.navigate(route) {
                                        popUpTo(Screen.Obsessions.route) {
                                            inclusive = false
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }) {
                                Text("Discard")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                showGlobalDiscardDialog = false
                                pendingNavigationRoute = null
                            }) {
                                Text("Cancel")
                            }
                        }
                    )
                }

                // Create a modal navigation drawer
                ModalNavigationDrawer(
                    // Pass the local drawerState variable to the drawerState parameter of ModalNavigationDrawer
                    drawerState = drawerState,
                    // AppDrawer composable
                    drawerContent = {
                        AppDrawer(
                            // Pass the local currentRoute variable to the currentRoute parameter of ModalNavigationDrawer
                            currentRoute = currentRoute,
                            // Handle navigation logic
                            onNavigate = { route ->
                                if (hasUnsavedChanges) {
                                    pendingNavigationRoute = route
                                    showGlobalDiscardDialog = true
                                } else {
                                    if (route != currentRoute) {
                                        navController.navigate(route) {
                                            popUpTo(Screen.Obsessions.route) {
                                                inclusive = false
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                                scope.launch { drawerState.close() }
                            },
                            onCloseDrawer = {
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                ) {
                    // Determine the currently active screen for setting the correct title in the app bar
                    val allScreens = listOf(Screen.Obsessions, Screen.Add, Screen.About, Screen.Results, Screen.Statistics, Screen.ObsessionDetails, Screen.Settings, Screen.Calendar, Screen.Notifications, Screen.DateAndTime, Screen.BackupAndRestore)
                    val currentScreen = when {
                        currentRoute?.startsWith("obsessionDetails/") == true -> Screen.ObsessionDetails
                        else -> allScreens.find { it.route == currentRoute }
                    }

                    // Layout structure with a top app bar
                    Scaffold(
                        topBar = {
                            var menuExpanded by remember { mutableStateOf(false) }

                            CenterAlignedTopAppBar(
                                title = {
                                    Text(
                                        text = currentScreen?.title ?: "OCD Tracker",
                                        style = MaterialTheme.typography.headlineSmall,
                                        maxLines = 1
                                    )
                                },
                                navigationIcon = {
                                    // Show the top-left back button if the screen is not a top-level screen
                                    val topLevelRoutes = listOf(
                                        Screen.Obsessions.route,
                                        Screen.Statistics.route,
                                        Screen.Results.route,
                                        Screen.Settings.route,
                                        Screen.About.route
                                    )

                                    val showBackButton = currentRoute !in topLevelRoutes

                                    Crossfade(targetState = showBackButton) { isBack ->
                                        // The menu icon opens the drawer
                                        IconButton(onClick = {
                                            if(isBack) {
                                                navController.popBackStack()
                                            } else {
                                                scope.launch {
                                                    if(drawerState.isOpen) {
                                                        drawerState.close()
                                                    } else {
                                                        drawerState.open()
                                                    }
                                                }
                                            }
                                        }) {
                                            Icon(
                                                imageVector = if(isBack) {
                                                    Icons.AutoMirrored.Filled.ArrowBack
                                                } else {
                                                    Icons.Default.Menu
                                                },
                                                contentDescription = if(isBack) {
                                                    "Back"
                                                } else {
                                                    "Menu"
                                                }
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    if (currentRoute?.startsWith("obsessionDetails/") == true) {
                                        IconButton(onClick = { menuExpanded = true }) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "More options"
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Export to PDF") },
                                                onClick = {
                                                    menuExpanded = false

                                                    val navEntry = navBackStackEntry
                                                    val obsessionId = navEntry?.arguments?.getInt("obsessionId")

                                                    if (obsessionId == null) {
                                                        Log.e("Export", "obsessionId is null in nav arguments")
                                                        return@DropdownMenuItem
                                                    }
                                                    Log.d("Export", "Exporting obsession ID: $obsessionId")
                                                    ocdViewModel.exportToPDF(obsessionId, context)
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Share,
                                                        contentDescription = null
                                                    )
                                                }
                                            )
                                        }
                                    }
                                },
                                // Colors for the different parts of the top app bar; helper function
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    // Background color
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    // Color of the title text
                                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    // Color of the navigation icons
                                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    // Color of the action icons
                                    actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    ) { innerPadding ->
                        // Set up navigation graph
                        NavHost(
                            navController,
                            // The initial screen
                            startDestination = Screen.Obsessions.route,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            // Displays the Obsessions screen
                            composable(Screen.Obsessions.route) {
                                hasUnsavedChanges = false
                                OcdListScreen(
                                    ocdViewModel,
                                    onAddEntry = {
                                        ocdViewModel.selectEntry(it)
                                        navController.navigate(Screen.Add.route) },
                                    onNavigateToAbout = { navController.navigate(Screen.About.route) }
                                )
                            }
                            composable(Screen.Results.route) {
                                DailyResultsScreen(
                                    viewModel = ocdViewModel,
                                    onContentChanged = { changed -> hasUnsavedChanges = changed },
                                    onBackWithUnsavedChanges = {
                                        showGlobalDiscardDialog = true
                                        pendingNavigationRoute = Screen.Obsessions.route
                                    },
                                    navController = navController,
                                )
                            }
                            composable(Screen.Calendar.route) {
                                CalendarScreen(
                                    datesWithEntries = ocdViewModel.datesWithEntries.collectAsState().value,
                                    ocdViewModel
                                )
                            }
                            composable(Screen.Statistics.route) {
                                hasUnsavedChanges = false
                                // Screen.Statistics
                                StatisticsScreen(ocdViewModel, navController)
                            }
                            composable(
                                route = "obsessionDetails/{obsessionId}",
                                arguments = listOf(navArgument("obsessionId") { type = NavType.IntType })
                                ) { backStackEntry ->
                                val obsessionId = backStackEntry.arguments?.getInt("obsessionId") ?: return@composable

                                val obsessionEntry = ocdViewModel.ocdEntries.collectAsState().value
                                    .find { it.id == obsessionId }

                                if (obsessionEntry != null) {
                                    ObsessionDetailsScreen(
                                        obsession = obsessionEntry.obsession,
                                        ocdViewModel = ocdViewModel,
                                        settingsViewModel = settingsViewModel
                                    )
                                } else {
                                    Text("Obsession not found.")
                                }
                            }
                            // Displays the add entry screen
                            composable(Screen.Add.route) {
                                AddOcdEntryScreen(ocdViewModel, onDone = { navController.popBackStack() }, onContentChanged = { changed -> hasUnsavedChanges = changed }, existingEntry = ocdViewModel.selectedEntry, onTestNotification = {})
                            }

                            composable(Screen.Settings.route) {
                                val settingsViewModel: SettingsViewModel = viewModel()
                                val selectedTheme by settingsViewModel.theme.collectAsState()

                                SettingsScreen(
                                    selectedTheme = selectedTheme,
                                    onThemeSelected = { settingsViewModel.updateTheme(it) },
                                    onNotificationsClick = {
                                        navController.navigate(Screen.Notifications.route)
                                    },
                                    onDateAndTimeClick = {
                                        navController.navigate(Screen.DateAndTime.route)
                                    },
                                    onBackupAndRestoreClick = {
                                        navController.navigate(Screen.BackupAndRestore.route)
                                    }
                                )
                            }

                            composable(Screen.Notifications.route) {
                                NotificationsScreen()
                            }

                            composable(Screen.DateAndTime.route) {
                                val settingsViewModel: SettingsViewModel = viewModel()
                                val selectedDateFormat by settingsViewModel.dateFormat.collectAsState()
                                val selectedTimeFormat by settingsViewModel.timeFormat.collectAsState()

                                DateAndTimeScreen(
                                    selectedDateFormat = selectedDateFormat,
                                    onDateFormatSelected = { settingsViewModel.updateDateFormat(it) },
                                    selectedTimeFormat = selectedTimeFormat,
                                    onTimeFormatSelected = { settingsViewModel.updateTimeFormat(it) }
                                )
                            }

                            composable(Screen.BackupAndRestore.route) {
                                BackupAndRestoreScreen()
                            }

                            // Displays the about screen
                            composable(Screen.About.route) {
                                hasUnsavedChanges = false
                                AboutScreen()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun createNotificationChannel() {
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "OCD Reminders"
            val descriptionText = "Channel for OCD Tracker reminders"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel("ocd_reminder_channel", name, importance).apply {
                description = descriptionText
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
}