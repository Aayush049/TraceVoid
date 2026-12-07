package com.aayush.tracevoid.core.database

import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import com.aayush.tracevoid.domain.model.ThreatLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RoomTelemetryRepositoryTest {

    @Test
    fun `ConnectionLogEntity toDomain - blocked entity - maps to ThreatLevel BLOCKED`() {
        val entity = entity(isBlocked = true, category = "Analytics")
        val domain = entity.toDomain()
        assertEquals(ThreatLevel.BLOCKED, domain.threatLevel)
    }

    @Test
    fun `ConnectionLogEntity toDomain - unblocked warn category - maps to ThreatLevel SUSPICIOUS`() {
        val entity = entity(isBlocked = false, category = "Social - Share")
        val domain = entity.toDomain()
        assertEquals(ThreatLevel.SUSPICIOUS, domain.threatLevel)
    }

    @Test
    fun `ConnectionLogEntity toDomain - allow category or null - maps to ThreatLevel SAFE`() {
        val cdn = entity(isBlocked = false, category = "CDN").toDomain()
        val unclassified = entity(isBlocked = false, category = null).toDomain()

        assertEquals(ThreatLevel.SAFE, cdn.threatLevel)
        assertEquals(ThreatLevel.SAFE, unclassified.threatLevel)
    }

    private fun entity(isBlocked: Boolean, category: String?) = ConnectionLogEntity(
        id = 7L,
        timestamp = 123_456L,
        packageName = "com.example.app",
        appName = "Example",
        destinationIp = "8.8.8.8",
        destinationPort = 53,
        domain = "example.com",
        protocol = "UDP",
        trackerCategory = category,
        isBlocked = isBlocked,
        bytesTransferred = 64,
    )
}
