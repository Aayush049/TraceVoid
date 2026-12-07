package com.aayush.tracevoid.core.network.parser

import java.nio.ByteBuffer

internal fun ByteBuffer.readUnsignedByte(index: Int): Int = get(index).toInt() and 0xFF

internal fun ByteBuffer.readUnsignedShort(index: Int): Int =
    ((get(index).toInt() and 0xFF) shl 8) or (get(index + 1).toInt() and 0xFF)

internal fun ByteBuffer.readIpv4String(offset: Int): String {
    val buffer = this
    return buildString(15) {
        append(buffer.get(offset).toInt() and 0xFF)
        append('.')
        append(buffer.get(offset + 1).toInt() and 0xFF)
        append('.')
        append(buffer.get(offset + 2).toInt() and 0xFF)
        append('.')
        append(buffer.get(offset + 3).toInt() and 0xFF)
    }
}
