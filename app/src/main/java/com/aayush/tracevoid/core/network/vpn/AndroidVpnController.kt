package com.aayush.tracevoid.core.network.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.core.content.ContextCompat
import com.aayush.tracevoid.domain.model.VpnStatus
import com.aayush.tracevoid.domain.model.VpnToggleResult
import com.aayush.tracevoid.domain.repository.VpnController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android [VpnService]-backed implementation of [VpnController].
 */
@Singleton
class AndroidVpnController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    vpnStateHolder: VpnStateHolder,
) : VpnController {

    private val stateScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    override val vpnStatus: StateFlow<VpnStatus> = vpnStateHolder.vpnState
        .map { it.toDomain() }
        .stateIn(
            scope = stateScope,
            started = SharingStarted.Eagerly,
            initialValue = vpnStateHolder.vpnState.value.toDomain(),
        )

    override fun startVpn(): VpnToggleResult {
        if (VpnService.prepare(context) != null) {
            return VpnToggleResult.PERMISSION_REQUIRED
        }
        val intent = Intent(context, TraceVoidVpnService::class.java).apply {
            action = TraceVoidVpnService.ACTION_START
        }
        ContextCompat.startForegroundService(context, intent)
        return VpnToggleResult.STARTED
    }

    override fun stopVpn(): VpnToggleResult {
        val intent = Intent(context, TraceVoidVpnService::class.java).apply {
            action = TraceVoidVpnService.ACTION_STOP
        }
        context.startService(intent)
        return VpnToggleResult.STOPPED
    }

    private fun VpnState.toDomain(): VpnStatus {
        return when (this) {
            VpnState.ON -> VpnStatus.ON
            VpnState.OFF -> VpnStatus.OFF
        }
    }
}
