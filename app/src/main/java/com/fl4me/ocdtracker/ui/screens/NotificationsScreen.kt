package com.fl4me.ocdtracker.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.fl4me.ocdtracker.model.TimeFormatOption
import com.fl4me.ocdtracker.viewmodel.ReminderViewModel
import com.fl4me.ocdtracker.viewmodel.SettingsViewModel
import java.time.format.DateTimeFormatter

val fullToShortDays = mapOf(
    "Sunday" to "Sun",
    "Monday" to "Mon",
    "Tuesday" to "Tue",
    "Wednesday" to "Wed",
    "Thursday" to "Thu",
    "Friday" to "Fri",
    "Saturday" to "Sat"
)

val reminderOptions = (1..5).toList()

@Composable
fun NotificationsScreen(reminderViewModel: ReminderViewModel = androidx.lifecycle.viewmodel.compose.viewModel(), settingsViewModel: SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val context = LocalContext.current
    val daysOfWeek = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    // Number of reminders dropdown
    var expanded by remember { mutableStateOf(false) }
    val reminderOptions = (1..5).toList()

    // List of reminder configurations
    val reminders by reminderViewModel.reminders.collectAsState()
    val selectedReminderCount by reminderViewModel.selectedCount.collectAsState()
    val reminderList by reminderViewModel.reminders.collectAsState()
    val reminderCount by reminderViewModel.selectedCount.collectAsState()

    // Dialog state to pick days for specific reminder index
    var showDaysDialogForIndex by remember { mutableStateOf<Int?>(null) }

    val dateFormat by settingsViewModel.dateFormat.collectAsState()
    val timeFormat by settingsViewModel.timeFormat.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Daily Results",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Dropdown for number of reminders
            ReminderSelector(
                selectedReminderCount = reminderCount,
                onReminderCountChange = { reminderViewModel.updateReminderCount(it) }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Dynamically create reminder items
        items(reminderCount) { index ->
            val reminder = reminderList[index]

            Text(
                text = "Reminder ${index + 1}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { showDaysDialogForIndex = index },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            reminder.days.isEmpty() -> "Select Days"
                            reminder.days.size == daysOfWeek.size -> "Every Day"
                            else -> reminder.days.joinToString { fullToShortDays[it] ?: it }
                        }
                    )
                }

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                reminderViewModel.updateTime(index, hour, minute)
                            },
                            reminder.hour,
                            reminder.minute,
                            timeFormat == TimeFormatOption.HOUR_24
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(reminder.getFormattedTime(DateTimeFormatter.ofPattern(timeFormat.pattern)))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Show day picker dialog for a selected reminder
    showDaysDialogForIndex?.let { index ->
        DaySelectionDialog(
            daysOfWeek = daysOfWeek,
            selectedDays = reminders[index].days,
            onDismiss = { showDaysDialogForIndex = null },
            onConfirm = { selected ->
                reminderViewModel.updateDays(index, selected)
                showDaysDialogForIndex = null
            }
        )
    }
}

// Reusable Day Selection Dialog
@Composable
fun DaySelectionDialog(
    daysOfWeek: List<String>,
    selectedDays: MutableList<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val tempDays = remember { mutableStateListOf<String>().apply { addAll(selectedDays) } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Select Days", style = MaterialTheme.typography.headlineSmall)

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    daysOfWeek.forEach { day ->
                        val selected = tempDays.contains(day)

                        val onClick = {
                            if (selected) {
                                tempDays.remove(day)
                            } else {
                                tempDays.add(day)
                            }
                            // Keep days ordered
                            tempDays.sortWith(compareBy { daysOfWeek.indexOf(it) })
                        }

                        val buttonModifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)

                        if (selected) {
                            FilledTonalButton(
                                onClick = onClick,
                                shape = MaterialTheme.shapes.small,
                                modifier = buttonModifier.height(40.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(fullToShortDays[day] ?: day)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onClick,
                                shape = MaterialTheme.shapes.small,
                                modifier = buttonModifier.height(40.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(fullToShortDays[day] ?: day)
                            }
                        }
                    }
                }

                // Checkbox version of day selection dialog
                /*daysOfWeek.forEach { day ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .toggleable(
                                value = tempDays.contains(day),
                                onValueChange = {
                                    if(it) {
                                        tempDays.add(day)
                                    }
                                    else {
                                        tempDays.remove(day)
                                    }
                                    tempDays.sortWith(compareBy { daysOfWeek.indexOf(it) })
                                }
                            )
                    ) {
                        Checkbox(
                            checked = tempDays.contains(day),
                            onCheckedChange = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(day)
                    }
                }*/

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if(tempDays.size == daysOfWeek.size) {
                                tempDays.clear()
                            } else {
                                tempDays.clear()
                                tempDays.addAll(daysOfWeek)
                            }
                        }
                    ) {
                        Text(if(tempDays.size == daysOfWeek.size) {
                                        "Clear All"
                            } else {
                                    "Every Day"
                            }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onDismiss() }) {
                            Text("Cancel")
                        }

                        TextButton(onClick = {
                            onConfirm(tempDays.toList())
                        }) {
                            Text("OK")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReminderSelector(
    selectedReminderCount: Int,
    onReminderCountChange: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Reminders:",
            style = MaterialTheme.typography.bodyLarge,
        )

        Spacer(modifier = Modifier.width(8.dp))

        // This row acts like a dropdown button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable { expanded = true }
                .padding(4.dp)
        ) {
            Text(
                text = "$selectedReminderCount",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Select number of reminders",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        // Dropdown menu
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            reminderOptions.forEach { count ->
                DropdownMenuItem(
                    text = { Text("$count") },
                    onClick = {
                        onReminderCountChange(count)
                        expanded = false
                    }
                )
            }
        }
    }
}