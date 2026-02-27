package com.fl4me.ocdtracker.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.fl4me.ocdtracker.model.DailyResultEntity
import com.fl4me.ocdtracker.navigation.Screen
import com.fl4me.ocdtracker.viewmodel.OcdViewModel
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun DailyResultsScreen(
    viewModel: OcdViewModel,
    onContentChanged: (Boolean) -> Unit,
    onBackWithUnsavedChanges: () -> Unit,
    navController: NavController
) {
    val context = LocalContext.current

    val entries by viewModel.ocdEntries.collectAsState()

    // Get the saved results for the day
    val todayResults by viewModel.todayResults.collectAsState()

    val initialSuccessRating =
        remember(todayResults) { todayResults.associate { it.obsessionId to it.successLevel } }
    val initialComment =
        remember(todayResults) { todayResults.associate { it.obsessionId to it.comment } }

    val successRating = remember { mutableStateMapOf<Int, Int?>() }

    val comment = remember { mutableStateMapOf<Int, String>() }

    val allSelected = entries.all { successRating[it.id] != null }

    var fabVisible by remember { mutableStateOf(true) }

    var hasChanged by remember { mutableStateOf(false) } // Track if the user has made any changes

    val hasInteracted = remember(todayResults) {
        mutableStateMapOf<Int, Boolean>().apply {
            putAll(entries.associate { it.id to (initialSuccessRating[it.id] != null) })
        }
    }

    val initialMood = remember(todayResults) {
        viewModel.dailyMood.value?.mood ?: 5
    }
    val savedMood = viewModel.dailyMood.collectAsState().value?.mood ?: 5
    var mood by remember { mutableStateOf(5f) }
    val dailyMood by viewModel.dailyMood.collectAsState()

    val naCheckedState = remember { mutableStateMapOf<Int, Boolean>() }

    val today = LocalDate.now()
    val pastWeekDates = remember { (1..7).map { today.minusDays(it.toLong()) }.reversed() }

    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    // Check if the user has interacted with the mood slider yet
    val moodInteracted = remember { mutableStateOf(false) }

    val lastResetDate by viewModel.lastResetDateFlow.collectAsState(initial = null)

    LaunchedEffect(lastResetDate) {
        if (lastResetDate != today) {
            // New day — reset UI state without saving
            successRating.clear()
            comment.clear()
            mood = 5f
            hasChanged = false
            moodInteracted.value = false

            hasInteracted.clear()
            hasInteracted.putAll(entries.associate { it.id to false })

            // Notify ViewModel or DataStoreManager to mark today as reset
            viewModel.markLastResetDate(today)
        }
    }

    /*
    // Midnight reset effect
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
            val delayMillis = Duration.between(now, nextMidnight).toMillis()
            delay(delayMillis)

            // Load new day's data from DB (if any)
            viewModel.loadDailyResults()

            // Clear UI fields and reset sliders without saving anything to DB
            successRating.clear()
            comment.clear()
            mood = 5f
            hasChanged = false
            moodInteracted.value = false
        }
    }*/

    LaunchedEffect(todayResults, dailyMood, entries) {
        // Update when data from Room is available
        entries.forEach { entry ->
            val result = todayResults.find { it.obsessionId == entry.id }
            successRating[entry.id] = result?.successLevel ?: 5
            comment[entry.id] = result?.comment ?: ""
            hasInteracted[entry.id] = result?.successLevel != null

            naCheckedState[entry.id] = result?.isNA ?: false
        }

        // Only override if the user hasn't interacted the mood slider after the midnight reset
        val moodEntity = dailyMood
        if (!moodInteracted.value) {
            moodEntity?.mood?.let { moodValue ->
                mood = moodValue.toFloat()
                moodInteracted.value = true
            }
        }
    }

    fun checkForChanges() {
        val successChanged =
            successRating.any { (id, rating) -> initialSuccessRating[id] != rating }
        val commentChanged = comment.any { (id, text) -> initialComment[id] != text }
        val moodChanged = mood.toInt() != initialMood
        val changed = successChanged || commentChanged || moodChanged
        if (hasChanged != changed) {
            hasChanged = changed
            onContentChanged(changed)

            // Show the FAB if there are changes
            if(changed) {
                fabVisible = true
            }
        }
    }

    BackHandler(enabled = hasChanged) {
        onBackWithUnsavedChanges()
    }

    Scaffold(
        floatingActionButton = {
            if (fabVisible && allSelected && moodInteracted.value) {
                FloatingActionButton(onClick = {
                    val finalSuccessRatings = mutableMapOf<Int, Int>()
                    val finalComments = mutableMapOf<Int, String>()
                    val finalNaStates = mutableMapOf<Int, Boolean>()

                    entries.forEach { entry ->
                        val isNA = naCheckedState[entry.id] == true
                        finalNaStates[entry.id] = isNA

                        if (!isNA) {
                            successRating[entry.id]?.let { finalSuccessRatings[entry.id] = it }
                            finalComments[entry.id] = comment[entry.id] ?: ""
                        }
                    }

                    viewModel.saveDailyResults(finalSuccessRatings, finalComments, finalNaStates, mood.toInt())

                    viewModel.debugLogOcdEntries()

                    fabVisible = false
                    hasChanged = false
                    onContentChanged(false)

                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = "Save")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(1.dp))
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Calendar",
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clickable {
                                    navController.navigate(Screen.Calendar.route)
                                }
                        )
                        pastWeekDates.forEach { date ->
                            Text(
                                text = date.format(DateTimeFormatter.ofPattern("MMM dd")),
                                modifier = Modifier
                                    .clickable {
                                        selectedDate = date
                                        showDialog = true
                                    }
                                    .padding(8.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "How successful were you in managing your obsessions today?",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(15.dp))
                }

                items(entries) { entry ->
                    // val isLastItem = entries.last() == entry
                    val naChecked = naCheckedState[entry.id] ?: false

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.obsession,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(
                                    checked = naChecked,
                                    onCheckedChange = { checked ->
                                        naCheckedState[entry.id] = checked
                                        if (checked) {
                                            successRating[entry.id] = 5
                                            comment[entry.id] = ""
                                        } else {
                                            successRating[entry.id] = null
                                            hasInteracted[entry.id] = false
                                        }
                                        checkForChanges()
                                    }
                                )
                                Text(text = "N/A")
                            }
                        }

                        Spacer(modifier = Modifier.height(15.dp))

                        OutlinedTextField(
                            value = comment[entry.id] ?: "",
                            onValueChange = {
                                comment[entry.id] = it
                                checkForChanges()
                            },
                            label = { Text("Feel free to add any comments for this obsession.") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !naChecked
                        )

                        Spacer(modifier = Modifier.height(15.dp))

                        // Success rating slider
                        val rating = successRating[entry.id]
                        val interacted = hasInteracted[entry.id] == true

                        Slider(
                            value = (rating ?: 5).toFloat(),
                            onValueChange = {
                                val newValue = it.toInt()
                                successRating[entry.id] = newValue
                                if (!interacted) {
                                    hasInteracted[entry.id] = true
                                }
                                checkForChanges()
                            },
                            valueRange = 1f..10f,
                            steps = 8,
                            enabled = !naChecked,
                            colors = if (!interacted) {
                                SliderDefaults.colors(
                                    activeTrackColor = MaterialTheme.colorScheme.onSurface.copy(
                                        alpha = 0.3f
                                    ),
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(
                                        alpha = 0.3f
                                    ),
                                    thumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            } else {
                                SliderDefaults.colors()
                            }
                        )

                        Spacer(modifier = Modifier.height(15.dp))

                        Text(
                            text = when {
                                naChecked -> "N/A"
                                rating != null && hasInteracted[entry.id] == true -> "Success Level: ${rating}/10"
                                else -> "Select your success level for today."
                            },
                            color = when {
                                naChecked -> MaterialTheme.colorScheme.error
                                rating != null && hasInteracted[entry.id] == true -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.error
                            }
                        )

                        Spacer(modifier = Modifier.height(15.dp))

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = DividerDefaults.color
                        )

                        Spacer(modifier = Modifier.height(15.dp))

                        /*if(!isLastItem) {
                            Spacer(modifier = Modifier.height(15.dp))

                            HorizontalDivider(
                                thickness = 1.dp,
                                color = DividerDefaults.color
                            )

                            Spacer(modifier = Modifier.height(15.dp))
                        }*/
                    }
                }

                item {
                    Text(
                        text = "What was your mood today?",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(15.dp))

                    Slider(
                        value = mood,
                        onValueChange = {
                            mood = it
                            if (!moodInteracted.value) {
                                moodInteracted.value = true
                            }
                            checkForChanges()
                        },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = if (!moodInteracted.value) {
                            SliderDefaults.colors(
                                activeTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                thumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        } else {
                            SliderDefaults.colors()
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "\uD83D\uDE41") // Frowning face emoji
                        Text(text = "\uD83D\uDE04") // Smiling face emoji
                    }

                    Spacer(modifier = Modifier.height(15.dp))

                    Text(
                        text = if (moodInteracted.value) {
                            "Mood: ${mood.toInt()}/10"
                        } else {
                            "Select your mood for today."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (moodInteracted.value) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    if (showDialog && selectedDate != null) {
        var dateResults by remember { mutableStateOf<List<DailyResultEntity>>(emptyList()) }
        var dateMood by remember { mutableStateOf<Int?>(null) }

        LaunchedEffect(selectedDate) {
            val results = viewModel.getDailyResultsByDate(selectedDate!!)
            val moodEntry = viewModel.getDailyMoodByDate(selectedDate!!)
            dateResults = results
            dateMood = moodEntry?.mood
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                Button(onClick = { showDialog = false }) {
                    Text("Close")
                }
            },
            title = {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${selectedDate!!.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"))}")
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        val textToCopy = buildString {
                            append("${selectedDate!!.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"))}\n\n")

                            if (dateMood != null) {
                                append("Mood: ${dateMood}/10\n\n")
                            }
                            if (dateResults.isEmpty()) {
                                append("There is no data recorded for this day.\n")
                            } else {
                                dateResults.forEachIndexed { index, result ->
                                    val obsession =
                                        entries.find { it.id == result.obsessionId }?.obsession
                                            ?: "Unknown Obsession"
                                    append("**$obsession**\n") // Mark bold with ** for clarity

                                    if(result.successLevel.toString() == "null") {
                                        append("This obsession is not applicable for this day.\n")
                                    } else {
                                        append("Success Level: ${result.successLevel}/10\n")
                                        if (result.comment.isNotBlank()) {
                                            append("Comment: ${result.comment}\n")
                                        }
                                    }
                                    if (index != dateResults.lastIndex) {
                                        append("\n---------------------\n\n") // Divider
                                    }
                                }
                            }
                        }
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText(
                                "Daily Results",
                                textToCopy
                            )
                        )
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (dateMood != null) {
                        item {
                            Text("Mood: ${dateMood}/10")
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                    if (dateResults.isEmpty()) {
                        item {
                            Text("There is no data recorded for this day.")
                        }
                    } else {
                        itemsIndexed(dateResults) { index, result ->
                            val obsession = entries.find { it.id == result.obsessionId }?.obsession
                                ?: "Unknown Obsession"

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(text = obsession, fontWeight = FontWeight.Bold)

                                if(result.successLevel.toString() == "null") {
                                    Text("This obsession is not applicable for this day.\n")
                                } else {
                                    Text("Success Level: ${result.successLevel}/10")
                                    if (result.comment.isNotBlank()) {
                                        Text("Comment: ${result.comment}")
                                    }
                                }
                            }

                            if (index != dateResults.lastIndex) {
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
            },
        )
    }
}