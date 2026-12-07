package com.aayush.tracevoid.core.network.parser

import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Zero-copy binary packet parser for IPv4 and UDP headers read from a TUN [ByteBuffer].
 *
 * Uses absolute index reads so the caller's [ByteBuffer] position, limit, and byte order are never
 * mutated and intermediate byte-array copies are avoided.
 */
@Singleton
class PacketParser @Inject constructor(
    private val dnsDecoder: DnsDecoder,
) {
    /**
     * Parses [buffer] into an [IpPacket], an optional [UdpPacket] when the IPv4 protocol is UDP,
     * and an optional [DnsPacket] when UDP traffic targets or originates from Port 53.
     *
     * Returns `null` if the IPv4 header or an expected UDP header is malformed or truncated.
     */
    fun parse(buffer: ByteBuffer): ParsedPacket? {
        val ipPacket = parseIpHeader(buffer) ?: return null
        if (ipPacket.isTcp) {
            return ParsedPacket(
                ipPacket = ipPacket,
                tcpPacket = parseTcpHeader(buffer, ipPacket),
            )
        }
        if (!ipPacket.isUdp) {
            return ParsedPacket(ipPacket = ipPacket)
        }

        val udpPacket = parseUdpHeader(buffer, ipPacket) ?: return null
        val dnsPacket = if (udpPacket.isDnsTraffic) {
            dnsDecoder.decode(
                buffer = buffer,
                offset = udpPacket.payloadOffset,
                length = udpPacket.payloadLength,
            )
        } else {
            null
        }

        return ParsedPacket(
            ipPacket = ipPacket,
            udpPacket = udpPacket,
            dnsPacket = dnsPacket,
        )
    }

    /**
     * Decodes an IPv4 header starting at [ByteBuffer.position] using [ByteBuffer.remaining] bytes.
     * Returns `null` for non-IPv4, truncated, or malformed headers.
     */
    fun parseIpHeader(buffer: ByteBuffer): IpPacket? {
        val start = buffer.position()
        val available = buffer.remaining()
        if (available < IpPacket.MIN_IPV4_HEADER_LENGTH) return null

        val versionAndIhl = buffer.readUnsignedByte(start)
        val version = versionAndIhl ushr 4
        if (version != IpPacket.IPV4_VERSION) return null

        val headerLength = (versionAndIhl and 0x0F) * 4
        if (headerLength < IpPacket.MIN_IPV4_HEADER_LENGTH || headerLength > available) {
            return null
        }

        val totalLength = buffer.readUnsignedShort(start + 2)
        if (totalLength < headerLength || totalLength > available) {
            return null
        }

        val protocol = buffer.readUnsignedByte(start + 9)
        val sourceIp = buffer.readIpv4String(start + 12)
        val destinationIp = buffer.readIpv4String(start + 16)

        return IpPacket(
            version = version,
            headerLength = headerLength,
            totalLength = totalLength,
            protocol = protocol,
            sourceIp = sourceIp,
            destinationIp = destinationIp,
            payloadOffset = start + headerLength,
            payloadLength = totalLength - headerLength,
        )
    }

    /**
     * Decodes a UDP header at [IpPacket.payloadOffset] within [buffer].
     * Returns `null` when [ipPacket] is not UDP or the UDP header/length is truncated or invalid.
     */
    fun parseUdpHeader(buffer: ByteBuffer, ipPacket: IpPacket): UdpPacket? {
        if (!ipPacket.isUdp) return null
        if (ipPacket.payloadLength < UdpPacket.HEADER_LENGTH) return null

        val offset = ipPacket.payloadOffset
        if (offset < 0 || offset > buffer.limit() - UdpPacket.HEADER_LENGTH) return null

        val sourcePort = buffer.readUnsignedShort(offset)
        val destinationPort = buffer.readUnsignedShort(offset + 2)
        val length = buffer.readUnsignedShort(offset + 4)
        if (length < UdpPacket.HEADER_LENGTH || length > ipPacket.payloadLength) {
            return null
        }

        val checksum = buffer.readUnsignedShort(offset + 6)
        return UdpPacket(
            sourcePort = sourcePort,
            destinationPort = destinationPort,
            length = length,
            checksum = checksum,
            payloadOffset = offset + UdpPacket.HEADER_LENGTH,
            payloadLength = length - UdpPacket.HEADER_LENGTH,
        )
    }

    /**
     * Decodes TCP source/destination ports and data offset at [IpPacket.payloadOffset] within
     * [buffer]. Returns `null` when [ipPacket] is not TCP or the header is truncated/invalid.
     */
    fun parseTcpHeader(buffer: ByteBuffer, ipPacket: IpPacket): TcpPacket? {
        if (!ipPacket.isTcp) return null
        if (ipPacket.payloadLength < TcpPacket.MIN_HEADER_LENGTH) return null

        val offset = ipPacket.payloadOffset
        if (offset < 0 || offset > buffer.limit() - TcpPacket.MIN_HEADER_LENGTH) return null

        val dataOffset = ((buffer.readUnsignedByte(offset + 12) ushr 4) and 0x0F) * 4
        if (dataOffset < TcpPacket.MIN_HEADER_LENGTH || dataOffset > ipPacket.payloadLength) {
            return null
        }

        val sourcePort = buffer.readUnsignedShort(offset)
        val destinationPort = buffer.readUnsignedShort(offset + 2)
        return TcpPacket(
            sourcePort = sourcePort,
            destinationPort = destinationPort,
            dataOffset = dataOffset,
            payloadOffset = offset + dataOffset,
            payloadLength = ipPacket.payloadLength - dataOffset,
        )
    }
}
