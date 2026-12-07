package com.aayush.tracevoid.core.database

import kotlinx.serialization.json.Json
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parses bundled tracker rule assets (`trackerradar_domains.json` and `version.txt`) into
 * normalized `(domain -> category)` pairs.
 */
@Singleton
class TrackerRuleSeedParser @Inject constructor() {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    /**
     * Parses a flat JSON object (`{ "domain": "category" }`) from [inputStream].
     * Entries with blank domains or categories are dropped.
     */
    fun parseDomainRules(inputStream: InputStream): Map<String, String> {
        val rawText = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
        if (rawText.isEmpty()) return emptyMap()
        val decoded = json.decodeFromString<Map<String, String>>(rawText)
        if (decoded.isEmpty()) return emptyMap()

        val normalized = LinkedHashMap<String, String>(decoded.size)
        for ((domain, category) in decoded) {
            val cleanDomain = domain.trim().trimEnd('.').lowercase()
            val cleanCategory = category.trim()
            if (cleanDomain.isNotEmpty() && cleanCategory.isNotEmpty()) {
                normalized[cleanDomain] = cleanCategory
            }
        }
        return normalized
    }

    /**
     * Parses the rule asset version string from `version.txt`, returning `null` if blank.
     */
    fun parseVersion(inputStream: InputStream): String? {
        return inputStream.bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
    }

    companion object {
        const val RULES_ASSET_PATH = "tracker_rules/trackerradar_domains.json"
        const val VERSION_ASSET_PATH = "tracker_rules/version.txt"
    }
}
