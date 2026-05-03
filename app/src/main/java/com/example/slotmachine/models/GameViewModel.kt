package com.example.slotmachine.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.slotmachine.database.GameRepository
import com.example.slotmachine.database.UserRepository
import com.example.slotmachine.database.UserEntity
import com.example.slotmachine.database.GameHistory
import com.example.slotmachine.database.PlayerStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GameViewModel : ViewModel() {

    // Текущий пользователь
    var currentUser: UserEntity? = null

    // Игровые данные
    var user = User(5000)  // Временный объект, но баланс будем брать из БД
    val slotMachine = SlotMachine(user)

    // Репозитории
    lateinit var soundManager: SoundManager
    lateinit var gameRepository: GameRepository
    lateinit var userRepository: UserRepository

    // Состояние игры
    var isSpinning = false
    var isAutoSpinning = false
    var autoSpinCount = 0
    var autoSpinMax = 0
    var autoSpinBet = 0
    var isMusicEnabled = true
    var isSoundEnabled = true

    // Результаты
    var lastResults: Array<SlotMachine.Slots>? = null
    var lastBet = 0
    var lastWinnings = 0
    var lastMultiplier = 0
    var lastMessage = "🎲 СДЕЛАЙТЕ СТАВКУ!"

    // Текущие символы
    var currentSlot1 = "🍇"
    var currentSlot2 = "🍇"
    var currentSlot3 = "🍇"

    // 👇 Функция для загрузки баланса из БД
    suspend fun loadUserBalance() {
        currentUser?.let { userEntity ->
            val balance = withContext(Dispatchers.IO) {
                gameRepository.loadBalance(userEntity.email)
            }
            user.balance = balance
        }
    }

    // 👇 Функция для сохранения баланса в БД
    fun saveBalance() {
        currentUser?.let { userEntity ->
            viewModelScope.launch(Dispatchers.IO) {
                gameRepository.updateBalance(userEntity.email, user.balance)
            }
        }
    }

    // Сохранить результат игры
    fun saveGameResult(bet: Int, results: Array<String>, winnings: Int, balanceAfter: Int) {
        viewModelScope.launch {
            currentUser?.let { user ->
                gameRepository.saveGameResult(
                    user.email,
                    bet,
                    results,
                    winnings,
                    balanceAfter
                )
            }
        }
    }

    // Вход в систему
    suspend fun login(email: String, password: String): Boolean {
        val user = userRepository.login(email, password)
        return if (user != null) {
            currentUser = user
            loadUserBalance()  // 👈 ЗАГРУЖАЕМ БАЛАНС ПРИ ВХОДЕ
            true
        } else {
            false
        }
    }

    // Регистрация
    suspend fun register(email: String, nickname: String, password: String): Boolean {
        return userRepository.register(email, nickname, password)
    }

    // Выход
    fun logout() {
        currentUser = null
        user.balance = 5000  // Сбрасываем на стартовый
    }

    // Получить статистику пользователя
    suspend fun getUserStats(): PlayerStats? {
        return currentUser?.let { user ->
            gameRepository.getUserStats(user.email).firstOrNull()
        }
    }

    // Получить историю игр пользователя
    suspend fun getUserGames(): List<GameHistory> {
        return currentUser?.let { user ->
            gameRepository.getUserGames(user.email).firstOrNull() ?: emptyList()
        } ?: emptyList()
    }

    // Получить топ выигрышей пользователя
    suspend fun getUserTopWins(): List<GameHistory> {
        return currentUser?.let { user ->
            gameRepository.getUserTopWins(user.email).firstOrNull() ?: emptyList()
        } ?: emptyList()
    }

    override fun onCleared() {
        super.onCleared()
        if (::soundManager.isInitialized) {
            soundManager.release()
        }
    }
}