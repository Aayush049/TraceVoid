package com.aayush.tracevoid.core.network.vpn

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Represents the active runtime status of TraceVoid's local VPN tunnel.
 */
enum class VpnState {
    OFF,
    ON,
}

/**
 * Thread-safe singleton holding the reactive [VpnState] observed across the VPN service,
 * domain use cases, and Compose UI layers.
 */
@Singleton
class VpnStateHolder @Inject constructor() {

    private val _vpnState = MutableStateFlow(VpnState.OFF)

    /** Hot stream emitting the current [VpnState] (`ON` or `OFF`). */
    val vpnState: StateFlow<VpnState> = _vpnState.asStateFlow()

    /** Convenience snapshot check indicating whether the VPN tunnel is currently active. */
    val isRunning: Boolean
        get() = _vpnState.value == VpnState.ON

    /** Updates the current VPN tunnel [state]. */
    fun setState(state: VpnState) {
        _vpnState.value = state
    }

    /** Convenience helper mapping a boolean [active] flag to [VpnState.ON] or [VpnState.OFF]. */
    fun setActive(active: Boolean) {
        _vpnState.value = if (active) VpnState.ON else VpnState.OFF
    }
}
