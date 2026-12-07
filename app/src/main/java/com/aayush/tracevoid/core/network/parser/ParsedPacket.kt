package com.aayush.tracevoid.core.network.parser

/**
 * Combined decoded packet layers extracted from a raw TUN [java.nio.ByteBuffer].
 */
data class ParsedPacket(
    val ipPacket: IpPacket,
    val udpPacket: UdpPacket? = null,
    val tcpPacket: TcpPacket? = null,
    val dnsPacket: DnsPacket? = null,
) {
    val sourcePort: Int
        get() = udpPacket?.sourcePort ?: tcpPacket?.sourcePort ?: 0

    val destinationPort: Int
        get() = udpPacket?.destinationPort ?: tcpPacket?.destinationPort ?: 0
}
