package com.aayush.tracevoid.domain.model

/**
 * Pure domain representation of a single captured outbound connection or DNS query.
 */
data class ConnectionRecord(
    val id: Long,
    val timestampMs: Long,
    val packageName: String,
    val appName: String,
    val destinationIp: String,
    val destinationPort: Int,
    val domain: String?,
    val protocol: String,
    val trackerCategory: String?,
    val isBlocked: Boolean,
    val threatLevel: ThreatLevel,
    val bytesTransferred: Int,
)
