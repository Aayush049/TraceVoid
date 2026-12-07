package com.aayush.tracevoid.core.network.parser

/**
 * Decoded IPv4 packet header metadata and payload slice bounds within a TUN packet buffer.
 */
data class IpPacket(
    val version: Int,
    val headerLength: Int,
    val totalLength: Int,
    val protocol: Int,
    val sourceIp: String,
    val destinationIp: String,
    val payloadOffset: Int,
    val payloadLength: Int,
) {
    val isUdp: Boolean
        get() = protocol == PROTOCOL_UDP

    val isTcp: Boolean
        get() = protocol == PROTOCOL_TCP

    companion object {
        const val IPV4_VERSION = 4
        const val MIN_IPV4_HEADER_LENGTH = 20
        const val PROTOCOL_TCP = 6
        const val PROTOCOL_UDP = 17
    }
}
