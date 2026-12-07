package com.aayush.tracevoid.core.database.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Pre-seeded tracker domain classification rule sourced from DuckDuckGo Tracker Radar.
 */
@Entity(
    tableName = "tracker_rules",
    indices = [
        Index(value = ["category"]),
    ],
)
data class TrackerRuleEntity(
    @PrimaryKey
    val domain: String,
    val category: String,
)
