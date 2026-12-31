package com.knowit.model

import java.time.LocalDate
import kotlin.random.Random

/**
 * The daily challenge: the same 10 questions for every player on a given date, picked offline
 * from the date alone (players on the same app version and question bank get the same set).
 * The day turns over at local midnight, like most daily games.
 */
object DailyChallenge {
    /** Difficulty of each question, in play order: it gets harder as you go. */
    val DIFFICULTY_PLAN: List<Difficulty> = listOf(
        Difficulty.EASY, Difficulty.EASY, Difficulty.EASY,
        Difficulty.MEDIUM, Difficulty.MEDIUM, Difficulty.MEDIUM, Difficulty.MEDIUM,
        Difficulty.HARD, Difficulty.HARD, Difficulty.HARD
    )
    val QUESTION_COUNT = DIFFICULTY_PLAN.size

    /** No category appears more than this many times in one challenge (when the bank allows). */
    private const val MAX_PER_CATEGORY = 2

    /** Day #1. Puzzle numbers count up from here. */
    val FIRST_DAY: LocalDate = LocalDate.of(2026, 11, 20)

    /** "Daily #N" for [date]; never below 1 even if the device clock is wrong. */
    fun numberFor(date: LocalDate): Int =
        (date.toEpochDay() - FIRST_DAY.toEpochDay() + 1).coerceAtLeast(1).toInt()

    private fun seedFor(date: LocalDate, salt: Int = 0): Long =
        date.toEpochDay() * 1_000_003L + 0x4B6E6F77L + salt * 7_919L

    /** Every challenge generated so far for [historyBank], from [FIRST_DAY] on, and when each question last ran. */
    private var historyBank: List<Question> = emptyList()
    private val history = mutableListOf<List<Question>>()
    private val lastUsed = mutableMapOf<Int, Int>()

    /**
     * The challenge for [date]: formats alternate starting with multiple choice, difficulty
     * follows [DIFFICULTY_PLAN], and categories are spread out. If the bank runs short of a
     * difficulty, the slot falls back to any unused question of the same format.
     *
     * Each slot draws from the questions that have rested longest, so none comes back within a few
     * days. That depends on the days before, so they are replayed from [FIRST_DAY] (and cached);
     * the result still depends only on the date and the bank.
     */
    @Synchronized
    fun questionsFor(date: LocalDate, bank: List<Question>): List<Question> {
        // Before day 1 (a wrong clock) there is no history to respect.
        if (date < FIRST_DAY) return pick(date, bank.sortedBy { it.id }, emptyMap())

        val sorted = bank.sortedBy { it.id }
        if (sorted != historyBank) {
            historyBank = sorted
            history.clear()
            lastUsed.clear()
        }
        val index = (date.toEpochDay() - FIRST_DAY.toEpochDay()).toInt()
        while (history.size <= index) {
            val day = history.size
            val questions = pick(FIRST_DAY.plusDays(day.toLong()), sorted, lastUsed)
            questions.forEach { lastUsed[it.id] = day }
            history += questions
        }
        return history[index]
    }

    private fun pick(date: LocalDate, bank: List<Question>, lastUsed: Map<Int, Int>): List<Question> {
        val random = Random(seedFor(date))
        val remaining = bank.shuffled(random).toMutableList()
        val perCategory = mutableMapOf<Category, Int>()
        val picked = arrayOfNulls<Question>(QUESTION_COUNT)

        // Fill the slots with the fewest questions first (hard type-ins): picked last, the category
        // limit could rule out all their rested questions and bring one back the next day.
        val fillOrder = DIFFICULTY_PLAN.indices.sortedBy { index ->
            bank.count { it.type == typeAt(index) && it.difficulty == DIFFICULTY_PLAN[index] }
                .let { if (it == 0) Int.MAX_VALUE else it }
        }
        for (index in fillOrder) {
            val type = typeAt(index)
            val difficulty = DIFFICULTY_PLAN[index]
            val sameFormat = remaining.filter { it.type == type }
            val pool = sameFormat.filter { it.difficulty == difficulty }.ifEmpty { sameFormat }.ifEmpty { remaining }
            // Choose at random among the longest-rested third; the rest are only a fallback.
            val byRest = pool.sortedBy { lastUsed[it.id] ?: -1 }
            val restedCount = (pool.size + 2) / 3
            val candidates = byRest.take(restedCount).shuffled(random) + byRest.drop(restedCount)
            val choice = candidates.firstOrNull { (perCategory[it.category] ?: 0) < MAX_PER_CATEGORY }
                ?: candidates.firstOrNull()
                ?: break
            picked[index] = choice
            remaining -= choice
            perCategory[choice.category] = (perCategory[choice.category] ?: 0) + 1
        }
        return picked.filterNotNull()
    }

    /** Formats alternate, starting with multiple choice. */
    private fun typeAt(index: Int): QuestionType =
        if (index % 2 == 0) QuestionType.MULTIPLE_CHOICE else QuestionType.TYPE_IN

    /** Option order for the multiple-choice question at [index], the same for everyone that day. */
    fun optionOrder(question: Question, date: LocalDate, index: Int): List<String> =
        question.options.shuffled(Random(seedFor(date, salt = index + 1)))

    /** The two wrong options a 50/50 removes from the question at [index]. */
    fun fiftyFiftyRemoves(question: Question, date: LocalDate, index: Int): Set<String> =
        question.options
            .filter { it != question.correctAnswer }
            .shuffled(Random(seedFor(date, salt = 100 + index)))
            .take(2)
            .toSet()

    /** One square per answer: 🟩 correct, 🟨 close, 🟥 wrong. */
    fun grid(outcomes: List<Outcome>): String = outcomes.joinToString("") {
        when (it) {
            Outcome.CORRECT -> "🟩"
            Outcome.CLOSE -> "🟨"
            Outcome.WRONG -> "🟥"
        }
    }
}
