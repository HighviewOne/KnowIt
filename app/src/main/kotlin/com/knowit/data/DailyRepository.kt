package com.knowit.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.knowit.model.Outcome
import com.knowit.model.Scoring
import kotlinx.coroutines.flow.first

/**
 * Saved daily-challenge state. [day] (epoch day) is the latest run with its answers so far, so a run
 * survives the app being closed and resumes at the next question. Finished runs go to [history].
 */
data class DailySave(
    val day: Long = NO_DAY,
    val outcomes: List<Outcome> = emptyList(),
    /** Question index the 50/50 was used on, or -1 if it's still available. */
    val fiftyFiftyIndex: Int = -1,
    val lastCompletedDay: Long = NO_DAY,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** Answers of finished challenges by epoch day, the latest [HISTORY_DAYS] days only. */
    val history: Map<Long, List<Outcome>> = emptyMap(),
    /** Best daily score ever, including days no longer in [history]. */
    val bestScore: Int = 0
) {
    companion object {
        const val NO_DAY = Long.MIN_VALUE
        const val HISTORY_DAYS = 30
    }

    /** Answers recorded for [epochDay] (empty if the saved run is from another day). */
    fun outcomesFor(epochDay: Long): List<Outcome> = if (day == epochDay) outcomes else emptyList()

    /** 50/50 index used on [epochDay], or -1. */
    fun fiftyFiftyIndexFor(epochDay: Long): Int = if (day == epochDay) fiftyFiftyIndex else -1

    /** The streak as of [today]: it lapses once a whole day goes by without finishing a challenge. */
    fun currentStreak(today: Long): Int =
        if (lastCompletedDay != NO_DAY && lastCompletedDay >= today - 1) streak else 0

    /**
     * Records [epochDay] as finished: extends the streak if yesterday was finished too. Finishing the
     * day before the last finished one (flying west over the date line) leaves the streak alone.
     */
    fun completed(epochDay: Long): DailySave {
        if (lastCompletedDay == epochDay || lastCompletedDay == epochDay + 1) return this
        val newStreak = if (lastCompletedDay == epochDay - 1) streak + 1 else 1
        return copy(lastCompletedDay = epochDay, streak = newStreak, bestStreak = maxOf(bestStreak, newStreak))
            .withHistory(epochDay, outcomesFor(epochDay))
    }

    private fun withHistory(epochDay: Long, outcomes: List<Outcome>): DailySave {
        if (outcomes.isEmpty()) return this
        return copy(
            history = (history + (epochDay to outcomes)).filterKeys { it > epochDay - HISTORY_DAYS },
            bestScore = maxOf(bestScore, Scoring.tally(outcomes).first)
        )
    }

    /** v1.3.0 kept no history: adds the finished run it left behind, if there is one. */
    internal fun withLatestRunInHistory(): DailySave =
        if (day != NO_DAY && day == lastCompletedDay && day !in history) withHistory(day, outcomes) else this
}

class DailyRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.knowItPrefs)

    private companion object {
        val DAY = longPreferencesKey("daily_day")
        val OUTCOMES = stringPreferencesKey("daily_outcomes")
        val FIFTY_FIFTY_INDEX = intPreferencesKey("daily_fifty_fifty_index")
        val LAST_COMPLETED_DAY = longPreferencesKey("daily_last_completed_day")
        val STREAK = intPreferencesKey("daily_streak")
        val BEST_STREAK = intPreferencesKey("daily_best_streak")
        val HISTORY = stringPreferencesKey("daily_history") // "20818:CCWH,20819:CCCC"
        val BEST_SCORE = intPreferencesKey("daily_best_score")

        // One letter per answer; never reorder or reuse these, they are stored on devices.
        val CODES = mapOf(Outcome.CORRECT to 'C', Outcome.CLOSE to 'H', Outcome.WRONG to 'W')

        fun encode(outcomes: List<Outcome>): String = outcomes.map { CODES.getValue(it) }.joinToString("")

        fun decode(codes: String): List<Outcome> =
            codes.mapNotNull { code -> CODES.entries.firstOrNull { it.value == code }?.key }

        fun decodeHistory(text: String): Map<Long, List<Outcome>> = text.split(',').mapNotNull { entry ->
            val day = entry.substringBefore(':').toLongOrNull() ?: return@mapNotNull null
            val outcomes = decode(entry.substringAfter(':', ""))
            if (outcomes.isEmpty()) null else day to outcomes
        }.toMap()
    }

    suspend fun load(): DailySave {
        val prefs = dataStore.data.first()
        return DailySave(
            day = prefs[DAY] ?: DailySave.NO_DAY,
            outcomes = decode(prefs[OUTCOMES].orEmpty()),
            fiftyFiftyIndex = prefs[FIFTY_FIFTY_INDEX] ?: -1,
            lastCompletedDay = prefs[LAST_COMPLETED_DAY] ?: DailySave.NO_DAY,
            streak = prefs[STREAK] ?: 0,
            bestStreak = prefs[BEST_STREAK] ?: 0,
            history = decodeHistory(prefs[HISTORY].orEmpty()),
            bestScore = prefs[BEST_SCORE] ?: 0
        ).withLatestRunInHistory()
    }

    suspend fun save(save: DailySave) {
        dataStore.edit { prefs ->
            prefs[DAY] = save.day
            prefs[OUTCOMES] = encode(save.outcomes)
            prefs[FIFTY_FIFTY_INDEX] = save.fiftyFiftyIndex
            prefs[LAST_COMPLETED_DAY] = save.lastCompletedDay
            prefs[STREAK] = save.streak
            prefs[BEST_STREAK] = save.bestStreak
            prefs[HISTORY] = save.history.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${encode(it.value)}" }
            prefs[BEST_SCORE] = save.bestScore
        }
    }
}
