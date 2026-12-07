package com.aayush.tracevoid

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.aayush.tracevoid.feature.navigation.TraceVoidNavHost
import com.aayush.tracevoid.feature.splash.VoidConvergenceSplash
import com.aayush.tracevoid.ui.theme.TraceVoidTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableSharedFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val vpnPermissionGrantedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            vpnPermissionGrantedEvents.tryEmit(Unit)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Foreground VPN inspection proceeds even if the optional notification prompt is declined.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val isColdStart = savedInstanceState == null

        setContent {
            TraceVoidTheme {
                var showSplash by rememberSaveable { mutableStateOf(isColdStart) }

                Box(modifier = Modifier.fillMaxSize()) {
                    TraceVoidNavHost(
                        vpnPermissionGrantedEvents = vpnPermissionGrantedEvents,
                        onRequestVpnPermission = ::launchVpnAndNotificationPrompts,
                    )

                    if (showSplash) {
                        VoidConvergenceSplash(
                            onSplashFinished = { showSplash = false },
                        )
                    }
                }
            }
        }
    }

    private fun launchVpnAndNotificationPrompts() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            vpnPermissionGrantedEvents.tryEmit(Unit)
        }
    }
}
