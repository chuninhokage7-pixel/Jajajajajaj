package com.example.data

import com.example.model.IsoFileEntry
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.Charset
import java.util.zip.CRC32
import kotlinx.coroutines.delay

/**
 * Real ISO9660 parser tailored for PSP UMD images (including Monster Hunter Portable 3rd).
 * Reads Primary Volume Descriptor, recursively enumerates directory records, extracts
 * UMD_DATA.BIN disc ID, PARAM.SFO title metadata, and optionally extracts ICON0.PNG / PIC1.PNG.
 */
object Iso9660Parser {

  const val SECTOR_SIZE = 2048
  private const val PVD_SECTOR = 16L
  private const val MAX_DIRECTORY_DEPTH = 12
  private const val MAX_ASSET_EXTRACT_BYTES = 8 * 1024 * 1024L // 8 MB safety limit
  private const val VERIFY_CHUNK_BYTES = 64 * 1024 // 64 KB real header CRC read

  data class SfoMetadata(
    val title: String?,
    val discId: String?,
    val discVersion: String?,
  )

  data class ParsedIsoResult(
    val volumeLabel: String,
    val discId: String,
    val gameTitle: String,
    val discVersion: String,
    val isMhp3rdDetected: Boolean,
    val totalSizeBytes: Long,
    val entries: List<IsoFileEntry>,
    val iconFilePath: String?,
    val bannerFilePath: String?,
  )

  data class ScanUpdate(
    val phaseLabel: String,
    val currentEntryPath: String,
    val progress: Float,
    val processedCount: Int,
    val totalCount: Int,
    val binCountFound: Int,
  )

  /**
   * Parses and verifies an ISO9660 image from a seekable [FileChannel].
   * [onUpdate] emits real file paths (especially `.bin` files) as they are discovered and inspected.
   */
  suspend fun parseChannel(
    channel: FileChannel,
    displayFileName: String,
    knownSizeBytes: Long,
    outputAssetDir: File?,
    paceForUiMs: Long = 35L,
    onUpdate: suspend (ScanUpdate) -> Unit,
  ): ParsedIsoResult {
    val totalSize = maxOf(knownSizeBytes, safeChannelSize(channel))
    if (totalSize < (PVD_SECTOR + 1L) * SECTOR_SIZE) {
      throw IOException("El archivo es demasiado pequeño para ser una imagen ISO9660 válida.")
    }

    onUpdate(
      ScanUpdate(
        phaseLabel = "Leyendo descriptor de volumen ISO9660…",
        currentEntryPath = "SECTOR 16 :: PVD",
        progress = 0.04f,
        processedCount = 0,
        totalCount = 1,
        binCountFound = 0,
      )
    )

    val pvd = readBytes(channel, PVD_SECTOR * SECTOR_SIZE, SECTOR_SIZE)
    val descriptorType = pvd[0].toInt() and 0xFF
    val standardId = String(pvd, 1, 5, Charsets.US_ASCII)
    if (descriptorType != 1 || standardId != "CD001") {
      throw IOException("Firma ISO9660 no válida (esperado CD001).")
    }

    val volumeLabel = String(pvd, 40, 32, Charsets.ISO_8859_1).trim('\u0000', ' ', '\r', '\n').ifEmpty { "PSP_GAME" }
    val logicalBlockSize = readUInt16LE(pvd, 128).let { if (it in 512..8192) it else SECTOR_SIZE }

    // Root directory record is 34 bytes starting at offset 156 of the Primary Volume Descriptor
    val rootLba = readUInt32LE(pvd, 156 + 2)
    val rootSize = readUInt32LE(pvd, 156 + 10)

    val discoveredFiles = mutableListOf<IsoFileEntry>()
    val visitedDirLbas = mutableSetOf<Long>()
    var binFound = 0

    suspend fun walkDirectory(dirPath: String, lba: Long, sizeBytes: Long, depth: Int) {
      if (depth > MAX_DIRECTORY_DEPTH || sizeBytes <= 0L || !visitedDirLbas.add(lba)) return
      val safeDirBytes = sizeBytes.coerceAtMost(4L * 1024 * 1024)
      val dirData = readBytes(channel, lba * logicalBlockSize, safeDirBytes.toInt())

      var offset = 0
      while (offset < dirData.size) {
        val recordLen = dirData[offset].toInt() and 0xFF
        if (recordLen == 0) {
          // Jump to next logical sector boundary
          val nextSectorOffset = ((offset / logicalBlockSize) + 1) * logicalBlockSize
          if (nextSectorOffset <= offset) break
          offset = nextSectorOffset
          continue
        }
        if (offset + recordLen > dirData.size || recordLen < 34) break

        val entryLba = readUInt32LE(dirData, offset + 2)
        val entrySize = readUInt32LE(dirData, offset + 10)
        val flags = dirData[offset + 25].toInt() and 0xFF
        val idLen = dirData[offset + 32].toInt() and 0xFF

        if (idLen > 0 && offset + 33 + idLen <= dirData.size) {
          val rawNameBytes = dirData.copyOfRange(offset + 33, offset + 33 + idLen)
          // Skip '.' (0x00) and '..' (0x01) records
          val isSpecial = rawNameBytes.size == 1 && (rawNameBytes[0].toInt() == 0 || rawNameBytes[0].toInt() == 1)
          if (!isSpecial) {
            val cleanName =
              String(rawNameBytes, Charsets.ISO_8859_1)
                .substringBefore('\u0000')
                .substringBefore(';')
                .trimEnd('.')
                .ifEmpty { "ENTRY_$entryLba" }

            val fullPath = if (dirPath.isEmpty()) cleanName else "$dirPath/$cleanName"
            val isDir = (flags and 0x02) != 0

            if (isDir) {
              walkDirectory(fullPath, entryLba, entrySize, depth + 1)
            } else {
              val ext = cleanName.substringAfterLast('.', missingDelimiterValue = "").uppercase()
              val entry =
                IsoFileEntry(
                  path = fullPath,
                  name = cleanName,
                  extension = ext,
                  sizeBytes = entrySize,
                  sectorLba = entryLba,
                  isDirectory = false,
                )
              discoveredFiles.add(entry)
              if (entry.isBin) {
                binFound++
                onUpdate(
                  ScanUpdate(
                    phaseLabel = "Indexando archivos .BIN del disco…",
                    currentEntryPath = fullPath,
                    progress = (0.08f + (discoveredFiles.size.coerceAtMost(200) / 200f) * 0.22f).coerceAtMost(0.30f),
                    processedCount = discoveredFiles.size,
                    totalCount = discoveredFiles.size + 1,
                    binCountFound = binFound,
                  )
                )
              }
            }
          }
        }
        offset += recordLen
      }
    }

    walkDirectory("", rootLba, rootSize, 0)

    if (discoveredFiles.isEmpty()) {
      throw IOException("La imagen ISO9660 no contiene archivos legibles.")
    }

    // Parse UMD_DATA.BIN disc identifier if present
    val umdEntry = discoveredFiles.firstOrNull { it.path.equals("UMD_DATA.BIN", ignoreCase = true) }
    val umdDiscId =
      umdEntry?.let { entry ->
        val raw = safeReadSlice(channel, entry.sectorLba * logicalBlockSize, minOf(entry.sizeBytes, 64L).toInt())
        raw?.let {
          String(it, Charsets.US_ASCII)
            .substringBefore('|')
            .trim('\u0000', ' ', '\r', '\n')
            .takeIf { id -> id.isNotEmpty() }
        }
      }

    // Parse PSP_GAME/PARAM.SFO metadata if present
    val sfoEntry =
      discoveredFiles.firstOrNull {
        it.path.equals("PSP_GAME/PARAM.SFO", ignoreCase = true) ||
          it.name.equals("PARAM.SFO", ignoreCase = true)
      }
    val sfoMeta =
      sfoEntry?.let { entry ->
        val raw = safeReadSlice(channel, entry.sectorLba * logicalBlockSize, minOf(entry.sizeBytes, 128 * 1024L).toInt())
        raw?.let { parseParamSfo(it) }
      }

    val resolvedDiscId = formatDiscId(sfoMeta?.discId ?: umdDiscId ?: volumeLabel)
    val resolvedTitle =
      sfoMeta?.title?.takeIf { it.isNotBlank() }
        ?: displayFileName.removeSuffix(".iso").removeSuffix(".ISO").replace('_', ' ')
    val resolvedVersion = sfoMeta?.discVersion?.takeIf { it.isNotBlank() } ?: "1.00"
    val isMhp3rd = isLikelyMhp3rd(resolvedDiscId, resolvedTitle, volumeLabel)

    // Prioritize .BIN files in the real verification pass so the user sees every .bin file scanned
    val verificationOrder =
      discoveredFiles.sortedWith(
        compareByDescending<IsoFileEntry> { it.isBin }.thenBy { it.path }
      )

    val verifiedEntries = ArrayList<IsoFileEntry>(discoveredFiles.size)
    val totalToVerify = verificationOrder.size
    val totalBin = verificationOrder.count { it.isBin }

    // Choose a pacing delay so real .bin filenames remain smoothly visible during fast local seeks
    val perStepDelayMs =
      if (paceForUiMs <= 0L) 0L
      else {
        when {
          totalToVerify <= 8 -> 110L
          totalToVerify <= 30 -> 65L
          totalToVerify <= 80 -> 38L
          totalToVerify <= 200 -> 20L
          else -> 8L
        }
      }

    var iconPath: String? = null
    var bannerPath: String? = null
    val crc = CRC32()

    verificationOrder.forEachIndexed { index, entry ->
      val byteOffset = entry.sectorLba * logicalBlockSize
      val sampleSize = minOf(entry.sizeBytes, VERIFY_CHUNK_BYTES.toLong()).toInt()
      var crcHex: String? = null

      if (sampleSize > 0 && byteOffset >= 0L && byteOffset < totalSize) {
        val sample = safeReadSlice(channel, byteOffset, sampleSize)
        if (sample != null) {
          crc.reset()
          crc.update(sample)
          crcHex = String.format("%08X", crc.value)
        }
      }

      // Extract ICON0.PNG and PIC1.PNG from the actual ISO for authentic launcher artwork
      if (outputAssetDir != null && entry.sizeBytes in 1L..MAX_ASSET_EXTRACT_BYTES) {
        when {
          entry.path.equals("PSP_GAME/ICON0.PNG", ignoreCase = true) -> {
            val outFile = File(outputAssetDir, "icon0.png")
            if (extractEntryToFile(channel, byteOffset, entry.sizeBytes, outFile)) {
              iconPath = outFile.absolutePath
            }
          }
          entry.path.equals("PSP_GAME/PIC1.PNG", ignoreCase = true) -> {
            val outFile = File(outputAssetDir, "pic1.png")
            if (extractEntryToFile(channel, byteOffset, entry.sizeBytes, outFile)) {
              bannerPath = outFile.absolutePath
            }
          }
        }
      }

      verifiedEntries.add(entry.copy(crc32Hex = crcHex))

      val progressFraction = 0.30f + ((index + 1).toFloat() / totalToVerify.toFloat()) * 0.68f
      val phase =
        if (entry.isBin) {
          "Extrayendo e indexando archivo .BIN…"
        } else {
          "Verificando recursos del disco ISO…"
        }

      onUpdate(
        ScanUpdate(
          phaseLabel = phase,
          currentEntryPath = entry.path,
          progress = progressFraction.coerceIn(0.30f, 0.98f),
          processedCount = index + 1,
          totalCount = totalToVerify,
          binCountFound = totalBin,
        )
      )

      if (perStepDelayMs > 0L && (entry.isBin || index % 3 == 0)) {
        delay(perStepDelayMs)
      }
    }

    // Store sorted nicely: .BIN files first, then alphabetically
    val sortedEntries =
      verifiedEntries.sortedWith(
        compareByDescending<IsoFileEntry> { it.isBin }.thenBy { it.path.lowercase() }
      )

    onUpdate(
      ScanUpdate(
        phaseLabel = "Registrando índice para PPSSPP…",
        currentEntryPath = sortedEntries.firstOrNull { it.isBin }?.path ?: sortedEntries.first().path,
        progress = 1f,
        processedCount = totalToVerify,
        totalCount = totalToVerify,
        binCountFound = totalBin,
      )
    )

    return ParsedIsoResult(
      volumeLabel = volumeLabel,
      discId = resolvedDiscId,
      gameTitle = resolvedTitle,
      discVersion = resolvedVersion,
      isMhp3rdDetected = isMhp3rd,
      totalSizeBytes = totalSize,
      entries = sortedEntries,
      iconFilePath = iconPath,
      bannerFilePath = bannerPath,
    )
  }

  /** Parses PSP PARAM.SFO binary key/value table to extract TITLE, DISC_ID, and DISC_VERSION. */
  fun parseParamSfo(bytes: ByteArray): SfoMetadata? {
    if (bytes.size < 20) return null
    // Magic header: 0x00, 'P', 'S', 'F'
    if (bytes[0] != 0.toByte() || bytes[1] != 'P'.code.toByte() || bytes[2] != 'S'.code.toByte() || bytes[3] != 'F'.code.toByte()) {
      return null
    }
    val keyTableStart = readInt32LE(bytes, 8)
    val dataTableStart = readInt32LE(bytes, 12)
    val tableEntries = readInt32LE(bytes, 16)
    if (keyTableStart < 0 || dataTableStart < 0 || tableEntries < 0 || tableEntries > 512) {
      return null
    }

    var title: String? = null
    var discId: String? = null
    var discVersion: String? = null

    for (i in 0 until tableEntries) {
      val entryOffset = 20 + i * 16
      if (entryOffset + 16 > bytes.size) break
      val keyOffset = readUInt16LE(bytes, entryOffset)
      val dataFmt = readUInt16LE(bytes, entryOffset + 2)
      val dataLen = readInt32LE(bytes, entryOffset + 4)
      val dataOffset = readInt32LE(bytes, entryOffset + 12)

      val keyAbs = keyTableStart + keyOffset
      if (keyAbs !in bytes.indices) continue
      val keyEnd = findNullByte(bytes, keyAbs)
      val key = String(bytes, keyAbs, (keyEnd - keyAbs).coerceAtLeast(0), Charsets.US_ASCII)

      // Format 0x0204 is UTF-8 null-terminated string, 0x0004 is UTF-8 non-null-terminated
      if (dataFmt == 0x0204 || dataFmt == 0x0004) {
        val dataAbs = dataTableStart + dataOffset
        if (dataAbs >= 0 && dataAbs + dataLen <= bytes.size && dataLen > 0) {
          val value =
            String(bytes, dataAbs, dataLen, Charset.forName("UTF-8"))
              .trim('\u0000', ' ', '\n', '\r')
          when (key) {
            "TITLE" -> title = value
            "DISC_ID" -> discId = value
            "DISC_VERSION" -> discVersion = value
          }
        }
      }
    }

    return SfoMetadata(title = title, discId = discId, discVersion = discVersion)
  }

  private fun isLikelyMhp3rd(discId: String, title: String, volumeLabel: String): Boolean {
    val combined = "$discId $title $volumeLabel".uppercase()
    return combined.contains("ULJM05800") ||
      combined.contains("ULJM-05800") ||
      combined.contains("NPJB40001") ||
      combined.contains("MONSTER HUNTER PORTABLE 3") ||
      combined.contains("MHP3")
  }

  private fun formatDiscId(raw: String): String {
    val clean = raw.trim().uppercase()
    return if (clean.length == 9 && clean[4].isDigit() && clean.take(4).all { it.isLetter() }) {
      "${clean.substring(0, 4)}-${clean.substring(4)}"
    } else {
      clean
    }
  }

  private fun extractEntryToFile(
    channel: FileChannel,
    byteOffset: Long,
    sizeBytes: Long,
    outFile: File,
  ): Boolean {
    return try {
      outFile.parentFile?.mkdirs()
      val buffer = ByteBuffer.allocate(minOf(sizeBytes, 64 * 1024L).toInt())
      outFile.outputStream().use { fos ->
        var remaining = sizeBytes
        var position = byteOffset
        while (remaining > 0L) {
          buffer.clear()
          buffer.limit(minOf(remaining, buffer.capacity().toLong()).toInt())
          val read = channel.read(buffer, position)
          if (read <= 0) break
          fos.write(buffer.array(), 0, read)
          remaining -= read
          position += read
        }
      }
      outFile.exists() && outFile.length() > 0L
    } catch (_: Exception) {
      false
    }
  }

  private fun safeChannelSize(channel: FileChannel): Long {
    return try {
      channel.size()
    } catch (_: Exception) {
      0L
    }
  }

  private fun safeReadSlice(channel: FileChannel, position: Long, length: Int): ByteArray? {
    return try {
      if (length <= 0) return ByteArray(0)
      readBytes(channel, position, length)
    } catch (_: Exception) {
      null
    }
  }

  private fun readBytes(channel: FileChannel, position: Long, length: Int): ByteArray {
    val buffer = ByteBuffer.allocate(length)
    var totalRead = 0
    while (totalRead < length) {
      val read = channel.read(buffer, position + totalRead)
      if (read <= 0) break
      totalRead += read
    }
    if (totalRead == 0) throw IOException("No se pudieron leer bytes en la posición $position.")
    return if (totalRead == length) buffer.array() else buffer.array().copyOf(totalRead)
  }

  private fun readUInt16LE(bytes: ByteArray, offset: Int): Int {
    return (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
  }

  private fun readInt32LE(bytes: ByteArray, offset: Int): Int {
    return ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
  }

  private fun readUInt32LE(bytes: ByteArray, offset: Int): Long {
    return readInt32LE(bytes, offset).toLong() and 0xFFFFFFFFL
  }

  private fun findNullByte(bytes: ByteArray, start: Int): Int {
    var i = start
    while (i < bytes.size && bytes[i] != 0.toByte()) {
      i++
    }
    return i
  }
}
