package com.boardverse.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String, // "LUDO" or "SNAKES"
    val winnerName: String,
    val winnerColor: String,
    val winnerIsHuman: Boolean,
    val hadAiOpponents: Boolean,
    val playerCount: Int,
    val durationSeconds: Long,
    val totalRolls: Int,
    val standingsJson: String,
    val playedAtMillis: Long = System.currentTimeMillis()
)
