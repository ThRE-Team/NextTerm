/*
 * NextTerm - Qualcomm EDL (qdl) Flashtool Screen
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private const val QDL_ASSET_PATH = "bin/qdl"
private const val QDL_HOST_BIN_DIR = "host_bin"
private const val QDL_KSU_BIN_PATH = "/data/adb/ksu/bin/qdl"
private const val QDL_WORK_DIR = "/data/local/tmp/thre_qdl_work"

private enum class QdlStorageType(val flag: String, val label: String) {
    UFS("ufs", "UFS"),
    EMMC("emmc", "eMMC"),
    NAND("nand", "NAND")
}

private data class QdlTargetFile(
    val name: String,
    val fullPath: String,
    val sizeBytes: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QdlFlashtoolScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    var resolvedBinPath by remember { mutableStateOf<String?>(null) }
    val isBinReady = resolvedBinPath != null
    var hasBundledAsset by remember { mutableStateOf(false) }
    var isPreparingBin by remember { mutableStateOf(false) }
    var edlDeviceInfo by remember { mutableStateOf<String?>(null) }
    var isScanningUsb by remember { mutableStateOf(false) }
    var isFlashing by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    // Official qdl binary flags:
    // qdl [--debug] [--storage <emmc|nand|ufs>] [--finalize-provisioning] [--include <PATH>] <prog.mbn> [<program> <patch> ...]
    var storageType by remember { mutableStateOf(QdlStorageType.UFS) }
    var debugVerbose by remember { mutableStateOf(false) }
    var finalizeProvisioning by remember { mutableStateOf(false) }
    var firmwareFolderPath by remember { mutableStateOf("/sdcard/Download/firmware") }

    // Selected Files
    var programmerFile by remember { mutableStateOf<QdlTargetFile?>(null) }
    var xmlFiles by remember { mutableStateOf<List<QdlTargetFile>>(emptyList()) }

    // Console & Confirmation
    var consoleLog by remember {
        mutableStateOf("Ready. Connect target device in EDL mode (05c6:9008) via USB OTG.\n")
    }
    var showConfirmFlashDialog by remember { mutableStateOf(false) }

    fun appendLog(line: String) {
        consoleLog += if (consoleLog.endsWith("\n") || consoleLog.isEmpty()) "$line\n" else "\n$line\n"
    }

    fun checkEnvironment(autoInstallIfMissing: Boolean = false) {
        scope.launch {
            isScanningUsb = true
            val bundledExists = withContext(Dispatchers.IO) { hasBundledQdlAsset(context) }
            hasBundledAsset = bundledExists

            var binPath = withContext(Dispatchers.IO) { resolveExistingQdlBinary(context) }

            if (binPath == null && autoInstallIfMissing && bundledExists) {
                isPreparingBin = true
                appendLog("[INIT] qdl binary not found. Extracting to host_bin...")
                val extracted = withContext(Dispatchers.IO) { extractQdlToHostBin(context) }
                if (extracted != null) {
                    appendLog("[OK] qdl binary prepared.")
                    binPath = extracted.absolutePath
                } else {
                    appendLog("[ERR] Failed to extract qdl binary from assets.")
                }
                isPreparingBin = false
            }

            val usbStatus = withContext(Dispatchers.IO) {
                runQdlRootOutput(
                    "grep -rn '05c6' /sys/bus/usb/devices/*/idVendor 2>/dev/null | while read f; do " +
                        "dir=\$(dirname \"\$f\"); " +
                        "pid=\$(cat \"\$dir/idProduct\" 2>/dev/null); " +
                        "prod=\$(cat \"\$dir/product\" 2>/dev/null); " +
                        "echo \"05c6:\$pid (\$prod)\"; " +
                    "done"
                ).trim().ifBlank { null }
            }

            resolvedBinPath = binPath
            edlDeviceInfo = usbStatus
            isScanningUsb = false
        }
    }

    fun autoScanFirmwareFolder() {
        val dirPath = firmwareFolderPath.trim().trimEnd('/')
        if (dirPath.isEmpty()) {
            Toast.makeText(context, "Please enter the firmware folder path first", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            appendLog("[SCAN] Scanning folder: $dirPath")
            val (foundProg, foundXmls, exists) = withContext(Dispatchers.IO) {
                val dirExists = runQdlRootBool("[ -d '${shellQuoteSingle(dirPath)}' ]")
                if (!dirExists) return@withContext Triple(null, emptyList(), false)

                val listing = runQdlRootOutput(
                    "for f in '${shellQuoteSingle(dirPath)}'/*; do " +
                        "[ -f \"\$f\" ] || continue; " +
                        "sz=\$(wc -c < \"\$f\" 2>/dev/null | tr -d ' '); " +
                        "printf '%s\\t%s\\n' \"\$(basename \"\$f\")\" \"\${sz:-0}\"; " +
                    "done"
                )
                var prog: QdlTargetFile? = null
                val xmls = mutableListOf<QdlTargetFile>()

                listing.lines().forEach { line ->
                    val parts = line.split('\t')
                    if (parts.size >= 2) {
                        val name = parts[0].trim()
                        val lower = name.lowercase(Locale.US)
                        val size = parts[1].trim().toLongOrNull() ?: 0L
                        val full = "$dirPath/$name"

                        if (prog == null && (lower.endsWith(".elf") || lower.endsWith(".mbn")) &&
                            (lower.contains("prog") || lower.contains("firehose"))
                        ) {
                            prog = QdlTargetFile(name, full, size)
                        } else if (lower.endsWith(".xml") &&
                            (lower.startsWith("rawprogram") || lower.startsWith("patch"))
                        ) {
                            xmls.add(QdlTargetFile(name, full, size))
                        }
                    }
                }
                val sortedXmls = xmls.sortedWith(
                    compareBy({ !it.name.lowercase(Locale.US).startsWith("rawprogram") }, { it.name })
                )
                Triple(prog, sortedXmls, true)
            }

            if (!exists) {
                appendLog("[ERR] Folder not found: $dirPath")
                Toast.makeText(context, "Folder not found", Toast.LENGTH_SHORT).show()
                return@launch
            }

            if (foundProg != null) {
                programmerFile = foundProg
                appendLog("[OK] Programmer: ${foundProg.name} (${foundProg.sizeBytes / 1024} KB)")
            } else {
                appendLog("[WARN] No prog_firehose (*.elf / *.mbn) found in this folder.")
            }

            xmlFiles = foundXmls
            if (foundXmls.isNotEmpty()) {
                appendLog("[OK] Found ${foundXmls.size} XML file(s) (${foundXmls.joinToString(", ") { it.name }})")
            } else {
                appendLog("[WARN] No rawprogram*.xml / patch*.xml found.")
            }
        }
    }

    LaunchedEffect(Unit) {
        checkEnvironment(autoInstallIfMissing = true)
    }

    // Manual Programmer Picker (.mbn / .elf)
    val programmerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            appendLog("[STAGE] Staging Firehose programmer...")
            val staged = withContext(Dispatchers.IO) { stageUriToWorkDir(context, uri) }
            if (staged != null) {
                programmerFile = staged
                appendLog("[OK] Programmer: ${staged.name} (${staged.sizeBytes / 1024} KB)")
            } else {
                appendLog("[ERR] Failed to stage programmer file.")
            }
        }
    }

    // Manual XML Picker (rawprogram*.xml & patch*.xml)
    val xmlPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            appendLog("[STAGE] Staging ${uris.size} XML file(s)...")
            val stagedList = withContext(Dispatchers.IO) {
                uris.mapNotNull { stageUriToWorkDir(context, it) }
            }
            if (stagedList.isNotEmpty()) {
                xmlFiles = stagedList.sortedWith(
                    compareBy({ !it.name.lowercase(Locale.US).startsWith("rawprogram") }, { it.name })
                )
                appendLog("[OK] ${xmlFiles.size} XML file(s) loaded.")
            }
        }
    }

    // Confirmation Dialog Before EDL Flashing
    if (showConfirmFlashDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmFlashDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Confirm EDL Flash", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "This operation will write directly via the Qualcomm Firehose protocol (--storage ${storageType.flag}). Ensure a stable OTG cable and sufficient battery level.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Programmer: ${programmerFile?.name ?: "-"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (xmlFiles.isEmpty()) {
                            "XML: (None — loading programmer only)"
                        } else {
                            "XML (${xmlFiles.size}): ${xmlFiles.joinToString(", ") { it.name }}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Include Dir: ${firmwareFolderPath.ifBlank { "-" }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                    if (finalizeProvisioning) {
                        Text(
                            text = "WARNING: --finalize-provisioning is enabled (for new/blank UFS chips only)!",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmFlashDialog = false
                        val prog = programmerFile ?: return@TextButton
                        val binPath = resolvedBinPath ?: return@TextButton

                        isFlashing = true
                        activeJob = scope.launch {
                            appendLog("\n=== STARTING QDL PROCESS ===")
                            withContext(Dispatchers.IO) {
                                executeQdlStream(
                                    binPath = binPath,
                                    programmerPath = prog.fullPath,
                                    xmlPaths = xmlFiles.map { it.fullPath },
                                    storage = storageType.flag,
                                    includeDir = firmwareFolderPath.trim(),
                                    finalizeProvisioning = finalizeProvisioning,
                                    verbose = debugVerbose,
                                    onLine = { line ->
                                        scope.launch(Dispatchers.Main) {
                                            appendLog(line)
                                        }
                                    }
                                )
                            }
                            isFlashing = false
                            appendLog("=== PROCESS COMPLETED ===")
                        }
                    }
                ) {
                    Text("RUN QDL", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmFlashDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "QDL Flashtool",
                    subtitle = "Qualcomm EDL (9008) Host",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { checkEnvironment(autoInstallIfMissing = true) },
                            enabled = !isScanningUsb && !isPreparingBin && !isFlashing,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Usb,
                                contentDescription = "Scan EDL USB",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Binary Status & EDL 9008 Device Detection
                item(key = "status_card") {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "EDL Host Status",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = edlDeviceInfo ?: "No 05c6:9008 device detected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (edlDeviceInfo != null) ThreAccentMint else subTint
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (isBinReady || isPreparingBin) {
                                        ThreAccentMint.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Text(
                                        text = when {
                                            isPreparingBin -> "Preparing..."
                                            isBinReady -> "qdl Ready"
                                            else -> "qdl Missing"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBinReady || isPreparingBin) ThreAccentMint else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (!isBinReady && !isPreparingBin) {
                                OutlinedButton(
                                    onClick = { checkEnvironment(autoInstallIfMissing = true) },
                                    enabled = hasBundledAsset,
                                    shape = RoundedCornerShape(14.dp),
                                    border = cardBorder ?: ButtonDefaults.outlinedButtonBorder(enabled = hasBundledAsset),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Build,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (hasBundledAsset) {
                                            "Prepare qdl"
                                        } else {
                                            "No Bundled qdl Asset"
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Storage Type Selection (--storage <emmc|nand|ufs>)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QdlStorageType.entries.forEach { type ->
                                    FilterChip(
                                        selected = storageType == type,
                                        onClick = { if (!isFlashing) storageType = type },
                                        shape = CircleShape,
                                        label = {
                                            Text(
                                                text = type.label,
                                                fontWeight = if (storageType == type) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Firmware Folder, Firehose Programmer & XML Selection
                item(key = "files_card") {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Firmware & Firehose",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )

                            // Image File Directory (--include <PATH>) + Auto-Scan Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = firmwareFolderPath,
                                    onValueChange = { firmwareFolderPath = it },
                                    enabled = !isFlashing,
                                    singleLine = true,
                                    label = { Text("Firmware Folder (--include)") },
                                    placeholder = { Text("/sdcard/Download/firmware/images") },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )

                                FilledTonalIconButton(
                                    onClick = { autoScanFirmwareFolder() },
                                    enabled = !isFlashing,
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FolderOpen,
                                        contentDescription = "Auto-scan Folder"
                                    )
                                }
                            }

                            // Programmer (<prog.mbn> / .elf)
                            OutlinedButton(
                                onClick = { programmerPicker.launch(arrayOf("*/*")) },
                                enabled = !isFlashing,
                                shape = RoundedCornerShape(14.dp),
                                border = cardBorder ?: ButtonDefaults.outlinedButtonBorder(enabled = !isFlashing),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = programmerFile?.name ?: "Select Firehose Programmer (.mbn / .elf)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Rawprogram & Patch XML ([<program> <patch> ...])
                            OutlinedButton(
                                onClick = { xmlPicker.launch(arrayOf("text/xml", "application/xml", "*/*")) },
                                enabled = !isFlashing,
                                shape = RoundedCornerShape(14.dp),
                                border = cardBorder ?: ButtonDefaults.outlinedButtonBorder(enabled = !isFlashing),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (xmlFiles.isEmpty()) {
                                        "Select rawprogram*.xml & patch*.xml (Optional)"
                                    } else {
                                        "Selected XML (${xmlFiles.size} file(s))"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (xmlFiles.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = xmlFiles.joinToString(" • ") { it.name },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = ThreAccentBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { xmlFiles = emptyList() },
                                        enabled = !isFlashing,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear XML",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            // Switch --debug
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Debug Verbose Output (--debug)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentTint,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = debugVerbose,
                                    onCheckedChange = { debugVerbose = it },
                                    enabled = !isFlashing
                                )
                            }

                            // Switch --finalize-provisioning
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Finalize Provisioning (--finalize-provisioning)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "Only for configuring LUNs on new/blank UFS chips",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subTint
                                    )
                                }
                                Switch(
                                    checked = finalizeProvisioning,
                                    onCheckedChange = { finalizeProvisioning = it },
                                    enabled = !isFlashing
                                )
                            }

                            // Execute / Stop Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showConfirmFlashDialog = true },
                                    enabled = !isFlashing && !isPreparingBin && isBinReady && programmerFile != null,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start EDL Flash", fontWeight = FontWeight.Bold)
                                }

                                if (isFlashing) {
                                    OutlinedButton(
                                        onClick = {
                                            activeJob?.cancel()
                                            scope.launch(Dispatchers.IO) {
                                                runQdlRootBool("pkill -9 qdl")
                                            }
                                            isFlashing = false
                                            appendLog("[ABORTED] qdl process forcibly terminated.")
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        )
                                    ) {
                                        Text("Stop")
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Live Console Output
                item(key = "console_card") {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "QDL Console Output",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("qdl_log", consoleLog))
                                            Toast.makeText(context, "Log copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Log", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { consoleLog = "" },
                                        enabled = !isFlashing,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear Log", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF101318),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp, max = 320.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = consoleLog,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF4CE0B3)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shellQuoteSingle(value: String): String = value.replace("'", "'\\''")

private fun hasBundledQdlAsset(context: Context): Boolean {
    return runCatching {
        context.assets.list("bin")?.contains("qdl") == true
    }.getOrDefault(false)
}

private fun resolveExistingQdlBinary(context: Context): String? {
    val hostBinFile = File(File(context.filesDir, QDL_HOST_BIN_DIR), "qdl")
    if (hostBinFile.exists() && hostBinFile.length() > 0L) {
        if (!hostBinFile.canExecute()) {
            hostBinFile.setExecutable(true, false)
        }
        return hostBinFile.absolutePath
    }
    if (runQdlRootBool("[ -x '$QDL_KSU_BIN_PATH' ]")) {
        return QDL_KSU_BIN_PATH
    }
    return null
}

private fun extractQdlToHostBin(context: Context): File? {
    return runCatching {
        val binDir = File(context.filesDir, QDL_HOST_BIN_DIR).apply { mkdirs() }
        val targetFile = File(binDir, "qdl")
        val tmpFile = File(binDir, "qdl.tmp")
        context.assets.open(QDL_ASSET_PATH).use { input ->
            FileOutputStream(tmpFile).use { output ->
                input.copyTo(output)
            }
        }
        if (targetFile.exists()) targetFile.delete()
        if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
        }
        targetFile.setReadable(true, false)
        targetFile.setExecutable(true, false)
        targetFile
    }.getOrNull()
}

private fun stageUriToWorkDir(context: Context, uri: Uri): QdlTargetFile? {
    return runCatching {
        val displayName = context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "qdl_file_${System.currentTimeMillis()}"

        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val tempFile = File(context.cacheDir, safeName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null

        val targetPath = "$QDL_WORK_DIR/$safeName"
        val copied = runQdlRootBool(
            "mkdir -p '$QDL_WORK_DIR' && cp '${shellQuoteSingle(tempFile.absolutePath)}' '${shellQuoteSingle(targetPath)}' && chmod 0644 '${shellQuoteSingle(targetPath)}'"
        )
        tempFile.delete()
        if (!copied) return null

        QdlTargetFile(
            name = safeName,
            fullPath = targetPath,
            sizeBytes = runQdlRootOutput("wc -c < '${shellQuoteSingle(targetPath)}'").trim().toLongOrNull() ?: 0L
        )
    }.getOrNull()
}

private fun executeQdlStream(
    binPath: String,
    programmerPath: String,
    xmlPaths: List<String>,
    storage: String,
    includeDir: String,
    finalizeProvisioning: Boolean,
    verbose: Boolean,
    onLine: (String) -> Unit
) {
    // Official format:
    // qdl [--debug] [--storage <emmc|nand|ufs>] [--finalize-provisioning] [--include <PATH>] <prog.mbn> [<program> <patch> ...]
    val args = buildList {
        if (verbose) add("--debug")
        add("--storage")
        add(storage)
        if (finalizeProvisioning) add("--finalize-provisioning")
        if (includeDir.isNotEmpty()) {
            add("--include")
            add("'${shellQuoteSingle(includeDir)}'")
        }
        add("'${shellQuoteSingle(programmerPath)}'")
        xmlPaths.forEach { add("'${shellQuoteSingle(it)}'") }
    }
    val fullCmd = "'${shellQuoteSingle(binPath)}' ${args.joinToString(" ")}"
    onLine("$ qdl ${args.joinToString(" ")}")

    runCatching {
        val proc = ProcessBuilder("su", "-c", fullCmd)
            .redirectErrorStream(true)
            .start()
        proc.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { onLine(it) }
        }
        val code = proc.waitFor()
        onLine("[EXIT CODE: $code]")
    }.onFailure { err ->
        onLine("[EXCEPTION] ${err.message}")
    }
}

private fun runQdlRootBool(cmd: String): Boolean {
    return runCatching {
        ProcessBuilder("su", "-c", cmd).start().waitFor() == 0
    }.getOrDefault(false)
}

private fun runQdlRootOutput(cmd: String): String {
    return runCatching {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        p.waitFor()
        out
    }.getOrDefault("")
}
