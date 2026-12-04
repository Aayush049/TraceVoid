package com.aayush.tracevoid.core.network.vpn

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer

class DirectByteBufferPoolTest {

    @Test
    fun `DirectByteBufferPool - acquire from empty pool - allocates direct buffer with configured capacity`() {
        val pool = DirectByteBufferPool(bufferCapacity = 256, maxPoolSize = 4)

        val buffer = pool.acquire()

        assertTrue(buffer.isDirect)
        assertEquals(256, buffer.capacity())
        assertEquals(0, buffer.position())
        assertEquals(256, buffer.limit())
        assertEquals(0, pool.pooledCount)
    }

    @Test
    fun `DirectByteBufferPool - release and re-acquire - reuses same cleared direct buffer instance`() {
        val pool = DirectByteBufferPool(bufferCapacity = 128, maxPoolSize = 2)
        val first = pool.acquire()
        first.put(0x45.toByte())
        first.flip()

        pool.release(first)
        assertEquals(1, pool.pooledCount)

        val reused = pool.acquire()
        assertSame(first, reused)
        assertEquals(0, reused.position())
        assertEquals(128, reused.limit())
        assertEquals(0, pool.pooledCount)
    }

    @Test
    fun `DirectByteBufferPool - release beyond maxPoolSize - discards excess buffers`() {
        val pool = DirectByteBufferPool(bufferCapacity = 64, maxPoolSize = 2)
        val b1 = pool.acquire()
        val b2 = pool.acquire()
        val b3 = pool.acquire()

        pool.release(b1)
        pool.release(b2)
        pool.release(b3)

        assertEquals(2, pool.pooledCount)
    }

    @Test
    fun `DirectByteBufferPool - release heap or wrong-capacity buffer - ignores buffer safely`() {
        val pool = DirectByteBufferPool(bufferCapacity = 64, maxPoolSize = 2)

        pool.release(ByteBuffer.allocate(64))
        pool.release(ByteBuffer.allocateDirect(32))

        assertEquals(0, pool.pooledCount)
    }

    @Test
    fun `DirectByteBufferPool - clear - empties pooled buffers`() {
        val pool = DirectByteBufferPool(bufferCapacity = 64, maxPoolSize = 2)
        val buffer = pool.acquire()
        pool.release(buffer)
        assertEquals(1, pool.pooledCount)

        pool.clear()

        assertEquals(0, pool.pooledCount)
    }

    @Test
    fun `DirectByteBufferPool - invalid configuration - throws IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) {
            DirectByteBufferPool(bufferCapacity = 0, maxPoolSize = 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            DirectByteBufferPool(bufferCapacity = 64, maxPoolSize = -1)
        }
    }
}
