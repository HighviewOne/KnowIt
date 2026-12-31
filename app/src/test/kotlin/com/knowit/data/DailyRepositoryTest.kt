package com.knowit.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.knowit.model.Outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DailyRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var repo: DailyRepository

    @Before
    fun setup() {
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) {
            tmp.newFile("test.preferences_pb").also { it.delete() }
        }
        repo = DailyRepository(dataStore)
    }

    @After
    fun teardown() {
        scope.cancel()
    }

    @Test
    fun `defaults to nothing played`() = runBlocking {
        assertEquals(DailySave(), repo.load())
    }

    @Test
    fun `saves and loads a run`() = runBlocking {
        val save = DailySave(
            day = 20_000,
            outcomes = listOf(Outcome.CORRECT, Outcome.CLOSE, Outcome.WRONG),
            fiftyFiftyIndex = 2,
            lastCompletedDay = 19_999,
            streak = 4,
            bestStreak = 9,
            history = mapOf(19_998L to List(10) { Outcome.WRONG }, 19_999L to List(10) { Outcome.CORRECT }),
            bestScore = 145
        )
        repo.save(save)
        assertEquals(save, repo.load())
    }

    @Test
    fun `streak grows on consecutive days and restarts after a gap`() {
        val day1 = DailySave().completed(100)
        assertEquals(1, day1.streak)
        val day2 = day1.completed(101)
        assertEquals(2, day2.streak)
        assertSame(day2, day2.completed(101)) // finishing the same day twice changes nothing
        val afterGap = day2.completed(103)
        assertEquals(1, afterGap.streak)
        assertEquals(2, afterGap.bestStreak)
    }

    @Test
    fun `current streak lapses after a missed day`() {
        val save = DailySave().completed(100).completed(101)
        assertSame(save, save.completed(100)) // crossed the date line westward: streak kept
        assertEquals(2, save.currentStreak(today = 101))
        assertEquals(2, save.currentStreak(today = 102)) // today not played yet
        assertEquals(0, save.currentStreak(today = 103))
        assertEquals(0, DailySave().currentStreak(today = 103))
    }

    @Test
    fun `finished runs join the history and only the latest days are kept`() {
        var save = DailySave()
        for (day in 100L until 140L) {
            val outcomes = List(10) { if (day == 100L || it < 5) Outcome.CORRECT else Outcome.WRONG }
            save = save.copy(day = day, outcomes = outcomes).completed(day)
        }
        assertEquals((110L until 140L).toSet(), save.history.keys)
        assertEquals(5, save.history.getValue(139).count { it == Outcome.CORRECT })
        assertEquals(145, save.bestScore) // day 100 has left the history but is still the best
    }

    @Test
    fun `a run finished before history existed is added on load`() = runBlocking {
        val run = List(10) { Outcome.CORRECT }
        repo.save(DailySave(day = 200, outcomes = run, lastCompletedDay = 200, streak = 1, bestStreak = 1))
        val loaded = repo.load()
        assertEquals(mapOf(200L to run), loaded.history)
        assertEquals(145, loaded.bestScore)
    }

    @Test
    fun `an unfinished run is not in the history`() = runBlocking {
        repo.save(DailySave(day = 200, outcomes = listOf(Outcome.CORRECT), lastCompletedDay = 199))
        assertEquals(emptyMap<Long, List<Outcome>>(), repo.load().history)
    }

    @Test
    fun `progress only counts for its own day`() {
        val save = DailySave(day = 100, outcomes = listOf(Outcome.CORRECT), fiftyFiftyIndex = 0)
        assertEquals(1, save.outcomesFor(100).size)
        assertEquals(0, save.outcomesFor(101).size)
        assertEquals(-1, save.fiftyFiftyIndexFor(101))
    }
}
