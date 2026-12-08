/*
 * NextTerm - Aria2c Multi-Protocol Download Manager Screen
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
import kotlin.math.roundToInt

private const val ARIA2_ASSET_DIR = "bin"
private const val ARIA2_KSU_BIN_DIR = "/data/adb/ksu/bin"
private const val ARIA2_WORK_DIR = "/data/local/tmp/thre_aria2_work"

private enum class Aria2InputMode(val label: String) {
    URL("URL / Magnet"),
    TORRENT("Torrent / Metalink"),
    URI_LIST("URI List (-i)")
}

private data class Aria2HostEnv(
    val binPath: String?,
    val versionLine: String,
    val hasBundledAssets: Boolean,
    val hasRoot: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Aria2cScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    // Binary & Execution State
    var resolvedBinPath by remember { mutableStateOf<String?>(null) }
    var aria2Version by remember { mutableStateOf("Checking binary environment...") }
    var hasBundledAssets by remember { mutableStateOf(false) }
    var hasRootAccess by remember { mutableStateOf(false) }
    var isPreparingBin by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    // Input Target State
    var inputMode by remember { mutableStateOf(Aria2InputMode.URL) }
    var urlInput by remember { mutableStateOf("") }
    var stagedFilePath by remember { mutableStateOf<String?>(null) }
    var stagedFileName by remember { mutableStateOf<String?>(null) }

    // Output & Connection Parameters
    var downloadDir by remember { mutableStateOf("/sdcard/Download") }
    var customFileName by remember { mutableStateOf("") }
    var maxConnections by remember { mutableFloatStateOf(8f) }
    var splitCount by remember { mutableFloatStateOf(8f) }
    var continueDownload by remember { mutableStateOf(true) }
    var checkCertificate by remember { mutableStateOf(true) }
    var zeroSeedTime by remember { mutableStateOf(true) }
    var extraArgs by remember { mutableStateOf("") }

    // Console Log State
    var consoleLog by remember {
        mutableStateOf("Ready. Enter a URL, magnet link, or select a torrent/metalink file.\n")
    }

    fun appendLog(line: String) {
        consoleLog += if (consoleLog.endsWith("\n") || consoleLog.isEmpty()) "$line\n" else "\n$line\n"
    }

    fun syncEnvironment(autoInstallIfMissing: Boolean = false) {
        scope.launch {
            isPreparingBin = true
            var env = withContext(Dispatchers.IO) { probeAria2HostEnvironment(context) }

            if (env.binPath == null && autoInstallIfMissing && env.hasBundledAssets) {
                appendLog("[INIT] aria2c binary not found. Auto-installing from bundled assets...")
                val installed = withContext(Dispatchers.IO) {
                    prepareAria2Binaries(context, preferRootDir = env.hasRoot)
                }
                if (installed) {
                    appendLog("[OK] aria2c binaries prepared successfully.")
                    env = withContext(Dispatchers.IO) { probeAria2HostEnvironment(context) }
                } else {
                    appendLog("[ERR] Failed to extract bundled aria2c binaries.")
                }
            }

            resolvedBinPath = env.binPath
            aria2Version = env.versionLine
            hasBundledAssets = env.hasBundledAssets
            hasRootAccess = env.hasRoot
            isPreparingBin = false
        }
    }

    LaunchedEffect(Unit) {
        syncEnvironment(autoInstallIfMissing = true)
    }

    // Document Picker for .torrent, .meta4, .metalink, or .txt URI list
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            appendLog("[STAGE] Staging selected file...")
            val staged = withContext(Dispatchers.IO) {
                stageAria2Uri(context, uri, useRoot = hasRootAccess)
            }
            if (staged != null) {
                stagedFileName = staged.first
                stagedFilePath = staged.second
                appendLog("[OK] Loaded: ${staged.first}")
            } else {
                appendLog("[ERR] Failed to stage selected file.")
            }
        }
    }

    val canStart = !isDownloading && !isPreparingBin && resolvedBinPath != null && downloadDir.isNotBlank() && when (inputMode) {
        Aria2InputMode.URL -> urlInput.isNotBlank()
        Aria2InputMode.TORRENT, Aria2InputMode.URI_LIST -> !stagedFilePath.isNullOrBlank()
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Aria2c Downloader",
                    subtitle = "Multi-Protocol CLI Download Engine",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { syncEnvironment(autoInstallIfMissing = false) },
                            enabled = !isPreparingBin && !isDownloading,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Binary Status",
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
                // 1. Engine Status & Source Mode Card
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
                                        text = "Aria2c Engine Status",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = aria2Version,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (resolvedBinPath != null) ThreAccentMint else subTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (resolvedBinPath != null) {
                                        Text(
                                            text = resolvedBinPath!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = subTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (resolvedBinPath != null) {
                                        ThreAccentMint.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Text(
                                        text = when {
                                            isPreparingBin -> "Preparing..."
                                            resolvedBinPath != null -> "Ready"
                                            else -> "Missing"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (resolvedBinPath != null || isPreparingBin) {
                                            ThreAccentMint
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Manual fallback button if binary is still missing (e.g. after manual clear)
                            if (resolvedBinPath == null && !isPreparingBin) {
                                OutlinedButton(
                                    onClick = { syncEnvironment(autoInstallIfMissing = true) },
                                    enabled = hasBundledAssets,
                                    shape = RoundedCornerShape(14.dp),
                                    border = cardBorder ?: ButtonDefaults.outlinedButtonBorder(enabled = hasBundledAssets),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Build,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (hasBundledAssets) {
                                            "Prepare Aria2c Binary"
                                        } else {
                                            "No Bundled Assets (Import via FE Binary)"
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Aria2InputMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = inputMode == mode,
                                        onClick = { if (!isDownloading) inputMode = mode },
                                        shape = CircleShape,
                                        label = {
                                            Text(
                                                text = mode.label,
                                                fontWeight = if (inputMode == mode) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Download Source & Destination Card
                item(key = "source_card") {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Download Target",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )

                                if (inputMode == Aria2InputMode.URL) {
                                    TextButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clipText = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                            if (!clipText.isNullOrEmpty()) {
                                                urlInput = if (urlInput.isBlank()) clipText else "$urlInput\n$clipText"
                                            } else {
                                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        enabled = !isDownloading,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentPaste,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Paste URL", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            when (inputMode) {
                                Aria2InputMode.URL -> {
                                    OutlinedTextField(
                                        value = urlInput,
                                        onValueChange = { urlInput = it },
                                        enabled = !isDownloading,
                                        minLines = 2,
                                        maxLines = 4,
                                        label = { Text("HTTP / HTTPS / FTP / SFTP / Magnet URL(s)") },
                                        placeholder = { Text("https://example.com/archive.zip") },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Aria2InputMode.TORRENT, Aria2InputMode.URI_LIST -> {
                                    OutlinedButton(
                                        onClick = { filePicker.launch(arrayOf("*/*")) },
                                        enabled = !isDownloading,
                                        shape = RoundedCornerShape(14.dp),
                                        border = cardBorder ?: ButtonDefaults.outlinedButtonBorder(enabled = !isDownloading),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FolderOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stagedFileName ?: if (inputMode == Aria2InputMode.TORRENT) {
                                                "Select .torrent / .meta4 / .metalink File"
                                            } else {
                                                "Select Text File Containing URLs (-i)"
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = downloadDir,
                                onValueChange = { downloadDir = it },
                                enabled = !isDownloading,
                                singleLine = true,
                                label = { Text("Output Directory (-d)") },
                                placeholder = { Text("/sdcard/Download") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (inputMode == Aria2InputMode.URL) {
                                OutlinedTextField(
                                    value = customFileName,
                                    onValueChange = { customFileName = it },
                                    enabled = !isDownloading,
                                    singleLine = true,
                                    label = { Text("Output File Name (-o, Optional)") },
                                    placeholder = { Text("Leave blank to use remote filename") },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // 3. Connection & Engine Options Card
                item(key = "options_card") {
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
                            Text(
                                text = "Transfer & Engine Options",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Max Connections Per Server (-x)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "${maxConnections.roundToInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ThreAccentBlue
                                    )
                                }
                                Slider(
                                    value = maxConnections,
                                    onValueChange = { maxConnections = it },
                                    valueRange = 1f..16f,
                                    steps = 14,
                                    enabled = !isDownloading
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "File Split Segments (-s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "${splitCount.roundToInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ThreAccentBlue
                                    )
                                }
                                Slider(
                                    value = splitCount,
                                    onValueChange = { splitCount = it },
                                    valueRange = 1f..16f,
                                    steps = 14,
                                    enabled = !isDownloading
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Resume Partial Downloads (-c)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentTint,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = continueDownload,
                                    onCheckedChange = { continueDownload = it },
                                    enabled = !isDownloading
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Verify SSL/TLS Certificates",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "Disable only for self-signed or expired hosts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subTint
                                    )
                                }
                                Switch(
                                    checked = checkCertificate,
                                    onCheckedChange = { checkCertificate = it },
                                    enabled = !isDownloading
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Exit Immediately After Torrent Finish (--seed-time=0)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentTint,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = zeroSeedTime,
                                    onCheckedChange = { zeroSeedTime = it },
                                    enabled = !isDownloading
                                )
                            }

                            OutlinedTextField(
                                value = extraArgs,
                                onValueChange = { extraArgs = it },
                                enabled = !isDownloading,
                                singleLine = true,
                                label = { Text("Extra CLI Flags (Optional)") },
                                placeholder = { Text("--max-overall-download-limit=5M") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val bin = resolvedBinPath ?: return@Button
                                        val urls = urlInput.lines()
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }

                                        isDownloading = true
                                        activeJob = scope.launch {
                                            appendLog("\n=== STARTING ARIA2C DOWNLOAD ===")
                                            withContext(Dispatchers.IO) {
                                                executeAria2Stream(
                                                    binPath = bin,
                                                    useRoot = hasRootAccess,
                                                    inputMode = inputMode,
                                                    urls = urls,
                                                    stagedFilePath = stagedFilePath,
                                                    outDir = downloadDir.trim(),
                                                    outFileName = customFileName.trim(),
                                                    connections = maxConnections.roundToInt(),
                                                    splits = splitCount.roundToInt(),
                                                    continuePartial = continueDownload,
                                                    verifySsl = checkCertificate,
                                                    seedZero = zeroSeedTime,
                                                    extraFlags = extraArgs.trim(),
                                                    onLine = { line ->
                                                        scope.launch(Dispatchers.Main) {
                                                            appendLog(line)
                                                        }
                                                    }
                                                )
                                            }
                                            isDownloading = false
                                            appendLog("=== DOWNLOAD SESSION FINISHED ===")
                                        }
                                    },
                                    enabled = canStart,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Download", fontWeight = FontWeight.Bold)
                                }

                                if (isDownloading) {
                                    OutlinedButton(
                                        onClick = {
                                            activeJob?.cancel()
                                            scope.launch(Dispatchers.IO) {
                                                val killCmd = "pkill -INT aria2c.bin || pkill -INT aria2c"
                                                if (hasRootAccess) runAria2RootBool(killCmd) else runAria2ShellBool(killCmd)
                                            }
                                            isDownloading = false
                                            appendLog("[STOPPED] Sent interrupt signal to aria2c.")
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

                // 4. Live Console Output Card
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
                                    text = "Aria2c Console Output",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("aria2c_log", consoleLog))
                                            Toast.makeText(context, "Console log copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy Log",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { consoleLog = "" },
                                        enabled = !isDownloading,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteSweep,
                                            contentDescription = "Clear Log",
                                            modifier = Modifier.size(16.dp)
                                        )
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

private fun shellQuoteAria2(value: String): String = value.replace("'", "'\\''")

private fun checkRootSu(): Boolean {
    return runCatching {
        val p = ProcessBuilder("su", "-c", "id -u").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().trim() }
        p.waitFor() == 0 && out == "0"
    }.getOrDefault(false)
}

private fun probeAria2HostEnvironment(context: Context): Aria2HostEnv {
    val bundledAriaFiles = runCatching {
        context.assets.list(ARIA2_ASSET_DIR)?.filter { it.startsWith("aria2") }.orEmpty()
    }.getOrDefault(emptyList())
    val hasBundled = bundledAriaFiles.isNotEmpty()
    val hasRoot = checkRootSu()

    val ksuWrapper = "$ARIA2_KSU_BIN_DIR/aria2c"
    val ksuRealBin = "$ARIA2_KSU_BIN_DIR/aria2c.bin"
    val localHostDir = File(context.filesDir, "host_bin")
    val localWrapper = File(localHostDir, "aria2c")
    val localRealBin = File(localHostDir, "aria2c.bin")

    // 1. Check /data/adb/ksu/bin (requires both wrapper and aria2c.bin)
    val ksuReady = hasRoot && runAria2RootBool("[ -x '$ksuWrapper' ] && [ -x '$ksuRealBin' ]")
    if (ksuReady) {
        val ver = runAria2RootOutput("PATH='$ARIA2_KSU_BIN_DIR':\"\$PATH\" '$ksuWrapper' --version 2>/dev/null | head -n 1").trim()
        return Aria2HostEnv(
            binPath = ksuWrapper,
            versionLine = ver.ifEmpty { "aria2c ready (KSU/System bin)" },
            hasBundledAssets = hasBundled,
            hasRoot = true
        )
    }

    // 2. Check internal filesDir/host_bin fallback (like AdbFastbootScreen)
    if (localWrapper.exists() && localRealBin.exists()) {
        localWrapper.setExecutable(true, false)
        localRealBin.setExecutable(true, false)
        val ver = runAria2ShellOutput(
            "PATH='${shellQuoteAria2(localHostDir.absolutePath)}':\"\$PATH\" '${shellQuoteAria2(localWrapper.absolutePath)}' --version 2>/dev/null | head -n 1"
        ).trim()
        return Aria2HostEnv(
            binPath = localWrapper.absolutePath,
            versionLine = ver.ifEmpty { "aria2c ready (App host_bin)" },
            hasBundledAssets = hasBundled,
            hasRoot = hasRoot
        )
    }

    return Aria2HostEnv(
        binPath = null,
        versionLine = if (hasBundled) {
            "aria2c not installed yet (ready to prepare from assets)"
        } else {
            "aria2c binary missing (import via FE Binary Manager)"
        },
        hasBundledAssets = hasBundled,
        hasRoot = hasRoot
    )
}

private fun prepareAria2Binaries(context: Context, preferRootDir: Boolean): Boolean {
    return runCatching {
        val bundledAriaFiles = context.assets.list(ARIA2_ASSET_DIR)
            ?.filter { it.startsWith("aria2") }
            .orEmpty()
        if (bundledAriaFiles.isEmpty()) return false

        val localHostDir = File(context.filesDir, "host_bin").apply { mkdirs() }
        for (fileName in bundledAriaFiles) {
            val outFile = File(localHostDir, fileName)
            context.assets.open("$ARIA2_ASSET_DIR/$fileName").use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            outFile.setReadable(true, false)
            outFile.setExecutable(true, false)
        }

        // Also sync to /data/adb/ksu/bin if root is available so terminal & FE Binary see it too
        if (preferRootDir) {
            runAria2RootBool("mkdir -p '$ARIA2_KSU_BIN_DIR'")
            for (fileName in bundledAriaFiles) {
                val src = File(localHostDir, fileName).absolutePath
                val dst = "$ARIA2_KSU_BIN_DIR/$fileName"
                runAria2RootBool(
                    "cp -f '${shellQuoteAria2(src)}' '${shellQuoteAria2(dst)}' && " +
                        "chown 0:0 '${shellQuoteAria2(dst)}' && " +
                        "chmod 0755 '${shellQuoteAria2(dst)}' && " +
                        "(chcon u:object_r:system_file:s0 '${shellQuoteAria2(dst)}' 2>/dev/null || true)"
                )
            }
        }
        true
    }.getOrDefault(false)
}

private fun stageAria2Uri(context: Context, uri: Uri, useRoot: Boolean): Pair<String, String>? {
    return runCatching {
        val displayName = context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "aria2_input_${System.currentTimeMillis()}"

        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val stageDir = File(context.cacheDir, "aria2_stage").apply { mkdirs() }
        val localFile = File(stageDir, safeName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(localFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null

        if (!useRoot) {
            return safeName to localFile.absolutePath
        }

        val targetPath = "$ARIA2_WORK_DIR/$safeName"
        val copied = runAria2RootBool(
            "mkdir -p '$ARIA2_WORK_DIR' && cp '${shellQuoteAria2(localFile.absolutePath)}' '${shellQuoteAria2(targetPath)}' && chmod 0644 '${shellQuoteAria2(targetPath)}'"
        )
        localFile.delete()
        if (!copied) return null

        safeName to targetPath
    }.getOrNull()
}

private fun executeAria2Stream(
    binPath: String,
    useRoot: Boolean,
    inputMode: Aria2InputMode,
    urls: List<String>,
    stagedFilePath: String?,
    outDir: String,
    outFileName: String,
    connections: Int,
    splits: Int,
    continuePartial: Boolean,
    verifySsl: Boolean,
    seedZero: Boolean,
    extraFlags: String,
    onLine: (String) -> Unit
) {
    val binDir = File(binPath).parent ?: ARIA2_KSU_BIN_DIR
    val cmdParts = buildList {
        add("'${shellQuoteAria2(binPath)}'")
        add("--dir='${shellQuoteAria2(outDir)}'")
        add("--max-connection-per-server=$connections")
        add("--split=$splits")
        add("--min-split-size=1M")
        add("--summary-interval=2")
        add("--console-log-level=notice")
        if (continuePartial) add("--continue=true")
        if (!verifySsl) add("--check-certificate=false")
        if (seedZero) add("--seed-time=0")
        if (inputMode == Aria2InputMode.URL && outFileName.isNotEmpty() && urls.size == 1) {
            add("--out='${shellQuoteAria2(outFileName)}'")
        }
        if (extraFlags.isNotEmpty()) {
            add(extraFlags)
        }
        when (inputMode) {
            Aria2InputMode.URL -> urls.forEach { add("'${shellQuoteAria2(it)}'") }
            Aria2InputMode.TORRENT -> stagedFilePath?.let { add("'${shellQuoteAria2(it)}'") }
            Aria2InputMode.URI_LIST -> stagedFilePath?.let { add("--input-file='${shellQuoteAria2(it)}'") }
        }
    }

    val fullCmd = "mkdir -p '${shellQuoteAria2(outDir)}' && " +
        "PATH='${shellQuoteAria2(binDir)}':\"\$PATH\" " +
        cmdParts.joinToString(" ")
    onLine("$ ${cmdParts.joinToString(" ")}")

    runCatching {
        val proc = if (useRoot) {
            ProcessBuilder("su", "-c", fullCmd).redirectErrorStream(true).start()
        } else {
            ProcessBuilder("sh", "-c", fullCmd).redirectErrorStream(true).start()
        }

        val reader = proc.inputStream.bufferedReader(Charsets.UTF_8)
        val lineBuf = StringBuilder()
        var ch: Int
        while (reader.read().also { ch = it } != -1) {
            val c = ch.toChar()
            if (c == '\n' || c == '\r') {
                val text = lineBuf.toString().trim()
                if (text.isNotEmpty()) onLine(text)
                lineBuf.clear()
            } else {
                lineBuf.append(c)
            }
        }
        val tail = lineBuf.toString().trim()
        if (tail.isNotEmpty()) onLine(tail)

        val exitCode = proc.waitFor()
        onLine("[EXIT CODE: $exitCode]")
    }.onFailure { err ->
        onLine("[EXCEPTION] ${err.message}")
    }
}

private fun runAria2RootBool(cmd: String): Boolean {
    return runCatching {
        ProcessBuilder("su", "-c", cmd).start().waitFor() == 0
    }.getOrDefault(false)
}

private fun runAria2RootOutput(cmd: String): String {
    return runCatching {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        p.waitFor()
        out
    }.getOrDefault("")
}

private fun runAria2ShellBool(cmd: String): Boolean {
    return runCatching {
        ProcessBuilder("sh", "-c", cmd).start().waitFor() == 0
    }.getOrDefault(false)
}

private fun runAria2ShellOutput(cmd: String): String {
    return runCatching {
        val p = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        p.waitFor()
        out
    }.getOrDefault("")
}
