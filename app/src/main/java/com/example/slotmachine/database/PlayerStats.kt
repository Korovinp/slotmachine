package com.example.slotmachine.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey

@Entity(
    tableName = "player_stats",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["email"],
            childColumns = ["userEmail"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlayerStats(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userEmail: String,
    val totalSpins: Int = 0,
    val totalWins: Int = 0,
    val totalLoses: Int = 0,
    val maxWin: Int = 0,
    val totalBet: Int = 0,
    val totalWon: Int = 0,
    val biggestMultiplier: Int = 0,
    val currentBalance: Int = 5000
) {
    val winRate: Double
        get() = if (totalSpins > 0) {
            (totalWins.toDouble() / totalSpins * 100)
        } else {
            0.0
        }
}