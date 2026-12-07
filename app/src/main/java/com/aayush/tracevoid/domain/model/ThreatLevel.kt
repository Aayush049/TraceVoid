package com.aayush.tracevoid.domain.model

/**
 * Semantic security classification of an outbound network event or DNS query.
 */
enum class ThreatLevel {
    SAFE,
    SUSPICIOUS,
    BLOCKED,
}
