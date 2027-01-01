package com.example.data

import java.util.Locale

enum class IniTarget(val labelKey: String) {
  GLOBAL("ppsspp.ini"),
  GAME("MHP3rd"),
}

data class PpssppIniSettings(
  val graphicsBackend: Int = 3, // 3 = Vulkan, 0 = OpenGL
  val internalResolution: Int = 2, // 1..4x
  val frameSkip: Int = 0, // 0..2
  val autoFrameSkip: Boolean = false,
  val lockedCpuSpeed: Int = 0, // 0 = Auto, 222, 333
  val soundEnabled: Boolean = true,
  val enableWlan: Boolean = true,
  val showFpsCounter: Int = 0, // 0 = Off, 1 = FPS, 3 = FPS + Speed
)

object PpssppIniEditor {

  fun parse(content: String): PpssppIniSettings {
    var section = ""
    var graphicsBackend = 3
    var internalResolution = 2
    var frameSkip = 0
    var autoFrameSkip = false
    var lockedCpuSpeed = 0
    var soundEnabled = true
    var enableWlan = true
    var showFpsCounter = 0

    for (rawLine in content.lineSequence()) {
      val line = rawLine.trim()
      if (line.isEmpty() || line.startsWith(";") || line.startsWith("#")) continue
      if (line.startsWith("[") && line.endsWith("]")) {
        section = line.substring(1, line.length - 1).trim().lowercase(Locale.ROOT)
        continue
      }
      val eq = line.indexOf('=')
      if (eq <= 0) continue
      val key = line.substring(0, eq).trim().lowercase(Locale.ROOT)
      val value = line.substring(eq + 1).trim()

      when (section) {
        "graphics" -> when (key) {
          "graphicsbackend" -> value.toIntOrNull()?.let { graphicsBackend = it }
          "internalresolution" -> value.toIntOrNull()?.let { internalResolution = it.coerceIn(1, 5) }
          "frameskip" -> value.toIntOrNull()?.let { frameSkip = it.coerceIn(0, 8) }
          "autoframeskip" -> autoFrameSkip = parseBool(value)
          "showfpscounter" -> value.toIntOrNull()?.let { showFpsCounter = it }
        }
        "cpu" -> when (key) {
          "lockedcpuspeed" -> value.toIntOrNull()?.let { lockedCpuSpeed = it }
        }
        "sound" -> when (key) {
          "enable" -> soundEnabled = parseBool(value)
        }
        "network" -> when (key) {
          "enablewlan" -> enableWlan = parseBool(value)
        }
      }
    }

    return PpssppIniSettings(
      graphicsBackend = if (graphicsBackend == 0) 0 else 3,
      internalResolution = internalResolution.coerceIn(1, 4),
      frameSkip = frameSkip.coerceIn(0, 2),
      autoFrameSkip = autoFrameSkip,
      lockedCpuSpeed = when (lockedCpuSpeed) {
        222 -> 222
        333 -> 333
        else -> 0
      },
      soundEnabled = soundEnabled,
      enableWlan = enableWlan,
      showFpsCounter = when (showFpsCounter) {
        1 -> 1
        2, 3 -> 3
        else -> 0
      },
    )
  }

  /**
   * Updates only the controlled PPSSPP keys while preserving every other section,
   * comment, and key already present in the user's real .ini file.
   */
  fun apply(originalContent: String, settings: PpssppIniSettings): String {
    val updates =
      linkedMapOf(
        "graphics" to linkedMapOf(
          "GraphicsBackend" to settings.graphicsBackend.toString(),
          "InternalResolution" to settings.internalResolution.coerceIn(1, 4).toString(),
          "FrameSkip" to settings.frameSkip.coerceIn(0, 2).toString(),
          "AutoFrameSkip" to toIniBool(settings.autoFrameSkip),
          "ShowFPSCounter" to settings.showFpsCounter.toString(),
        ),
        "cpu" to linkedMapOf(
          "LockedCPUSpeed" to settings.lockedCpuSpeed.toString(),
        ),
        "sound" to linkedMapOf(
          "Enable" to toIniBool(settings.soundEnabled),
        ),
        "network" to linkedMapOf(
          "EnableWlan" to toIniBool(settings.enableWlan),
        ),
      )

    val applied = mutableSetOf<String>()
    val out = ArrayList<String>()
    var currentSection = ""

    fun flushRemainingFor(sec: String) {
      val map = updates[sec] ?: return
      for ((k, v) in map) {
        val token = "$sec.$k".lowercase(Locale.ROOT)
        if (token !in applied) {
          out.add("$k = $v")
          applied.add(token)
        }
      }
    }

    val lines = if (originalContent.isBlank()) emptyList() else originalContent.lines()
    for (rawLine in lines) {
      val trimmed = rawLine.trim()
      if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
        flushRemainingFor(currentSection)
        currentSection = trimmed.substring(1, trimmed.length - 1).trim().lowercase(Locale.ROOT)
        out.add(rawLine)
        continue
      }

      val eq = trimmed.indexOf('=')
      if (eq > 0 && !trimmed.startsWith(";") && !trimmed.startsWith("#")) {
        val key = trimmed.substring(0, eq).trim()
        val keyLower = key.lowercase(Locale.ROOT)
        val sectionUpdates = updates[currentSection]
        val matchingEntry = sectionUpdates?.entries?.firstOrNull { it.key.lowercase(Locale.ROOT) == keyLower }
        if (matchingEntry != null) {
          out.add("${matchingEntry.key} = ${matchingEntry.value}")
          applied.add("$currentSection.$keyLower")
          continue
        }
      }
      out.add(rawLine)
    }

    flushRemainingFor(currentSection)

    // Append any missing sections entirely
    for ((sec, entries) in updates) {
      val missing = entries.filter { (k, _) -> "$sec.$k".lowercase(Locale.ROOT) !in applied }
      if (missing.isNotEmpty()) {
        if (out.isNotEmpty() && out.last().isNotBlank()) out.add("")
        val sectionHeader =
          when (sec) {
            "graphics" -> "[Graphics]"
            "cpu" -> "[CPU]"
            "sound" -> "[Sound]"
            "network" -> "[Network]"
            else -> "[$sec]"
          }
        out.add(sectionHeader)
        for ((k, v) in missing) {
          out.add("$k = $v")
          applied.add("$sec.$k".lowercase(Locale.ROOT))
        }
      }
    }

    return out.joinToString("\n") + "\n"
  }

  private fun parseBool(value: String): Boolean {
    val norm = value.trim().lowercase(Locale.ROOT)
    return norm == "true" || norm == "1" || norm == "yes"
  }

  private fun toIniBool(value: Boolean): String = if (value) "True" else "False"
}
