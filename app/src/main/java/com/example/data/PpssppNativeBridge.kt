package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.PpssppVariant
import java.io.File

/**
 * Probes the runtime environment for an embedded native PPSSPP core (`libppsspp_jni.so`)
 * as well as device graphics/CPU capabilities required by PSP emulation (ABI, CPU MHz, Vulkan, RAM).
 */
data class NativeCoreStatus(
  val isEmbeddedCoreLoaded: Boolean,
  val primaryAbi: String,
  val supportedAbis: List<String>,
  val hasVulkanSupport: Boolean,
  val vulkanVersionLabel: String,
  val cpuMaxMhz: Int?,
  val totalRamMb: Long,
  val statusTitle: String,
  val statusDetail: String,
)

object PpssppNativeBridge {

  private const val NATIVE_LIB_NAME = "ppsspp_jni"

  @Volatile
  private var cachedLoaded: Boolean? = null

  /**
   * Attempts to detect whether `libppsspp_jni.so` is packaged inside the APK native libs.
   * Returns false cleanly when the native C++ PPSSPP library is not bundled.
   */
  fun isEmbeddedCoreAvailable(): Boolean {
    cachedLoaded?.let { return it }
    val loaded =
      try {
        System.loadLibrary(NATIVE_LIB_NAME)
        true
      } catch (_: UnsatisfiedLinkError) {
        false
      } catch (_: SecurityException) {
        false
      }
    cachedLoaded = loaded
    return loaded
  }

  fun probeDevice(context: Context): NativeCoreStatus {
    val embedded = isEmbeddedCoreAvailable()
    val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
    val primaryAbi = abis.firstOrNull() ?: "desconocido"

    val pm = context.packageManager
    val hasVulkan =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL) ||
          pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
      } else {
        false
      }

    val vulkanLabel =
      when {
        !hasVulkan -> "OpenGL ES"
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
          pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x00403000) -> "Vulkan 1.3"
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
          pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x00401000) -> "Vulkan 1.1"
        else -> "Vulkan 1.0"
      }

    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    val ramMb = memInfo.totalMem / (1024L * 1024L)

    val title =
      if (embedded) {
        "Núcleo nativo integrado activo"
      } else {
        "Complemento externo PPSSPP"
      }

    val detail =
      if (embedded) {
        "Librería lib${NATIVE_LIB_NAME}.so cargada en $primaryAbi."
      } else {
        "El binario nativo C++ (lib${NATIVE_LIB_NAME}.so) no está compilado dentro del APK. Usa PPSSPP o PPSSPP Gold vinculado para emular la ISO."
      }

    val cpuMaxMhz = readMaxCpuFrequencyMhz()

    return NativeCoreStatus(
      isEmbeddedCoreLoaded = embedded,
      primaryAbi = primaryAbi,
      supportedAbis = abis,
      hasVulkanSupport = hasVulkan,
      vulkanVersionLabel = vulkanLabel,
      cpuMaxMhz = cpuMaxMhz,
      totalRamMb = ramMb,
      statusTitle = title,
      statusDetail = detail,
    )
  }

  /**
   * Reads the device's static maximum CPU clock speed across all cores and cpufreq policies
   * from Linux cpufreq sysfs (kHz converted to MHz). Never uses real-time scaling_cur_freq.
   */
  private fun readMaxCpuFrequencyMhz(): Int? {
    var maxKhz = 0L

    fun recordKhz(value: Long?) {
      if (value != null && value > maxKhz) {
        maxKhz = value
      }
    }

    fun readSingleLong(path: String): Long? =
      try {
        val file = File(path)
        if (file.canRead()) file.readText().trim().toLongOrNull() else null
      } catch (_: Exception) {
        null
      }

    fun readMaxFromAvailableFreqs(path: String): Long? =
      try {
        val file = File(path)
        if (!file.canRead()) null
        else {
          file.readText()
            .trim()
            .split(Regex("\\s+"))
            .mapNotNull { it.toLongOrNull() }
            .maxOrNull()
        }
      } catch (_: Exception) {
        null
      }

    fun readMaxFromTimeInState(path: String): Long? =
      try {
        val file = File(path)
        if (!file.canRead()) null
        else {
          file.readLines()
            .mapNotNull { line -> line.trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull() }
            .maxOrNull()
        }
      } catch (_: Exception) {
        null
      }

    fun inspectCpufreqDir(dirPath: String) {
      recordKhz(readSingleLong("$dirPath/cpuinfo_max_freq"))
      recordKhz(readSingleLong("$dirPath/scaling_max_freq"))
      recordKhz(readMaxFromAvailableFreqs("$dirPath/scaling_available_frequencies"))
      recordKhz(readMaxFromTimeInState("$dirPath/stats/time_in_state"))
    }

    // 1. Check all cpufreq policy directories (common on modern big.LITTLE Android devices)
    val policyParent = File("/sys/devices/system/cpu/cpufreq")
    val policyDirs =
      try {
        policyParent.listFiles { f -> f.isDirectory && f.name.startsWith("policy") }.orEmpty()
      } catch (_: Exception) {
        emptyArray()
      }
    for (dir in policyDirs) {
      inspectCpufreqDir(dir.absolutePath)
    }

    // 2. Check every individual CPU core directory
    val cpuParent = File("/sys/devices/system/cpu")
    val coreRegex = Regex("^cpu\\d+$")
    val coreDirs =
      try {
        cpuParent.listFiles { f -> f.isDirectory && coreRegex.matches(f.name) }.orEmpty()
      } catch (_: Exception) {
        emptyArray()
      }
    if (coreDirs.isNotEmpty()) {
      for (dir in coreDirs) {
        inspectCpufreqDir("${dir.absolutePath}/cpufreq")
      }
    } else {
      val coreCount = Runtime.getRuntime().availableProcessors().coerceIn(1, 16)
      for (core in 0 until coreCount) {
        inspectCpufreqDir("/sys/devices/system/cpu/cpu$core/cpufreq")
      }
    }

    return if (maxKhz > 0L) (maxKhz / 1000L).toInt() else null
  }

  /**
   * Generates a real, ready-to-import PPSSPP configuration profile (`ppsspp.ini` fragment)
   * tuned for Monster Hunter Portable 3rd based on the detected device hardware.
   */
  fun generateOptimizedMhp3rdConfig(
    discId: String,
    deviceStatus: NativeCoreStatus,
    preferredVariant: PpssppVariant,
  ): String {
    val backendCode = if (deviceStatus.hasVulkanSupport) 3 else 0 // 3 = Vulkan, 0 = OpenGL
    val resolutionScale =
      when {
        deviceStatus.totalRamMb >= 6000L && deviceStatus.hasVulkanSupport -> 3
        deviceStatus.totalRamMb >= 3500L -> 2
        else -> 1
      }
    val safeDiscId = discId.replace("-", "").ifBlank { "ULJM05800" }
    return buildString {
      appendLine("; Perfil PPSSPP optimizado para $safeDiscId (MHP3rd)")
      appendLine("; Generado para ${preferredVariant.displayName} | ABI: ${deviceStatus.primaryAbi} | GPU: ${deviceStatus.vulkanVersionLabel}")
      appendLine()
      appendLine("[Graphics]")
      appendLine("GraphicsBackend = $backendCode")
      appendLine("InternalResolution = $resolutionScale")
      appendLine("FrameSkip = 0")
      appendLine("FrameSkipType = 0")
      appendLine("AutoFrameSkip = False")
      appendLine("RenderingMode = 1")
      appendLine("HardwareTransform = True")
      appendLine("SoftwareSkinning = True")
      appendLine("VertexCache = True")
      appendLine("TexScalingLevel = 1")
      appendLine("AnisotropyLevel = 2")
      appendLine()
      appendLine("[CPU]")
      appendLine("CPUCore = 1")
      appendLine("SeparateSASThread = True")
      appendLine("IOTimingMethod = 0")
      appendLine("FastMemoryAccess = True")
      appendLine()
      appendLine("[Sound]")
      appendLine("Enable = True")
      appendLine("AudioBackend = 0")
      appendLine()
      appendLine("[SystemParam]")
      appendLine("PSPModel = 1")
      appendLine("FastForwardSpeed = 0")
    }
  }
}
