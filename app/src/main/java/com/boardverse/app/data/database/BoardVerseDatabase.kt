package com.boardverse.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.boardverse.app.data.dao.BoardVerseDao
import com.boardverse.app.data.entities.MatchHistoryEntity
import com.boardverse.app.data.entities.SavedMatchEntity

@Database(
    entities = [MatchHistoryEntity::class, SavedMatchEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BoardVerseDatabase : RoomDatabase() {
    abstract fun boardVerseDao(): BoardVerseDao

    companion object {
        @Volatile
        private var INSTANCE: BoardVerseDatabase? = null

        fun getInstance(context: Context): BoardVerseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BoardVerseDatabase::class.java,
                    "boardverse_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
