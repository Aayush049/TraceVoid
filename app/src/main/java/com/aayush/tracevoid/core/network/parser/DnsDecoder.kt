package com.aayush.tracevoid.core.network.parser

import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Zero-copy DNS wire-format decoder for extracting the queried domain name (`QNAME`),
 * record type (`QTYPE`), and class (`QCLASS`) from Port 53 payloads.
 *
 * Enforces strict bounds checking against malformed/truncated inputs, RFC 1035 label length
 * limits (`QNAME <= 253` characters), and cyclic `0xC0` compression pointer attacks.
 */
@Singleton
class DnsDecoder @Inject constructor() {

    private val nameBuilder = ThreadLocal.withInitial { StringBuilder(MAX_QNAME_LENGTH) }

    /**
     * Decodes a DNS message slice starting at [offset] of [length] bytes inside [buffer].
     * Returns `null` if the header, `QNAME`, compression pointers, or `QTYPE`/`QCLASS` are invalid
     * or truncated, or if the message contains zero questions.
     */
    fun decode(
        buffer: ByteBuffer,
        offset: Int = buffer.position(),
        length: Int = buffer.remaining(),
    ): DnsPacket? {
        if (offset < 0 || length < DnsPacket.HEADER_LENGTH || offset > buffer.limit() - length) {
            return null
        }

        val dnsEnd = offset + length
        val transactionId = buffer.readUnsignedShort(offset)
        val flags = buffer.readUnsignedShort(offset + 2)
        val questionCount = buffer.readUnsignedShort(offset + 4)
        val answerCount = buffer.readUnsignedShort(offset + 6)
        if (questionCount == 0) return null

        val qNameBuilder = nameBuilder.get()!!
        qNameBuilder.setLength(0)

        val nextOffsetAfterName = decodeQName(
            buffer = buffer,
            dnsStart = offset,
            dnsEnd = dnsEnd,
            startOffset = offset + DnsPacket.HEADER_LENGTH,
            out = qNameBuilder,
        ) ?: return null

        if (qNameBuilder.isEmpty()) return null
        if (nextOffsetAfterName > dnsEnd - QUESTION_FOOTER_LENGTH) return null

        val qType = buffer.readUnsignedShort(nextOffsetAfterName)
        val qClass = buffer.readUnsignedShort(nextOffsetAfterName + 2)
        val isQuery = (flags and FLAG_QR_MASK) == 0

        return DnsPacket(
            transactionId = transactionId,
            flags = flags,
            isQuery = isQuery,
            questionCount = questionCount,
            answerCount = answerCount,
            qName = qNameBuilder.toString(),
            qType = qType,
            qClass = qClass,
        )
    }

    /**
     * Convenience helper that decodes [buffer] and returns the [DnsPacket] only when `QR == 0`
     * (standard DNS query).
     */
    fun decodeQuery(
        buffer: ByteBuffer,
        offset: Int = buffer.position(),
        length: Int = buffer.remaining(),
    ): DnsPacket? = decode(buffer = buffer, offset = offset, length = length)?.takeIf { it.isQuery }

    private fun decodeQName(
        buffer: ByteBuffer,
        dnsStart: Int,
        dnsEnd: Int,
        startOffset: Int,
        out: StringBuilder,
    ): Int? {
        var cursor = startOffset
        var jumped = false
        var nextOffsetAfterName = -1
        var pointerJumps = 0

        while (true) {
            if (cursor >= dnsEnd) return null
            val labelByte = buffer.readUnsignedByte(cursor)
            if (labelByte == 0) {
                if (!jumped) {
                    nextOffsetAfterName = cursor + 1
                }
                return nextOffsetAfterName
            }

            when (labelByte and LABEL_TYPE_MASK) {
                LABEL_TYPE_POINTER -> {
                    if (cursor + 1 >= dnsEnd) return null
                    val pointerOffset =
                        ((labelByte and POINTER_OFFSET_HIGH_MASK) shl 8) or
                            buffer.readUnsignedByte(cursor + 1)
                    if (pointerOffset < DnsPacket.HEADER_LENGTH) return null

                    val targetOffset = dnsStart + pointerOffset
                    if (targetOffset >= dnsEnd || targetOffset == cursor) return null

                    pointerJumps++
                    if (pointerJumps > MAX_POINTER_JUMPS) return null

                    if (!jumped) {
                        nextOffsetAfterName = cursor + 2
                        jumped = true
                    }
                    cursor = targetOffset
                }

                LABEL_TYPE_STANDARD -> {
                    val labelLength = labelByte
                    if (cursor + 1 + labelLength > dnsEnd) return null

                    val separatorLength = if (out.isNotEmpty()) 1 else 0
                    if (out.length + separatorLength + labelLength > MAX_QNAME_LENGTH) {
                        return null
                    }

                    if (separatorLength == 1) {
                        out.append('.')
                    }
                    for (i in 1..labelLength) {
                        val charCode = buffer.readUnsignedByte(cursor + i)
                        if (charCode < MIN_PRINTABLE_ASCII || charCode > MAX_PRINTABLE_ASCII) {
                            return null
                        }
                        out.append(charCode.toChar())
                    }
                    cursor += 1 + labelLength
                }

                else -> return null
            }
        }
    }

    companion object {
        const val MAX_QNAME_LENGTH = 253
        const val MAX_POINTER_JUMPS = 16

        private const val QUESTION_FOOTER_LENGTH = 4
        private const val FLAG_QR_MASK = 0x8000
        private const val LABEL_TYPE_MASK = 0xC0
        private const val LABEL_TYPE_STANDARD = 0x00
        private const val LABEL_TYPE_POINTER = 0xC0
        private const val POINTER_OFFSET_HIGH_MASK = 0x3F
        private const val MIN_PRINTABLE_ASCII = 0x21
        private const val MAX_PRINTABLE_ASCII = 0x7E
    }
}
