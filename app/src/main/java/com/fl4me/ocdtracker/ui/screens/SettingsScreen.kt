package com.fl4me.ocdtracker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import com.fl4me.ocdtracker.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(selectedTheme: AppTheme, onThemeSelected: (AppTheme) -> Unit, onNotificationsClick: () -> Unit, onDateAndTimeClick: () -> Unit, onBackupAndRestoreClick: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }

    // Helper function to display the theme name as string
    fun themeName(theme: AppTheme): String = when(theme) {
        AppTheme.SYSTEM_DEFAULT -> "System Default"
        AppTheme.LIGHT -> "Light"
        AppTheme.DARK -> "Dark"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        ListItem(
            headlineContent = { Text("Theme") },
            supportingContent = { Text(themeName(selectedTheme)) },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDialog = true }
        )

        ListItem(
            headlineContent = { Text("Notifications") },
            supportingContent = { Text("Configure reminders and alert preferences") },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNotificationsClick() }
        )

        ListItem(
            headlineContent = { Text("Date and Time")},
            supportingContent = { Text("Set preferred date and time formats") },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onDateAndTimeClick() }
        )

        ListItem(
            headlineContent = { Text("Backup and Restore") },
            supportingContent = { Text("Configure backup and restore settings")},
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBackupAndRestoreClick() }
        )

        // Theme selection dialog
        if(showDialog) {
            BasicAlertDialog(
                onDismissRequest = { showDialog = false },
                properties = DialogProperties(dismissOnClickOutside = true)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            text = "Choose Theme",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        ThemeOption("System Default", selectedTheme == AppTheme.SYSTEM_DEFAULT) {
                            onThemeSelected(AppTheme.SYSTEM_DEFAULT)
                            showDialog = false
                        }
                        ThemeOption("Light", selectedTheme == AppTheme.LIGHT) {
                            onThemeSelected(AppTheme.LIGHT)
                            showDialog = false
                        }
                        ThemeOption("Dark", selectedTheme == AppTheme.DARK) {
                            onThemeSelected(AppTheme.DARK)
                            showDialog = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeOption(option: String, isSelected: Boolean, onSelect: (String) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(option) }
            .padding(vertical = 8.dp)
    ) {
        RadioButton(
            selected = isSelected,
            onClick = { onSelect(option) }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(option)
    }
}