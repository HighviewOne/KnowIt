package com.knowit.model

import com.knowit.data.questionBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerMatchingTest {

    private fun typeIn(correct: String, vararg accepted: String) = Question(
        id = 0,
        type = QuestionType.TYPE_IN,
        category = Category.SCIENCE,
        questionText = "?",
        correctAnswer = correct,
        acceptedAnswers = accepted.toList()
    )

    @Test
    fun `normalize ignores case, punctuation, whitespace and a leading article`() {
        assertEquals("robert downey jr", normalizeAnswer("  Robert   Downey, Jr. "))
        assertEquals("nile", normalizeAnswer("The Nile!"))
        assertEquals("vatican city", normalizeAnswer("vatican-city"))
    }

    @Test
    fun `normalize drops thousands separators`() {
        assertEquals("300000", normalizeAnswer("300,000"))
        assertEquals("299792", normalizeAnswer("299.792"))
    }

    @Test
    fun `normalize drops accents, apostrophes and a year's era`() {
        assertEquals("hawaii", normalizeAnswer("Hawai'i"))
        assertEquals("hawaii", normalizeAnswer("Hawaiʻi"))
        assertEquals("brasilia", normalizeAnswer("Brasília"))
        listOf("476", "AD 476", "476 CE", "476 A.D.").forEach { assertEquals("476", normalizeAnswer(it)) }
        assertEquals("476 bc", normalizeAnswer("476 BC"))
        assertEquals("ad astra", normalizeAnswer("ad astra"))
    }

    @Test
    fun `fair variants found in review are accepted`() {
        mapOf(
            2 to "1945 AD", 8 to "River Nile", 14 to "6 strings", 16 to "300,000 km/s", 50 to "Cascading Style Sheet",
            89 to "King Henry", 122 to "Gogh", 131 to "Graphics Processing Unit", 185 to "11 players", 203 to "IBM Deep Blue",
            206 to "Kurosawa", 207 to "Wu", 208 to "the USA", 209 to "cameras", 210 to "Fujita", 213 to "Achebe"
        ).forEach { (id, typed) ->
            assertTrue("$id: $typed", questionBank.first { it.id == id }.accepts(typed))
        }
        assertFalse(questionBank.first { it.id == 83 }.accepts("1066 BC"))
    }

    @Test
    fun `accepts variants of the correct answer without listing them`() {
        val q = typeIn("Robert Downey Jr", "rdj")
        assertTrue(q.accepts("robert downey jr."))
        assertTrue(q.accepts("ROBERT DOWNEY, JR"))
        assertTrue(q.accepts("RDJ"))
        assertFalse(q.accepts("Robert Downey Sr"))
    }

    @Test
    fun `accepts leading article and punctuation`() {
        assertTrue(typeIn("Nile").accepts("the Nile."))
        assertTrue(typeIn("300000").accepts("300,000"))
    }

    @Test
    fun `rejects blank and punctuation-only input`() {
        val q = typeIn("Mars")
        assertFalse(q.accepts(""))
        assertFalse(q.accepts("  ...  "))
    }

    @Test
    fun `every bank question accepts its own correct answer`() {
        questionBank.filter { it.type == QuestionType.TYPE_IN }.forEach { q ->
            assertTrue(q.questionText, q.accepts(q.correctAnswer))
            q.acceptedAnswers.forEach { assertTrue("${q.questionText} / $it", q.accepts(it)) }
        }
    }

    @Test
    fun `the Alexandria wonder accepts its common names`() {
        val q = questionBank.first { it.id == 12 }
        listOf("The Great Lighthouse", "Lighthouse of Alexandria", "Pharos of Alexandria", "lighthouse").forEach {
            assertTrue(it, q.accepts(it))
        }
        assertFalse(q.accepts("Library of Alexandria"))
    }

    @Test
    fun `one typo in a long answer is a near miss`() {
        val q = typeIn("Shakespeare", "william shakespeare")
        assertTrue(q.isNearMiss("Shakespere"))       // dropped letter
        assertTrue(q.isNearMiss("Shakesspeare"))     // extra letter
        assertTrue(q.isNearMiss("Shakespaere"))      // swapped neighbours
        assertTrue(q.isNearMiss("william shakespear"))
        assertFalse(q.isNearMiss("Shakespeare"))     // exactly right is not "close"
        assertFalse(q.isNearMiss("Shakspere"))       // two typos
        assertFalse(q.isNearMiss(""))
    }

    @Test
    fun `short answers, numbers and a different first letter are never near misses`() {
        assertFalse(typeIn("Mars").isNearMiss("Mara"))
        assertFalse(typeIn("1945").isNearMiss("1944"))
        assertFalse(typeIn("300000").isNearMiss("300001"))
        assertFalse(typeIn("Zambia").isNearMiss("Gambia"))
        assertFalse(typeIn("Russia").isNearMiss("Prussia"))
        assertTrue(typeIn("Zambia").isNearMiss("Zambai"))
    }

    @Test
    fun `typo distance`() {
        assertEquals(0, typoDistance("nile", "nile"))
        assertEquals(1, typoDistance("nile", "nlie"))
        assertEquals(1, typoDistance("nile", "nil"))
        assertEquals(3, typoDistance("", "abc"))
    }
}
