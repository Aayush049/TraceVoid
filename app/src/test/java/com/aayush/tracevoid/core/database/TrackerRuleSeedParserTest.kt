package com.aayush.tracevoid.core.database

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrackerRuleSeedParserTest {

    private val parser = TrackerRuleSeedParser()

    @Test
    fun `TrackerRuleSeedParser - valid flat JSON - normalizes domains and filters blank entries`() {
        val json = """
            {
              "Graph.Facebook.Com.": "Ad Motivated Tracking",
              "analytics.google.com": "Analytics",
              "   ": "Advertising",
              "empty.category.com": "   "
            }
        """.trimIndent().byteInputStream()

        val rules = parser.parseDomainRules(json)

        assertEquals(2, rules.size)
        assertEquals("Ad Motivated Tracking", rules["graph.facebook.com"])
        assertEquals("Analytics", rules["analytics.google.com"])
    }

    @Test
    fun `TrackerRuleSeedParser - empty stream - returns empty map`() {
        assertTrue(parser.parseDomainRules("".byteInputStream()).isEmpty())
    }

    @Test
    fun `TrackerRuleSeedParser - version text - extracts first non-blank line`() {
        val version = parser.parseVersion("\n  duckduckgo-tracker-radar@abc1234  \nrules=123\n".byteInputStream())
        assertEquals("duckduckgo-tracker-radar@abc1234", version)
        assertNull(parser.parseVersion("   \n ".byteInputStream()))
    }
}
