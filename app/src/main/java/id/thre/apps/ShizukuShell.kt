/*
 * NextTerm - Shizuku Simple Shell (Test Module)
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.thre.shell.PrivilegeMode
import id.thre.shell.PrivilegeShell
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

private const val SHIZUKU_ASSET_BIN_DIR = "bin"
private const val SHIZUKU_BIN_DIR = "/data/local/tmp/thre_bin"
private const val SHIZUKU_HOME_DIR = "/storage/emulated/0"

private data class ShellLogEntry(
    val id: Long,
    val command: String,
    val output: String,
    val exitCode: Int,
    val mode: PrivilegeMode
)

@Composable
fun ShizukuShellScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var shizukuAlive by remember { mutableStateOf(false) }
    var shizukuGranted by remember { mutableStateOf(false) }
    var currentMode by remember { mutableStateOf(PrivilegeMode.NORMAL) }
    var extractedBinCount by remember { mutableIntStateOf(0) }
    var bundledBinCount by remember { mutableIntStateOf(0) }
    var commandInput by remember { mutableStateOf("") }
    var isRunning by remember { mutableStateOf(false) }

    val logs = remember { mutableStateListOf<ShellLogEntry>() }
    val listState = rememberLazyListState()

    fun refreshStatus() {
        PrivilegeShell.init(context)
        shizukuAlive = PrivilegeShell.isShizukuAlive()
        shizukuGranted = PrivilegeShell.hasShizukuPermission()
        currentMode = PrivilegeShell.currentMode()
        bundledBinCount = runCatching {
            context.assets.list(SHIZUKU_ASSET_BIN_DIR)?.size ?: 0
        }.getOrDefault(0)
        scope.launch {
            val count = withContext(Dispatchers.IO) { countExtractedShizukuBins() }
            extractedBinCount = count
        }
    }

    // Pantau perubahan status Shizuku secara real-time saat berada di layar ini
    DisposableEffect(Unit) {
        refreshStatus()
        val binderListener = Shizuku.OnBinderReceivedListener { refreshStatus() }
        val deadListener = Shizuku.OnBinderDeadListener { refreshStatus() }
        val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> refreshStatus() }

        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(deadListener)
        Shizuku.addRequestPermissionResultListener(permListener)

        onDispose {
            Shizuku.removeBinderReceivedListener(binderListener)
            Shizuku.removeBinderDeadListener(deadListener)
            Shizuku.removeRequestPermissionResultListener(permListener)
        }
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    fun executeCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        if (cmd.isEmpty() || isRunning) return
        commandInput = ""
        isRunning = true

        val envWrappedCmd =
            "export HOME=$SHIZUKU_HOME_DIR; " +
                "export PATH=\"$SHIZUKU_BIN_DIR:\$PATH\"; " +
                "cd $SHIZUKU_HOME_DIR 2>/dev/null; " +
                cmd

        scope.launch {
            val res = withContext(Dispatchers.IO) {
                PrivilegeShell.exec(envWrappedCmd, allowNormalFallback = true)
            }
            logs.add(
                ShellLogEntry(
                    id = System.nanoTime(),
                    command = cmd,
                    output = res.output.ifBlank { "(no output)" },
                    exitCode = res.exitCode,
                    mode = res.mode
                )
            )
            currentMode = res.mode
            isRunning = false
        }
    }

    fun extractBinariesManual() {
        if (isRunning) return
        isRunning = true
        scope.launch {
            val (ok, msg) = withContext(Dispatchers.IO) {
                extractBundledBinsToTmp(context)
            }
            logs.add(
                ShellLogEntry(
                    id = System.nanoTime(),
                    command = "extract assets/$SHIZUKU_ASSET_BIN_DIR -> $SHIZUKU_BIN_DIR",
                    output = msg,
                    exitCode = if (ok) 0 else -1,
                    mode = PrivilegeShell.currentMode()
                )
            )
            extractedBinCount = withContext(Dispatchers.IO) { countExtractedShizukuBins() }
            isRunning = false
        }
    }

    fun clearTmpBinaries() {
        if (isRunning) return
        isRunning = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                PrivilegeShell.exec("rm -rf $SHIZUKU_BIN_DIR", allowNormalFallback = true)
            }
            logs.add(
                ShellLogEntry(
                    id = System.nanoTime(),
                    command = "rm -rf $SHIZUKU_BIN_DIR",
                    output = if (res.isSuccess) "Cleared $SHIZUKU_BIN_DIR" else res.output.ifBlank { "Failed to clear tmp" },
                    exitCode = res.exitCode,
                    mode = res.mode
                )
            )
            extractedBinCount = withContext(Dispatchers.IO) { countExtractedShizukuBins() }
            isRunning = false
        }
    }

    val statusText = when {
        currentMode == PrivilegeMode.ROOT -> "Root (su) active"
        currentMode == PrivilegeMode.SHIZUKU_ROOT -> "Shizuku connected (UID 0 / Root)"
        currentMode == PrivilegeMode.SHIZUKU_ADB -> "Shizuku connected (UID 2000 / ADB)"
        shizukuAlive && !shizukuGranted -> "Shizuku running - Permission needed"
        else -> "Shizuku not running (Normal shell)"
    }

    val isPrivileged = currentMode != PrivilegeMode.NORMAL

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Shizuku Shell",
                    subtitle = statusText,
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { logs.clear() },
                            enabled = logs.isNotEmpty(),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Clear Output",
                                tint = contentTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { refreshStatus() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Status",
                                tint = contentTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBottom + 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card Status Shizuku + Tombol Izin + Ekstrak / Clear Tmp
                NextCard(
                    cornerRadius = 18.dp,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isPrivileged) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (isPrivileged) ThreAccentMint else ThreAccentOrange,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "HOME: $SHIZUKU_HOME_DIR • Bin: $extractedBinCount/$bundledBinCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                }
                            }

                            if (shizukuAlive && !shizukuGranted) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { PrivilegeShell.requestShizukuPermission() },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Allow")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { extractBinariesManual() },
                                enabled = !isRunning && bundledBinCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ekstrak Bin ($bundledBinCount)", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = { clearTmpBinaries() },
                                enabled = !isRunning && extractedBinCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Tmp ($extractedBinCount)", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Quick test commands
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickCmds = listOf(
                        "id",
                        "pwd && echo \$HOME",
                        "ls -la $SHIZUKU_BIN_DIR",
                        "getprop ro.build.version.release",
                        "pm list packages -3 | head -n 10",
                        "dumpsys battery"
                    )
                    quickCmds.forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { executeCommand(preset) },
                            label = {
                                Text(
                                    text = preset.substringBefore(" |"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        )
                    }
                }

                // Area Output Terminal
                NextCard(
                    cornerRadius = 18.dp,
                    border = cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (logs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = null,
                                    tint = subTint,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Tap Ekstrak Bin untuk pasang binary ke $SHIZUKU_BIN_DIR, lalu ketik perintah di bawah.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            }
                        }
                    } else {
                        SelectionContainer {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(logs, key = { it.id }) { entry ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "[${entry.mode.name}] $ ${entry.command}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ThreAccentMint
                                        )
                                        Text(
                                            text = entry.output,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            color = contentTint
                                        )
                                        Text(
                                            text = "exit=${entry.exitCode}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = if (entry.exitCode == 0) subTint else ThreAccentOrange
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Command Bar
                NextCard(
                    cornerRadius = 16.dp,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commandInput,
                            onValueChange = { commandInput = it },
                            placeholder = { Text("id, ls, busybox, aria2c...", fontSize = 13.sp) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                color = contentTint
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { executeCommand(commandInput) }),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = { executeCommand(commandInput) },
                            enabled = commandInput.isNotBlank() && !isRunning
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Run",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun countExtractedShizukuBins(): Int {
    val res = PrivilegeShell.exec(
        "if [ -d '$SHIZUKU_BIN_DIR' ]; then ls -1 '$SHIZUKU_BIN_DIR' | wc -l; else echo 0; fi",
        allowNormalFallback = true
    )
    return res.output.trim().toIntOrNull() ?: 0
}

private fun extractBundledBinsToTmp(context: Context): Pair<Boolean, String> {
    val assetNames = runCatching {
        context.assets.list(SHIZUKU_ASSET_BIN_DIR)?.toList().orEmpty()
    }.getOrDefault(emptyList())

    if (assetNames.isEmpty()) {
        return false to "No files found in assets/$SHIZUKU_ASSET_BIN_DIR"
    }

    // Pakai externalCacheDir agar Shizuku (UID 2000 / shell) bisa membaca file staging tanpa root
    val stageBase = context.externalCacheDir ?: context.cacheDir
    val stageDir = File(stageBase, "shizuku_stage").apply { mkdirs() }
    val logs = mutableListOf<String>()
    var successCount = 0

    val mkRes = PrivilegeShell.exec("mkdir -p '$SHIZUKU_BIN_DIR'", allowNormalFallback = true)
    if (!mkRes.isSuccess) {
        return false to "Failed to create $SHIZUKU_BIN_DIR: ${mkRes.output}"
    }

    for (name in assetNames) {
        val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (safeName.isBlank()) continue
        val stagedFile = File(stageDir, safeName)
        runCatching {
            context.assets.open("$SHIZUKU_ASSET_BIN_DIR/$name").use { input ->
                FileOutputStream(stagedFile).use { output ->
                    input.copyTo(output)
                }
            }
            val copyRes = PrivilegeShell.exec(
                "cp -f '${stagedFile.absolutePath}' '$SHIZUKU_BIN_DIR/$safeName' && chmod 0755 '$SHIZUKU_BIN_DIR/$safeName'",
                allowNormalFallback = true
            )
            if (copyRes.isSuccess) {
                successCount++
                logs += "OK: $safeName"
            } else {
                logs += "ERR ($safeName): ${copyRes.output.trim()}"
            }
        }.onFailure {
            logs += "ERR ($safeName): ${it.message}"
        }
        runCatching { stagedFile.delete() }
    }

    return (successCount > 0) to "Extracted $successCount/${assetNames.size} to $SHIZUKU_BIN_DIR\n${logs.joinToString("\n")}"
}