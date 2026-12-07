package com.aayush.tracevoid.core.network.parser

/**
 * Decoded UDP header metadata and payload slice bounds within a TUN packet buffer.
 */
data class UdpPacket(
    val sourcePort: Int,
    val destinationPort: Int,
    val length: Int,
    val checksum: Int,
    val payloadOffset: Int,
    val payloadLength: Int,
) {
    val isDnsTraffic: Boolean
        get() = destinationPort == DNS_PORT || sourcePort == DNS_PORT

    companion object {
        const val HEADER_LENGTH = 8
        const val DNS_PORT = 53
    }
}
