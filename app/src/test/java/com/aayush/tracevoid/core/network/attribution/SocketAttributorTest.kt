package com.aayush.tracevoid.core.network.attribution

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Process
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SocketAttributorTest {

    private fun createAttributor(
        connectivityManager: ConnectivityManager?,
        packageManager: PackageManager,
    ): SocketAttributor {
        val context = mockk<Context>()
        every { context.getSystemService(Context.CONNECTIVITY_SERVICE) } returns connectivityManager
        every { context.packageManager } returns packageManager
        return SocketAttributor(context)
    }

    @Test
    fun `SocketAttributor - valid UID - resolves package and label and caches subsequent lookups`() {
        val cm = mockk<ConnectivityManager>()
        val pm = mockk<PackageManager>()
        val appInfo = mockk<ApplicationInfo>()

        every { cm.getConnectionOwnerUid(17, any(), any()) } returns 10123
        every { pm.getPackagesForUid(10123) } returns arrayOf("com.example.social")
        every { pm.getApplicationInfo("com.example.social", 0) } returns appInfo
        every { pm.getApplicationLabel(appInfo) } returns "Example Social"

        val attributor = createAttributor(cm, pm)

        val first = attributor.resolveApp(17, "10.0.0.2", 51000, "8.8.8.8", 53)
        val second = attributor.resolveApp(17, "10.0.0.2", 51001, "8.8.8.8", 53)

        assertEquals(AppIdentity(10123, "com.example.social", "Example Social"), first)
        assertEquals(first, second)
        verify(exactly = 1) { pm.getPackagesForUid(10123) }
        verify(exactly = 1) { pm.getApplicationInfo("com.example.social", 0) }
    }

    @Test
    fun `SocketAttributor - invalid UID - returns system identity without touching PackageManager`() {
        val cm = mockk<ConnectivityManager>()
        val pm = mockk<PackageManager>(relaxed = true)
        every { cm.getConnectionOwnerUid(6, any(), any()) } returns Process.INVALID_UID

        val attributor = createAttributor(cm, pm)

        val identity = attributor.resolveApp(6, "10.0.0.2", 44000, "1.1.1.1", 443)

        assertEquals(SocketAttributor.SYSTEM_IDENTITY, identity)
        verify(exactly = 0) { pm.getPackagesForUid(any()) }
    }

    @Test
    fun `SocketAttributor - shared UID with multiple packages - resolves primary package cleanly`() {
        val cm = mockk<ConnectivityManager>()
        val pm = mockk<PackageManager>()
        val appInfo = mockk<ApplicationInfo>()

        every { cm.getConnectionOwnerUid(6, any(), any()) } returns 10200
        every { pm.getPackagesForUid(10200) } returns arrayOf("com.vendor.suite", "com.vendor.helper")
        every { pm.getApplicationInfo("com.vendor.suite", 0) } returns appInfo
        every { pm.getApplicationLabel(appInfo) } returns "Vendor Suite"

        val attributor = createAttributor(cm, pm)

        val identity = attributor.resolveApp(6, "10.0.0.2", 45000, "93.184.216.34", 443)

        assertEquals("com.vendor.suite", identity.packageName)
        assertEquals("Vendor Suite", identity.appName)
    }

    @Test
    fun `SocketAttributor - uninstalled app or NameNotFoundException - degrades safely`() {
        val cm = mockk<ConnectivityManager>()
        val pm = mockk<PackageManager>()

        every { cm.getConnectionOwnerUid(17, any(), any()) } returns 10300
        every { pm.getPackagesForUid(10300) } returns emptyArray()

        val attributor = createAttributor(cm, pm)
        val missingPkgResult = attributor.resolveApp(17, "10.0.0.2", 52000, "8.8.8.8", 53)
        assertEquals("uninstalled.uid.10300", missingPkgResult.packageName)

        every { cm.getConnectionOwnerUid(17, any(), any()) } returns 10301
        every { pm.getPackagesForUid(10301) } returns arrayOf("com.removed.app")
        every { pm.getApplicationInfo("com.removed.app", 0) } throws PackageManager.NameNotFoundException()

        val nameNotFoundResult = attributor.resolveApp(17, "10.0.0.2", 52001, "8.8.8.8", 53)
        assertEquals(AppIdentity(10301, "com.removed.app", "com.removed.app"), nameNotFoundResult)
    }

    @Test
    fun `SocketAttributor - SecurityException or invalid port - returns system identity safely`() {
        val cm = mockk<ConnectivityManager>()
        val pm = mockk<PackageManager>(relaxed = true)
        every { cm.getConnectionOwnerUid(any(), any(), any()) } throws SecurityException("denied")

        val attributor = createAttributor(cm, pm)

        assertEquals(
            SocketAttributor.SYSTEM_IDENTITY,
            attributor.resolveApp(17, "10.0.0.2", 1234, "8.8.8.8", 53),
        )
        assertEquals(
            SocketAttributor.SYSTEM_IDENTITY,
            attributor.resolveApp(17, "10.0.0.2", -1, "8.8.8.8", 53),
        )
    }
}
