package com.aayush.tracevoid.core.network.parser

/**
 * Decoded TCP header port and payload slice metadata within a TUN packet buffer.
 */
data class TcpPacket(
    val sourcePort: Int,
    val destinationPort: Int,
    val dataOffset: Int,
    val payloadOffset: Int,
    val payloadLength: Int,
) {
    companion object {
        const val MIN_HEADER_LENGTH = 20
    }
}
