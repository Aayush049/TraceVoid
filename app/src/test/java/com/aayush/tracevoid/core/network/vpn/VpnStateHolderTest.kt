package com.aayush.tracevoid.core.network.vpn

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VpnStateHolderTest {

    @Test
    fun `VpnStateHolder - initial state - emits OFF and isRunning is false`() = runTest {
        val holder = VpnStateHolder()

        assertFalse(holder.isRunning)
        holder.vpnState.test {
            assertEquals(VpnState.OFF, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `VpnStateHolder - state transitions - emits ON and OFF via Turbine`() = runTest {
        val holder = VpnStateHolder()

        holder.vpnState.test {
            assertEquals(VpnState.OFF, awaitItem())

            holder.setState(VpnState.ON)
            assertEquals(VpnState.ON, awaitItem())
            assertTrue(holder.isRunning)

            holder.setState(VpnState.OFF)
            assertEquals(VpnState.OFF, awaitItem())
            assertFalse(holder.isRunning)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `VpnStateHolder - duplicate state update - conflates without duplicate emission`() = runTest {
        val holder = VpnStateHolder()

        holder.vpnState.test {
            assertEquals(VpnState.OFF, awaitItem())

            holder.setState(VpnState.OFF)
            expectNoEvents()

            holder.setState(VpnState.ON)
            assertEquals(VpnState.ON, awaitItem())

            holder.setState(VpnState.ON)
            expectNoEvents()

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `VpnStateHolder - setActive true and false - updates vpnState accordingly`() = runTest {
        val holder = VpnStateHolder()

        holder.vpnState.test {
            assertEquals(VpnState.OFF, awaitItem())

            holder.setActive(true)
            assertEquals(VpnState.ON, awaitItem())
            assertTrue(holder.isRunning)

            holder.setActive(false)
            assertEquals(VpnState.OFF, awaitItem())
            assertFalse(holder.isRunning)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
