package com.aayush.tracevoid.core.network.vpn

import com.aayush.tracevoid.core.database.ConnectionLogBatcher
import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import com.aayush.tracevoid.core.network.attribution.AppIdentity
import com.aayush.tracevoid.core.network.attribution.SocketAttributor
import com.aayush.tracevoid.core.network.parser.IpPacket
import com.aayush.tracevoid.core.network.parser.PacketParser
import com.aayush.tracevoid.core.network.parser.ParsedPacket
import com.aayush.tracevoid.core.network.rules.TrackerMatchResult
import com.aayush.tracevoid.core.network.rules.TrackerMatcher
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Outcome of inspecting a single captured IP packet through parsing, attribution, and rule matching.
 */
data class PacketDecision(
    val parsedPacket: ParsedPacket,
    val appIdentity: AppIdentity,
    val matchResult: TrackerMatchResult?,
    val isBlocked: Boolean,
)

/**
 * Coordinates zero-copy packet decoding, rootless socket attribution, O(k) tracker classification,
 * and non-blocking batched persistence for packets captured on `tun0`.
 */
@Singleton
class PacketPipeline @Inject constructor(
    private val packetParser: PacketParser,
    private val socketAttributor: SocketAttributor,
    private val trackerMatcher: TrackerMatcher,
    private val connectionLogBatcher: ConnectionLogBatcher,
) {
    @Volatile
    private var blockedWarnCategories: Set<String> = emptySet()

    /**
     * Updates the active set of `WARN` tracker categories that the user opted to block.
     */
    fun updateBlockedWarnCategories(categories: Set<String>) {
        blockedWarnCategories = categories
    }

    /**
     * Processes one captured TUN [packetBuffer], attributes it to its owning application,
     * evaluates any DNS query against [trackerMatcher], and enqueues a [ConnectionLogEntity].
     *
     * Returns `null` when the buffer is empty or malformed.
     */
    fun process(
        packetBuffer: ByteBuffer,
        timestampMs: Long = System.currentTimeMillis(),
    ): PacketDecision? {
        if (packetBuffer.remaining() <= 0) return null
        val parsed = packetParser.parse(packetBuffer) ?: return null
        val ipPacket = parsed.ipPacket

        val identity = socketAttributor.resolveApp(
            protocol = ipPacket.protocol,
            srcIp = ipPacket.sourceIp,
            srcPort = parsed.sourcePort,
            destIp = ipPacket.destinationIp,
            destPort = parsed.destinationPort,
        )

        val dnsPacket = parsed.dnsPacket
        val matchResult = if (dnsPacket != null && dnsPacket.isQuery) {
            trackerMatcher.classify(
                domain = dnsPacket.qName,
                blockedWarnCategories = blockedWarnCategories,
            )
        } else {
            null
        }

        val isBlocked = matchResult?.isBlocked ?: false
        val protocolLabel = when (ipPacket.protocol) {
            IpPacket.PROTOCOL_UDP -> "UDP"
            IpPacket.PROTOCOL_TCP -> "TCP"
            else -> "IP(${ipPacket.protocol})"
        }

        connectionLogBatcher.enqueue(
            ConnectionLogEntity(
                timestamp = timestampMs,
                packageName = identity.packageName,
                appName = identity.appName,
                destinationIp = ipPacket.destinationIp,
                destinationPort = parsed.destinationPort,
                domain = dnsPacket?.takeIf { it.isQuery }?.qName,
                protocol = protocolLabel,
                trackerCategory = matchResult?.category,
                isBlocked = isBlocked,
                bytesTransferred = ipPacket.totalLength,
            ),
        )

        return PacketDecision(
            parsedPacket = parsed,
            appIdentity = identity,
            matchResult = matchResult,
            isBlocked = isBlocked,
        )
    }
}
