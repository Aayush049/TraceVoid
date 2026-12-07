package com.aayush.tracevoid.domain.usecase

import com.aayush.tracevoid.domain.model.VpnStatus
import com.aayush.tracevoid.domain.model.VpnToggleResult
import com.aayush.tracevoid.domain.repository.VpnController
import javax.inject.Inject

/**
 * Coordinates toggling the local VPN tunnel between `ON` and `OFF`.
 */
class ToggleVpnStateUseCase @Inject constructor(
    private val vpnController: VpnController,
) {
    operator fun invoke(): VpnToggleResult {
        return when (vpnController.vpnStatus.value) {
            VpnStatus.ON -> vpnController.stopVpn()
            VpnStatus.OFF -> vpnController.startVpn()
        }
    }

    fun startIfPermitted(): VpnToggleResult = vpnController.startVpn()

    fun stop(): VpnToggleResult = vpnController.stopVpn()
}
