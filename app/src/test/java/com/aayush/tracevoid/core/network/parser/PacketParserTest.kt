package com.aayush.tracevoid.core.network.parser

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PacketParserTest {

    private val parser = PacketParser(DnsDecoder())

    @Test
    fun `PacketParser - valid IPv4 UDP DNS query in direct ByteBuffer - extracts IP, UDP, and DNS without mutating position`() {
        val dnsPayload = buildDnsQueryPayload("telemetry.sdk.com", DnsPacket.QTYPE_A)
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = buildUdpPayload(srcPort = 51423, dstPort = 53, data = dnsPayload),
        )
        val directBuffer = ByteBuffer.allocateDirect(rawPacket.size).apply {
            put(rawPacket)
            flip()
        }

        val parsed = parser.parse(directBuffer)

        assertNotNull(parsed)
        assertEquals(0, directBuffer.position())
        assertEquals(rawPacket.size, directBuffer.limit())

        val ip = parsed!!.ipPacket
        assertEquals(4, ip.version)
        assertEquals(20, ip.headerLength)
        assertEquals(rawPacket.size, ip.totalLength)
        assertEquals(IpPacket.PROTOCOL_UDP, ip.protocol)
        assertTrue(ip.isUdp)
        assertFalse(ip.isTcp)
        assertEquals("10.0.0.2", ip.sourceIp)
        assertEquals("8.8.8.8", ip.destinationIp)

        val udp = parsed.udpPacket!!
        assertEquals(51423, udp.sourcePort)
        assertEquals(53, udp.destinationPort)
        assertEquals(8 + dnsPayload.size, udp.length)
        assertTrue(udp.isDnsTraffic)

        val dns = parsed.dnsPacket!!
        assertEquals("telemetry.sdk.com", dns.qName)
        assertEquals(DnsPacket.QTYPE_A, dns.qType)
        assertTrue(dns.isQuery)
    }

    @Test
    fun `PacketParser - IPv4 header with options (IHL greater than 5) - computes header length and UDP offset accurately`() {
        val udpPayload = buildUdpPayload(srcPort = 44001, dstPort = 53, data = buildDnsQueryPayload("example.org"))
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(192.toByte(), 168.toByte(), 1, 25),
            dstIp = byteArrayOf(1, 1, 1, 1),
            payload = udpPayload,
            optionsBytes = byteArrayOf(0x01, 0x01, 0x01, 0x00), // 4 bytes NOP/EOL -> IHL=6 (24 bytes)
        )

        val parsed = parser.parse(ByteBuffer.wrap(rawPacket))

        assertNotNull(parsed)
        assertEquals(24, parsed!!.ipPacket.headerLength)
        assertEquals(24, parsed.ipPacket.payloadOffset)
        assertEquals("192.168.1.25", parsed.ipPacket.sourceIp)
        assertEquals("1.1.1.1", parsed.ipPacket.destinationIp)
        assertEquals(44001, parsed.udpPacket?.sourcePort)
        assertEquals("example.org", parsed.dnsPacket?.qName)
    }

    @Test
    fun `PacketParser - valid IPv4 TCP packet - extracts protocol 6 and leaves UDP and DNS null`() {
        val fakeTcpHeader = ByteArray(20)
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_TCP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(142.toByte(), 250.toByte(), 183.toByte(), 14),
            payload = fakeTcpHeader,
        )

        val parsed = parser.parse(ByteBuffer.wrap(rawPacket))

        assertNotNull(parsed)
        assertEquals(IpPacket.PROTOCOL_TCP, parsed!!.ipPacket.protocol)
        assertTrue(parsed.ipPacket.isTcp)
        assertFalse(parsed.ipPacket.isUdp)
        assertEquals("142.250.183.14", parsed.ipPacket.destinationIp)
        assertNull(parsed.udpPacket)
        assertNull(parsed.dnsPacket)
    }

    @Test
    fun `PacketParser - valid IPv4 TCP packet with valid dataOffset - extracts TCP ports and preserves null UDP and DNS`() {
        val tcpHeader = ByteArray(20).apply {
            this[0] = (54321 ushr 8).toByte()
            this[1] = 54321.toByte()
            this[2] = (443 ushr 8).toByte()
            this[3] = 443.toByte()
            this[12] = (5 shl 4).toByte() // dataOffset = 20 bytes
        }
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_TCP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(142.toByte(), 250.toByte(), 183.toByte(), 14),
            payload = tcpHeader,
        )

        val parsed = parser.parse(ByteBuffer.wrap(rawPacket))

        assertNotNull(parsed)
        assertNotNull(parsed!!.tcpPacket)
        assertEquals(54321, parsed.sourcePort)
        assertEquals(443, parsed.destinationPort)
        assertEquals(20, parsed.tcpPacket!!.dataOffset)
        assertNull(parsed.udpPacket)
        assertNull(parsed.dnsPacket)
    }

    @Test
    fun `PacketParser - truncated TCP payload - keeps IP packet and leaves tcpPacket null`() {
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_TCP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(142.toByte(), 250.toByte(), 183.toByte(), 14),
            payload = byteArrayOf(0x12, 0x34, 0x01, 0xBB.toByte()), // 4 bytes < 20
        )

        val parsed = parser.parse(ByteBuffer.wrap(rawPacket))

        assertNotNull(parsed)
        assertTrue(parsed!!.ipPacket.isTcp)
        assertNull(parsed.tcpPacket)
        assertEquals(0, parsed.destinationPort)
    }

    @Test
    fun `PacketParser - truncated IPv4 header with only 15 bytes - returns null safely`() {
        val truncated = ByteArray(15) { idx -> if (idx == 0) 0x45 else idx.toByte() }
        assertNull(parser.parseIpHeader(ByteBuffer.wrap(truncated)))
        assertNull(parser.parse(ByteBuffer.wrap(truncated)))
    }

    @Test
    fun `PacketParser - zero-length buffer - returns null safely`() {
        val empty = ByteBuffer.allocate(0)
        assertNull(parser.parseIpHeader(empty))
        assertNull(parser.parse(empty))
    }

    @Test
    fun `PacketParser - non-IPv4 version nibble - returns null safely`() {
        val ipv6Sized = ByteArray(40).apply {
            this[0] = 0x60.toByte() // IPv6 version nibble
        }
        assertNull(parser.parseIpHeader(ByteBuffer.wrap(ipv6Sized)))
    }

    @Test
    fun `PacketParser - invalid IHL smaller than 5 - returns null safely`() {
        val invalidIhl = ByteArray(20).apply {
            this[0] = 0x43 // version 4, IHL 3 (12 bytes < 20)
            this[2] = 0x00
            this[3] = 0x14
        }
        assertNull(parser.parseIpHeader(ByteBuffer.wrap(invalidIhl)))
    }

    @Test
    fun `PacketParser - IPv4 totalLength smaller than headerLength - returns null safely`() {
        val invalidTotalLen = ByteArray(20).apply {
            this[0] = 0x45
            this[2] = 0x00
            this[3] = 0x10 // 16 < 20
        }
        assertNull(parser.parseIpHeader(ByteBuffer.wrap(invalidTotalLen)))
    }

    @Test
    fun `PacketParser - IPv4 totalLength exceeds available buffer bytes - returns null safely`() {
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = buildUdpPayload(1234, 53, ByteArray(16)),
        )
        // Truncate the buffer by 5 bytes relative to totalLength
        val truncated = ByteBuffer.wrap(rawPacket.copyOf(rawPacket.size - 5))
        assertNull(parser.parseIpHeader(truncated))
    }

    @Test
    fun `PacketParser - little-endian configured ByteBuffer - parses big-endian network fields correctly`() {
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 4, 4),
            payload = buildUdpPayload(50000, 53, buildDnsQueryPayload("ads.example.com")),
        )
        val littleEndianBuffer = ByteBuffer.wrap(rawPacket).order(ByteOrder.LITTLE_ENDIAN)

        val parsed = parser.parse(littleEndianBuffer)

        assertNotNull(parsed)
        assertEquals(rawPacket.size, parsed!!.ipPacket.totalLength)
        assertEquals(50000, parsed.udpPacket?.sourcePort)
        assertEquals(53, parsed.udpPacket?.destinationPort)
        assertEquals("ads.example.com", parsed.dnsPacket?.qName)
    }

    @Test
    fun `PacketParser - truncated UDP header inside IPv4 packet - returns null safely`() {
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = byteArrayOf(0x12, 0x34, 0x00, 0x35), // only 4 UDP bytes (< 8)
        )
        assertNull(parser.parse(ByteBuffer.wrap(rawPacket)))
    }

    @Test
    fun `PacketParser - UDP length smaller than 8 or exceeding IP payload - returns null safely`() {
        val udpTooShortLen = buildUdpPayload(1234, 53, ByteArray(4)).apply {
            this[4] = 0x00
            this[5] = 0x04 // declared UDP length = 4 (< 8)
        }
        val packetShort = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = udpTooShortLen,
        )
        assertNull(parser.parse(ByteBuffer.wrap(packetShort)))

        val udpExceedingPayload = buildUdpPayload(1234, 53, ByteArray(4)).apply {
            this[4] = 0x00
            this[5] = 0x40 // declared UDP length = 64 (> 12 IP payload bytes)
        }
        val packetOversized = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = udpExceedingPayload,
        )
        assertNull(parser.parse(ByteBuffer.wrap(packetOversized)))
    }

    @Test
    fun `PacketParser - UDP packet on non-53 port - parses UDP without invoking DNS decoding`() {
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(1, 2, 3, 4),
            payload = buildUdpPayload(srcPort = 55000, dstPort = 443, data = byteArrayOf(1, 2, 3, 4)),
        )

        val parsed = parser.parse(ByteBuffer.wrap(rawPacket))

        assertNotNull(parsed)
        assertEquals(443, parsed!!.udpPacket?.destinationPort)
        assertFalse(parsed.udpPacket!!.isDnsTraffic)
        assertNull(parsed.dnsPacket)
    }

    @Test
    fun `PacketParser - Port 53 UDP with malformed DNS payload - keeps IP and UDP and returns null dnsPacket`() {
        val rawPacket = buildIpv4Packet(
            protocol = IpPacket.PROTOCOL_UDP,
            srcIp = byteArrayOf(10, 0, 0, 2),
            dstIp = byteArrayOf(8, 8, 8, 8),
            payload = buildUdpPayload(srcPort = 55000, dstPort = 53, data = byteArrayOf(0x01, 0x02, 0x03)),
        )

        val parsed = parser.parse(ByteBuffer.wrap(rawPacket))

        assertNotNull(parsed)
        assertNotNull(parsed!!.udpPacket)
        assertTrue(parsed.udpPacket!!.isDnsTraffic)
        assertNull(parsed.dnsPacket)
    }

    @Test
    fun `PacketParser - garbage byte payload - returns null safely`() {
        val garbage = byteArrayOf(0xFF.toByte(), 0x00, 0xAB.toByte(), 0xCD.toByte(), 0x11, 0x22)
        assertNull(parser.parse(ByteBuffer.wrap(garbage)))
    }

    private fun buildIpv4Packet(
        protocol: Int,
        srcIp: ByteArray,
        dstIp: ByteArray,
        payload: ByteArray,
        optionsBytes: ByteArray = ByteArray(0),
    ): ByteArray {
        val headerLength = 20 + optionsBytes.size
        require(headerLength % 4 == 0)
        val totalLength = headerLength + payload.size
        val ihl = headerLength / 4

        return ByteArray(totalLength).apply {
            this[0] = ((4 shl 4) or ihl).toByte()
            this[2] = (totalLength ushr 8).toByte()
            this[3] = totalLength.toByte()
            this[8] = 64 // TTL
            this[9] = protocol.toByte()
            srcIp.copyInto(this, destinationOffset = 12)
            dstIp.copyInto(this, destinationOffset = 16)
            optionsBytes.copyInto(this, destinationOffset = 20)
            payload.copyInto(this, destinationOffset = headerLength)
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
            data.copyInto(this, destinationOffset = 8)
        }
    }

    private fun buildDnsQueryPayload(domain: String, qType: Int = DnsPacket.QTYPE_A): ByteArray {
        val labels = domain.split('.')
        val qNameLength = labels.sumOf { 1 + it.length } + 1
        return ByteArray(12 + qNameLength + 4).apply {
            this[0] = 0x12
            this[1] = 0x34
            this[2] = 0x01 // RD=1, QR=0
            this[5] = 0x01 // QDCOUNT = 1

            var cursor = 12
            for (label in labels) {
                this[cursor++] = label.length.toByte()
                for (ch in label) {
                    this[cursor++] = ch.code.toByte()
                }
            }
            this[cursor++] = 0x00

            this[cursor++] = (qType ushr 8).toByte()
            this[cursor++] = qType.toByte()
            this[cursor++] = 0x00
            this[cursor] = DnsPacket.QCLASS_IN.toByte()
        }
    }
}
