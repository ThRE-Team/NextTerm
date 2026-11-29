/*
 * NextTerm - Integrated Root Terminal & Split File Manager
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps.term

import android.os.Build
import android.text.TextUtils
import android.webkit.MimeTypeMap
import androidx.compose.ui.graphics.Color
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

internal fun resolveDeviceCodename(): String {
    var dev = Build.DEVICE
    if (TextUtils.isEmpty(dev) || "unknown".equals(dev, ignoreCase = true)) {
        dev = Build.MODEL
    }
    if (TextUtils.isEmpty(dev)) {
        return "device"
    }
    return dev.trim().replace("\\s+".toRegex(), "_").lowercase(Locale.US)
}

internal fun stripOuterQuotes(s: String): String {
    if (s.length < 2) return s
    if ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'"))) {
        return s.substring(1, s.length - 1)
    }
    return s
}

internal fun isLongListingLine(s: String): Boolean {
    if (s.length < 12) return false
    val c0 = s[0]
    val c1 = s[1]
    val c2 = s[2]
    val c3 = s[3]
    val validType = c0 == 'd' || c0 == 'l' || c0 == '-' || c0 == 'c' || c0 == 'b' || c0 == 'p' || c0 == 's'
    val validPerm = (c1 == 'r' || c1 == '-') && (c2 == 'w' || c2 == '-') &&
        (c3 == 'x' || c3 == 's' || c3 == 'S' || c3 == 't' || c3 == 'T' || c3 == '-')
    return validType && validPerm && s.indexOf(' ') >= 10
}

internal fun isEditableTextFile(fileName: String): Boolean {
    val lower = fileName.lowercase(Locale.US)
    if (lower == ".allowlist" || lower == "config" || lower == "makefile" || lower == "kbuild") {
        return true
    }
    val textExtensions = listOf(
        ".sh", ".prop", ".json", ".conf", ".cfg", ".ini", ".rc",
        ".xml", ".yml", ".yaml", ".log", ".txt", ".md",
        ".c", ".cpp", ".h", ".java", ".kt", ".py", ".patch", ".diff"
    )
    return textExtensions.any { lower.endsWith(it) }
}

internal fun classifyFileStyle(
    rawName: String,
    isDir: Boolean,
    isLink: Boolean,
    isExec: Boolean
): Pair<Color, Boolean> {
    val name = rawName.trim().lowercase(Locale.US)
    if (isDir) return TermDirBlue to true
    if (isLink) return TermLinkCyan to true
    if (name.endsWith(".apk") || name.endsWith(".apks") || name.endsWith(".xapk") ||
        name.endsWith(".apkm") || name.endsWith(".zip") || name.endsWith(".tar") ||
        name.endsWith(".gz") || name.endsWith(".tgz") || name.endsWith(".xz") ||
        name.endsWith(".7z") || name.endsWith(".rar") || name.endsWith(".jar") ||
        name.endsWith(".img") || name.endsWith(".iso") || name.endsWith(".deb")
    ) {
        return TermArchiveRed to true
    }
    if (isExec || name.endsWith(".sh") || name.endsWith(".bin") || name.endsWith(".elf")) {
        return TermExecGreen to true
    }
    if (name.endsWith(".patch") || name.endsWith(".diff") || name.endsWith(".c") ||
        name.endsWith(".cpp") || name.endsWith(".h") || name.endsWith(".java") ||
        name.endsWith(".kt") || name.endsWith(".py") || name.endsWith(".js") ||
        name.endsWith(".rs") || name.endsWith(".go")
    ) {
        return TermCodeYellow to false
    }
    if (name.endsWith(".xml") || name.endsWith(".prop") || name.endsWith(".json") ||
        name.endsWith(".yml") || name.endsWith(".yaml") || name.endsWith(".conf") ||
        name.endsWith(".cfg") || name.endsWith(".ini") || name.endsWith(".rc")
    ) {
        return TermConfigOrange to false
    }
    if (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") ||
        name.endsWith(".webp") || name.endsWith(".gif") || name.endsWith(".mp4") ||
        name.endsWith(".mkv") || name.endsWith(".mp3") || name.endsWith(".ogg") ||
        name.endsWith(".wav") || name.endsWith(".flac")
    ) {
        return TermMediaMagenta to false
    }
    return TermTextLight to false
}

internal fun parseAnsiSgr(
    codeStr: String,
    currentColor: Color,
    currentBold: Boolean
): Pair<Color, Boolean> {
    var color = currentColor
    var bold = currentBold
    if (codeStr.isEmpty()) return TermTextLight to false
    for (part in codeStr.split(";")) {
        val code = part.toIntOrNull() ?: continue
        when (code) {
            0 -> {
                color = TermTextLight
                bold = false
            }
            1 -> bold = true
            22 -> bold = false
            30, 90 -> color = Color(0xFF6B7280)
            31, 91 -> color = TermArchiveRed
            32, 92 -> color = TermExecGreen
            33, 93 -> color = Color(0xFFEAB308)
            34, 94 -> color = TermDirBlue
            35, 95 -> color = TermMediaMagenta
            36, 96 -> color = TermLinkCyan
            37, 97, 39 -> color = TermTextLight
        }
    }
    return color to bold
}

internal fun getFileEmoji(fileName: String): String {
    val lower = fileName.lowercase(Locale.US)
    return when {
        lower.endsWith(".apk") || lower.endsWith(".apks") ||
            lower.endsWith(".xapk") || lower.endsWith(".apkm") -> "📦"
        lower.endsWith(".zip") || lower.endsWith(".tar") || lower.endsWith(".gz") ||
            lower.endsWith(".7z") || lower.endsWith(".rar") || lower.endsWith(".img") -> "🗜"
        lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
            lower.endsWith(".webp") || lower.endsWith(".gif") -> "🖼"
        lower.endsWith(".mp4") || lower.endsWith(".mkv") -> "🎬"
        lower.endsWith(".mp3") || lower.endsWith(".ogg") || lower.endsWith(".wav") ||
            lower.endsWith(".flac") -> "🎵"
        lower.endsWith(".sh") || lower.endsWith(".bin") || lower.endsWith(".elf") -> "⚙"
        lower.endsWith(".java") || lower.endsWith(".kt") || lower.endsWith(".c") ||
            lower.endsWith(".cpp") || lower.endsWith(".py") || lower.endsWith(".patch") -> "📝"
        else -> "📄"
    }
}

internal fun resolveMimeType(fileName: String): String {
    val lower = fileName.lowercase(Locale.US)
    val dot = lower.lastIndexOf('.')
    val ext = if (dot >= 0 && dot < lower.length - 1) lower.substring(dot + 1) else ""
    return when (ext) {
        "apk" -> "application/vnd.android.package-archive"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "mp4", "mkv" -> "video/mp4"
        "mp3", "ogg", "wav", "flac" -> "audio/*"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        "txt", "log", "c", "cpp", "h", "java", "kt", "py", "sh", "xml", "json", "prop", "patch", "conf", "ini" -> "text/plain"
        else -> {
            if (ext.isNotEmpty()) {
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            } else {
                "*/*"
            }
        }
    }
}

internal fun loadDirectoryEntries(path: String, isRootShell: Boolean): List<NextTermFmEntry> {
    val result = mutableListOf<NextTermFmEntry>()
    val dir = File(path)
    if (path == "/sdcard") {
        result.add(NextTermFmEntry("..", "/", isDir = true, isExec = false, isParentNav = true))
    } else {
        dir.parentFile?.let { parent ->
            result.add(NextTermFmEntry("..", parent.absolutePath, isDir = true, isExec = false, isParentNav = true))
        }
    }

    val dirs = mutableListOf<NextTermFmEntry>()
    val files = mutableListOf<NextTermFmEntry>()

    val children = dir.listFiles()
    if (children != null && children.isNotEmpty()) {
        for (f in children) {
            if (f.isDirectory) {
                dirs.add(NextTermFmEntry(f.name, f.absolutePath, isDir = true, isExec = false, isParentNav = false))
            } else {
                files.add(NextTermFmEntry(f.name, f.absolutePath, isDir = false, isExec = f.canExecute(), isParentNav = false))
            }
        }
    } else if (isRootShell) {
        var p: Process? = null
        var br: BufferedReader? = null
        try {
            val listTarget = if (path == "/") "/" else "${path.trimEnd('/')}/"
            val quoted = "'" + listTarget.replace("'", "'\\''") + "'"
            p = ProcessBuilder("su", "-c", "ls -1Ap $quoted").redirectErrorStream(true).start()
            br = BufferedReader(InputStreamReader(p.inputStream, "UTF-8"))
            var line: String?
            while (br.readLine().also { line = it } != null) {
                val t = line?.trim().orEmpty()
                if (t.isEmpty() || t == "." || t == ".." || t == "./" || t == "../" || t.startsWith("ls:")) continue
                val isDir = t.endsWith("/")
                val clean = if (isDir) t.dropLast(1) else t
                val full = if (path == "/") "/$clean" else "${path.trimEnd('/')}/$clean"
                if (isDir) {
                    dirs.add(NextTermFmEntry(clean, full, isDir = true, isExec = false, isParentNav = false))
                } else {
                    files.add(NextTermFmEntry(clean, full, isDir = false, isExec = false, isParentNav = false))
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                br?.close()
            } catch (_: Exception) {
            }
            p?.destroy()
        }
    }

    dirs.sortBy { it.name.lowercase(Locale.US) }
    files.sortBy { it.name.lowercase(Locale.US) }
    result.addAll(dirs)
    result.addAll(files)
    return result
}

internal fun extractZipToFolder(entry: NextTermFmEntry, parentDir: String, isRootShell: Boolean): String? {
    val baseName = entry.name.substringBeforeLast('.', entry.name).ifEmpty { "extracted" }
    var targetFolder = File(parentDir, baseName)
    var counter = 1
    while (targetFolder.exists()) {
        targetFolder = File(parentDir, "${baseName}_$counter")
        counter++
    }

    val directOk = runCatching {
        if (!targetFolder.mkdirs()) return@runCatching false
        ZipInputStream(File(entry.fullPath).inputStream().buffered()).use { zis ->
            val destCanonical = targetFolder.canonicalPath + File.separator
            var zipEntry = zis.nextEntry
            while (zipEntry != null) {
                val outFile = File(targetFolder, zipEntry.name)
                if (!outFile.canonicalPath.startsWith(destCanonical)) {
                    throw SecurityException("Invalid zip entry path: ${zipEntry.name}")
                }
                if (zipEntry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().buffered().use { out ->
                        zis.copyTo(out)
                    }
                }
                zis.closeEntry()
                zipEntry = zis.nextEntry
            }
        }
        true
    }.getOrDefault(false)

    if (directOk) return targetFolder.absolutePath

    if (isRootShell) {
        val qZip = "'" + entry.fullPath.replace("'", "'\\''") + "'"
        val qDest = "'" + targetFolder.absolutePath.replace("'", "'\\''") + "'"
        val ok = runRootCmd("mkdir -p $qDest && unzip -oq $qZip -d $qDest")
        if (ok) return targetFolder.absolutePath
    }
    return null
}

internal fun createNewEntry(parentDir: String, name: String, isFolder: Boolean, isRootShell: Boolean): Boolean {
    val target = File(parentDir, name)
    if (isFolder) {
        if (target.mkdirs()) return true
    } else {
        if (runCatching { target.createNewFile() }.getOrDefault(false)) return true
    }
    if (isRootShell) {
        val qPath = "'" + target.absolutePath.replace("'", "'\\''") + "'"
        return runRootCmd(if (isFolder) "mkdir -p $qPath" else "touch $qPath")
    }
    return false
}

internal fun chmodEntry(path: String, mode: String, isRootShell: Boolean): Boolean {
    val qPath = "'" + path.replace("'", "'\\''") + "'"
    if (isRootShell) {
        return runRootCmd("chmod $mode $qPath")
    }
    return runCatching {
        ProcessBuilder("chmod", mode, path).start().waitFor() == 0
    }.getOrDefault(false)
}

internal fun renameOrMoveEntry(entry: NextTermFmEntry, newName: String, isRootShell: Boolean): Boolean {
    val oldFile = File(entry.fullPath)
    val parent = oldFile.parentFile ?: return false
    val newFile = File(parent, newName)
    if (oldFile.renameTo(newFile)) return true
    if (isRootShell) {
        val qOld = "'" + entry.fullPath.replace("'", "'\\''") + "'"
        val qNew = "'" + newFile.absolutePath.replace("'", "'\\''") + "'"
        return runRootCmd("mv $qOld $qNew")
    }
    return false
}

internal fun deleteEntry(entry: NextTermFmEntry, isRootShell: Boolean): Boolean {
    val target = File(entry.fullPath)
    if (target.exists() && target.deleteRecursively()) return true
    if (isRootShell) {
        val qTarget = "'" + entry.fullPath.replace("'", "'\\''") + "'"
        return runRootCmd("rm -rf $qTarget")
    }
    return false
}

internal fun readTextFileContent(path: String, isRootShell: Boolean): String? {
    val file = File(path)
    if (file.exists() && file.canRead() && file.length() <= 512 * 1024) {
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }
    if (isRootShell) {
        val qPath = "'" + path.replace("'", "'\\''") + "'"
        return runRootOutput("head -c 524288 $qPath")
    }
    return null
}

internal fun writeTextFileContent(path: String, content: String, isRootShell: Boolean): Boolean {
    val file = File(path)
    if (file.exists() && file.canWrite()) {
        val directOk = runCatching {
            file.writeText(content, Charsets.UTF_8)
            true
        }.getOrDefault(false)
        if (directOk) return true
    }
    if (isRootShell) {
        val qPath = "'" + path.replace("'", "'\\''") + "'"
        var p: Process? = null
        return try {
            p = ProcessBuilder("su", "-c", "cat > $qPath").redirectErrorStream(true).start()
            p.outputStream.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            p.waitFor() == 0
        } catch (_: Exception) {
            false
        } finally {
            p?.destroy()
        }
    }
    return false
}

internal fun exportTextToNextTermDir(prefix: String, content: String, isRootShell: Boolean): String? {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val fileName = "${prefix}_$stamp.txt"
    val folder = File(NEXTTERM_DIR)
    if (!folder.exists()) {
        folder.mkdirs()
    }
    val outFile = File(folder, fileName)
    val directOk = runCatching {
        outFile.writeText(content, Charsets.UTF_8)
        outFile.exists()
    }.getOrDefault(false)
    if (directOk) return outFile.absolutePath

    if (isRootShell) {
        runRootCmd("mkdir -p '$NEXTTERM_DIR'")
        if (writeTextFileContent(outFile.absolutePath, content, true)) {
            return outFile.absolutePath
        }
    }
    return null
}

internal fun resolveFlashImageRequest(entry: NextTermFmEntry, partitionType: String): FlashImageRequest? {
    val safePartition = when (partitionType.lowercase(Locale.US)) {
        "boot" -> "boot"
        "recovery" -> "recovery"
        else -> return null
    }
    val slotSuffix = runRootOutput("getprop ro.boot.slot_suffix")?.trim().orEmpty()
    val candidates = buildList {
        if (slotSuffix.isNotEmpty()) {
            add("/dev/block/by-name/${safePartition}$slotSuffix")
            add("/dev/block/bootdevice/by-name/${safePartition}$slotSuffix")
        }
        add("/dev/block/by-name/$safePartition")
        add("/dev/block/bootdevice/by-name/$safePartition")
    }

    var resolvedBlock: String? = null
    for (candidate in candidates) {
        val qCand = "'" + candidate.replace("'", "'\\''") + "'"
        if (runRootCmd("[ -e $qCand ]")) {
            resolvedBlock = candidate
            break
        }
    }
    if (resolvedBlock == null) return null

    val qImg = "'" + entry.fullPath.replace("'", "'\\''") + "'"
    val qBlock = "'" + resolvedBlock.replace("'", "'\\''") + "'"
    val imgSize = runRootOutput("stat -c %s $qImg 2>/dev/null || wc -c < $qImg")?.trim()?.toLongOrNull()
        ?: File(entry.fullPath).length()
    val blockSize = runRootOutput("blockdev --getsize64 $qBlock 2>/dev/null")?.trim()?.toLongOrNull() ?: 0L

    return FlashImageRequest(
        entry = entry,
        partitionType = safePartition,
        targetBlockPath = resolvedBlock,
        slotSuffix = slotSuffix,
        imageSizeBytes = imgSize,
        blockSizeBytes = blockSize
    )
}

internal fun executeImageFlash(req: FlashImageRequest, backupFirst: Boolean): String {
    val qImg = "'" + req.entry.fullPath.replace("'", "'\\''") + "'"
    val qBlock = "'" + req.targetBlockPath.replace("'", "'\\''") + "'"
    val logBuilder = StringBuilder()

    if (backupFirst) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val backupName = "backup_${req.partitionType}${req.slotSuffix}_$stamp.img"
        val backupPath = "$NEXTTERM_DIR/$backupName"
        val qBackup = "'" + backupPath.replace("'", "'\\''") + "'"
        runRootCmd("mkdir -p '$NEXTTERM_DIR'")
        val backupOk = runRootCmd("dd if=$qBlock of=$qBackup bs=4096 conv=fsync")
        if (!backupOk) {
            return "[FLASH ABORTED] Failed to backup ${req.partitionType} partition to $backupPath"
        }
        logBuilder.append("[BACKUP OK] Saved to $backupPath\n")
    }

    val flashOk = runRootCmd("dd if=$qImg of=$qBlock bs=4096 conv=fsync")
    if (flashOk) {
        logBuilder.append("[FLASH SUCCESS] ${req.entry.name} -> ${req.targetBlockPath}")
    } else {
        logBuilder.append("[FLASH FAILED] Could not write ${req.entry.name} to ${req.targetBlockPath}")
    }
    return logBuilder.toString()
}

internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

internal fun runRootCmd(cmd: String): Boolean {
    var p: Process? = null
    return try {
        p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        p.waitFor() == 0
    } catch (_: Exception) {
        false
    } finally {
        p?.destroy()
    }
}

internal fun runRootOutput(cmd: String): String? {
    var p: Process? = null
    return try {
        p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        if (p.waitFor() == 0) out else null
    } catch (_: Exception) {
        null
    } finally {
        p?.destroy()
    }
}
