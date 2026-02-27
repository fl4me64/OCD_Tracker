package com.fl4me.ocdtracker.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fl4me.ocdtracker.data.DataStoreManager
import com.fl4me.ocdtracker.data.ObsessionStatistics
import com.fl4me.ocdtracker.data.OcdDatabase
import com.fl4me.ocdtracker.model.DailyMoodEntity
import com.fl4me.ocdtracker.model.DailyResultEntity
import com.fl4me.ocdtracker.model.ExportDailyObsessionResult
import com.fl4me.ocdtracker.model.ExportDailyResults
import com.fl4me.ocdtracker.model.ExportData
import com.fl4me.ocdtracker.model.ExportObsessionInfo
import com.fl4me.ocdtracker.model.OcdEntryEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class OcdViewModel(application: Application) : AndroidViewModel(application) {
    // Initialize the dao from the Room database (OcdDatabase) using the application context
    // ocdDao() returns an interface for database operations

    private val dataStoreManager = DataStoreManager(application)

    private val dao = OcdDatabase.getDatabase(application).ocdDao()

    // Create a hot StateFlow from a cold Flow from the DAO, collecting only when there is a subscriber to ocdEntries
    val ocdEntries: StateFlow<List<OcdEntryEntity>> =
        dao.getAllEntries().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Track the currently selected OCD entry
    var selectedEntry: OcdEntryEntity? by mutableStateOf(null)
    // The getter is public, but the setter is private
    private set

    // StateFlow to hold the day's results
    private val _todayResults = MutableStateFlow<List<DailyResultEntity>>(emptyList())
    val todayResults: StateFlow<List<DailyResultEntity>> = _todayResults

    // Expose the daily results
    val allDailyResults: StateFlow<List<DailyResultEntity>> =
        dao.getAllDailyResults().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Expose daily mood data
    val allDailyMoods: StateFlow<List<DailyMoodEntity>> =
        dao.getAllDailyMoods().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val obsessionAverages: StateFlow<List<ObsessionStatistics>> =
        dao.getAverageSuccessRatings()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Daily mood
    private val _dailyMood = MutableStateFlow<DailyMoodEntity?>(null)
    val dailyMood: StateFlow<DailyMoodEntity?> = _dailyMood

    // Set of dates with daily entries
    val datesWithEntries: StateFlow<Set<LocalDate>> =
        combine(allDailyResults, allDailyMoods) { results, moods ->
            val resultDates = results.map { it.date }.toSet()
            val moodDates = moods.map { it.date }.toSet()
            // Only include dates with both results and mood data
            resultDates.intersect(moodDates)
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptySet())

    val lastResetDateFlow: Flow<LocalDate?> = dataStoreManager.lastResetDate

    fun selectEntry(entry: OcdEntryEntity?) {
        selectedEntry = entry
    }

    fun addEntry(obsession: String, severity: Int, responsePrevention: String) = viewModelScope.launch {
        dao.insert(OcdEntryEntity(obsession = obsession, severity = severity, responsePrevention = responsePrevention))
    }

    fun updateEntry(entry: OcdEntryEntity) {
        viewModelScope.launch {
            dao.update(entry)
        }
    }

    fun saveDailyResults(successRatings: Map<Int, Int>, comments: Map<Int, String>, naStates: Map<Int, Boolean>, mood: Int) {
        val today = LocalDate.now()

        val results = naStates.map { (obsessionId, isNA) ->
            Log.d("naStates", "Obs ID: $obsessionId, isNA: $isNA")

            val rating = if (isNA) {
                null
            } else {
                successRatings[obsessionId]
            }

            val comment = if (isNA) {
                ""
            } else {
                comments[obsessionId] ?: ""
            }

            DailyResultEntity(
                date = today,
                obsessionId = obsessionId,
                successLevel = rating,
                comment = comment,
                isNA = isNA
            )
        }
        val moodEntity = DailyMoodEntity(date = today, mood = mood)

        viewModelScope.launch {
            Log.d("TodayResults", "Before Insert: ${results.map { it.id }}")
            dao.insertDailyResults(results)
            dao.insertDailyMood(moodEntity)
            Log.d("TodayResults", "After Insert: ${results.map { it.id }}")
            _todayResults.value = results // Update the cached flow
            Log.d("TodayResults", "After Update: ${_todayResults.value.map { it.id }}")
            _dailyMood.value = moodEntity
        }
        Log.d("SaveResults", "Saving ${results.size} results and mood $mood")
    }

    fun debugLogOcdEntries() {
        viewModelScope.launch {
            val entries = dao.getAllEntriesNow()
            Log.d("ExportCheck", "OCD Entries: $entries")
        }
    }

    // Load the day's results when the ViewModel is created
    init {
        loadDailyResults()
    }

    fun loadDailyResults() {
        viewModelScope.launch {
            _todayResults.value = dao.getDailyResultsByDate(LocalDate.now())
            _dailyMood.value = dao.getDailyMoodByDate(LocalDate.now())
        }
    }

    suspend fun getDailyResultsByDate(date: LocalDate): List<DailyResultEntity> {
        return dao.getDailyResultsByDate(date)
    }

    suspend fun getDailyMoodByDate(date: LocalDate): DailyMoodEntity? {
        return dao.getDailyMoodByDate(date)
    }

    // Seed the app with sample obsessions
    fun seedMockObsessions() = viewModelScope.launch {
        val existing = dao.getAllEntriesNow()
        if (existing.isEmpty()) {
            val samples = listOf(
                OcdEntryEntity(obsession = "Washing my hands after touching a used towel.", severity = 5, responsePrevention = "Touch a used towel and refrain from washing my hands."),
                OcdEntryEntity(obsession = "Checking repeatedly to make sure the front door is locked.", severity = 3, responsePrevention = "Only check to make sure the front door is locked once."),
                OcdEntryEntity(obsession = "Arranging the pencils on my desk so that they're perfectly straight.", severity = 4, responsePrevention = "Leave the pencils on my desk as they are.")
            )
            samples.forEach { dao.insert(it) }
        }
    }

    // Seed the app with sample daily results for testing purposes
    fun seedMockDailyResults() {
        viewModelScope.launch {
            val obsessions = dao.getAllEntriesNow()
            if (obsessions.isEmpty()) {
                return@launch
            }

            // Clear previous daily results for testing purposes
            dao.deleteAllDailyResults()
            dao.deleteAllDailyMoods()

            val now = LocalDate.now()
            val mockResults = mutableListOf<DailyResultEntity>()
            val mockMoods = mutableListOf<DailyMoodEntity>()

            for (i in 0 until 30) { // Seed for the past 30 days
                val date = now.minusDays(i.toLong())

                // Generate mood once per day
                val mood = (1..10).random()
                mockMoods.add(DailyMoodEntity(date = date, mood = mood))

                // Generate obsession results per day
                obsessions.forEach { entry ->
                    if ((0..1).random() == 1) { // Randomly include some entries each day
                        mockResults.add(
                            DailyResultEntity(
                                date = date,
                                obsessionId = entry.id,
                                successLevel = (1..10).random(),
                                comment = "Sample comment."
                            )
                        )
                    }
                }
            }

            dao.insertDailyResults(mockResults)
            mockMoods.forEach { dao.insertDailyMood(it) }
        }
    }

    fun deleteEntry(entry: OcdEntryEntity) {
        viewModelScope.launch {
            dao.delete(entry)
        }
    }

    fun insertEntry(entry: OcdEntryEntity) {
        viewModelScope.launch {
            dao.insert(entry)
        }
    }

    fun exportToPDF(obsessionId: Int, context: Context) {
        viewModelScope.launch {
            try {
                val obsession = ocdEntries.value.find { it.id == obsessionId }
                if (obsession == null) {
                    Toast.makeText(context, "Obsession not found", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val relatedResults = allDailyResults.value
                    .filter { it.obsessionId == obsessionId }
                    .sortedBy { it.date }

                if (relatedResults.isEmpty()) {
                    Toast.makeText(context, "No data to export for this obsession", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // Create PDF document
                val pdfDocument = PdfDocument()
                val paint = Paint()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
                var page = pdfDocument.startPage(pageInfo)
                var canvas = page.canvas

                var yPosition = 40

                paint.textSize = 16f
                canvas.drawText("Obsession: ${obsession.obsession}", 40f, yPosition.toFloat(), paint)
                yPosition += 30
                canvas.drawText("Severity: ${obsession.severity}", 40f, yPosition.toFloat(), paint)
                yPosition += 30
                canvas.drawText("Response Prevention: ${obsession.responsePrevention}", 40f, yPosition.toFloat(), paint)
                yPosition += 40

                paint.textSize = 14f
                val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")

                for (result in relatedResults) {
                    if (yPosition > 800) {
                        // Start new page
                        pdfDocument.finishPage(page)
                        page = pdfDocument.startPage(pageInfo)
                        canvas = page.canvas
                        yPosition = 40
                    }

                    canvas.drawText("Date: ${result.date.format(dateFormatter)}", 40f, yPosition.toFloat(), paint)
                    yPosition += 20
                    canvas.drawText("Success Level: ${result.successLevel}", 60f, yPosition.toFloat(), paint)
                    yPosition += 20
                    canvas.drawText("Comment: ${result.comment}", 60f, yPosition.toFloat(), paint)
                    yPosition += 30
                }

                pdfDocument.finishPage(page)

                // Save PDF
                val fileName = "obsession_export_${obsession.id}.pdf"
                val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                val file = File(directory, fileName)

                FileOutputStream(file).use { outputStream ->
                    pdfDocument.writeTo(outputStream)
                }

                pdfDocument.close()

                Toast.makeText(context, "PDF exported to ${file.absolutePath}", Toast.LENGTH_LONG).show()
                Log.d("ExportPDF", "Exported to ${file.absolutePath}")

            } catch (e: Exception) {
                Log.e("ExportPDF", "Error exporting PDF", e)
                Toast.makeText(context, "Failed to export PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Import and export
    suspend fun getExportData(): ExportData {
        val allObsessions = dao.getAllEntriesNow()
        val obsessionMap = allObsessions.associateBy { it.id }

        // Build static obsession info list
        val obsessionInfoList = allObsessions.map {
            ExportObsessionInfo(
                obsession = it.obsession,
                severity = it.severity,
                responsePrevention = it.responsePrevention
            )
        }

        // Build daily results
        val entriesByDate = dao.getAllDailyResultsNow().groupBy { it.date }
        val moodsByDate = dao.getAllDailyMoodsNow().associateBy { it.date }

        val dailyResults = entriesByDate.mapNotNull { (date, resultsForDate) ->
            val mood = moodsByDate[date]?.mood ?: return@mapNotNull null

            val dailyObsessions = resultsForDate.mapNotNull { result ->
                val obsessionName = obsessionMap[result.obsessionId]?.obsession ?: return@mapNotNull null

                if (result.isNA) {
                    // For N/A obsessions, we don't include success level and comment
                    ExportDailyObsessionResult(
                        obsession = obsessionName,
                        successLevel = null,
                        comment = "",
                        isNA = true
                    )
                } else {
                    // Regular obsession result
                    ExportDailyObsessionResult(
                        obsession = obsessionName,
                        successLevel = result.successLevel,
                        comment = result.comment,
                        isNA = false
                    )
                }
            }

            ExportDailyResults(
                date = date.toString(),
                mood = mood,
                obsessions = dailyObsessions
            )
        }

        return ExportData(
            obsessions = obsessionInfoList,
            dailyResults = dailyResults
        )
    }

    suspend fun importData(data: ExportData) {
        val existingObsessions = dao.getAllEntriesNow()
        val obsessionMap = existingObsessions.associateBy { it.obsession }

        val newObsessions = mutableListOf<OcdEntryEntity>()

        // 1. Insert new obsessions from the "obsessions" section of the import
        for (obsessionInfo in data.obsessions) {
            if (obsessionInfo.obsession !in obsessionMap) {
                newObsessions.add(
                    OcdEntryEntity(
                        obsession = obsessionInfo.obsession,
                        severity = obsessionInfo.severity,
                        responsePrevention = obsessionInfo.responsePrevention
                    )
                )
            }
        }

        // Insert new obsessions into the database
        newObsessions.forEach { dao.insert(it) }

        // Refresh obsession list to get correct IDs
        val updatedObsessions = dao.getAllEntriesNow().associateBy { it.obsession }

        // 2. Prepare mood + result entries from the dailyResults section
        val moodEntities = mutableListOf<DailyMoodEntity>()
        val resultEntities = mutableListOf<DailyResultEntity>()

        for (dailyResult in data.dailyResults) {
            val date = LocalDate.parse(dailyResult.date)

            moodEntities.add(
                DailyMoodEntity(
                    date = date,
                    mood = dailyResult.mood
                )
            )

            for (obsessionResult in dailyResult.obsessions) {
                val obsessionId = updatedObsessions[obsessionResult.obsession]?.id

                if (obsessionId != null) {
                    // If obsession is marked as N/A, set successLevel to null and comment to empty
                    val successLevel = if (obsessionResult.isNA) null else obsessionResult.successLevel
                    val comment = if (obsessionResult.isNA) "" else obsessionResult.comment

                    resultEntities.add(
                        DailyResultEntity(
                            date = date,
                            obsessionId = obsessionId,
                            successLevel = successLevel,
                            comment = comment
                        )
                    )
                } else {
                    // Optional: log or handle if obsession is missing
                    Log.w("Import", "Obsession not found for result: ${obsessionResult.obsession}")
                }
            }
        }

        // Insert moods and results into the database
        dao.insertDailyMoods(moodEntities)
        dao.insertDailyResults(resultEntities)

        Log.d("ImportDebug", "Inserted obsessions: $newObsessions")
        Log.d("ImportDebug", "Inserted mood entries: $moodEntities")
        Log.d("ImportDebug", "Inserted result entries: $resultEntities")
    }

    fun markLastResetDate(date: LocalDate) {
        viewModelScope.launch {
            dataStoreManager.setLastResetDate(date)
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            dao.deleteAllDailyResults()
            dao.deleteAllDailyMoods()
            dao.deleteAllEntries()
            dataStoreManager.setLastResetDate(LocalDate.now()) // Optional: track last reset
        }
    }
}