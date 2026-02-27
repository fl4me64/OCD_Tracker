package com.fl4me.ocdtracker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.fl4me.ocdtracker.model.DateFormatOption
import com.fl4me.ocdtracker.model.TimeFormatOption
import com.fl4me.ocdtracker.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateAndTimeScreen(
    selectedDateFormat: DateFormatOption,
    onDateFormatSelected: (DateFormatOption) -> Unit,
    selectedTimeFormat: TimeFormatOption,
    onTimeFormatSelected: (TimeFormatOption) -> Unit
) {
    var showDateDialog by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ListItem(
            headlineContent = { Text("Date Format")},
            supportingContent = { Text(selectedDateFormat.name.replace("_", "/")) },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDateDialog = true }
        )

        ListItem(
            headlineContent = { Text("Time Format")},
            supportingContent = { Text(if(selectedTimeFormat == TimeFormatOption.HOUR_12) "12-hour" else "24-hour") },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showTimeDialog = true }
        )

        if (showDateDialog) {
            SelectionDialog(
                title = "Select Date Format",
                options = DateFormatOption.entries,
                selectedOption = selectedDateFormat,
                onOptionSelected = onDateFormatSelected,
                onDismiss = { showDateDialog = false },
                optionLabel = { it.name.replace("_", "/") }
            )
        }

        if (showTimeDialog) {
            SelectionDialog(
                title = "Select Time Format",
                options = TimeFormatOption.entries,
                selectedOption = selectedTimeFormat,
                onOptionSelected = onTimeFormatSelected,
                onDismiss = { showTimeDialog = false },
                optionLabel = { if (it == TimeFormatOption.HOUR_12) "12-hour" else "24-hour" }
            )
        }
    }
}

@Composable
fun <T> SelectionDialog(
    title: String,
    options: Iterable<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    onDismiss: () -> Unit,
    optionLabel: @Composable (T) -> String
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onOptionSelected(option)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedOption == option,
                            onClick = {
                                onOptionSelected(option)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(optionLabel(option))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}