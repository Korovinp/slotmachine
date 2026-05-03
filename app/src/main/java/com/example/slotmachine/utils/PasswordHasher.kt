package com.example.slotmachine.utils

import at.favre.lib.crypto.bcrypt.BCrypt

object PasswordHasher {

    // Стоимость хеширования (чем выше, тем безопаснее, но медленнее)
    private const val COST = 12

    // Хеширование пароля
    fun hash(password: String): String {
        return BCrypt.withDefaults().hashToString(COST, password.toCharArray())
    }

    // Проверка пароля
    fun verify(password: String, hashed: String): Boolean {
        return BCrypt.verifyer().verify(password.toCharArray(), hashed).verified
    }

    // Для тестирования - проверить, что хеш соответствует паролю
    fun testPassword(password: String, hashed: String): Boolean {
        return verify(password, hashed)
    }
}