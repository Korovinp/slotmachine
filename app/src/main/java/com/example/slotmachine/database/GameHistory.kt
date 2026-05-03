package com.example.slotmachine.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "game_history")
data class GameHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long = System.currentTimeMillis(), // время игры
    val bet: Int, // ставка
    val result1: String, // первый символ 🍇
    val result2: String, // второй символ 🍌
    val result3: String, // третий символ 🍀
    val winnings: Int, // выигрыш
    val balanceAfter: Int, // баланс после игры
    val isWin: Boolean, // победа или проигрыш
    val userEmail: String //почта
)