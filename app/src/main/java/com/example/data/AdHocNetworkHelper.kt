package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.random.Random

data class LocalLanInfo(
  val isConnected: Boolean,
  val transportLabel: String,
  val localIpv4: String?,
)

data class AdHocSettings(
  val enabled: Boolean = true,
  val serverHost: String = "myneighborsushicat.com",
  val portOffset: Int = 0,
  val virtualMac: String = "02:50:53:50:33:01",
  val fastServerMode: Boolean = false,
)

object AdHocNetworkHelper {

  fun inspectLocalLan(context: Context): LocalLanInfo {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val active = cm?.activeNetwork
    val caps = cm?.getNetworkCapabilities(active)

    val transportLabel =
      when {
        caps == null -> "Sin conexión"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi LAN"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet LAN"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Datos móviles"
        else -> "Red activa"
      }

    val ipv4 = findLocalIpv4()
    val connected = caps != null && ipv4 != null

    return LocalLanInfo(
      isConnected = connected,
      transportLabel = transportLabel,
      localIpv4 = ipv4,
    )
  }

  private fun findLocalIpv4(): String? {
    return try {
      val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
      val candidates = mutableListOf<Pair<String, String>>()
      while (interfaces.hasMoreElements()) {
        val ni = interfaces.nextElement()
        if (!ni.isUp || ni.isLoopback) continue
        val addrs = ni.inetAddresses
        while (addrs.hasMoreElements()) {
          val addr = addrs.nextElement()
          if (addr is Inet4Address && !addr.isLoopbackAddress) {
            val host = addr.hostAddress ?: continue
            if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) {
              candidates.add(ni.name.lowercase() to host)
            }
          }
        }
      }
      // Prefer wlan/ap/eth interfaces first for accurate local LAN IP
      candidates.firstOrNull { (name, _) ->
        name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("eth")
      }?.second ?: candidates.firstOrNull()?.second
    } catch (_: Exception) {
      null
    }
  }

  fun generateRandomPspMac(): String {
    // Locally-administered unicast address prefix 02:xx:xx:xx:xx:xx
    val bytes = ByteArray(5) { Random.nextInt(0, 256).toByte() }
    return buildString {
      append("02")
      bytes.forEach { b ->
        append(':')
        append(String.format("%02X", b.toInt() and 0xFF))
      }
    }
  }

  fun buildNetworkIniConfig(settings: AdHocSettings, localIp: String?): String {
    val cleanHost = settings.serverHost.trim().ifBlank { localIp ?: "127.0.0.1" }
    val cleanPortOffset = settings.portOffset.coerceIn(0, 60000)
    val cleanMac = settings.virtualMac.trim().ifBlank { "02:50:53:50:33:01" }
    return buildString {
      appendLine("; Bloque de red Ad-Hoc / LAN para Monster Hunter Portable 3rd (PPSSPP)")
      appendLine("; Copia esta sección dentro de tu archivo ppsspp.ini")
      appendLine()
      appendLine("[Network]")
      appendLine("EnableWlan = ${if (settings.enabled) "True" else "False"}")
      appendLine("EnableAdhocServer = ${if (settings.fastServerMode) "True" else "False"}")
      appendLine("proAdhocServer = $cleanHost")
      appendLine("PortOffset = $cleanPortOffset")
      appendLine("EnableUPnP = True")
      appendLine("UPnPUseOriginalPort = False")
      appendLine("ForcedFirstConnect = False")
      appendLine("EnableNetworkChat = True")
      appendLine()
      appendLine("[SystemParam]")
      appendLine("MacAddress = $cleanMac")
    }
  }
}
