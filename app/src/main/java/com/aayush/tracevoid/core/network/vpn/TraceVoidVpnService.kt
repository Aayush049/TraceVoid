package com.aayush.tracevoid.core.network.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.aayush.tracevoid.MainActivity
import com.aayush.tracevoid.R
import com.aayush.tracevoid.core.common.Dispatcher
import com.aayush.tracevoid.core.common.TraceVoidDispatchers
import com.aayush.tracevoid.core.database.ConnectionLogBatcher
import com.aayush.tracevoid.core.database.preferences.UserPreferencesRepository
import com.aayush.tracevoid.core.network.rules.TrackerRuleRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

/**
 * Local loopback [VpnService] that establishes a virtual TUN interface (`tun0`)
 * and continuously reads raw outbound IP packets into pooled direct [ByteBuffer]s.
 */
@AndroidEntryPoint
class TraceVoidVpnService : VpnService() {

    @Inject
    lateinit var vpnStateHolder: VpnStateHolder

    @Inject
    lateinit var tunPacketReader: TunPacketReader

    @Inject
    lateinit var bufferPool: DirectByteBufferPool

    @Inject
    @Dispatcher(TraceVoidDispatchers.PacketLoop)
    lateinit var packetLoopDispatcher: CoroutineDispatcher

    @Inject
    @Dispatcher(TraceVoidDispatchers.IO)
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    lateinit var packetPipeline: PacketPipeline

    @Inject
    lateinit var trackerRuleRepository: TrackerRuleRepository

    @Inject
    lateinit var connectionLogBatcher: ConnectionLogBatcher

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    private val serviceJob = SupervisorJob()
    private val serviceScope by lazy { CoroutineScope(serviceJob + packetLoopDispatcher) }
    private val tunnelLock = Any()
    private val isStopping = AtomicBoolean(false)

    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelJob: Job? = null
    private var preferencesJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }
        startVpn()
        return START_STICKY
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn(stopService = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startVpn() {
        if (prepare(this) != null) {
            Log.w(TAG, "VPN permission not granted; stopping TraceVoidVpnService.")
            stopVpn()
            return
        }

        synchronized(tunnelLock) {
            if (tunnelJob?.isActive == true && vpnInterface != null) {
                return
            }
            isStopping.set(false)
            startForegroundCompat()

            val establishedInterface = buildVpnInterface()
            if (establishedInterface == null) {
                Log.e(TAG, "VpnService.Builder.establish() returned null.")
                stopVpn()
                return
            }

            vpnInterface = establishedInterface
            vpnStateHolder.setState(VpnState.ON)
            connectionLogBatcher.start()
            preferencesJob?.cancel()
            preferencesJob = serviceScope.launch(ioDispatcher) {
                userPreferencesRepository.preferences.collectLatest { prefs ->
                    packetPipeline.updateBlockedWarnCategories(prefs.blockedWarnCategories)
                }
            }
            tunnelJob = serviceScope.launch {
                trackerRuleRepository.ensureRulesLoaded()
                runTunnelLoop(establishedInterface)
            }
        }
    }

    private fun buildVpnInterface(): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .addAddress(VPN_ADDRESS, VPN_PREFIX_LENGTH)
            .addDnsServer(DNS_SERVER)
            .addRoute(DEFAULT_ROUTE_ADDRESS, DEFAULT_ROUTE_PREFIX_LENGTH)
            .setMtu(MTU)

        runCatching { builder.addDisallowedApplication(packageName) }
            .onFailure { Log.w(TAG, "Unable to exclude self package from VPN routing.", it) }

        return builder.establish()
    }

    private suspend fun runTunnelLoop(pfd: ParcelFileDescriptor) {
        try {
            FileInputStream(pfd.fileDescriptor).use { inputStream ->
                tunPacketReader.readLoop(inputStream.channel) { packetBuffer ->
                    onPacketCaptured(packetBuffer)
                }
            }
        } catch (_: CancellationException) {
            // Expected when the VPN service is stopped or destroyed.
        } catch (e: IOException) {
            if (!isStopping.get()) {
                Log.e(TAG, "TUN read loop terminated due to I/O error.", e)
            }
        } finally {
            var exitedUnexpectedly = false
            synchronized(tunnelLock) {
                if (vpnInterface === pfd) {
                    vpnInterface = null
                    tunnelJob = null
                    exitedUnexpectedly = !isStopping.get()
                }
            }
            runCatching { pfd.close() }
            bufferPool.clear()
            vpnStateHolder.setState(VpnState.OFF)
            if (exitedUnexpectedly) {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    /**
     * Packet sink hook receiving each flipped direct [ByteBuffer] read from `tun0`.
     * Delegates IPv4/UDP/TCP/DNS decoding, rootless UID attribution, `DomainTrie` classification,
     * and non-blocking batched Room logging to [packetPipeline].
     */
    private fun onPacketCaptured(packetBuffer: ByteBuffer) {
        packetPipeline.process(packetBuffer)
    }

    private fun stopVpn(stopService: Boolean = true) {
        val jobToCancel: Job?
        val prefsJobToCancel: Job?
        val interfaceToClose: ParcelFileDescriptor?
        synchronized(tunnelLock) {
            isStopping.set(true)
            jobToCancel = tunnelJob
            prefsJobToCancel = preferencesJob
            interfaceToClose = vpnInterface
            tunnelJob = null
            preferencesJob = null
            vpnInterface = null
        }

        jobToCancel?.cancel()
        prefsJobToCancel?.cancel()
        runCatching { interfaceToClose?.close() }
        // Flush on a detached IO scope so Service.onDestroy() cancelling serviceScope cannot abort the final batch write.
        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            connectionLogBatcher.stopAndFlush()
        }
        vpnStateHolder.setState(VpnState.OFF)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        if (stopService) {
            stopSelf()
        }
    }

    private fun startForegroundCompat() {
        ensureNotificationChannel()
        val notification = buildForegroundNotification()
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)
    }

    private fun ensureNotificationChannel() {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.vpn_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.vpn_notification_channel_description)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildForegroundNotification(): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TraceVoidVpnService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText(getString(R.string.vpn_notification_text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentIntent)
            .addAction(0, getString(R.string.vpn_notification_action_stop), stopIntent)
            .build()
    }

    companion object {
        const val ACTION_START = "com.aayush.tracevoid.action.START_VPN"
        const val ACTION_STOP = "com.aayush.tracevoid.action.STOP_VPN"

        private const val TAG = "TraceVoidVpnService"
        private const val NOTIFICATION_CHANNEL_ID = "tracevoid_vpn_status"
        private const val NOTIFICATION_ID = 1001

        private const val VPN_ADDRESS = "10.0.0.2"
        private const val VPN_PREFIX_LENGTH = 32
        private const val DNS_SERVER = "8.8.8.8"
        private const val DEFAULT_ROUTE_ADDRESS = "0.0.0.0"
        private const val DEFAULT_ROUTE_PREFIX_LENGTH = 0
        private const val MTU = 1500
    }
}
