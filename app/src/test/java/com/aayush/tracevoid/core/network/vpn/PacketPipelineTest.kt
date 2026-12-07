package com.aayush.tracevoid.core.network.vpn

import com.aayush.tracevoid.core.database.ConnectionLogBatcher
import com.aayush.tracevoid.core.database.dao.ConnectionLogDao
import com.aayush.tracevoid.core.network.attribution.AppIdentity
import com.aayush.tracevoid.core.network.attribution.SocketAttributor
import com.aayush.tracevoid.core.network.parser.DnsDecoder
import com.aayush.tracevoid.core.network.parser.DnsPacket
import com.aayush.tracevoid.core.network.parser.IpPacket
import com.aayush.tracevoid.core.network.parser.PacketParser
import com.aayush.tracevoid.core.network.rules.DomainTrie
import com.aayush.tracevoid.core.network.rules.RuleAction
import com.aayush.tracevoid.core.network.rules.TrackerMatcher
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer

class PacketPipelineTest {

    @Test
    fun `PacketPipeline - blocked tracker DNS query - attributes app, blocks, and enqueues log`() = runTest {
        val trie = DomainTrie().apply { insert("doubleclick.net", "Advertising") }
        val matcher = TrackerMatcher(trie)
        val attributor = mockk<SocketAttributor>()
        every { attributor.resolveApp(IpPacket.PROTOCOL_UDP, "10.0.0.2", 52000, "8.8.8.8", 53) } returns
            AppIdentity(10101, "com.example.news", "News Reader")

        val dao = mockk<ConnectionLogDao>(relaxed = true)
        val batcher = ConnectionLogBatcher(dao, Dispatchers.IO)
        val pipeline = PacketPipeline(PacketParser(DnsDecoder()), attributor, matcher, batcher)

        val packet = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = buildUdpPayload(52000, 53, buildDnsQueryPayload("stats.g.doubleclick.net")),
        )

        val decision = pipeline.process(ByteBuffer.wrap(packet), timestampMs = 123456789L)

        assertNotNull(decision)
        assertTrue(decision!!.isBlocked)
        assertEquals(RuleAction.BLOCK, decision.matchResult?.action)
        assertEquals("Advertising", decision.matchResult?.category)
        assertEquals("com.example.news", decision.appIdentity.packageName)

        batcher.flushNow()
        coVerify(exactly = 1) {
            dao.insertAll(
                match { logs ->
                    logs.size == 1 &&
                        logs[0].packageName == "com.example.news" &&
                        logs[0].domain == "stats.g.doubleclick.net" &&
                        logs[0].trackerCategory == "Advertising" &&
                        logs[0].isBlocked &&
                        logs[0].protocol == "UDP" &&
                        logs[0].destinationPort == 53 &&
                        logs[0].timestamp == 123456789L
                },
            )
        }
    }

    @Test
    fun `PacketPipeline - TCP HTTPS packet - extracts TCP ports and attributes without blocking`() = runTest {
        val matcher = TrackerMatcher(DomainTrie())
        val attributor = mockk<SocketAttributor>()
        every { attributor.resolveApp(IpPacket.PROTOCOL_TCP, "10.0.0.2", 45123, "93.184.216.34", 443) } returns
            AppIdentity(10102, "com.example.browser", "Browser")

        val dao = mockk<ConnectionLogDao>(relaxed = true)
        val batcher = ConnectionLogBatcher(dao, Dispatchers.IO)
        val pipeline = PacketPipeline(PacketParser(DnsDecoder()), attributor, matcher, batcher)

        val packet = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_TCP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(93, 184.toByte(), 216.toByte(), 34),
            payload = buildTcpHeader(45123, 443),
        )

        val decision = pipeline.process(ByteBuffer.wrap(packet), timestampMs = 999L)

        assertNotNull(decision)
        assertFalse(decision!!.isBlocked)
        assertNull(decision.matchResult)
        assertEquals(443, decision.parsedPacket.destinationPort)

        batcher.flushNow()
        coVerify(exactly = 1) {
            dao.insertAll(
                match { logs ->
                    logs.size == 1 &&
                        logs[0].protocol == "TCP" &&
                        logs[0].destinationPort == 443 &&
                        logs[0].domain == null &&
                        !logs[0].isBlocked
                },
            )
        }
    }

    @Test
    fun `PacketPipeline - WARN category toggled in preferences - blocks when opted in`() = runTest {
        val trie = DomainTrie().apply { insert("chat.widget.com", "Support Chat Widget") }
        val matcher = TrackerMatcher(trie)
        val attributor = mockk<SocketAttributor>()
        every { attributor.resolveApp(any(), any(), any(), any(), any()) } returns SocketAttributor.SYSTEM_IDENTITY

        val dao = mockk<ConnectionLogDao>(relaxed = true)
        val batcher = ConnectionLogBatcher(dao, Dispatchers.IO)
        val pipeline = PacketPipeline(PacketParser(DnsDecoder()), attributor, matcher, batcher)

        val packet = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = buildUdpPayload(53000, 53, buildDnsQueryPayload("chat.widget.com")),
        )

        val defaultDecision = pipeline.process(ByteBuffer.wrap(packet))
        assertFalse(defaultDecision!!.isBlocked)

        pipeline.updateBlockedWarnCategories(setOf("Support Chat Widget"))
        val blockedDecision = pipeline.process(ByteBuffer.wrap(packet))
        assertTrue(blockedDecision!!.isBlocked)
    }

    @Test
    fun `PacketPipeline - empty or malformed buffer - returns null without enqueuing`() = runTest {
        val attributor = mockk<SocketAttributor>(relaxed = true)
        val dao = mockk<ConnectionLogDao>(relaxed = true)
        val batcher = ConnectionLogBatcher(dao, Dispatchers.IO)
        val pipeline = PacketPipeline(PacketParser(DnsDecoder()), attributor, TrackerMatcher(DomainTrie()), batcher)

        assertNull(pipeline.process(ByteBuffer.allocate(0)))
        assertNull(pipeline.process(ByteBuffer.wrap(byteArrayOf(0x01, 0x02))))
        batcher.flushNow()
        coVerify(exactly = 0) { dao.insertAll(any()) }
    }

    private fun buildIpv4Packet(
        protocol: Int,
        srcIp: ByteArray,
        dstIp: ByteArray,
        payload: ByteArray,
    ): ByteArray {
        val totalLength = 20 + payload.size
        return ByteArray(totalLength).apply {
            this[0] = 0x45
            this[2] = (totalLength ushr 8).toByte()
            this[3] = totalLength.toByte()
            this[8] = 64
            this[9] = protocol.toByte()
            srcIp.copyInto(this, 12)
            dstIp.copyInto(this, 16)
            payload.copyInto(this, 20)
        }
    }

    private fun buildUdpPayload(srcPort: Int, dstPort: Int, data: ByteArray): ByteArray {
        val udpLength = 8 + data.size
        return ByteArray(udpLength).apply {
            this[0] = (srcPort ushr 8).toByte()
            this[1] = srcPort.toByte()
            this[2] = (dstPort ushr 8).toByte()
            this[3] = dstPort.toByte()
            this[4] = (udpLength ushr 8).toByte()
            this[5] = udpLength.toByte()
            data.copyInto(this, 8)
        }
    }

    private fun buildTcpHeader(srcPort: Int, dstPort: Int): ByteArray {
        return ByteArray(20).apply {
            this[0] = (srcPort ushr 8).toByte()
            this[1] = srcPort.toByte()
            this[2] = (dstPort ushr 8).toByte()
            this[3] = dstPort.toByte()
            this[12] = (5 shl 4).toByte() // 20-byte TCP header
        }
    }

    private fun buildDnsQueryPayload(domain: String): ByteArray {
        val labels = domain.split('.')
        val qNameLength = labels.sumOf { 1 + it.length } + 1
        return ByteArray(12 + qNameLength + 4).apply {
            this[0] = 0x12
            this[1] = 0x34
            this[2] = 0x01
            this[5] = 0x01
            var cursor = 12
            for (label in labels) {
                this[cursor++] = label.length.toByte()
                for (ch in label) {
                    this[cursor++] = ch.code.toByte()
                }
            }
            this[cursor++] = 0x00
            this[cursor++] = 0x00
            this[cursor++] = DnsPacket.QTYPE_A.toByte()
            this[cursor++] = 0x00
            this[cursor] = DnsPacket.QCLASS_IN.toByte()
        }
    }
}
