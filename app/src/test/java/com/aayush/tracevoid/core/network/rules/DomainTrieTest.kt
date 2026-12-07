package com.aayush.tracevoid.core.network.rules

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DomainTrieTest {

    @Test
    fun `DomainTrie - exact domain inserted - returns exact category`() {
        val trie = DomainTrie()
        trie.insert("doubleclick.net", "Advertising")

        assertEquals("Advertising", trie.match("doubleclick.net"))
        assertEquals(1, trie.size)
    }

    @Test
    fun `DomainTrie - subdomain of blocked domain - returns parent category`() {
        val trie = DomainTrie()
        trie.insert("tracker.com", "Analytics")

        assertEquals("Analytics", trie.match("analytics.tracker.com"))
        assertEquals("Analytics", trie.match("v2.eu.analytics.tracker.com"))
    }

    @Test
    fun `DomainTrie - specific subdomain overrides parent category - returns child category`() {
        val trie = DomainTrie()
        trie.insert("example.com", "Analytics")
        trie.insert("login.example.com", "Federated Login / SSO")

        assertEquals("Analytics", trie.match("telemetry.example.com"))
        assertEquals("Federated Login / SSO", trie.match("login.example.com"))
        assertEquals("Federated Login / SSO", trie.match("oauth.login.example.com"))
    }

    @Test
    fun `DomainTrie - uppercase and trailing FQDN dot - normalizes and matches`() {
        val trie = DomainTrie()
        trie.insert("Graph.Facebook.Com.", "Ad Motivated Tracking")

        assertEquals("Ad Motivated Tracking", trie.match("GRAPH.FACEBOOK.COM."))
        assertEquals("Ad Motivated Tracking", trie.match("sub.graph.facebook.com"))
    }

    @Test
    fun `DomainTrie - TLD-only and single-label inputs - never match and cannot be inserted`() {
        val trie = DomainTrie()
        trie.insert("tracker.com", "Analytics")
        trie.insert("com", "Malware")
        trie.insert("localhost", "Analytics")
        trie.insert("", "Advertising")
        trie.insert("bad..domain.com", "Advertising")

        assertEquals(1, trie.size)
        assertNull(trie.match("com"))
        assertNull(trie.match("localhost"))
        assertNull(trie.match(""))
        assertNull(trie.match("."))
        assertNull(trie.match("bad..domain.com"))
        assertNull(trie.match("nottracker.com"))
    }

    @Test
    fun `DomainTrie - replaceAll and clear - swaps rules atomically and updates size`() {
        val trie = DomainTrie()
        trie.insert("old.tracker.com", "Analytics")

        trie.replaceAll(
            mapOf(
                "ads.example.net" to "Advertising",
                "replay.example.org" to "Session Replay",
                "invalid_single_label" to "Malware",
            ),
        )

        assertEquals(2, trie.size)
        assertNull(trie.match("old.tracker.com"))
        assertEquals("Advertising", trie.match("cdn.ads.example.net"))
        assertEquals("Session Replay", trie.match("replay.example.org"))

        trie.clear()
        assertEquals(0, trie.size)
        assertNull(trie.match("replay.example.org"))
    }
}
