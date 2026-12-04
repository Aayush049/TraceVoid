package com.aayush.tracevoid.core.network.vpn

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer
import java.nio.channels.ReadableByteChannel

class TunPacketReaderTest {

    @Test
    fun `TunPacketReader - readable channel emits packet bytes - delivers flipped direct ByteBuffer and returns buffer to pool`() = runTest {
        val pool = DirectByteBufferPool(bufferCapacity = 64, maxPoolSize = 2)
        val reader = TunPacketReader(pool)
        val payload = byteArrayOf(0x45, 0x00, 0x00, 0x1C, 0x12, 0x34)
        val channel = mockk<ReadableByteChannel>()
        var callCount = 0

        every { channel.read(any()) } answers {
            val dst = firstArg<ByteBuffer>()
            when (callCount++) {
                0 -> {
                    dst.put(payload)
                    payload.size
                }
                else -> -1
            }
        }

        val capturedPackets = mutableListOf<ByteArray>()
        reader.readLoop(channel) { packetBuffer ->
            assertTrue(packetBuffer.isDirect)
            assertEquals(0, packetBuffer.position())
            assertEquals(payload.size, packetBuffer.limit())
            val copy = ByteArray(packetBuffer.remaining())
            packetBuffer.get(copy)
            capturedPackets += copy
        }

        assertEquals(1, capturedPackets.size)
        assertArrayEquals(payload, capturedPackets.single())
        assertEquals(1, pool.pooledCount)
    }

    @Test
    fun `TunPacketReader - zero-byte read before EOF - yields without invoking callback`() = runTest {
        val pool = DirectByteBufferPool(bufferCapacity = 64, maxPoolSize = 2)
        val reader = TunPacketReader(pool)
        val channel = mockk<ReadableByteChannel>()
        var callCount = 0

        every { channel.read(any()) } answers {
            when (callCount++) {
                0 -> 0
                else -> -1
            }
        }

        var invocations = 0
        reader.readLoop(channel) {
            invocations++
        }

        assertEquals(0, invocations)
        assertEquals(1, pool.pooledCount)
    }

    @Test
    fun `TunPacketReader - packet callback throws exception - still releases buffer back to pool`() {
        val pool = DirectByteBufferPool(bufferCapacity = 64, maxPoolSize = 2)
        val reader = TunPacketReader(pool)
        val channel = mockk<ReadableByteChannel>()

        every { channel.read(any()) } answers {
            val dst = firstArg<ByteBuffer>()
            dst.put(0x45.toByte())
            1
        }

        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking {
                reader.readLoop(channel) {
                    error("simulated downstream parser failure")
                }
            }
        }

        assertEquals(1, pool.pooledCount)
    }
}
