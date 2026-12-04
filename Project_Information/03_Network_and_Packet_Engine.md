# Core Network & Packet Processing Engine

> **Module Responsibility:** Specification and foundational blueprints for `core/network/` — VPN TUN capture, zero-allocation packet & DNS decoding, rootless socket attribution, and $O(k)$ reverse-Trie domain matching.

---

## 1. System Packet Flow

```mermaid
flowchart TD
    App[Target App e.g., Social Media] -->|Outbound Socket| Kernel[Android OS Kernel]
    Kernel -->|Routes IP Packets| TUN[Virtual TUN Interface tun0]
    TUN -->|FileInputStream| VPN[TraceVoidVpnService]
    
    subgraph CoreEngine [Core Packet Processing Engine]
        VPN --> Parser[Zero-Allocation PacketParser]
        Parser -->|Extract Protocol| ProtCheck{Is Port 53 / UDP?}
        
        ProtCheck -->|Yes: DNS Query| DNS[DnsDecoder: Extract QNAME]
        ProtCheck -->|No: TCP/Other| IPCheck[Extract Dest IP & Port]
        
        DNS --> Trie[DomainTrie: In-Memory Prefix Matcher]
        IPCheck --> Attributor[SocketAttributor: getConnectionOwnerUid]
        DNS --> Attributor
    end
    
    Trie -->|Check against 50k Rules| Decision{Tracker or Safe?}
    Decision -->|Blocked| Sinkhole[Drop Packet / Synthesize NXDOMAIN]
    Decision -->|Safe| Forward[Forward to Physical Wi-Fi/Cellular NIC]
    
    Attributor --> LogRecord[Create ConnectionLogEntity]
    Sinkhole --> LogRecord
    Forward --> LogRecord
    
    LogRecord --> RoomDB[(Room Database)]
    RoomDB -->|Reactive Flow| UI[Jetpack Compose Dashboard]
```

---

## 2. Subcomponent Responsibilities

| Component | Package | Responsibility |
| :--- | :--- | :--- |
| **`TraceVoidVpnService`** | `core/network/vpn/` | Subclasses `android.net.VpnService`; configures `Builder.setSession()`, `addAddress("10.0.0.2", 32)`, `addDnsServer("8.8.8.8")`; reads raw bytes from `FileInputStream(fileDescriptor)` using direct `ByteBuffer` pooling. |
| **`VpnStateHolder`** | `core/network/vpn/` | Singleton exposing VPN `ON`/`OFF` `StateFlow` across the service and domain layer. |
| **`PacketParser` & Models** | `core/network/parser/` | Decodes IPv4/IPv6 headers (`IpPacket`), UDP ports/lengths (`UdpPacket`), and Port 53 DNS query hostnames (`DnsPacket` `QNAME`/`QTYPE`) without heap allocation churn. |
| **`SocketAttributor`** | `core/network/attribution/` | Resolves `(protocol, srcIp, srcPort, destIp, destPort)` to an app UID, package name, and display label via `ConnectivityManager.getConnectionOwnerUid()` (`API 29+`). |
| **`DomainTrie` & `TrackerMatcher`** | `core/network/rules/` | Reverse Prefix Tree loaded in memory at startup for $O(k)$ subdomain matching and category classification. |

---

## 3. Foundational Code Blueprints

### A. Socket Attribution Engine (`API 29+`)

```kotlin
package com.aayush.tracevoid.core.network.attribution

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.InetSocketAddress
import javax.inject.Inject
import javax.inject.Singleton

data class AppIdentity(
    val uid: Int,
    val packageName: String,
    val appName: String
)

@Singleton
class SocketAttributor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val packageManager = context.packageManager
    private val uidCache = mutableMapOf<Int, AppIdentity>()

    fun resolveApp(
        protocol: Int,
        srcIp: String,
        srcPort: Int,
        destIp: String,
        destPort: Int
    ): AppIdentity {
        val srcAddress = InetSocketAddress(srcIp, srcPort)
        val destAddress = InetSocketAddress(destIp, destPort)

        // Android 10+ (API 29) rootless attribution
        val uid = connectivityManager.getConnectionOwnerUid(protocol, srcAddress, destAddress)

        if (uid == Process.INVALID_UID || uid == -1) {
            return AppIdentity(-1, "android.system", "System / OS")
        }

        return uidCache.getOrPut(uid) {
            val packages = packageManager.getPackagesForUid(uid)
            val pkgName = packages?.firstOrNull() ?: "android.system"
            val appName = try {
                val appInfo = packageManager.getApplicationInfo(pkgName, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                pkgName
            }
            AppIdentity(uid, pkgName, appName)
        }
    }
}
```

### B. In-Memory Reverse Trie Matcher ($O(k)$ Lookup)

```kotlin
package com.aayush.tracevoid.core.network.rules

class TrieNode {
    val children = mutableMapOf<String, TrieNode>()
    var isTerminal: Boolean = false
    var category: String? = null
}

class DomainTrie {
    private val root = TrieNode()

    // Inserts domain reversed: "graph.facebook.com" -> ["com", "facebook", "graph"]
    fun insert(domain: String, category: String) {
        val parts = domain.lowercase().split('.').reversed()
        var current = root
        for (part in parts) {
            current = current.children.getOrPut(part) { TrieNode() }
        }
        current.isTerminal = true
        current.category = category
    }

    // Matches subdomains: "analytics.tracker.com" matches if "tracker.com" is blocked
    fun match(domain: String): String? {
        val parts = domain.lowercase().split('.').reversed()
        var current = root
        for (part in parts) {
            val next = current.children[part] ?: return null
            if (next.isTerminal) {
                return next.category
            }
            current = next
        }
        return if (current.isTerminal) current.category else null
    }
}
```
