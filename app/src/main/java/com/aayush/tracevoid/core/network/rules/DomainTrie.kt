package com.aayush.tracevoid.core.network.rules

import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thread-safe in-memory reverse prefix tree for O(k) domain and subdomain rule matching,
 * where k is the number of dot-separated labels in the queried hostname.
 *
 * Domains are indexed from TLD to host label (e.g., `"graph.facebook.com"` ->
 * `["com", "facebook", "graph"]`) so parent rules automatically match subdomains while
 * allowing more specific child rules (such as an explicit `ALLOW` subdomain) to override them.
 */
@Singleton
class DomainTrie @Inject constructor() {

    private class TrieNode {
        val children = HashMap<String, TrieNode>(4)
        var isTerminal: Boolean = false
        var category: String? = null
    }

    private val writeLock = Any()

    @Volatile
    private var root = TrieNode()

    @Volatile
    private var ruleCount: Int = 0

    /** Number of domain rules currently indexed in this trie. */
    val size: Int
        get() = ruleCount

    /**
     * Inserts [domain] with its tracker [category]. Blank, malformed, or single-label/TLD-only
     * domains are ignored so broad top-level labels cannot accidentally block all traffic.
     */
    fun insert(domain: String, category: String) {
        val normalized = normalizeDomain(domain) ?: return
        if (category.isBlank()) return
        synchronized(writeLock) {
            if (insertInto(root, normalized, category)) {
                ruleCount++
            }
        }
    }

    /**
     * Atomically replaces all indexed rules with [rules], swapping the immutable-after-build root
     * reference so concurrent packet-loop lookups never observe partial state.
     */
    fun replaceAll(rules: Map<String, String>) {
        val newRoot = TrieNode()
        var count = 0
        for ((domain, category) in rules) {
            val normalized = normalizeDomain(domain) ?: continue
            if (category.isBlank()) continue
            if (insertInto(newRoot, normalized, category)) {
                count++
            }
        }
        synchronized(writeLock) {
            root = newRoot
            ruleCount = count
        }
    }

    /**
     * Atomically replaces all indexed rules from a stream/sequence of `(domain, category)` pairs.
     */
    fun replaceAll(rules: Sequence<Pair<String, String>>) {
        val newRoot = TrieNode()
        var count = 0
        for ((domain, category) in rules) {
            val normalized = normalizeDomain(domain) ?: continue
            if (category.isBlank()) continue
            if (insertInto(newRoot, normalized, category)) {
                count++
            }
        }
        synchronized(writeLock) {
            root = newRoot
            ruleCount = count
        }
    }

    /**
     * Clears all indexed domain rules.
     */
    fun clear() {
        synchronized(writeLock) {
            root = TrieNode()
            ruleCount = 0
        }
    }

    /**
     * Matches [domain] or any of its parent domain suffixes in O(k) time, returning the most
     * specific matching category or `null` if no rule matches.
     */
    fun match(domain: String): String? {
        val normalized = normalizeDomain(domain) ?: return null
        var current = root
        var matchedCategory: String? = null

        var labelEnd = normalized.length
        while (labelEnd > 0) {
            val dotIndex = normalized.lastIndexOf('.', labelEnd - 1)
            val labelStart = dotIndex + 1
            val label = normalized.substring(labelStart, labelEnd)
            val next = current.children[label] ?: break
            if (next.isTerminal) {
                matchedCategory = next.category
            }
            current = next
            labelEnd = dotIndex
        }

        return matchedCategory
    }

    private fun insertInto(targetRoot: TrieNode, normalizedDomain: String, category: String): Boolean {
        var current = targetRoot
        var labelEnd = normalizedDomain.length
        while (labelEnd > 0) {
            val dotIndex = normalizedDomain.lastIndexOf('.', labelEnd - 1)
            val labelStart = dotIndex + 1
            val label = normalizedDomain.substring(labelStart, labelEnd)
            current = current.children.getOrPut(label) { TrieNode() }
            labelEnd = dotIndex
        }
        val isNewRule = !current.isTerminal
        current.isTerminal = true
        current.category = category
        return isNewRule
    }

    private fun normalizeDomain(rawDomain: String): String? {
        val trimmed = rawDomain.trim().trimEnd('.')
        if (trimmed.isEmpty()) return null
        val lowered = trimmed.lowercase(Locale.ROOT)
        // Reject single-label/TLD-only domains, leading/trailing dots, or empty labels ("a..b").
        var dotCount = 0
        var labelLen = 0
        for (i in lowered.indices) {
            val ch = lowered[i]
            if (ch == '.') {
                if (labelLen == 0) return null
                dotCount++
                labelLen = 0
            } else {
                labelLen++
            }
        }
        if (labelLen == 0 || dotCount == 0) return null
        return lowered
    }
}
