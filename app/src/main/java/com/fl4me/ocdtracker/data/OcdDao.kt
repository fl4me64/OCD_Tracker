package com.fl4me.ocdtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.fl4me.ocdtracker.model.DailyMoodEntity
import com.fl4me.ocdtracker.model.DailyResultEntity
import com.fl4me.ocdtracker.model.OcdEntryEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface OcdDao {
    // Custom SQL query to retrieve all records from ocd_entries and order them by severity in descending order
    @Query("SELECT * FROM ocd_entries ORDER BY severity DESC")
    // Return a Flow of a list of OcdEntryEntity items that automatically updates
    fun getAllEntries(): Flow<List<OcdEntryEntity>>

    // Insert a single OcdEntryEntity into the database
    @Insert suspend fun insert(entry: OcdEntryEntity)

    // Update an existing OcdEntryEntity in the database
    @Update suspend fun update(entry: OcdEntryEntity)

    // Delete the specified OcdEntryEntity from the database
    @Delete suspend fun delete(entry: OcdEntryEntity)

    // Insert a list of DailyResultEntity objects, and if there is a conflict, the existing row is replaced
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyResults(results: List<DailyResultEntity>)

    // Custom SQL query to retrieve entries from the daily_results table that match the provided date
    @Query("SELECT * FROM daily_results WHERE date = :date")
    suspend fun getDailyResultsByDate(date: LocalDate): List<DailyResultEntity>

    // For seeding
    @Query("SELECT * FROM ocd_entries")
    suspend fun getAllEntriesNow(): List<OcdEntryEntity>

    // Get all daily results, ordered by date
    @Query("SELECT * FROM daily_results ORDER BY date DESC")
    fun getAllDailyResults(): Flow<List<DailyResultEntity>>

    // Delete all daily results for seeding and testing purposes
    @Query("DELETE FROM daily_results")
    suspend fun deleteAllDailyResults()

    @Query("""
    SELECT o.id AS obsessionId, 
           o.obsession AS obsessionName, 
           AVG(d.successLevel) AS averageSuccess
    FROM ocd_entries o
    LEFT JOIN daily_results d ON o.id = d.obsessionId
    GROUP BY o.id
""")
    fun getAverageSuccessRatings(): Flow<List<ObsessionStatistics>>

    // Insert or replace the mood for the day
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyMood(mood: DailyMoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyMoods(moods: List<DailyMoodEntity>)

    // Get the mood for a specific date
    @Query("SELECT * FROM daily_mood WHERE date = :date")
    suspend fun getDailyMoodByDate(date: LocalDate): DailyMoodEntity?

    // Get all daily moods
    @Query("SELECT * FROM daily_mood ORDER BY date ASC")
    fun getAllDailyMoods(): Flow<List<DailyMoodEntity>>

    // Delete all daily mood data
    @Query("DELETE FROM daily_mood")
    suspend fun deleteAllDailyMoods()

    @Query("SELECT * FROM daily_results ORDER BY date DESC")
    suspend fun getAllDailyResultsNow(): List<DailyResultEntity>

    @Query("SELECT * FROM daily_mood ORDER BY date ASC")
    suspend fun getAllDailyMoodsNow(): List<DailyMoodEntity>

    @Query("DELETE FROM ocd_entries")
    suspend fun deleteAllEntries()
}