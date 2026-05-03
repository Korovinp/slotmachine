package com.example.slotmachine.database

import com.example.slotmachine.utils.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class UserRepository(private val userDao: UserDao) {

    // Регистрация нового пользователя
    suspend fun register(email: String, nickname: String, password: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                // Проверяем, нет ли уже такого email
                val exists = userDao.isEmailExists(email) > 0
                if (exists) {
                    return@withContext false
                }

                // Создаем пользователя с хешированным паролем
                val user = UserEntity.create(email, nickname, password)
                userDao.insertUser(user)
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    // Вход в систему (теперь с проверкой хеша)
    suspend fun login(email: String, password: String): UserEntity? {
        return withContext(Dispatchers.IO) {
            val user = userDao.getUserByEmail(email)
            if (user != null && user.verifyPassword(password)) {
                user  // Пароль верный
            } else {
                null  // Пользователь не найден или пароль неверный
            }
        }
    }

    // Получить пользователя по email
    suspend fun getUser(email: String): UserEntity? {
        return withContext(Dispatchers.IO) {
            userDao.getUserByEmail(email)
        }
    }

    // Обновить профиль (с возможностью смены пароля)
    suspend fun updateUser(
        email: String,
        nickname: String? = null,
        newPassword: String? = null
    ): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val user = userDao.getUserByEmail(email) ?: return@withContext false

                val updatedUser = user.copy(
                    nickname = nickname ?: user.nickname,
                    passwordHash = newPassword?.let { PasswordHasher.hash(it) } ?: user.passwordHash
                )
                userDao.updateUser(updatedUser)
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    // Получить всех пользователей
    fun getAllUsers(): Flow<List<UserEntity>> = userDao.getAllUsers()

    suspend fun updateAvatar(email: String, avatarUri: String?): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                userDao.updateAvatar(email, avatarUri)
                true
            } catch (e: Exception) {
                false
            }
        }
    }

}