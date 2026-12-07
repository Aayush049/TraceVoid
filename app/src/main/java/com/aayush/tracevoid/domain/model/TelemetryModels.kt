package com.aayush.tracevoid.domain.model

/**
 * Raw per-package traffic counters aggregated from local connection logs.
 */
data class AppTrafficSummary(
    val packageName: String,
    val appName: String,
    val totalConnections: Int,
    val blockedConnections: Int,
    val lastSeenTimestampMs: Long,
)

/**
 * Aggregated runtime telemetry and configuration snapshot for the dashboard.
 */
data class TelemetrySummary(
    val totalConnections: Int,
    val blockedTrackers: Int,
    val activeRuleCount: Int,
    val vpnStatus: VpnStatus,
    val rulesVersion: String?,
    val blockedWarnCategories: Set<String>,
)

/**
 * Current state of the local VPN tunnel exposed to the domain and UI layers.
 */
enum class VpnStatus {
    OFF,
    ON,
}

/**
 * Outcome of requesting a VPN state change through [com.aayush.tracevoid.domain.usecase.ToggleVpnStateUseCase].
 */
enum class VpnToggleResult {
    STARTED,
    STOPPED,
    PERMISSION_REQUIRED,
}
