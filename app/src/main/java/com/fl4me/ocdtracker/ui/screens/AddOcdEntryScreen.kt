package com.fl4me.ocdtracker.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fl4me.ocdtracker.model.OcdEntryEntity
import com.fl4me.ocdtracker.utils.NotificationHelper
import com.fl4me.ocdtracker.viewmodel.OcdViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOcdEntryScreen(viewModel: OcdViewModel, onDone: () -> Unit, onContentChanged: (Boolean) -> Unit, existingEntry: OcdEntryEntity? = null, onTestNotification: () -> Unit) {
    val context = LocalContext.current
    // For editing an existing entry, use its values, and for adding a new entry, use empty strings and a severity value of 5
    val initialObsession = existingEntry?.obsession ?: ""
    val initialSeverity = existingEntry?.severity ?: 5
    val initialResponsePrevention = existingEntry?.responsePrevention ?: ""

    // State variables that are automatically updated in the UI
    var obsession by remember { mutableStateOf(initialObsession) }
    var severity by remember { mutableStateOf(initialSeverity.toFloat()) }
    var responsePrevention by remember { mutableStateOf(initialResponsePrevention) }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showValidationDialog by remember { mutableStateOf(false) }

    // Check if the user has modified any form values, for conditionally triggering dialogs and navigation actions
    val isModified = obsession != initialObsession ||
            responsePrevention != initialResponsePrevention ||
            severity.toInt() != initialSeverity

    // Notify the parent component if any form values have been modified
    LaunchedEffect(obsession, severity, responsePrevention) {
        val modified = obsession != initialObsession ||
                responsePrevention != initialResponsePrevention ||
                severity.toInt() != initialSeverity
        onContentChanged(modified)
    }

    // Handle the user pressing the back button and show a confirmation dialog if there are unsaved changes
    BackHandler(enabled = isModified) {
         showDiscardDialog = true
    }

    // Discard confirmation dialog: asks if the user wants to discard unsaved changes
    if(showDiscardDialog) {
        AlertDialog(
            onDismissRequest = {
                showDiscardDialog = false
            },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Are you sure want to discard them?") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onDone()
                }) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Field validation dialog: appears if either fillable text fields are blank
    if(showValidationDialog) {
        AlertDialog(
            onDismissRequest = { showValidationDialog = false },
            title = { Text("Incomplete Entry") },
            text = { Text("Please fill in both the obsession and response prevention fields.")},
            confirmButton = {
                TextButton(onClick = { showValidationDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    Scaffold(
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = obsession,
                onValueChange = { obsession = it },
                label = { Text("What’s your obsession?") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(30.dp))

            Text(text = "Severity: ${severity.toInt()}", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = severity,
                onValueChange = { severity = it },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(30.dp))

            OutlinedTextField(
                value = responsePrevention,
                onValueChange = { responsePrevention = it },
                label = { Text("What’s your escape response prevention practice?") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(30.dp))

            Button(onClick = {
                val sev = severity.toInt().coerceIn(1, 10)
                if(obsession.isBlank() || responsePrevention.isBlank()) {
                    showValidationDialog = true
                    return@Button
                }
                if (existingEntry != null) {
                    viewModel.updateEntry(
                        existingEntry.copy(
                            obsession = obsession,
                            severity = sev,
                            responsePrevention = responsePrevention
                        )
                    )
                } else {
                    viewModel.addEntry(obsession, sev, responsePrevention)
                }
                onDone()
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Save")
            }

            /*Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { NotificationHelper.showTestNotification(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send Test Notification")
            }*/
        }
    }
}