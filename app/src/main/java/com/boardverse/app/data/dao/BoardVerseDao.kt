package com.boardverse.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.boardverse.app.data.entities.MatchHistoryEntity
import com.boardverse.app.data.entities.SavedMatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BoardVerseDao {
    @Query("SELECT * FROM match_history ORDER BY playedAtMillis DESC")
    fun observeMatchHistory(): Flow<List<MatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchHistory(entry: MatchHistoryEntity)

    @Query("DELETE FROM match_history")
    suspend fun clearMatchHistory()

    @Query("SELECT * FROM saved_matches ORDER BY savedAtMillis DESC")
    fun observeSavedMatches(): Flow<List<SavedMatchEntity>>

    @Query("SELECT * FROM saved_matches WHERE slotId = :slotId LIMIT 1")
    suspend fun getSavedMatch(slotId: Int): SavedMatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedMatch(match: SavedMatchEntity)

    @Query("DELETE FROM saved_matches WHERE slotId = :slotId")
    suspend fun deleteSavedMatch(slotId: Int)

    @Query("DELETE FROM saved_matches")
    suspend fun clearAllSavedMatches()
}
