package com.fl4me.ocdtracker.ui.components

import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// TODO: prevent multiple dialogs if the user taps repeatedly
// Restrict future dates (ShowDatePicker: dialog.datePicker.maxDate = System.currentTimeMillis())
// Show selected range below button
// To auto-prefill with previous selection (In initialDate, use customStartDate or customEndDate instead of LocalDate.now().)
// Restrict future dates
// Show selected range under the dropdown
@Composable
fun CustomDateRangeDialog(
    onDismiss: () -> Unit,
    onDateRangeSelected: (LocalDate, LocalDate) -> Unit
) {
    val context = LocalContext.current

    var startDate by remember { mutableStateOf<LocalDate?>(null) }
    var endDate by remember { mutableStateOf<LocalDate?>(null) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    if (showStartPicker) {
        ShowDatePicker(
            initialDate = startDate ?: LocalDate.now(),
            onDateSelected = {
                startDate = it
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        ShowDatePicker(
            initialDate = endDate ?: LocalDate.now(),
            onDateSelected = {
                endDate = it
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    if (startDate != null && endDate != null && !endDate!!.isBefore(startDate)) {
                        onDateRangeSelected(startDate!!, endDate!!)
                    }
                },
                enabled = startDate != null && endDate != null && !endDate!!.isBefore(startDate)
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        title = { Text("Select Custom Date Range") },
        text = {
            Column {
                TextButton(onClick = { showStartPicker = true }) {
                    Text(text = startDate?.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")) ?: "Select Start Date")
                }
                TextButton(onClick = { showEndPicker = true }) {
                    Text(text = endDate?.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")) ?: "Select End Date")
                }

                if (startDate != null && endDate != null && endDate!!.isBefore(startDate)) {
                    Text(
                        text = "The end date cannot be before the start date.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShowDatePicker(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val listener = DatePickerDialog.OnDateSetListener { _: DatePicker, year: Int, month: Int, day: Int ->
            onDateSelected(LocalDate.of(year, month + 1, day))
        }

        val dialog = DatePickerDialog(
            context,
            listener,
            initialDate.year,
            initialDate.monthValue - 1,
            initialDate.dayOfMonth
        )

        dialog.setOnCancelListener { onDismiss() }
        dialog.show()

        onDispose {
            dialog.dismiss()
        }
    }
}