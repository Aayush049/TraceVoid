package com.aayush.tracevoid.core.network.vpn

import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thread-safe pool of direct off-heap [ByteBuffer] instances used by the TUN read loop
 * to avoid per-packet heap allocations and GC pressure.
 */
@Singleton
class DirectByteBufferPool(
    val bufferCapacity: Int = DEFAULT_BUFFER_CAPACITY,
    val maxPoolSize: Int = DEFAULT_MAX_POOL_SIZE,
) {
    @Inject
    constructor() : this(
        bufferCapacity = DEFAULT_BUFFER_CAPACITY,
        maxPoolSize = DEFAULT_MAX_POOL_SIZE,
    )

    init {
        require(bufferCapacity > 0) { "bufferCapacity must be positive, was $bufferCapacity" }
        require(maxPoolSize >= 0) { "maxPoolSize must be non-negative, was $maxPoolSize" }
    }

    private val pool = ConcurrentLinkedQueue<ByteBuffer>()
    private val poolCount = AtomicInteger(0)

    /** Current number of idle direct buffers cached in the pool. */
    val pooledCount: Int
        get() = poolCount.get()

    /**
     * Acquires a cleared direct [ByteBuffer] of [bufferCapacity] bytes from the pool,
     * or allocates a new direct buffer if the pool is empty.
     */
    fun acquire(): ByteBuffer {
        val reused = pool.poll()
        if (reused != null) {
            poolCount.decrementAndGet()
            reused.clear()
            return reused
        }
        return ByteBuffer.allocateDirect(bufferCapacity)
    }

    /**
     * Clears [buffer] and returns it to the pool if it is a direct buffer matching
     * [bufferCapacity] and the pool is below [maxPoolSize].
     */
    fun release(buffer: ByteBuffer) {
        if (!buffer.isDirect || buffer.capacity() != bufferCapacity) return
        buffer.clear()

        while (true) {
            val current = poolCount.get()
            if (current >= maxPoolSize) return
            if (poolCount.compareAndSet(current, current + 1)) {
                pool.offer(buffer)
                return
            }
        }
    }

    /** Drops all pooled buffers (e.g., when tearing down the VPN tunnel). */
    fun clear() {
        while (pool.poll() != null) {
            poolCount.decrementAndGet()
        }
    }

    companion object {
        /** Max IPv4 packet size to ensure a single TUN read never truncates a packet. */
        const val DEFAULT_BUFFER_CAPACITY = 32_767

        /** Upper bound on cached off-heap buffers (~512 KB total at default capacity). */
        const val DEFAULT_MAX_POOL_SIZE = 16
    }
}
