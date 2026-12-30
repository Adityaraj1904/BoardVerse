package com.boardverse.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_matches")
data class SavedMatchEntity(
    @PrimaryKey val slotId: Int = 1, // Single active autosave slot per game type or 1/2
    val gameType: String, // "LUDO" or "SNAKES"
    val stateJson: String,
    val playerCount: Int,
    val currentPlayerName: String,
    val elapsedSeconds: Long,
    val savedAtMillis: Long = System.currentTimeMillis()
)
