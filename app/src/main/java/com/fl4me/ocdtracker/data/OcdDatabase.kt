package com.fl4me.ocdtracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.fl4me.ocdtracker.model.DailyMoodEntity
import com.fl4me.ocdtracker.model.DailyResultEntity
import com.fl4me.ocdtracker.model.OcdEntryEntity

// Mark the class as a Room database
@Database(entities = [OcdEntryEntity::class, DailyResultEntity::class, DailyMoodEntity::class], version = 1)

// Specifies a class that helps Room handle complex data types not supported by default
@TypeConverters(Converters::class)
abstract class OcdDatabase : RoomDatabase() {
    // Abstract function to access the OcdDao DAO in order to interact with the database
    abstract fun ocdDao(): OcdDao

    // Allow static access to the database instance
    companion object {
        // Declare a singleton instance variable for the database, so that only one instance of the database exists and that instance is shared across all threads
        @Volatile private var INSTANCE: OcdDatabase? = null

        // Initializes the database and returns the instance
        fun getDatabase(context: Context): OcdDatabase {
            // Returns the database instance if it is not null; otherwise, makes it so that only one thread can enter the block at a time
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    // Provide application-level context, ensuring the database outlives any single Activity or Service
                    context.applicationContext,
                    // Reference to the abstract class OcdDatabase
                    OcdDatabase::class.java,
                    "ocd_db"
                // Creates the database instance and runs the "side effect" of storing the OcdDatabase instance (it) in the INSTANCE variable
                ).build().also { INSTANCE = it }
            }
        }
    }
}