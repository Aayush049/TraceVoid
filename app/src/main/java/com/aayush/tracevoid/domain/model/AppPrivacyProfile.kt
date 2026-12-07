package com.aayush.tracevoid.domain.model

/**
 * Letter grade summarizing an application's observed tracking behavior.
 */
enum class PrivacyGrade {
    A,
    B,
    C,
    D,
    F,
}

/**
 * Aggregated per-application privacy assessment presented on the App List and App Detail screens.
 */
data class AppPrivacyProfile(
    val packageName: String,
    val appName: String,
    val totalConnections: Int,
    val blockedConnections: Int,
    val privacyScore: Int,
    val privacyGrade: PrivacyGrade,
    val lastSeenTimestampMs: Long,
    val isSystemApp: Boolean = packageName == "android.system" || packageName.startsWith("com.android."),
)
