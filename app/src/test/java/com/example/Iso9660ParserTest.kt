package com.example

import com.example.data.Iso9660Parser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Iso9660ParserTest {

  @Test
  fun parseChannel_extractsMhp3rdBinEntriesAndMetadata() = runTest {
    val tempIso = File.createTempFile("mhp3rd_test_", ".iso")
    try {
      tempIso.writeBytes(buildSyntheticPspIso())
      val observedPaths = mutableListOf<String>()

      val parsed =
        FileInputStream(tempIso).use { fis ->
          Iso9660Parser.parseChannel(
            channel = fis.channel,
            displayFileName = "MHP3RD_TEST.iso",
            knownSizeBytes = tempIso.length(),
            outputAssetDir = null,
            paceForUiMs = 0L,
          ) { update ->
            observedPaths.add(update.currentEntryPath)
          }
        }

      assertEquals("MHP3RD_UMD", parsed.volumeLabel)
      assertEquals("ULJM-05800", parsed.discId)
      assertEquals("Monster Hunter Portable 3rd", parsed.gameTitle)
      assertEquals("1.00", parsed.discVersion)
      assertTrue(parsed.isMhp3rdDetected)

      val binPaths = parsed.entries.filter { it.isBin }.map { it.path }
      assertTrue(binPaths.contains("UMD_DATA.BIN"))
      assertTrue(binPaths.contains("PSP_GAME/SYSDIR/BOOT.BIN"))
      assertTrue(binPaths.contains("PSP_GAME/SYSDIR/EBOOT.BIN"))
      assertTrue(binPaths.contains("PSP_GAME/USRDIR/DATA.BIN"))

      // Verify CRC32 was computed on real sector data
      parsed.entries.forEach { entry ->
        assertNotNull("Expected CRC32 for ${entry.path}", entry.crc32Hex)
      }

      // Verify live progress emitted .BIN file paths
      assertTrue(observedPaths.any { it.endsWith("DATA.BIN") })
      assertTrue(observedPaths.any { it.endsWith("BOOT.BIN") })
    } finally {
      tempIso.delete()
    }
  }

  private fun buildSyntheticPspIso(): ByteArray {
    val s = Iso9660Parser.SECTOR_SIZE
    val sectors = Array(25) { ByteArray(s) }

    // Sector 16: Primary Volume Descriptor
    val pvd = sectors[16]
    pvd[0] = 1
    "CD001".toByteArray(Charsets.US_ASCII).copyInto(pvd, 1)
    pvd[6] = 1
    "MHP3RD_UMD".toByteArray(Charsets.US_ASCII).copyInto(pvd, 40)
    writeUInt16LE(pvd, 128, s)
    // Root directory record at offset 156 -> points to sector 18
    writeDirRecord(pvd, 156, lba = 18, size = s, isDir = true, name = byteArrayOf(0))

    // Sector 21: UMD_DATA.BIN
    val umdData = "ULJM-05800|TEST|1.00".toByteArray(Charsets.US_ASCII)
    umdData.copyInto(sectors[21], 0)

    // Sector 22: PSP_GAME/PARAM.SFO
    val sfo = buildParamSfo(
      mapOf(
        "DISC_ID" to "ULJM05800",
        "DISC_VERSION" to "1.00",
        "TITLE" to "Monster Hunter Portable 3rd",
      )
    )
    sfo.copyInto(sectors[22], 0)

    // Sector 23: BOOT.BIN / EBOOT.BIN payload
    "FAKE_BOOT_BINARY_DATA".toByteArray(Charsets.US_ASCII).copyInto(sectors[23], 0)

    // Sector 24: DATA.BIN payload
    "MHP3RD_ARCHIVE_PAYLOAD".toByteArray(Charsets.US_ASCII).copyInto(sectors[24], 0)

    // Sector 18: Root directory -> ., .., UMD_DATA.BIN;1, PSP_GAME (dir -> sector 19)
    var pos = 0
    pos += writeDirRecord(sectors[18], pos, 18, s, true, byteArrayOf(0))
    pos += writeDirRecord(sectors[18], pos, 18, s, true, byteArrayOf(1))
    pos += writeDirRecord(sectors[18], pos, 21, umdData.size, false, "UMD_DATA.BIN;1".toByteArray())
    writeDirRecord(sectors[18], pos, 19, s, true, "PSP_GAME".toByteArray())

    // Sector 19: PSP_GAME -> ., .., PARAM.SFO;1, SYSDIR (20), USRDIR (17)
    pos = 0
    pos += writeDirRecord(sectors[19], pos, 19, s, true, byteArrayOf(0))
    pos += writeDirRecord(sectors[19], pos, 18, s, true, byteArrayOf(1))
    pos += writeDirRecord(sectors[19], pos, 22, sfo.size, false, "PARAM.SFO;1".toByteArray())
    pos += writeDirRecord(sectors[19], pos, 20, s, true, "SYSDIR".toByteArray())
    writeDirRecord(sectors[19], pos, 17, s, true, "USRDIR".toByteArray())

    // Sector 20: SYSDIR -> BOOT.BIN, EBOOT.BIN
    pos = 0
    pos += writeDirRecord(sectors[20], pos, 20, s, true, byteArrayOf(0))
    pos += writeDirRecord(sectors[20], pos, 19, s, true, byteArrayOf(1))
    pos += writeDirRecord(sectors[20], pos, 23, 21, false, "BOOT.BIN;1".toByteArray())
    writeDirRecord(sectors[20], pos, 23, 21, false, "EBOOT.BIN;1".toByteArray())

    // Sector 17: USRDIR -> DATA.BIN
    pos = 0
    pos += writeDirRecord(sectors[17], pos, 17, s, true, byteArrayOf(0))
    pos += writeDirRecord(sectors[17], pos, 19, s, true, byteArrayOf(1))
    writeDirRecord(sectors[17], pos, 24, 22, false, "DATA.BIN;1".toByteArray())

    val out = ByteArrayOutputStream(sectors.size * s)
    sectors.forEach { out.write(it) }
    return out.toByteArray()
  }

  private fun writeDirRecord(
    dest: ByteArray,
    offset: Int,
    lba: Int,
    size: Int,
    isDir: Boolean,
    name: ByteArray,
  ): Int {
    val baseLen = 33 + name.size
    val recordLen = if (baseLen % 2 == 1) baseLen + 1 else baseLen
    dest[offset] = recordLen.toByte()
    writeUInt32LE(dest, offset + 2, lba)
    writeUInt32LE(dest, offset + 10, size)
    dest[offset + 25] = if (isDir) 0x02 else 0x00
    dest[offset + 32] = name.size.toByte()
    name.copyInto(dest, offset + 33)
    return recordLen
  }

  private fun buildParamSfo(entries: Map<String, String>): ByteArray {
    val keysOut = ByteArrayOutputStream()
    val dataOut = ByteArrayOutputStream()
    val indexEntries = ByteArrayOutputStream()

    for ((key, value) in entries) {
      val keyOffset = keysOut.size()
      keysOut.write(key.toByteArray(Charsets.US_ASCII))
      keysOut.write(0)

      val dataOffset = dataOut.size()
      val valBytes = value.toByteArray(Charsets.UTF_8)
      dataOut.write(valBytes)
      dataOut.write(0)

      val rec = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
      rec.putShort(keyOffset.toShort())
      rec.putShort(0x0204.toShort())
      rec.putInt(valBytes.size + 1)
      rec.putInt(valBytes.size + 1)
      rec.putInt(dataOffset)
      indexEntries.write(rec.array())
    }

    val keyTableStart = 20 + indexEntries.size()
    val dataTableStart = keyTableStart + keysOut.size()

    val header = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
    header.put(0)
    header.put('P'.code.toByte())
    header.put('S'.code.toByte())
    header.put('F'.code.toByte())
    header.putInt(0x00000101)
    header.putInt(keyTableStart)
    header.putInt(dataTableStart)
    header.putInt(entries.size)

    return ByteArrayOutputStream().apply {
      write(header.array())
      write(indexEntries.toByteArray())
      write(keysOut.toByteArray())
      write(dataOut.toByteArray())
    }.toByteArray()
  }

  private fun writeUInt16LE(dest: ByteArray, offset: Int, value: Int) {
    dest[offset] = (value and 0xFF).toByte()
    dest[offset + 1] = ((value shr 8) and 0xFF).toByte()
  }

  private fun writeUInt32LE(dest: ByteArray, offset: Int, value: Int) {
    ByteBuffer.wrap(dest, offset, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(value)
  }
}
