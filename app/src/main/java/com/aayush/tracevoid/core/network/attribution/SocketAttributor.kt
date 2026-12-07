package com.aayush.tracevoid.core.network.attribution

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolved Android application identity owning an outbound socket tuple.
 */
data class AppIdentity(
    val uid: Int,
    val packageName: String,
    val appName: String,
)

/**
 * Rootless Android 10+ (API 29+) socket-to-application attributor backed by
 * [ConnectivityManager.getConnectionOwnerUid] and an in-memory UID cache.
 */
@Singleton
class SocketAttributor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val connectivityManager: ConnectivityManager? by lazy {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    private val packageManager: PackageManager by lazy { context.packageManager }
    private val uidCache = ConcurrentHashMap<Int, AppIdentity>()

    /**
     * Resolves the application owning the socket tuple `(protocol, srcIp:srcPort -> destIp:destPort)`.
     * Never throws; returns [SYSTEM_IDENTITY] or an unknown-UID identity on invalid/uninstalled UIDs.
     */
    fun resolveApp(
        protocol: Int,
        srcIp: String,
        srcPort: Int,
        destIp: String,
        destPort: Int,
    ): AppIdentity {
        val cm = connectivityManager ?: return SYSTEM_IDENTITY
        if (srcPort !in 0..65535 || destPort !in 0..65535) {
            return SYSTEM_IDENTITY
        }

        val uid = runCatching {
            val srcAddress = InetSocketAddress(InetAddress.getByName(srcIp), srcPort)
            val destAddress = InetSocketAddress(InetAddress.getByName(destIp), destPort)
            cm.getConnectionOwnerUid(protocol, srcAddress, destAddress)
        }.getOrElse {
            return SYSTEM_IDENTITY
        }

        if (uid == Process.INVALID_UID || uid < 0) {
            return SYSTEM_IDENTITY
        }

        uidCache[uid]?.let { return it }

        val packages = runCatching { packageManager.getPackagesForUid(uid) }.getOrNull()
        val pkgName = packages?.firstOrNull()
        if (pkgName.isNullOrBlank()) {
            return if (uid < Process.FIRST_APPLICATION_UID) {
                SYSTEM_IDENTITY
            } else {
                AppIdentity(uid, "uninstalled.uid.$uid", "Unknown App ($uid)")
            }
        }

        val resolved = try {
            val appInfo = packageManager.getApplicationInfo(pkgName, 0)
            val label = packageManager.getApplicationLabel(appInfo).toString().ifBlank { pkgName }
            AppIdentity(uid, pkgName, label)
        } catch (_: PackageManager.NameNotFoundException) {
            return AppIdentity(uid, pkgName, pkgName)
        } catch (_: Exception) {
            return AppIdentity(uid, pkgName, pkgName)
        }

        uidCache.putIfAbsent(uid, resolved)
        return resolved
    }

    /** Clears the in-memory UID-to-app identity cache (e.g., after package changes). */
    fun clearCache() {
        uidCache.clear()
    }

    companion object {
        val SYSTEM_IDENTITY = AppIdentity(
            uid = Process.INVALID_UID,
            packageName = "android.system",
            appName = "System / OS",
        )
    }
}
