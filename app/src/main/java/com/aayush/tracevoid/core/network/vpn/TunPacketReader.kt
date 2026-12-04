package com.aayush.tracevoid.core.network.vpn

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.yield
import java.nio.ByteBuffer
import java.nio.channels.ReadableByteChannel
import javax.inject.Inject

/**
 * Reads raw IP packets from a TUN [ReadableByteChannel] into pooled direct [ByteBuffer]s
 * and guarantees every acquired buffer is returned to [bufferPool] after processing.
 */
class TunPacketReader @Inject constructor(
    private val bufferPool: DirectByteBufferPool,
) {
    /**
     * Continuously reads packets from [channel] until EOF or coroutine cancellation.
     *
     * Each invocation of [onPacket] receives a flipped direct [ByteBuffer] positioned at `0`
     * with `limit` equal to the number of bytes read. Callers must not retain a reference to
     * the buffer after [onPacket] returns, as it is immediately cleared and pooled.
     */
    suspend fun readLoop(
        channel: ReadableByteChannel,
        onPacket: suspend (ByteBuffer) -> Unit,
    ) {
        while (currentCoroutineContext().isActive) {
            val buffer = bufferPool.acquire()
            try {
                val bytesRead = channel.read(buffer)
                when {
                    bytesRead > 0 -> {
                        buffer.flip()
                        onPacket(buffer)
                    }
                    bytesRead < 0 -> break
                    else -> yield()
                }
            } finally {
                bufferPool.release(buffer)
            }
        }
    }
}
