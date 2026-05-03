package com.example.slotmachine.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.slotmachine.utils.PasswordHasher

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val email: String,
    val nickname: String,
    val passwordHash: String,
    val avatarUri: String? = null,  // Добавляем поле для URI аватарки
    val createdAt: Long = System.currentTimeMillis()
) {
    fun verifyPassword(password: String): Boolean {
        return PasswordHasher.verify(password, passwordHash)
    }

    companion object {
        fun create(email: String, nickname: String, password: String): UserEntity {
            return UserEntity(
                email = email,
                nickname = nickname,
                passwordHash = PasswordHasher.hash(password)
            )
        }
    }
}