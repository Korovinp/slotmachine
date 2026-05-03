package com.example.slotmachine.models

import kotlin.random.Random

class SlotMachine(private val user: User) {

    enum class Slots(val emoji: String) {
        GRAPE("🍇"),
        BANANA("🍌"),
        CLEVER("🍀"),
        MONEY("💰"),
        Seven("7")
    }

    enum class Combinations(val emoji: String, val multiplier: Int) {
        COMB1("🍇🍇🍇", 2),
        COMB2("🍌🍌🍌", 5),
        COMB3("🍀🍀🍀", 10),
        COMB4("💰💰💰", 14),
        COMB5("777", 88)
    }

    fun getRandomSlot(): Slots {
        return Slots.values()[Random.nextInt(Slots.values().size)]
    }

    fun spin(): Array<Slots> {
        return Array(3) { getRandomSlot() }
    }

    fun calculateWinnings(results: Array<Slots>, bet: Int): Int {
        val combination = results.joinToString("") { it.emoji }

        val matchedCombination = Combinations.values().find { it.emoji == combination }

        return if (matchedCombination != null) {
            bet * matchedCombination.multiplier
        } else {
            0
        }
    }
}