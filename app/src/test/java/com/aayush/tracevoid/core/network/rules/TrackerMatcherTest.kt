package com.aayush.tracevoid.core.network.rules

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class TrackerMatcherTest {

    @ParameterizedTest
    @ValueSource(
        strings = [
            "Ad Motivated Tracking",
            "Advertising",
            "Analytics",
            "Session Replay",
            "Action Pixels",
            "Audience Measurement",
            "Tag Manager",
            "Third-Party Analytics Marketing",
            "Unknown High Risk Behavior",
            "Malware",
            "Ad Fraud",
            "Obscure Ownership",
        ],
    )
    fun `TrackerMatcher - high-risk block category - classifies as BLOCK and blocks traffic`(
        category: String,
    ) {
        val trie = DomainTrie().apply { insert("tracker.example.com", category) }
        val matcher = TrackerMatcher(trie)

        val result = matcher.classify("events.tracker.example.com")

        assertEquals(RuleAction.BLOCK, result.action)
        assertEquals(category, result.category)
        assertTrue(result.isBlocked)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "CDN",
            "Online Payment",
            "Federated Login / SSO",
            "Federated Login",
            "SSO",
            "Consent Management Platform",
            "Non-Tracking",
            "Fraud Prevention",
        ],
    )
    fun `TrackerMatcher - essential allow category - classifies as ALLOW and never blocks`(
        category: String,
    ) {
        val trie = DomainTrie().apply { insert("infra.example.com", category) }
        val matcher = TrackerMatcher(trie)

        val result = matcher.classify("api.infra.example.com")

        assertEquals(RuleAction.ALLOW, result.action)
        assertEquals(category, result.category)
        assertFalse(result.isBlocked)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "Social - Share",
            "Support Chat Widget",
            "Embedded Content",
            "Social Network",
            "Badge",
            "Social - Comment",
        ],
    )
    fun `TrackerMatcher - warn category - allows by default and blocks only when opted in`(
        category: String,
    ) {
        val trie = DomainTrie().apply { insert("widget.example.com", category) }
        val matcher = TrackerMatcher(trie)

        val defaultResult = matcher.classify("widget.example.com")
        assertEquals(RuleAction.WARN, defaultResult.action)
        assertFalse(defaultResult.isBlocked)

        val optedInResult = matcher.classify(
            domain = "widget.example.com",
            blockedWarnCategories = setOf(category),
        )
        assertEquals(RuleAction.WARN, optedInResult.action)
        assertTrue(optedInResult.isBlocked)
    }

    @Test
    fun `TrackerMatcher - unmatched domain - classifies as ALLOW with null category`() {
        val trie = DomainTrie().apply { insert("tracker.example.com", "Analytics") }
        val matcher = TrackerMatcher(trie)

        val result = matcher.classify("wikipedia.org")

        assertEquals(RuleAction.ALLOW, result.action)
        assertNull(result.category)
        assertFalse(result.isBlocked)
    }
}
