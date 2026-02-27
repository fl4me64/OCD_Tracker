package com.fl4me.ocdtracker.ui.screens

import android.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fl4me.ocdtracker.model.DateRange
import com.fl4me.ocdtracker.ui.components.CustomDateRangeDialog
import com.fl4me.ocdtracker.viewmodel.OcdViewModel
import com.fl4me.ocdtracker.viewmodel.SettingsViewModel
import com.github.mikephil.charting.charts.LineChart
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ObsessionDetailsScreen(obsession: String, ocdViewModel: OcdViewModel, settingsViewModel: SettingsViewModel) {
    val allResults by ocdViewModel.allDailyResults.collectAsState()
    val allMoods by ocdViewModel.allDailyMoods.collectAsState()
    val entries by ocdViewModel.ocdEntries.collectAsState()
    val dateFormat by settingsViewModel.dateFormat.collectAsState()

    // Date range variables
    var selectedRange by remember { mutableStateOf(DateRange.PAST_WEEK) }
    var previousRange by remember { mutableStateOf<DateRange?>(null) }
    var customStartDate by remember { mutableStateOf<LocalDate?>(null) }
    var customEndDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val filteredDateRange = when (selectedRange) {
        DateRange.PAST_WEEK -> today.minusWeeks(1)
        DateRange.PAST_MONTH -> today.minusMonths(1)
        DateRange.PAST_YEAR -> today.minusYears(1)
        DateRange.ALL_TIME -> null
        DateRange.CUSTOM -> customStartDate
    }

    // Find the OcdEntry object in entries that matches the name of the current obsession
    val obsessionEntry = entries.find { it.obsession == obsession }

    // Execute the block inside if obsessionEntry is not null; otherwise, return an empty list
    val filteredResults = obsessionEntry?.let { entry ->
        // List of DailyResult objects
        allResults
            // Only keep the results where the obsessionId matches the id of the current obsession
            .filter { it.obsessionId == entry.id }
            .filter {
                filteredDateRange?.let { it2 -> it.date >= it2 } ?: true &&
                (selectedRange != DateRange.CUSTOM || customEndDate?.let { end -> it.date <= end } ?: true)
            }
            // Sort the filtered results by date in ascending order
            .sortedBy { it.date }
        // Return an empty list if obsessionEntry is null
    } ?: emptyList()

    // Mood data
    val sortedMoods = allMoods
        .filter {
            filteredDateRange?.let { it2 -> it.date >= it2 } ?: true &&
            (selectedRange != DateRange.CUSTOM || customEndDate?.let { end -> it.date <= end } ?: true)
        }
        .sortedBy { it.date }

    val moodData = sortedMoods.map { it.date to it.mood.toFloat() }

    val averageMood = sortedMoods.map { it.mood }.average()
    val highestMood = sortedMoods.maxOfOrNull { it.mood }
    val highestMoodEntry = sortedMoods.maxByOrNull { it.mood }
    val lowestMood = sortedMoods.minOfOrNull { it.mood }
    val lowestMoodEntry = sortedMoods.minByOrNull { it.mood }

    // Success level data
    /*val averageSuccess = if (filteredResults.isNotEmpty()) {
        filteredResults.map { it.successLevel }.average()
    } else null

    val highestSuccess = filteredResults.maxOfOrNull { it.successLevel }
    val lowestSuccess = filteredResults.minOfOrNull { it.successLevel }*/
    val trackedDays = filteredResults.size

    // Map to date and successLevel
    val successLevelData = filteredResults
        .filter { it.successLevel != null }
        .map { it.date to it.successLevel!!.toFloat() }

    var successChartRef by remember { mutableStateOf<LineChart?>(null) }
    var moodChartRef by remember { mutableStateOf<LineChart?>(null) }

    var selectedEntryDate by remember { mutableStateOf<LocalDate?>(null) }
    var showEntryDialog by remember { mutableStateOf(false) }
    val selectedEntry = filteredResults.find { it.date == selectedEntryDate }
    val selectedMoodEntry = sortedMoods.find { it.date == selectedEntryDate }

    Scaffold { padding->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    successChartRef?.highlightValue(null)
                    moodChartRef?.highlightValue(null)
                }
        ) {
            Column(modifier = Modifier
                .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(15.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DateRangeChip(
                        selectedRange = selectedRange,
                        onRangeSelected = { selected ->
                            if(selected == DateRange.CUSTOM) {
                                previousRange = selectedRange
                                selectedRange = selected
                                showDateRangePicker = true
                            } else {
                                selectedRange = selected
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "${filteredResults.size} ${if (filteredResults.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp),
                        textAlign = TextAlign.Center
                    )

                    if (selectedRange == DateRange.CUSTOM && customStartDate != null && customEndDate != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "From ${customStartDate?.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))} to ${customEndDate?.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(15.dp))

                Text(
                    text = "Obsession:",
                    modifier = Modifier.padding(horizontal = 15.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = obsession,
                    modifier = Modifier.padding(horizontal = 15.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Your Statistics:",
                    modifier = Modifier
                        .fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                HorizontalDivider(
                    modifier = Modifier
                        .padding(top = 8.dp, start = 15.dp, end = 15.dp),
                    thickness = DividerDefaults.Thickness, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                if(filteredResults.size > 1) {
                    Text(
                        text = "Success:",
                        modifier = Modifier
                            .padding(horizontal = 15.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    // Success level statistics
                    if (filteredResults.isNotEmpty()) {
                        val validResults = filteredResults.filter { it.successLevel != null }

                        if (validResults.isNotEmpty()) {
                            val averageSuccess = validResults.map { it.successLevel!! }.average()
                            val highestSuccessEntry = validResults.maxByOrNull { it.successLevel!! }
                            val lowestSuccessEntry = validResults.minByOrNull { it.successLevel!! }

                            Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)) {
                                Text(
                                    text = "Average Success: ${String.format("%.1f", averageSuccess)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Highest Success: ${highestSuccessEntry?.successLevel} (${highestSuccessEntry?.date?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy"))})",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                    if (highestSuccessEntry != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "View Entry",
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable {
                                                    selectedEntryDate = highestSuccessEntry.date
                                                    showEntryDialog = true
                                                }
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Lowest Success: ${lowestSuccessEntry?.successLevel} (${lowestSuccessEntry?.date?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy"))})",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                    if (lowestSuccessEntry != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "View Entry",
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clickable {
                                                    selectedEntryDate = lowestSuccessEntry.date
                                                    showEntryDialog = true
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        /*val averageSuccess = filteredResults.map { it.successLevel }.average()
                        val highestSuccess = filteredResults.maxOfOrNull { it.successLevel }
                        val highestSuccessEntry = filteredResults.maxByOrNull { it.successLevel }
                        val lowestSuccess = filteredResults.minOfOrNull { it.successLevel }
                        val lowestSuccessEntry = filteredResults.minByOrNull { it.successLevel }

                        Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)) {
                            Text(
                                text = "Average Success: ${String.format("%.1f", averageSuccess)}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text( // Add which day the highest success was
                                    text = "Highest Success: ${highestSuccessEntry?.successLevel} (${highestSuccessEntry?.date?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) })",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )

                                if (highestSuccessEntry != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "View Entry",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable {
                                                selectedEntryDate = highestSuccessEntry.date
                                                showEntryDialog = true
                                            }
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text( // Add which day the lowest success was
                                    text = "Lowest Success: ${lowestSuccessEntry?.successLevel} (${lowestSuccessEntry?.date?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) })",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )

                                if (lowestSuccessEntry != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "View Entry",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable {
                                                selectedEntryDate = lowestSuccessEntry.date
                                                showEntryDialog = true
                                            }
                                    )
                                }
                            }
                        }*/
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mood statistics
                    if (sortedMoods.isNotEmpty()) {
                        Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)) {
                            Text(
                                text = "Mood:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Average Mood: ${String.format("%.1f", averageMood)}", style = MaterialTheme.typography.headlineSmall)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Highest Mood: ${highestMoodEntry?.mood} (${highestMoodEntry?.date?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) })", style = MaterialTheme.typography.headlineSmall)

                                if (highestMoodEntry != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "View Entry",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable {
                                                selectedEntryDate = highestMoodEntry.date
                                                showEntryDialog = true
                                            }
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Lowest Mood: ${lowestMoodEntry?.mood} (${lowestMoodEntry?.date?.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) })", style = MaterialTheme.typography.headlineSmall)

                                if (lowestMoodEntry != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "View Entry",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable {
                                                selectedEntryDate = lowestMoodEntry.date
                                                showEntryDialog = true
                                            }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    insufficientDataMessage()
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Your Visual Trends:",
                    modifier = Modifier
                        .fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                HorizontalDivider(
                    modifier = Modifier
                        .padding(top = 8.dp, start = 15.dp, end = 15.dp),
                    thickness = DividerDefaults.Thickness, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                if(filteredResults.size > 1) {
                    // Success over Time chart
                    Text(
                        text = "Success Trend over Time:",
                        modifier = Modifier.padding(horizontal = 15.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (successLevelData.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .height(300.dp)
                                .fillMaxWidth()
                        ) {
                            LineChartView(
                                dataPoints = successLevelData,
                                chartTitle = "Success over Time",
                                lineColor = Color.BLUE,
                                dateFormat = dateFormat.pattern,
                                onChartReady = { chart -> successChartRef = chart }
                            )
                        }
                    } else {
                        Text(
                            text = "There are no results yet for this obsession.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    // Mood over Time chart
                    Text(
                        text = "Mood Trend over Time:",
                        modifier = Modifier.padding(horizontal = 15.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    if (moodData.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .height(300.dp)
                                .fillMaxWidth()
                        ) {
                            LineChartView(
                                dataPoints = moodData,
                                chartTitle = "Mood over Time",
                                lineColor = Color.MAGENTA,
                                dateFormat = dateFormat.pattern,
                                onChartReady = { chart -> moodChartRef = chart }
                            )
                        }
                    } else {
                        Text(
                            text = "There are no results yet for this obsession.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    insufficientDataMessage()
                }

                Spacer(modifier = Modifier.height(50.dp))
            }
        }
    }

    if (showEntryDialog && selectedEntryDate != null) {
        val resultEntry = filteredResults.find { it.date == selectedEntryDate }
        val moodEntry = sortedMoods.find { it.date == selectedEntryDate }

        AlertDialog(
            onDismissRequest = { showEntryDialog = false },
            confirmButton = {
                FilledTonalButton(onClick = { showEntryDialog = false }) {
                    Text("OK")
                }
            },
            title = {
                Text("${selectedEntryDate?.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))}")
            },
            text = {
                Column {
                    moodEntry?.let {
                        Text("Mood: ${it.mood}")
                    } ?: Text("No mood data available.")

                    Spacer(modifier = Modifier.height(8.dp))

                    resultEntry?.let {
                        Text(
                            text = if(it.successLevel != null) {
                                "Success Level: ${it.successLevel}"
                            } else {
                                "Success Level: N/A"
                            }
                        )
                        Text("Comment: ${it.comment}")
                    } ?: Text("No success data available.")
                }
            }
        )
    }

    if (showDateRangePicker) {
        CustomDateRangeDialog(
            onDismiss = {
                showDateRangePicker = false
                previousRange?.let { selectedRange = it }
            },
            onDateRangeSelected = { start, end ->
                customStartDate = start
                customEndDate = end
                selectedRange = DateRange.CUSTOM
                showDateRangePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeChip(
    selectedRange: DateRange,
    onRangeSelected: (DateRange) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var buttonLength by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FilledTonalButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .onGloballyPositioned { coordinates ->
                        buttonLength = coordinates.size.width
                    }
            ) {
                Text(text = selectedRange.label)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .width(with(LocalDensity.current) { buttonLength.toDp() })
            ) {
                DateRange.entries.forEach { range ->
                    DropdownMenuItem(
                        text = { Text(range.label) },
                        onClick = {
                            expanded = false
                            onRangeSelected(range)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun insufficientDataMessage() {
    Text(
        text = "You don’t have enough data here yet. Come back when you’ve logged more entries.",
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}