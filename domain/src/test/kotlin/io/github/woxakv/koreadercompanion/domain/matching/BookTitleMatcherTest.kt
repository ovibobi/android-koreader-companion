package io.github.woxakv.koreadercompanion.domain.matching

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookTitleMatcherTest {

    @Test
    fun `exact title matches`() {
        assertTrue(BookTitleMatcher.matches("L'Attentat", "L'Attentat"))
    }

    @Test
    fun `case and apostrophe-elision differences still match`() {
        assertTrue(BookTitleMatcher.matches("l'attentat", "L'Attentat"))
    }

    @Test
    fun `different titles do not match`() {
        assertFalse(BookTitleMatcher.matches("Wind and Truth", "L'Attentat"))
    }

    @Test
    fun `null epub title fails closed`() {
        assertFalse(BookTitleMatcher.matches(null, "L'Attentat"))
    }

    @Test
    fun `blank epub title fails closed`() {
        assertFalse(BookTitleMatcher.matches("   ", "L'Attentat"))
    }

    @Test
    fun `leading English article is ignored`() {
        assertTrue(BookTitleMatcher.matches("The Wind and Truth", "Wind and Truth"))
    }

    @Test
    fun `matchesAny accepts when any candidate matches`() {
        assertTrue(BookTitleMatcher.matchesAny(listOf(null, "My Book", "Edited Title"), "My Book"))
    }

    @Test
    fun `matchesAny fails closed for empty candidates`() {
        assertFalse(BookTitleMatcher.matchesAny(emptyList(), "My Book"))
    }

    @Test
    fun `matchesAny fails closed when every candidate differs`() {
        assertFalse(BookTitleMatcher.matchesAny(listOf("Foo", "Bar"), "L'Attentat"))
    }

    @Test
    fun `matchesAny ignores null and blank candidates`() {
        assertFalse(BookTitleMatcher.matchesAny(listOf(null, "  "), "L'Attentat"))
    }
}
