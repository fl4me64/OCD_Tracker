package com.fl4me.ocdtracker.ui.screens

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fl4me.ocdtracker.utils.JsonUtils
import com.fl4me.ocdtracker.viewmodel.OcdViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun BackupAndRestoreScreen(viewModel: OcdViewModel = viewModel()) {
    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }

    // Storage Access Framework (SAF) launcher to create a file
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if(uri != null) {
            // Launch coroutine to write export data to the selected file
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val exportData = viewModel.getExportData()

                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        val json = JsonUtils.PrettyJson.encodeToString(exportData)
                        outputStream.write(json.toByteArray())
                    }

                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Export successful!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Log.e("Export", "Failed to export", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // Launcher to import a JSON file
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val json = inputStream?.bufferedReader()?.use { it.readText() }

                    if (!json.isNullOrBlank()) {
                        val data = JsonUtils.PrettyJson.decodeFromString(
                            com.fl4me.ocdtracker.model.ExportData.serializer(),
                            json
                        )

                        viewModel.importData(data)

                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Import successful!", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Empty or invalid file.", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("Import", "Failed to import", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ListItem(
            headlineContent = { Text("Export")},
            modifier = Modifier
                .clickable {
                    val fileName = "ocd_export_${LocalDate.now()}.json"
                    exportLauncher.launch(fileName)
                }
        )

        ListItem(
            headlineContent = { Text("Import")},
            modifier = Modifier
                .clickable {
                    importLauncher.launch(arrayOf("application/json"))
                }
        )

        ListItem(
            headlineContent = { Text("Reset everything")},
            modifier = Modifier
                .clickable {
                    showResetDialog = true
                }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all data?") },
            text = { Text("This will delete all your obsessions and daily entries. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        CoroutineScope(Dispatchers.IO).launch {
                            viewModel.deleteAllData()
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "All data has been reset.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors()
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}