package com.aayush.tracevoid.core.network.parser

/**
 * Decoded DNS message header and first question (`QNAME`, `QTYPE`, `QCLASS`) extracted from
 * a Port 53 UDP payload.
 */
data class DnsPacket(
    val transactionId: Int,
    val flags: Int,
    val isQuery: Boolean,
    val questionCount: Int,
    val answerCount: Int,
    val qName: String,
    val qType: Int,
    val qClass: Int,
) {
    companion object {
        const val HEADER_LENGTH = 12

        const val QTYPE_A = 1
        const val QTYPE_NS = 2
        const val QTYPE_CNAME = 5
        const val QTYPE_PTR = 12
        const val QTYPE_MX = 15
        const val QTYPE_TXT = 16
        const val QTYPE_AAAA = 28
        const val QTYPE_HTTPS = 65

        const val QCLASS_IN = 1
    }
}
