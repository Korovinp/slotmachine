package com.example.slotmachine.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    // Вставить игру
    @Insert
    suspend fun insertGame(game: GameHistory)

    // Получить все игры пользователя
    @Query("SELECT * FROM game_history WHERE userEmail = :userEmail ORDER BY date DESC")
    fun getUserGames(userEmail: String): Flow<List<GameHistory>>

    // Получить последние 50 игр пользователя
    @Query("SELECT * FROM game_history WHERE userEmail = :userEmail ORDER BY date DESC LIMIT 50")
    fun getRecentUserGames(userEmail: String): Flow<List<GameHistory>>

    // Получить статистику пользователя
    @Query("SELECT * FROM player_stats WHERE userEmail = :userEmail")
    fun getUserStats(userEmail: String): Flow<PlayerStats?>

    // Обновить статистику
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateStats(stats: PlayerStats)

    // 👇 НОВЫЙ МЕТОД - обновить баланс
    @Query("UPDATE player_stats SET currentBalance = :newBalance WHERE userEmail = :userEmail")
    suspend fun updateBalance(userEmail: String, newBalance: Int)

    // Получить топ выигрышей пользователя
    @Query("SELECT * FROM game_history WHERE userEmail = :userEmail ORDER BY winnings DESC LIMIT 10")
    fun getUserTopWins(userEmail: String): Flow<List<GameHistory>>

    // Получить глобальный топ выигрышей (все пользователи)
    @Query("SELECT * FROM game_history ORDER BY winnings DESC LIMIT 50")
    fun getGlobalTopWins(): Flow<List<GameHistory>>

    // Очистить историю пользователя
    @Query("DELETE FROM game_history WHERE userEmail = :userEmail")
    suspend fun clearUserHistory(userEmail: String)
}