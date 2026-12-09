/*
 *  NextTerm - Phone-to-Phone ADB & Fastboot Host Toolkit
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val ADB_STAGE_DIR = "/data/local/tmp/nextterm_adb_stage"

private enum class AdbFastbootTab {
    ADB,
    FASTBOOT
}

private data class HostBinaryEnv(
    val hasRoot: Boolean = false,
    val adbReady: Boolean = false,
    val fastbootReady: Boolean = false,
    val adbExecPath: String = "",
    val fastbootExecPath: String = "",
    val usbAttachedCount: Int = 0,
    val adbDevices: List<Pair<String, String>> = emptyList(),
    val fastbootDevices: List<Pair<String, String>> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdbFastbootScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var env by remember { mutableStateOf(HostBinaryEnv()) }
    var selectedTab by remember { mutableStateOf(AdbFastbootTab.ADB) }

    // Wireless ADB inputs
    var wirelessAddr by remember { mutableStateOf("") }
    var pairAddr by remember { mutableStateOf("") }
    var pairCode by remember { mutableStateOf("") }
    var showPairDialog by remember { mutableStateOf(false) }

    // ADB Shell & Push inputs
    var shellCmdInput by remember { mutableStateOf("") }
    var pushRemoteDir by remember { mutableStateOf("/sdcard/Download/") }

    // Fastboot Flash inputs
    val partitions = remember {
        listOf("boot", "init_boot", "vendor_boot", "recovery", "dtbo", "vbmeta", "super")
    }
    var selectedPartition by remember { mutableStateOf("boot") }
    var selectedImagePath by remember { mutableStateOf("") }
    var disableVbmetaVerity by remember { mutableStateOf(true) }
    var confirmFlashDialog by remember { mutableStateOf(false) }

    // Live console log
    var consoleOutput by remember {
        mutableStateOf("Ready. Connect target via USB OTG or Wireless ADB.")
    }

    fun appendLog(header: String, body: String) {
        val cleanBody = body.trim().ifEmpty { "(no output)" }
        val block = "$ $header\n$cleanBody"
        consoleOutput = if (consoleOutput.startsWith("Ready.")) {
            block
        } else {
            val combined = "$consoleOutput\n\n$block"
            if (combined.length > 14_000) combined.takeLast(14_000) else combined
        }
    }

    fun refreshHostEnv() {
        scope.launch {
            val fresh = withContext(Dispatchers.IO) { probeHostEnvironment(context) }
            env = fresh
            if (fresh.fastbootDevices.isNotEmpty() && fresh.adbDevices.isEmpty()) {
                selectedTab = AdbFastbootTab.FASTBOOT
            } else if (fresh.adbDevices.isNotEmpty() && fresh.fastbootDevices.isEmpty()) {
                selectedTab = AdbFastbootTab.ADB
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshHostEnv()
    }

    fun executeToolCommand(displayLabel: String, shellCommand: String) {
        if (isBusy) return
        scope.launch {
            isBusy = true
            val out = withContext(Dispatchers.IO) {
                execHostRootOut(shellCommand) ?: "[ERROR] Command execution failed"
            }
            appendLog(displayLabel, out)
            env = withContext(Dispatchers.IO) { probeHostEnvironment(context) }
            isBusy = false
        }
    }

    // File pickers (APK Install, ADB Push, Fastboot .img)
    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null && env.adbReady) {
            scope.launch {
                isBusy = true
                val staged = withContext(Dispatchers.IO) { stageUriToRootTmp(context, uri, "target_install.apk") }
                if (staged == null) {
                    appendLog("adb install", "[ERROR] Failed to stage selected APK file.")
                } else {
                    val out = withContext(Dispatchers.IO) {
                        execHostRootOut("${env.adbExecPath} install -r -d \"$staged\" 2>&1; rm -f \"$staged\"")
                            ?: "[ERROR] adb install failed"
                    }
                    appendLog("adb install ${uri.lastPathSegment ?: "app.apk"}", out)
                }
                isBusy = false
            }
        }
    }

    val pushFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null && env.adbReady) {
            scope.launch {
                isBusy = true
                val fileName = resolveUriDisplayName(context, uri) ?: "pushed_file"
                val staged = withContext(Dispatchers.IO) { stageUriToRootTmp(context, uri, fileName) }
                if (staged == null) {
                    appendLog("adb push", "[ERROR] Failed to stage selected file.")
                } else {
                    val dest = pushRemoteDir.trim().ifEmpty { "/sdcard/Download/" }
                    val out = withContext(Dispatchers.IO) {
                        execHostRootOut("${env.adbExecPath} push \"$staged\" \"$dest\" 2>&1; rm -f \"$staged\"")
                            ?: "[ERROR] adb push failed"
                    }
                    appendLog("adb push $fileName -> $dest", out)
                }
                isBusy = false
            }
        }
    }

    val fastbootImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                val fileName = resolveUriDisplayName(context, uri) ?: "${selectedPartition}.img"
                val staged = withContext(Dispatchers.IO) { stageUriToRootTmp(context, uri, fileName) }
                if (staged != null) {
                    selectedImagePath = staged
                    Toast.makeText(context, "Image staged: $fileName", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to read image file", Toast.LENGTH_SHORT).show()
                }
                isBusy = false
            }
        }
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "ADB & Fastboot",
                    subtitle = "OTG & Wireless host toolkit",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { refreshHostEnv() },
                            enabled = !isBusy,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Scan Devices",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (!env.hasRoot) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Root Access Required",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Host ADB & Fastboot requires superuser (su) access to initialize USB OTG device nodes and execute bundled binaries.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { refreshHostEnv() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = navBarPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Host Binaries & Target Connection Card
                    item {
                        HostSectionCard(
                            title = "Host Environment & Target",
                            icon = Icons.Filled.Usb,
                            iconTint = ThreAccentMint,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusBadgePill(
                                    label = if (env.adbReady) "ADB Ready" else "ADB Missing",
                                    active = env.adbReady,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadgePill(
                                    label = if (env.fastbootReady) "Fastboot Ready" else "Fastboot Missing",
                                    active = env.fastbootReady,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadgePill(
                                    label = "USB: ${env.usbAttachedCount}",
                                    active = env.usbAttachedCount > 0,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (!env.adbReady || !env.fastbootReady) {
                                Text(
                                    text = "Bundled adb / fastboot binaries are not yet extracted to executable storage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            val log = withContext(Dispatchers.IO) {
                                                prepareBundledAdbFastbootBinaries(context)
                                            }
                                            appendLog("extract-binaries", log)
                                            env = withContext(Dispatchers.IO) { probeHostEnvironment(context) }
                                            isBusy = false
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Prepare ADB & Fastboot Binaries", fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )

                            if (env.adbDevices.isEmpty() && env.fastbootDevices.isEmpty()) {
                                Text(
                                    text = "No target device detected. Connect another Android device via OTG cable or connect via Wireless ADB below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            } else {
                                env.adbDevices.forEach { (serial, state) ->
                                    TargetDeviceRow(
                                        mode = "ADB",
                                        serial = serial,
                                        status = state,
                                        accent = ThreAccentMint,
                                        contentTint = contentTint
                                    )
                                }
                                env.fastbootDevices.forEach { (serial, state) ->
                                    TargetDeviceRow(
                                        mode = "FASTBOOT",
                                        serial = serial,
                                        status = state,
                                        accent = ThreAccentOrange,
                                        contentTint = contentTint
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cmd = buildString {
                                            append("chmod -R 0666 /dev/bus/usb/* 2>/dev/null; ")
                                            if (env.adbReady) append("${env.adbExecPath} devices -l; ")
                                            if (env.fastbootReady) append("${env.fastbootExecPath} devices")
                                        }
                                        executeToolCommand("scan usb & devices", cmd)
                                    },
                                    enabled = !isBusy && (env.adbReady || env.fastbootReady),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan OTG")
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (env.adbReady) {
                                            executeToolCommand(
                                                "adb kill-server && start-server",
                                                "${env.adbExecPath} kill-server 2>&1; ${env.adbExecPath} start-server 2>&1"
                                            )
                                        }
                                    },
                                    enabled = !isBusy && env.adbReady,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restart ADB")
                                }
                            }
                        }
                    }

                    // 2. Mode Switcher (ADB vs Fastboot)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = selectedTab == AdbFastbootTab.ADB,
                                onClick = { selectedTab = AdbFastbootTab.ADB },
                                label = {
                                    Text(
                                        text = "ADB Toolkit (${env.adbDevices.size})",
                                        fontWeight = if (selectedTab == AdbFastbootTab.ADB) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = contentTint
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedTab == AdbFastbootTab.FASTBOOT,
                                onClick = { selectedTab = AdbFastbootTab.FASTBOOT },
                                label = {
                                    Text(
                                        text = "Fastboot (${env.fastbootDevices.size})",
                                        fontWeight = if (selectedTab == AdbFastbootTab.FASTBOOT) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.DeveloperBoard, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = contentTint
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 3A. ADB Mode Cards
                    if (selectedTab == AdbFastbootTab.ADB) {
                        // Wireless ADB Card
                        item {
                            HostSectionCard(
                                title = "Wireless ADB (TCP/IP)",
                                icon = Icons.Filled.Wifi,
                                iconTint = ThreAccentBlue,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = wirelessAddr,
                                        onValueChange = { wirelessAddr = it.trim() },
                                        singleLine = true,
                                        placeholder = { Text("192.168.1.x:5555") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            if (wirelessAddr.isNotBlank() && env.adbReady) {
                                                val safe = sanitizeShellArg(wirelessAddr)
                                                executeToolCommand(
                                                    "adb connect $safe",
                                                    "${env.adbExecPath} connect \"$safe\" 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.adbReady && wirelessAddr.isNotBlank()
                                    ) {
                                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Connect")
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showPairDialog = true },
                                        enabled = !isBusy && env.adbReady,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Android 11+ Pair")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (env.adbReady) {
                                                executeToolCommand(
                                                    "adb disconnect",
                                                    "${env.adbExecPath} disconnect 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.adbReady,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Disconnect All")
                                    }
                                }
                            }
                        }

                        // ADB Power & Reboot Actions
                        item {
                            HostSectionCard(
                                title = "Target Power & Reboot",
                                icon = Icons.Filled.RestartAlt,
                                iconTint = ThreAccentOrange,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                val rebootTargets = listOf(
                                    "System" to "",
                                    "Recovery" to "recovery",
                                    "Bootloader" to "bootloader",
                                    "Fastbootd" to "fastboot",
                                    "EDL" to "edl"
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rebootTargets.forEach { (label, arg) ->
                                        OutlinedButton(
                                            onClick = {
                                                if (env.adbReady) {
                                                    val suffix = if (arg.isEmpty()) "" else " $arg"
                                                    executeToolCommand(
                                                        "adb reboot$suffix",
                                                        "${env.adbExecPath} reboot$suffix 2>&1"
                                                    )
                                                }
                                            },
                                            enabled = !isBusy && env.adbReady,
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        // APK Install & File Push Card
                        item {
                            HostSectionCard(
                                title = "Remote APK & File Transfer",
                                icon = Icons.Filled.InstallMobile,
                                iconTint = ThreAccentMint,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Button(
                                    onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                                    enabled = !isBusy && env.adbReady,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Install APK to Target (adb install)", fontWeight = FontWeight.Bold)
                                }

                                Spacer(Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = pushRemoteDir,
                                    onValueChange = { pushRemoteDir = it },
                                    singleLine = true,
                                    label = { Text("Target Destination Path") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = { pushFilePicker.launch(arrayOf("*/*")) },
                                    enabled = !isBusy && env.adbReady,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Select & Push File (adb push)")
                                }
                            }
                        }

                        // Remote ADB Shell Command Runner
                        item {
                            HostSectionCard(
                                title = "Remote ADB Shell",
                                icon = Icons.Filled.Terminal,
                                iconTint = ThreAccentBlue,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = shellCmdInput,
                                        onValueChange = { shellCmdInput = it },
                                        singleLine = true,
                                        placeholder = { Text("getprop ro.product.device") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            if (shellCmdInput.isNotBlank() && env.adbReady) {
                                                val rawCmd = shellCmdInput.trim()
                                                executeToolCommand(
                                                    "adb shell $rawCmd",
                                                    "${env.adbExecPath} shell \"$rawCmd\" 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.adbReady && shellCmdInput.isNotBlank()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run", modifier = Modifier.size(16.dp))
                                    }
                                }

                                val quickShells = listOf(
                                    "Device Info" to "getprop ro.product.model; getprop ro.build.version.release",
                                    "Battery" to "dumpsys battery | head -n 15",
                                    "3rd-Party Apps" to "pm list packages -3"
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    quickShells.forEach { (label, cmd) ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                if (env.adbReady) {
                                                    executeToolCommand(
                                                        "adb shell $cmd",
                                                        "${env.adbExecPath} shell \"$cmd\" 2>&1"
                                                    )
                                                }
                                            },
                                            label = { Text(label, color = contentTint) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3B. Fastboot Mode Cards
                    if (selectedTab == AdbFastbootTab.FASTBOOT) {
                        // Fastboot Diagnostics & Reboot
                        item {
                            HostSectionCard(
                                title = "Bootloader Info & Slot Control",
                                icon = Icons.Filled.DeveloperBoard,
                                iconTint = ThreAccentOrange,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                val fbQueries = listOf(
                                    "Product" to "getvar product",
                                    "UBL Status" to "getvar unlocked",
                                    "Active Slot" to "getvar current-slot",
                                    "All Vars" to "getvar all"
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    fbQueries.forEach { (label, arg) ->
                                        OutlinedButton(
                                            onClick = {
                                                if (env.fastbootReady) {
                                                    executeToolCommand(
                                                        "fastboot $arg",
                                                        "${env.fastbootExecPath} $arg 2>&1"
                                                    )
                                                }
                                            },
                                            enabled = !isBusy && env.fastbootReady,
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (env.fastbootReady) {
                                                executeToolCommand(
                                                    "fastboot --set-active=a",
                                                    "${env.fastbootExecPath} --set-active=a 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.fastbootReady,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Set Slot A")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (env.fastbootReady) {
                                                executeToolCommand(
                                                    "fastboot --set-active=b",
                                                    "${env.fastbootExecPath} --set-active=b 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.fastbootReady,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Set Slot B")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (env.fastbootReady) {
                                                executeToolCommand(
                                                    "fastboot reboot",
                                                    "${env.fastbootExecPath} reboot 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.fastbootReady,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Reboot System")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (env.fastbootReady) {
                                                executeToolCommand(
                                                    "fastboot reboot fastboot",
                                                    "${env.fastbootExecPath} reboot fastboot 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.fastbootReady,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("To Fastbootd")
                                    }
                                }
                            }
                        }

                        // Fastboot Image Flasher & Temporary Boot
                        item {
                            HostSectionCard(
                                title = "Partition Image Flasher",
                                icon = Icons.Filled.SystemUpdate,
                                iconTint = ThreAccentMint,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Target Partition",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subTint
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    partitions.forEach { part ->
                                        val selected = selectedPartition == part
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedPartition = part },
                                            label = {
                                                Text(
                                                    text = part,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                labelColor = contentTint
                                            )
                                        )
                                    }
                                }

                                if (selectedPartition == "vbmeta") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = disableVbmetaVerity,
                                            onCheckedChange = { disableVbmetaVerity = it }
                                        )
                                        Text(
                                            text = "--disable-verity --disable-verification",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = contentTint
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { fastbootImgPicker.launch(arrayOf("*/*")) },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedImagePath.isEmpty()) {
                                            "Select .img File"
                                        } else {
                                            File(selectedImagePath).name
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { confirmFlashDialog = true },
                                        enabled = !isBusy && env.fastbootReady && selectedImagePath.isNotEmpty(),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Flash $selectedPartition", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (env.fastbootReady && selectedImagePath.isNotEmpty()) {
                                                executeToolCommand(
                                                    "fastboot boot ${File(selectedImagePath).name}",
                                                    "${env.fastbootExecPath} boot \"$selectedImagePath\" 2>&1"
                                                )
                                            }
                                        },
                                        enabled = !isBusy && env.fastbootReady && selectedImagePath.isNotEmpty(),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Temp Boot")
                                    }
                                }
                            }
                        }
                    }

                    // 4. Live Console Output Card
                    item {
                        NextCard(
                            cornerRadius = 20.dp,
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Console Output",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("ADB/Fastboot Log", consoleOutput))
                                                Toast.makeText(context, "Log copied", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "Copy Log",
                                                tint = contentTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { consoleOutput = "Ready." },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteSweep,
                                                contentDescription = "Clear Log",
                                                tint = contentTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0E131A),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 120.dp, max = 260.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = consoleOutput,
                                            color = Color(0xFFD6E2F0),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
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

    // Android 11+ Wireless ADB Pairing Dialog
    if (showPairDialog) {
        AlertDialog(
            onDismissRequest = { showPairDialog = false },
            title = { Text("Pair Wireless ADB", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the IP:Port and 6-digit pairing code shown in target device's Wireless Debugging > Pair device with pairing code.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pairAddr,
                        onValueChange = { pairAddr = it.trim() },
                        singleLine = true,
                        label = { Text("IP:PairingPort") },
                        placeholder = { Text("192.168.1.x:37123") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pairCode,
                        onValueChange = { pairCode = it.filter { ch -> ch.isDigit() }.take(6) },
                        singleLine = true,
                        label = { Text("6-Digit Pairing Code") },
                        placeholder = { Text("123456") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pairAddr.isNotBlank() && pairCode.length == 6 && env.adbReady) {
                            val safeAddr = sanitizeShellArg(pairAddr)
                            val safeCode = sanitizeShellArg(pairCode)
                            showPairDialog = false
                            executeToolCommand(
                                "adb pair $safeAddr",
                                "${env.adbExecPath} pair \"$safeAddr\" \"$safeCode\" 2>&1"
                            )
                        }
                    },
                    enabled = pairAddr.isNotBlank() && pairCode.length == 6
                ) {
                    Text("Pair")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPairDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Fastboot Flash Confirmation Dialog
    if (confirmFlashDialog) {
        val flags = if (selectedPartition == "vbmeta" && disableVbmetaVerity) {
            "--disable-verity --disable-verification "
        } else {
            ""
        }
        AlertDialog(
            onDismissRequest = { confirmFlashDialog = false },
            title = { Text("Confirm Fastboot Flash", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Flash ${File(selectedImagePath).name} to target partition '$selectedPartition'?\n\nCommand:\nfastboot ${flags}flash $selectedPartition <image>"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmFlashDialog = false
                        executeToolCommand(
                            "fastboot ${flags}flash $selectedPartition ${File(selectedImagePath).name}",
                            "${env.fastbootExecPath} ${flags}flash $selectedPartition \"$selectedImagePath\" 2>&1"
                        )
                    }
                ) {
                    Text("Flash Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFlashDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun HostSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    cardBorder: BorderStroke?,
    contentTint: Color,
    content: @Composable () -> Unit
) {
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            content()
        }
    }
}

@Composable
private fun StatusBadgePill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (active) ThreAccentMint else ThreAccentOrange
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.16f),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TargetDeviceRow(
    mode: String,
    serial: String,
    status: String,
    accent: Color,
    contentTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accent.copy(alpha = 0.2f)
            ) {
                Text(
                    text = mode,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Text(
                text = serial,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent
        )
    }
}

private fun probeHostEnvironment(context: Context): HostBinaryEnv {
    val idOut = execHostRootOut("id")
    if (idOut == null || !idOut.contains("uid=0")) {
        return HostBinaryEnv(hasRoot = false)
    }

    val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
    val usbCount = runCatching { usbManager?.deviceList?.size ?: 0 }.getOrDefault(0)

    val binDir = File(context.filesDir, "host_bin").apply { mkdirs() }
    val adbCandidates = listOf(
        "/data/adb/ksu/bin/adb.bin",
        "/data/adb/ksu/bin/adb",
        "/data/adb/ap/bin/adb.bin",
        "/data/adb/ap/bin/adb",
        File(binDir, "adb.bin").absolutePath,
        File(binDir, "adb").absolutePath
    )
    val fbCandidates = listOf(
        "/data/adb/ksu/bin/fastboot",
        "/data/adb/ksu/bin/fastboot-armeabi",
        "/data/adb/ap/bin/fastboot",
        File(binDir, "fastboot").absolutePath
    )

    val foundAdb = adbCandidates.firstOrNull { path ->
        execHostRootOut("[ -x \"$path\" ] && [ $(wc -c < \"$path\") -gt 1024 ] && echo OK")?.trim() == "OK"
    }.orEmpty()

    val foundFb = fbCandidates.firstOrNull { path ->
        execHostRootOut("[ -x \"$path\" ] && [ $(wc -c < \"$path\") -gt 1024 ] && echo OK")?.trim() == "OK"
    }.orEmpty()

    val adbList = mutableListOf<Pair<String, String>>()
    if (foundAdb.isNotEmpty()) {
        val rawAdb = execHostRootOut("HOME=/data/local/tmp $foundAdb devices 2>/dev/null").orEmpty()
        rawAdb.lineSequence()
            .drop(1)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("*") }
            .forEach { line ->
                val parts = line.split(Regex("\\s+"))
                if (parts.size >= 2) {
                    adbList += parts[0] to parts[1]
                }
            }
    }

    val fbList = mutableListOf<Pair<String, String>>()
    if (foundFb.isNotEmpty()) {
        val rawFb = execHostRootOut("$foundFb devices 2>/dev/null").orEmpty()
        rawFb.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val parts = line.split(Regex("\\s+"))
                if (parts.size >= 2) {
                    fbList += parts[0] to parts[1]
                }
            }
    }

    return HostBinaryEnv(
        hasRoot = true,
        adbReady = foundAdb.isNotEmpty(),
        fastbootReady = foundFb.isNotEmpty(),
        adbExecPath = if (foundAdb.isNotEmpty()) "HOME=/data/local/tmp $foundAdb" else "",
        fastbootExecPath = foundFb,
        usbAttachedCount = usbCount,
        adbDevices = adbList,
        fastbootDevices = fbList
    )
}

private fun prepareBundledAdbFastbootBinaries(context: Context): String {
    val outDir = File(context.filesDir, "host_bin").apply { mkdirs() }
    val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
    val preferArm32 = primaryAbi.contains("armeabi") && !primaryAbi.contains("64")

    val assetCandidates = buildList {
        add("adb.bin" to "adb.bin")
        add("adb" to "adb")
        if (preferArm32) {
            add("fastboot-armeabi" to "fastboot")
            add("fastboot" to "fastboot")
        } else {
            add("fastboot" to "fastboot")
            add("fastboot-armeabi" to "fastboot")
        }
    }

    val logs = mutableListOf<String>()
    val extractedTargets = mutableSetOf<String>()
    val allAssets = runCatching { context.assets.list("")?.toSet() ?: emptySet() }.getOrDefault(emptySet())

    // Cari juga jika biner disimpan dalam subfolder di assets (misal bin/)
    val subAssets = runCatching {
        context.assets.list("bin")?.map { "bin/$it" }?.toSet() ?: emptySet()
    }.getOrDefault(emptySet())

    for ((assetName, targetName) in assetCandidates) {
        if (targetName in extractedTargets) continue
        val resolvedAsset = when {
            assetName in allAssets -> assetName
            "bin/$assetName" in subAssets -> "bin/$assetName"
            else -> null
        } ?: continue

        val outFile = File(outDir, targetName)
        runCatching {
            context.assets.open(resolvedAsset).use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            outFile.setExecutable(true, false)
            execHostRootOut("chmod 0755 \"${outFile.absolutePath}\"")
            extractedTargets += targetName
            logs += "Extracted $resolvedAsset -> ${outFile.absolutePath} (${outFile.length() / 1024} KB)"
        }.onFailure {
            logs += "Failed $resolvedAsset: ${it.message}"
        }
    }

    return if (logs.isEmpty()) {
        "No bundled adb/fastboot assets found in APK. Please export them in FE Binary first."
    } else {
        logs.joinToString("\n")
    }
}

private fun stageUriToRootTmp(context: Context, uri: Uri, fileName: String): String? {
    val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val cacheFile = File(context.cacheDir, safeName)
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(cacheFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null

        val destPath = "$ADB_STAGE_DIR/$safeName"
        execHostRootOut("mkdir -p \"$ADB_STAGE_DIR\" && cp \"${cacheFile.absolutePath}\" \"$destPath\" && chmod 0644 \"$destPath\"")
        cacheFile.delete()
        destPath
    }.getOrNull()
}

private fun resolveUriDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
}

private fun sanitizeShellArg(raw: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9._:@/-]"), "")
}

private fun execHostRootOut(cmd: String): String? {
    var p: Process? = null
    return try {
        p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        p.waitFor()
        out
    } catch (_: Exception) {
        null
    } finally {
        p?.destroy()
    }
}
