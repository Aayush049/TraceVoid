package com.aayush.tracevoid.domain.repository

import com.aayush.tracevoid.domain.model.VpnStatus
import com.aayush.tracevoid.domain.model.VpnToggleResult
import kotlinx.coroutines.flow.StateFlow

/**
 * Pure domain abstraction for observing and controlling the local VPN tunnel lifecycle.
 */
interface VpnController {

    val vpnStatus: StateFlow<VpnStatus>

    fun startVpn(): VpnToggleResult

    fun stopVpn(): VpnToggleResult
}
