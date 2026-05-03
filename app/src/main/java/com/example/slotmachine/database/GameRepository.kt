package com.example.slotmachine.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class GameRepository(private val gameDao: GameDao) {

    // Сохранить результат игры
    fun saveGameResult(
        userEmail: String,
        bet: Int,
        results: Array<String>,
        winnings: Int,
        balanceAfter: Int
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val game = GameHistory(
                userEmail = userEmail,
                bet = bet,
                result1 = results[0],
                result2 = results[1],
                result3 = results[2],
                winnings = winnings,
                balanceAfter = balanceAfter,
                isWin = winnings > 0
            )
            gameDao.insertGame(game)
            updateStats(userEmail, bet, winnings, winnings > 0, balanceAfter)
        }
    }

    // Обновить статистику
    private suspend fun updateStats(
        userEmail: String,
        bet: Int,
        winnings: Int,
        isWin: Boolean,
        balanceAfter: Int
    ) {
        val currentStats = gameDao.getUserStats(userEmail).firstOrNull()
            ?: PlayerStats(userEmail = userEmail, currentBalance = balanceAfter)

        val newStats = currentStats.copy(
            totalSpins = currentStats.totalSpins + 1,
            totalWins = if (isWin) currentStats.totalWins + 1 else currentStats.totalWins,
            totalLoses = if (!isWin) currentStats.totalLoses + 1 else currentStats.totalLoses,
            maxWin = maxOf(currentStats.maxWin, winnings),
            totalBet = currentStats.totalBet + bet,
            totalWon = currentStats.totalWon + winnings,
            biggestMultiplier = if (winnings > 0 && winnings / bet > currentStats.biggestMultiplier)
                winnings / bet else currentStats.biggestMultiplier,
            currentBalance = balanceAfter  // 👈 СОХРАНЯЕМ ТЕКУЩИЙ БАЛАНС
        )

        gameDao.updateStats(newStats)
    }

    // 👇 Загрузить баланс
    suspend fun loadBalance(userEmail: String): Int {
        val stats = gameDao.getUserStats(userEmail).firstOrNull()
        return stats?.currentBalance ?: 5000
    }

    // Обновить баланс (без сохранения игры)
    fun updateBalance(userEmail: String, newBalance: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            gameDao.updateBalance(userEmail, newBalance)
        }
    }

    fun getUserGames(userEmail: String): Flow<List<GameHistory>> =
        gameDao.getUserGames(userEmail)

    fun getUserStats(userEmail: String): Flow<PlayerStats?> =
        gameDao.getUserStats(userEmail)

    fun getUserTopWins(userEmail: String): Flow<List<GameHistory>> =
        gameDao.getUserTopWins(userEmail)

    fun getGlobalTopWins(): Flow<List<GameHistory>> =
        gameDao.getGlobalTopWins()

    fun clearUserHistory(userEmail: String) {
        CoroutineScope(Dispatchers.IO).launch {
            gameDao.clearUserHistory(userEmail)
        }
    }
}