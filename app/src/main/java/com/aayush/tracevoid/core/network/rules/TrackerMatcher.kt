package com.aayush.tracevoid.core.network.rules

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Policy action derived from a domain's tracker category classification.
 */
enum class RuleAction {
    BLOCK,
    ALLOW,
    WARN,
}

/**
 * Result of classifying a domain against the in-memory [DomainTrie] and TraceVoid's category policy.
 */
data class TrackerMatchResult(
    val domain: String,
    val category: String?,
    val action: RuleAction,
    val isBlocked: Boolean,
)

/**
 * High-speed domain classifier combining [DomainTrie] O(k) lookup with TraceVoid's category
 * blocking policy (high-risk trackers blocked, essential infrastructure allowed, user-choice
 * widgets warned unless explicitly toggled for blocking).
 */
@Singleton
class TrackerMatcher @Inject constructor(
    private val domainTrie: DomainTrie,
) {
    /**
     * Classifies [domain] and decides whether it should be blocked under [blockedWarnCategories].
     */
    fun classify(
        domain: String,
        blockedWarnCategories: Set<String> = emptySet(),
    ): TrackerMatchResult {
        val normalized = domain.trim().trimEnd('.').lowercase()
        val category = domainTrie.match(normalized) ?: return TrackerMatchResult(
            domain = normalized,
            category = null,
            action = RuleAction.ALLOW,
            isBlocked = false,
        )

        val action = actionForCategory(category)
        val isBlocked = when (action) {
            RuleAction.BLOCK -> true
            RuleAction.ALLOW -> false
            RuleAction.WARN -> category in blockedWarnCategories
        }

        return TrackerMatchResult(
            domain = normalized,
            category = category,
            action = action,
            isBlocked = isBlocked,
        )
    }

    companion object {
        val BLOCK_CATEGORIES: Set<String> = setOf(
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
        )

        val ALLOW_CATEGORIES: Set<String> = setOf(
            "CDN",
            "Online Payment",
            "Federated Login / SSO",
            "Federated Login",
            "SSO",
            "Consent Management Platform",
            "Non-Tracking",
            "Fraud Prevention",
        )

        val WARN_CATEGORIES: Set<String> = setOf(
            "Social - Share",
            "Support Chat Widget",
            "Embedded Content",
            "Social Network",
            "Badge",
            "Social - Comment",
        )

        /**
         * Maps a tracker [category] string to its [RuleAction].
         * Known infrastructure categories always resolve to [RuleAction.ALLOW]; high-risk tracker
         * categories resolve to [RuleAction.BLOCK]; user-choice or unrecognized categories resolve
         * conservatively to [RuleAction.WARN] so essential traffic is not broken silently.
         */
        fun actionForCategory(category: String): RuleAction {
            return when (category) {
                in ALLOW_CATEGORIES -> RuleAction.ALLOW
                in BLOCK_CATEGORIES -> RuleAction.BLOCK
                in WARN_CATEGORIES -> RuleAction.WARN
                else -> RuleAction.WARN
            }
        }
    }
}
