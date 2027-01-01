package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SaveSlotInfo(
  val folderName: String,
  val displayTitle: String,
  val fileCount: Int,
  val totalSizeBytes: Long,
  val lastModifiedMillis: Long,
  val documentId: String,
)

data class DataFolderSummary(
  val folderUriString: String,
  val hasPspStructure: Boolean,
  val hasSavedataFolder: Boolean,
  val hasSystemFolder: Boolean,
  val hasGlobalIni: Boolean,
  val gameIniFileName: String,
  val hasGameIni: Boolean,
  val saves: List<SaveSlotInfo>,
  val totalSavedataBytes: Long,
)

data class ZipOperationResult(
  val success: Boolean,
  val fileCount: Int = 0,
  val totalBytes: Long = 0L,
  val errorMessage: String? = null,
)

private data class DocNode(
  val documentId: String,
  val name: String,
  val mimeType: String,
  val sizeBytes: Long,
  val lastModified: Long,
) {
  val isDirectory: Boolean get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
}

object PpssppDataFolderHelper {

  private const val MIME_DIR = DocumentsContract.Document.MIME_TYPE_DIR
  private const val MAX_INI_BYTES = 2 * 1024 * 1024 // 2 MB sanity limit

  suspend fun inspect(
    context: Context,
    treeUriString: String,
    discId: String = "ULJM05800",
  ): DataFolderSummary = withContext(Dispatchers.IO) {
    val cleanDiscId = sanitizeDiscId(discId)
    val gameIniName = "${cleanDiscId}_ppsspp.ini"
    val treeUri = Uri.parse(treeUriString)
    val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)

    val pspDocId = resolvePspRootDocId(context, treeUri, rootDocId)
    val hasPspStructure = pspDocId != null
    val effectiveRoot = pspDocId ?: rootDocId

    val savedataDocId = findChildDir(context, treeUri, effectiveRoot, "SAVEDATA")
    val systemDocId = findChildDir(context, treeUri, effectiveRoot, "SYSTEM")

    val hasGlobalIni = systemDocId?.let { findChildFile(context, treeUri, it, "ppsspp.ini") != null } == true
    val hasGameIni = systemDocId?.let { findChildFile(context, treeUri, it, gameIniName) != null } == true

    val saves =
      if (savedataDocId != null) {
        listChildren(context, treeUri, savedataDocId)
          .filter { it.isDirectory && !it.name.startsWith(".") }
          .map { slot ->
            val stats = measureSubtree(context, treeUri, slot.documentId)
            val title = readSfoTitle(context, treeUri, slot.documentId) ?: slot.name
            SaveSlotInfo(
              folderName = slot.name,
              displayTitle = title,
              fileCount = stats.fileCount,
              totalSizeBytes = stats.totalBytes,
              lastModifiedMillis = maxOf(slot.lastModified, stats.latestModified),
              documentId = slot.documentId,
            )
          }
          .sortedByDescending { it.lastModifiedMillis }
      } else {
        emptyList()
      }

    DataFolderSummary(
      folderUriString = treeUriString,
      hasPspStructure = hasPspStructure,
      hasSavedataFolder = savedataDocId != null,
      hasSystemFolder = systemDocId != null,
      hasGlobalIni = hasGlobalIni,
      gameIniFileName = gameIniName,
      hasGameIni = hasGameIni,
      saves = saves,
      totalSavedataBytes = saves.sumOf { it.totalSizeBytes },
    )
  }

  suspend fun loadIniSettings(
    context: Context,
    treeUriString: String,
    target: IniTarget,
    discId: String = "ULJM05800",
  ): Result<Pair<String, PpssppIniSettings>> = withContext(Dispatchers.IO) {
    try {
      val treeUri = Uri.parse(treeUriString)
      val fileName = resolveIniFileName(target, discId)
      val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val effectiveRoot = resolvePspRootDocId(context, treeUri, rootDocId) ?: rootDocId
      val systemDocId = findChildDir(context, treeUri, effectiveRoot, "SYSTEM")
      val existingFile = systemDocId?.let { findChildFile(context, treeUri, it, fileName) }

      val content =
        if (existingFile != null) {
          val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, existingFile.documentId)
          context.contentResolver.openInputStream(fileUri)?.use { input ->
            val buf = ByteArrayOutputStream()
            val tmp = ByteArray(4096)
            var read = input.read(tmp)
            var total = 0
            while (read != -1 && total < MAX_INI_BYTES) {
              buf.write(tmp, 0, read)
              total += read
              read = input.read(tmp)
            }
            buf.toString(Charsets.UTF_8.name())
          } ?: ""
        } else {
          ""
        }
      Result.success(fileName to PpssppIniEditor.parse(content))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveIniSettings(
    context: Context,
    treeUriString: String,
    target: IniTarget,
    discId: String = "ULJM05800",
    settings: PpssppIniSettings,
  ): Result<String> = withContext(Dispatchers.IO) {
    try {
      val treeUri = Uri.parse(treeUriString)
      val fileName = resolveIniFileName(target, discId)
      val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val effectiveRoot = resolvePspRootDocId(context, treeUri, rootDocId) ?: rootDocId
      val systemDocId = getOrCreateChildDir(context, treeUri, effectiveRoot, "SYSTEM")

      val existing = findChildFile(context, treeUri, systemDocId, fileName)
      val fileUri =
        if (existing != null) {
          DocumentsContract.buildDocumentUriUsingTree(treeUri, existing.documentId)
        } else {
          val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, systemDocId)
          DocumentsContract.createDocument(context.contentResolver, parentUri, "text/plain", fileName)
            ?: throw IOException("Could not create $fileName")
        }

      val existingText =
        if (existing != null) {
          try {
            context.contentResolver.openInputStream(fileUri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
          } catch (_: Exception) {
            ""
          }
        } else {
          ""
        }

      val updatedText = PpssppIniEditor.apply(existingText, settings)
      context.contentResolver.openOutputStream(fileUri, "wt")?.use { out ->
        out.write(updatedText.toByteArray(Charsets.UTF_8))
        out.flush()
      } ?: throw IOException("Could not write $fileName")

      Result.success(fileName)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun exportSavedataZip(
    context: Context,
    treeUriString: String,
    destinationZipUri: Uri,
  ): ZipOperationResult = withContext(Dispatchers.IO) {
    try {
      val treeUri = Uri.parse(treeUriString)
      val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val effectiveRoot = resolvePspRootDocId(context, treeUri, rootDocId) ?: rootDocId
      val savedataDocId = findChildDir(context, treeUri, effectiveRoot, "SAVEDATA")
        ?: return@withContext ZipOperationResult(false, errorMessage = "SAVEDATA folder not found.")

      var fileCount = 0
      var totalBytes = 0L

      context.contentResolver.openOutputStream(destinationZipUri)?.use { rawOut ->
        ZipOutputStream(rawOut.buffered()).use { zip ->
          fun writeDir(docId: String, prefix: String) {
            val children = listChildren(context, treeUri, docId)
            for (child in children) {
              val entryPath = if (prefix.isEmpty()) child.name else "$prefix/${child.name}"
              if (child.isDirectory) {
                writeDir(child.documentId, entryPath)
              } else {
                val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, child.documentId)
                zip.putNextEntry(ZipEntry(entryPath))
                context.contentResolver.openInputStream(childUri)?.use { input ->
                  val bytesCopied = input.copyTo(zip)
                  totalBytes += bytesCopied
                  fileCount++
                }
                zip.closeEntry()
              }
            }
          }
          writeDir(savedataDocId, "")
        }
      } ?: return@withContext ZipOperationResult(false, errorMessage = "Cannot open destination ZIP.")

      ZipOperationResult(true, fileCount = fileCount, totalBytes = totalBytes)
    } catch (e: Exception) {
      ZipOperationResult(false, errorMessage = e.localizedMessage ?: "ZIP backup failed.")
    }
  }

  suspend fun restoreSavedataZip(
    context: Context,
    treeUriString: String,
    sourceZipUri: Uri,
  ): ZipOperationResult = withContext(Dispatchers.IO) {
    try {
      val treeUri = Uri.parse(treeUriString)
      val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val effectiveRoot = resolvePspRootDocId(context, treeUri, rootDocId) ?: rootDocId
      val savedataDocId = getOrCreateChildDir(context, treeUri, effectiveRoot, "SAVEDATA")

      var fileCount = 0
      var totalBytes = 0L
      val dirCache = mutableMapOf("" to savedataDocId)

      suspend fun ensureDir(relativeDir: String): String {
        val clean = relativeDir.trim('/').replace('\\', '/')
        if (clean.isEmpty()) return savedataDocId
        dirCache[clean]?.let { return it }
        val parts = clean.split('/').filter { it.isNotBlank() && it != "." && it != ".." }
        var current = savedataDocId
        var acc = ""
        for (part in parts) {
          acc = if (acc.isEmpty()) part else "$acc/$part"
          val cached = dirCache[acc]
          if (cached != null) {
            current = cached
          } else {
            current = getOrCreateChildDir(context, treeUri, current, part)
            dirCache[acc] = current
          }
        }
        return current
      }

      context.contentResolver.openInputStream(sourceZipUri)?.use { rawIn ->
        ZipInputStream(rawIn.buffered()).use { zip ->
          var entry = zip.nextEntry
          while (entry != null) {
            val safePath = sanitizeZipPath(entry.name)
            if (safePath != null) {
              if (entry.isDirectory) {
                ensureDir(safePath)
              } else {
                val slash = safePath.lastIndexOf('/')
                val parentRel = if (slash >= 0) safePath.substring(0, slash) else ""
                val fileName = if (slash >= 0) safePath.substring(slash + 1) else safePath
                if (fileName.isNotBlank()) {
                  val parentDocId = ensureDir(parentRel)
                  val existing = findChildFile(context, treeUri, parentDocId, fileName)
                  val targetUri =
                    if (existing != null) {
                      DocumentsContract.buildDocumentUriUsingTree(treeUri, existing.documentId)
                    } else {
                      val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                      DocumentsContract.createDocument(
                        context.contentResolver,
                        parentUri,
                        "application/octet-stream",
                        fileName,
                      ) ?: throw IOException("Could not create $safePath")
                    }
                  context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                    totalBytes += zip.copyTo(out)
                    out.flush()
                    fileCount++
                  }
                }
              }
            }
            zip.closeEntry()
            entry = zip.nextEntry
          }
        }
      } ?: return@withContext ZipOperationResult(false, errorMessage = "Cannot open selected ZIP.")

      ZipOperationResult(true, fileCount = fileCount, totalBytes = totalBytes)
    } catch (e: Exception) {
      ZipOperationResult(false, errorMessage = e.localizedMessage ?: "ZIP restore failed.")
    }
  }

  private fun sanitizeZipPath(rawName: String): String? {
    val normalized = rawName.replace('\\', '/').trimStart('/')
    if (normalized.isEmpty()) return null
    val parts = normalized.split('/').filter { it.isNotEmpty() && it != "." }
    if (parts.any { it == ".." }) return null
    // Strip leading "SAVEDATA/" or "PSP/SAVEDATA/" if backup came from outside our tool
    val stripped =
      when {
        parts.size >= 2 && parts[0].equals("PSP", true) && parts[1].equals("SAVEDATA", true) -> parts.drop(2)
        parts.isNotEmpty() && parts[0].equals("SAVEDATA", true) -> parts.drop(1)
        else -> parts
      }
    return stripped.takeIf { it.isNotEmpty() }?.joinToString("/")
  }

  private fun resolveIniFileName(target: IniTarget, discId: String): String =
    when (target) {
      IniTarget.GLOBAL -> "ppsspp.ini"
      IniTarget.GAME -> "${sanitizeDiscId(discId)}_ppsspp.ini"
    }

  private fun sanitizeDiscId(discId: String): String =
    discId.replace("-", "").trim().ifBlank { "ULJM05800" }

  private fun resolvePspRootDocId(context: Context, treeUri: Uri, rootDocId: String): String? {
    val rootChildren = listChildren(context, treeUri, rootDocId)
    val directPsp = rootChildren.firstOrNull { it.isDirectory && it.name.equals("PSP", ignoreCase = true) }
    if (directPsp != null) return directPsp.documentId
    val looksLikePsp = rootChildren.any {
      it.isDirectory && (it.name.equals("SAVEDATA", true) || it.name.equals("SYSTEM", true))
    }
    return if (looksLikePsp) rootDocId else null
  }

  private fun findChildDir(context: Context, treeUri: Uri, parentDocId: String, name: String): String? =
    listChildren(context, treeUri, parentDocId)
      .firstOrNull { it.isDirectory && it.name.equals(name, ignoreCase = true) }
      ?.documentId

  private fun findChildFile(context: Context, treeUri: Uri, parentDocId: String, name: String): DocNode? =
    listChildren(context, treeUri, parentDocId)
      .firstOrNull { !it.isDirectory && it.name.equals(name, ignoreCase = true) }

  private fun getOrCreateChildDir(context: Context, treeUri: Uri, parentDocId: String, name: String): String {
    findChildDir(context, treeUri, parentDocId, name)?.let { return it }
    val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
    val createdUri =
      DocumentsContract.createDocument(context.contentResolver, parentUri, MIME_DIR, name)
        ?: throw IOException("Could not create folder $name")
    return DocumentsContract.getDocumentId(createdUri)
  }

  private fun listChildren(context: Context, treeUri: Uri, parentDocId: String): List<DocNode> {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection = arrayOf(
      DocumentsContract.Document.COLUMN_DOCUMENT_ID,
      DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      DocumentsContract.Document.COLUMN_MIME_TYPE,
      DocumentsContract.Document.COLUMN_SIZE,
      DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )
    val results = ArrayList<DocNode>()
    try {
      context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        while (cursor.moveToNext()) {
          val id = cursor.getString(0) ?: continue
          val name = cursor.getString(1) ?: continue
          val mime = cursor.getString(2) ?: ""
          val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
          val modified = if (cursor.isNull(4)) 0L else cursor.getLong(4)
          results.add(DocNode(id, name, mime, size, modified))
        }
      }
    } catch (_: Exception) {
      // Return partial/empty list if provider denies access
    }
    return results
  }

  private data class SubtreeStats(val fileCount: Int, val totalBytes: Long, val latestModified: Long)

  private fun measureSubtree(context: Context, treeUri: Uri, docId: String, depth: Int = 0): SubtreeStats {
    if (depth > 3) return SubtreeStats(0, 0L, 0L)
    var count = 0
    var bytes = 0L
    var latest = 0L
    for (child in listChildren(context, treeUri, docId)) {
      if (child.lastModified > latest) latest = child.lastModified
      if (child.isDirectory) {
        val sub = measureSubtree(context, treeUri, child.documentId, depth + 1)
        count += sub.fileCount
        bytes += sub.totalBytes
        if (sub.latestModified > latest) latest = sub.latestModified
      } else {
        count++
        bytes += child.sizeBytes
      }
    }
    return SubtreeStats(count, bytes, latest)
  }

  private fun readSfoTitle(context: Context, treeUri: Uri, slotDocId: String): String? {
    val sfo = findChildFile(context, treeUri, slotDocId, "PARAM.SFO") ?: return null
    return try {
      val sfoUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, sfo.documentId)
      val bytes = context.contentResolver.openInputStream(sfoUri)?.use { it.readBytes() } ?: return null
      if (bytes.size < 20) return null
      val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
      val magic = bb.int
      if (magic != 0x46535000) return null // "\0PSF"
      bb.int // version
      val keyTableOffset = bb.int
      val dataTableOffset = bb.int
      val entryCount = bb.int
      for (i in 0 until entryCount.coerceAtMost(64)) {
        val entryPos = 20 + i * 16
        if (entryPos + 16 > bytes.size) break
        val keyOffset = bb.getShort(entryPos).toInt() and 0xFFFF
        val dataFmt = bb.getShort(entryPos + 2).toInt() and 0xFFFF
        val dataLen = bb.getInt(entryPos + 4)
        val dataOffset = bb.getInt(entryPos + 12)
        val keyStart = keyTableOffset + keyOffset
        val keyEnd = bytes.indexOfZero(keyStart)
        if (keyStart < bytes.size && keyEnd > keyStart) {
          val key = String(bytes, keyStart, keyEnd - keyStart, Charsets.UTF_8)
          if ((key == "SAVEDATA_TITLE" || key == "TITLE") && (dataFmt == 0x0204 || dataFmt == 0x0004)) {
            val valStart = dataTableOffset + dataOffset
            val valEnd = (valStart + dataLen).coerceAtMost(bytes.size)
            if (valStart in 0 until valEnd) {
              val raw = String(bytes, valStart, valEnd - valStart, Charsets.UTF_8)
              val clean = raw.trimEnd('\u0000').trim()
              if (clean.isNotEmpty()) return clean.lineSequence().first().take(48)
            }
          }
        }
      }
      null
    } catch (_: Exception) {
      null
    }
  }

  private fun ByteArray.indexOfZero(from: Int): Int {
    for (i in from until size) if (this[i].toInt() == 0) return i
    return size
  }
}
