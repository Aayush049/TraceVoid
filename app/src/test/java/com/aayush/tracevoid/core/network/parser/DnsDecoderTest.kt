package com.aayush.tracevoid.core.network.parser

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer

class DnsDecoderTest {

    private val decoder = DnsDecoder()

    @Test
    fun `DnsDecoder - standard A query for multi-label domain - extracts QNAME, QTYPE, QCLASS, and query flag`() {
        val packet = buildStandardDnsPacket(
            txId = 0xABCD,
            flags = 0x0100,
            domain = "graph.facebook.com",
            qType = DnsPacket.QTYPE_A,
            qClass = DnsPacket.QCLASS_IN,
        )

        val decoded = decoder.decode(ByteBuffer.wrap(packet))

        assertNotNull(decoded)
        assertEquals(0xABCD, decoded!!.transactionId)
        assertEquals(0x0100, decoded.flags)
        assertTrue(decoded.isQuery)
        assertEquals(1, decoded.questionCount)
        assertEquals("graph.facebook.com", decoded.qName)
        assertEquals(DnsPacket.QTYPE_A, decoded.qType)
        assertEquals(DnsPacket.QCLASS_IN, decoded.qClass)
    }

    @Test
    fun `DnsDecoder - AAAA and HTTPS queries and response packets - extracts QTYPE and isQuery accurately`() {
        val httpsQuery = buildStandardDnsPacket(
            txId = 0x0042,
            flags = 0x0100,
            domain = "api.mixpanel.com",
            qType = DnsPacket.QTYPE_HTTPS,
        )
        val decodedQuery = decoder.decodeQuery(ByteBuffer.wrap(httpsQuery))
        assertNotNull(decodedQuery)
        assertEquals(DnsPacket.QTYPE_HTTPS, decodedQuery!!.qType)
        assertEquals("api.mixpanel.com", decodedQuery.qName)

        val aaaaResponse = buildStandardDnsPacket(
            txId = 0x0043,
            flags = 0x8180, // QR=1 (response)
            domain = "metrics.icloud.com",
            qType = DnsPacket.QTYPE_AAAA,
        )
        val decodedResponse = decoder.decode(ByteBuffer.wrap(aaaaResponse))
        assertNotNull(decodedResponse)
        assertFalse(decodedResponse!!.isQuery)
        assertEquals(DnsPacket.QTYPE_AAAA, decodedResponse.qType)
        assertNull(decoder.decodeQuery(ByteBuffer.wrap(aaaaResponse)))
    }

    @Test
    fun `DnsDecoder - compressed label pointer at offset 0xC0 - resolves correctly`() {
        // Header (12 bytes): offset 0..11
        // Question 1 QNAME at offset 12: [3]"api" + [0xC0, 0x16] (points to offset 22) -> 6 bytes (12..17)
        // Question 1 QTYPE/QCLASS at offset 18..21: A (1), IN (1)
        // Suffix target at offset 22: [7]"tracker"[3]"com"[0] -> 13 bytes (22..34)
        val bytes = byteArrayOf(
            // Header
            0x22, 0x33, // txId
            0x01, 0x00, // flags (query)
            0x00, 0x01, // QDCOUNT = 1
            0x00, 0x00, // ANCOUNT = 0
            0x00, 0x00, // NSCOUNT = 0
            0x00, 0x00, // ARCOUNT = 0
            // QNAME at offset 12
            0x03, 'a'.code.toByte(), 'p'.code.toByte(), 'i'.code.toByte(),
            0xC0.toByte(), 0x16, // pointer to offset 22
            // QTYPE = A (1), QCLASS = IN (1) at offset 18..21
            0x00, 0x01,
            0x00, 0x01,
            // Target labels at offset 22
            0x07, 't'.code.toByte(), 'r'.code.toByte(), 'a'.code.toByte(), 'c'.code.toByte(),
            'k'.code.toByte(), 'e'.code.toByte(), 'r'.code.toByte(),
            0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00,
        )

        val decoded = decoder.decode(ByteBuffer.wrap(bytes))

        assertNotNull(decoded)
        assertEquals("api.tracker.com", decoded!!.qName)
        assertEquals(DnsPacket.QTYPE_A, decoded.qType)
        assertEquals(DnsPacket.QCLASS_IN, decoded.qClass)
    }

    @Test
    fun `DnsDecoder - chained 0xC0 compression pointers - resolves full domain without losing QTYPE position`() {
        // Offset 12: [3]"sub"[0xC0, 0x16] (12..17)
        // Offset 18..21: QTYPE=28 (AAAA), QCLASS=1
        // Offset 22: [3]"mid"[0xC0, 0x1C] (22..27)
        // Offset 28: [3]"org"[0]
        val bytes = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x03, 's'.code.toByte(), 'u'.code.toByte(), 'b'.code.toByte(), 0xC0.toByte(), 0x16,
            0x00, 0x1C, 0x00, 0x01,
            0x03, 'm'.code.toByte(), 'i'.code.toByte(), 'd'.code.toByte(), 0xC0.toByte(), 0x1C,
            0x03, 'o'.code.toByte(), 'r'.code.toByte(), 'g'.code.toByte(), 0x00,
        )

        val decoded = decoder.decode(ByteBuffer.wrap(bytes))

        assertNotNull(decoded)
        assertEquals("sub.mid.org", decoded!!.qName)
        assertEquals(DnsPacket.QTYPE_AAAA, decoded.qType)
    }

    @Test
    fun `DnsDecoder - cyclic 0xC0 compression pointer loop - returns null safely`() {
        // Self-loop at offset 12: 0xC0 0x0C
        val selfLoop = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0xC0.toByte(), 0x0C,
            0x00, 0x01, 0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(selfLoop)))

        // Two-node mutual cycle: offset 12 -> 18 -> 12
        val mutualCycle = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0xC0.toByte(), 0x12, // points to 18
            0x00, 0x01, 0x00, 0x01,
            0xC0.toByte(), 0x0C, // points back to 12
        )
        assertNull(decoder.decode(ByteBuffer.wrap(mutualCycle)))
    }

    @Test
    fun `DnsDecoder - 0xC0 pointer targeting DNS header or out-of-bounds offset - returns null safely`() {
        val headerPointer = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0xC0.toByte(), 0x04, // offset 4 is inside DNS header (< 12)
            0x00, 0x01, 0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(headerPointer)))

        val oobPointer = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0xC0.toByte(), 0x7F, // offset 127 is beyond packet end
            0x00, 0x01, 0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(oobPointer)))
    }

    @Test
    fun `DnsDecoder - empty QNAME with root terminator only - returns null safely`() {
        val emptyQName = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x00, // immediate root terminator
            0x00, 0x01, 0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(emptyQName)))
    }

    @Test
    fun `DnsDecoder - QNAME exactly 253 characters - decodes successfully`() {
        // 63 + '.' + 63 + '.' + 63 + '.' + 61 = 253
        val domain253 = listOf(
            "a".repeat(63),
            "b".repeat(63),
            "c".repeat(63),
            "d".repeat(61),
        ).joinToString(".")
        assertEquals(253, domain253.length)

        val packet = buildStandardDnsPacket(domain = domain253)
        val decoded = decoder.decode(ByteBuffer.wrap(packet))

        assertNotNull(decoded)
        assertEquals(domain253, decoded!!.qName)
    }

    @Test
    fun `DnsDecoder - QNAME exceeding 253 characters - returns null safely`() {
        // 63 + '.' + 63 + '.' + 63 + '.' + 62 = 254 (> 253)
        val domain254 = listOf(
            "a".repeat(63),
            "b".repeat(63),
            "c".repeat(63),
            "d".repeat(62),
        ).joinToString(".")
        assertEquals(254, domain254.length)

        val packet = buildStandardDnsPacket(domain = domain254)
        assertNull(decoder.decode(ByteBuffer.wrap(packet)))
    }

    @Test
    fun `DnsDecoder - truncated header, truncated label, or missing QTYPE and QCLASS - returns null safely`() {
        assertNull(decoder.decode(ByteBuffer.wrap(ByteArray(11))))

        // Label claims 10 bytes, only 3 follow
        val truncatedLabel = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x0A, 'a'.code.toByte(), 'b'.code.toByte(), 'c'.code.toByte(),
        )
        assertNull(decoder.decode(ByteBuffer.wrap(truncatedLabel)))

        // Valid QNAME, but only 2 bytes instead of 4 for QTYPE + QCLASS
        val missingQClass = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(), 0x00,
            0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(missingQClass)))
    }

    @Test
    fun `DnsDecoder - zero question count - returns null safely`() {
        val noQuestions = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(), 0x00,
            0x00, 0x01, 0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(noQuestions)))
    }

    @Test
    fun `DnsDecoder - reserved label type or non-printable garbage bytes - returns null safely`() {
        val reservedLabelType = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x41, 'a'.code.toByte(), 0x00,
            0x00, 0x01, 0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(reservedLabelType)))

        val nonPrintableBytes = byteArrayOf(
            0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x03, 0x01, 0x02, 0x03, 0x00,
            0x00, 0x01, 0x00, 0x01,
        )
        assertNull(decoder.decode(ByteBuffer.wrap(nonPrintableBytes)))
    }

    private fun buildStandardDnsPacket(
        txId: Int = 0x1001,
        flags: Int = 0x0100,
        domain: String,
        qType: Int = DnsPacket.QTYPE_A,
        qClass: Int = DnsPacket.QCLASS_IN,
    ): ByteArray {
        val labels = domain.split('.')
        val qNameSize = labels.sumOf { 1 + it.length } + 1
        return ByteArray(12 + qNameSize + 4).apply {
            this[0] = (txId ushr 8).toByte()
            this[1] = txId.toByte()
            this[2] = (flags ushr 8).toByte()
            this[3] = flags.toByte()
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
            this[cursor++] = (qClass ushr 8).toByte()
            this[cursor] = qClass.toByte()
        }
    }
}
