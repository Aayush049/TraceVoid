package com.aayush.tracevoid.domain.usecase

import com.aayush.tracevoid.domain.model.VpnStatus
import com.aayush.tracevoid.domain.model.VpnToggleResult
import com.aayush.tracevoid.domain.repository.VpnController
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ToggleVpnStateUseCaseTest {

    private val vpnStatusFlow = MutableStateFlow(VpnStatus.OFF)
    private val vpnController: VpnController = mockk {
        every { vpnStatus } returns vpnStatusFlow
    }
    private val useCase = ToggleVpnStateUseCase(vpnController)

    @Test
    fun `ToggleVpnStateUseCase - when OFF and permission missing - returns PERMISSION_REQUIRED`() {
        every { vpnController.startVpn() } returns VpnToggleResult.PERMISSION_REQUIRED

        val result = useCase()

        assertEquals(VpnToggleResult.PERMISSION_REQUIRED, result)
        verify(exactly = 1) { vpnController.startVpn() }
    }

    @Test
    fun `ToggleVpnStateUseCase - when ON - stops VPN and returns STOPPED`() {
        vpnStatusFlow.value = VpnStatus.ON
        every { vpnController.stopVpn() } returns VpnToggleResult.STOPPED

        val result = useCase()

        assertEquals(VpnToggleResult.STOPPED, result)
        verify(exactly = 1) { vpnController.stopVpn() }
    }
}
