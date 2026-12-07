package com.aayush.tracevoid.core.database.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Persisted outbound connection or DNS query event captured by the local VPN tunnel.
 */
@Entity(
    tableName = "connection_logs",
    indices = [
        Index(value = ["packageName"]),
        Index(value = ["timestamp"]),
        Index(value = ["isBlocked"]),
    ],
)
data class ConnectionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val packageName: String,
    val appName: String,
    val destinationIp: String,
    val destinationPort: Int,
    val domain: String?,
    val protocol: String,
    val trackerCategory: String?,
    val isBlocked: Boolean,
    val bytesTransferred: Int,
)
