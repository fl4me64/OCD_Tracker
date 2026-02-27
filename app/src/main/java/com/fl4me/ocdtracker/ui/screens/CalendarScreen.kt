package com.fl4me.ocdtracker.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fl4me.ocdtracker.viewmodel.OcdViewModel
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CalendarScreen(datesWithEntries: Set<LocalDate>, viewModel: OcdViewModel) {
    val entries by viewModel.ocdEntries.collectAsState()

    val today = remember { LocalDate.now() }
    val endMonth = remember { YearMonth.from(today) }
    val startMonth = remember(datesWithEntries) { datesWithEntries.minOrNull()?.let { YearMonth.from(it) } ?: endMonth }

    val reversedMonths = remember(startMonth, endMonth) {
        generateSequence(endMonth) { it.minusMonths(1) }
            .takeWhile { !it.isBefore(startMonth) }
            .toList()
    }

    val showDialog = remember { mutableStateOf(false) }
    val selectedDate = remember { mutableStateOf<LocalDate?>(null) }

    val dialogMood = remember { mutableStateOf<Int?>(null) }
    val dialogResults = remember { mutableStateOf<List<com.fl4me.ocdtracker.model.DailyResultEntity>>(emptyList()) }

    val coroutineScope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
    ) {
        items(reversedMonths) { month ->
            MonthCalendarView(
                yearMonth = month,
                datesWithEntries = datesWithEntries,
                onDayClick = { date ->
                    selectedDate.value = date
                    showDialog.value = true

                    coroutineScope.launch {
                        val results = viewModel.getDailyResultsByDate(date)
                        val mood = viewModel.getDailyMoodByDate(date)

                        dialogResults.value = results
                        dialogMood.value = mood?.mood
                    }
                }
            )
        }
    }

    if (showDialog.value && selectedDate.value != null) {
        val date = selectedDate.value!!

        val context = LocalContext.current

        AlertDialog(
            onDismissRequest = {
                showDialog.value = false
            },
            confirmButton = {
                Button(onClick = { showDialog.value = false }) {
                    Text("Close")
                }
            },
            title = {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selectedDate.value!!.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")))
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        val textToCopy = buildString {
                            append("${date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))}\n\n")

                            dialogMood.value?.let { mood ->
                                append("Mood: $mood/10\n\n")
                            }

                            if (dialogResults.value.isEmpty()) {
                                append("There is no data recorded for this day.\n")
                            } else {
                                dialogResults.value.forEachIndexed { index, result ->
                                    val obsession = entries.find { it.id == result.obsessionId }?.obsession ?: "Unknown Obsession"
                                    append("**$obsession**\n") // Mark bold with ** for clarity
                                    if (result.successLevel.toString() == "null") {
                                        append("This obsession is not applicable for this day.\n")
                                    } else {
                                        append("Success Level: ${result.successLevel}/10\n")
                                        if (result.comment.isNotBlank()) {
                                            append("Comment: ${result.comment}\n")
                                        }
                                    }
                                    if (index != dialogResults.value.lastIndex) {
                                        append("\n---------------------\n\n") // Divider
                                    }
                                }
                            }
                        }
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Daily Results", textToCopy))
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy results to clipboard"
                        )
                    }
                }
            },
            text = {
                if(!datesWithEntries.contains(date)) {
                    Text("There is no data recorded for this day.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dialogMood.value?.let { mood ->
                            item {
                                Text("Mood: $mood/10")
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }

                        if (dialogResults.value.isEmpty()) {
                            item {
                                Text("There is no result recorded for this day.")
                            }
                        } else {
                            itemsIndexed(dialogResults.value) { index, result ->
                                val obsession = entries.find { it.id == result.obsessionId }?.obsession ?: "Unknown Obsession"

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(text = obsession, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                    if (result.successLevel.toString() == "null") {
                                        Text("This obsession is not applicable for this day.")
                                    } else {
                                        Text("Success Level: ${result.successLevel}/10")
                                        if (result.comment.isNotBlank()) {
                                            Text("Comment: ${result.comment}")
                                        }
                                    }

                                    if(index != dialogResults.value.lastIndex) {
                                        Spacer(modifier = Modifier.height(8.dp))

                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = DividerDefaults.color
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MonthCalendarView(
    yearMonth: YearMonth,
    datesWithEntries: Set<LocalDate>,
    onDayClick: (LocalDate) -> Unit
) {
    val firstOfMonth = yearMonth.atDay(1)
    val lastOfMonth = yearMonth.atEndOfMonth()

    val daysInMonth = remember(yearMonth) {
        val dates = mutableListOf<LocalDate>()
        var current = firstOfMonth
        while (!current.isAfter(lastOfMonth)) {
            dates.add(current)
            current = current.plusDays(1)
        }
        dates
    }

    val firstDayOfWeek = DayOfWeek.SUNDAY
    val leadingEmptyCells = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val totalCells = leadingEmptyCells + daysInMonth.size
    val trailingEmptyCells = (7 - (totalCells % 7)) % 7 // ensures full last row

    val calendarCells = buildList {
        repeat(leadingEmptyCells) {
            add(null) // Empty leading day
        }
        daysInMonth.forEach { add(it) }
        repeat(trailingEmptyCells) {
            add(null) // Empty trailing day
        }
    }

    val weeks = calendarCells.chunked(7)

    Column(modifier = Modifier.padding(vertical = 16.dp)) {
        Text(
            text = "${yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${yearMonth.year}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        WeekDayHeaderRow()

        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .let {
                                if (date != null) it.clickable {
                                    onDayClick(date)
                                } else it
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Colored dot indicator or empty space placeholder
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            color = if(datesWithEntries.contains(date)) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.background
                                            },
                                            shape = MaterialTheme.shapes.small
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun WeekDayHeaderRow() {
    val daysOfWeek = listOf(
        DayOfWeek.SUNDAY,
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY
    )

    Row(Modifier.fillMaxWidth()) {
        daysOfWeek.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}