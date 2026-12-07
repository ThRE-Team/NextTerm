/*
 *  NextTerm - Partition Backup, Whitelist Flasher, Extended Burn & Loop Mount
 *  Copyright (C) 2026 ThRE Team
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DiscFull
import androidx.compose.material.icons.filled.Eject
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PARTITION_BACKUP_DIR = "/sdcard/NextTerm/Back-UP/partitions"
private const val EXTENDED_MOUNT_POINT = "/data/local/Extended"
private const val LOOP_MOUNT_BASE_DIR = "/data/local/tmp"
private const val PARTITION_STAGE_DIR = "/data/local/tmp/nextterm_part_stage"

private val FLASH_WHITELIST_NAMES = setOf(
    "boot",
    "recovery",
    "dtbo",
    "vbmeta",
    "vendor_boot",
    "init_boot",
    "boot_1",
    "boot_2",
    "recovery_1",
    "recovery_2",
    "system_1",
    "system_2",
    "vendor_1",
    "vendor_2",
    "vbmeta_1",
    "vbmeta_2",
    "cust_1",
    "cust_2",
    "dtbo_1",
    "dtbo_2"
)

private val CRITICAL_BACKUP_NAMES = setOf(
    "boot",
    "boot_1",
    "boot_2",
    "recovery",
    "dtbo",
    "vbmeta",
    "vbmeta_1",
    "vbmeta_2",
    "persist",
    "modemst1",
    "modemst2",
    "fsg"
)

private enum class PartitionTab {
    PARTITIONS,
    EXTENDED,
    LOOP_MOUNT
}

private data class BlockPartitionEntry(
    val name: String,
    val symlinkPath: String,
    val realBlockPath: String,
    val sizeBytes: Long,
    val mountPoint: String?,
    val isFlashWhitelisted: Boolean
)

private data class ActiveLoopMount(
    val loopDevice: String,
    val backingFile: String,
    val mountPoint: String,
    val fsType: String,
    val options: String
)

private data class PartitionEnvSnapshot(
    val hasRoot: Boolean = false,
    val e2fsckPath: String = "",
    val partitions: List<BlockPartitionEntry> = emptyList(),
    val extendedMountedPath: String? = null,
    val activeLoopMounts: List<ActiveLoopMount> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PartitionScreen(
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
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var env by remember { mutableStateOf(PartitionEnvSnapshot()) }
    var selectedTab by remember { mutableStateOf(PartitionTab.PARTITIONS) }

    // Tab 1: Partitions filter & flash state
    var searchQuery by remember { mutableStateOf("") }
    var onlyFlashableFilter by remember { mutableStateOf(false) }
    var flashTargetEntry by remember { mutableStateOf<BlockPartitionEntry?>(null) }
    var stagedPartitionImgPath by remember { mutableStateOf("") }
    var backupBeforeFlash by remember { mutableStateOf(true) }

    // Tab 2: Extended / Linux (kosong secara default demi kewaspadaan)
    var extendedBlockInput by remember { mutableStateOf("") }
    var extendedImgPath by remember { mutableStateOf("") }
    var confirmExtendedBurnDialog by remember { mutableStateOf(false) }

    // Tab 3: Loop mount options
    var mountReadWrite by remember { mutableStateOf(false) }

    // Operation log
    var logOutput by remember {
        mutableStateOf("Ready. Select a partition to backup/flash or mount an image.")
    }

    fun appendLog(header: String, body: String) {
        val clean = body.trim().ifEmpty { "(done)" }
        val entry = "$ $header\n$clean"
        logOutput = if (logOutput.startsWith("Ready.")) {
            entry
        } else {
            val combined = "$logOutput\n\n$entry"
            if (combined.length > 14_000) combined.takeLast(14_000) else combined
        }
    }

    fun reloadPartitions() {
        scope.launch {
            env = withContext(Dispatchers.IO) { probePartitionEnvironment(context) }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadPartitions()
    }

    // File picker untuk Flash Partisi Whitelist
    val partitionImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val target = flashTargetEntry
        if (uri != null && target != null) {
            scope.launch {
                busyMessage = "Staging image file..."
                val name = resolvePartitionUriName(context, uri) ?: "${target.name}.img"
                val staged = withContext(Dispatchers.IO) { stagePartitionUri(context, uri, name) }
                busyMessage = null
                if (staged != null) {
                    stagedPartitionImgPath = staged
                } else {
                    Toast.makeText(context, "Failed to read selected .img file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // File picker untuk Burn Extended Linux Image
    val extendedImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busyMessage = "Staging Linux/OS image..."
                val name = resolvePartitionUriName(context, uri) ?: "linux_rootfs.img"
                val staged = withContext(Dispatchers.IO) { stagePartitionUri(context, uri, name) }
                busyMessage = null
                if (staged != null) {
                    extendedImgPath = staged
                    Toast.makeText(context, "Selected: $name", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to read selected image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // File picker untuk Loop Mount .img ke /data/local/tmp
    val loopMountPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busyMessage = "Mounting image to /data/local/tmp..."
                val name = resolvePartitionUriName(context, uri) ?: "image.img"
                val result = withContext(Dispatchers.IO) {
                    mountUriImageToTmp(context, uri, name, mountReadWrite)
                }
                appendLog("loop-mount $name (${if (mountReadWrite) "rw" else "ro"})", result)
                env = withContext(Dispatchers.IO) { probePartitionEnvironment(context) }
                busyMessage = null
            }
        }
    }

    if (busyMessage != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Processing", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text(
                        text = busyMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {}
        )
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Partitions",
                    subtitle = "Backup, flash & loop mount",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { reloadPartitions() },
                            enabled = busyMessage == null,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Partitions",
                                tint = contentTint,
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
                                text = "Partition backup, image flashing, and loop mounting require superuser (su) access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { reloadPartitions() }) {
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
                    // Tab Switcher: Partitions | Extended | Loop Mount
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedTab == PartitionTab.PARTITIONS,
                                onClick = { selectedTab = PartitionTab.PARTITIONS },
                                label = {
                                    Text(
                                        text = "Partitions",
                                        fontWeight = if (selectedTab == PartitionTab.PARTITIONS) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = contentTint
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedTab == PartitionTab.EXTENDED,
                                onClick = { selectedTab = PartitionTab.EXTENDED },
                                label = {
                                    Text(
                                        text = "Extended",
                                        fontWeight = if (selectedTab == PartitionTab.EXTENDED) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = contentTint
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedTab == PartitionTab.LOOP_MOUNT,
                                onClick = { selectedTab = PartitionTab.LOOP_MOUNT },
                                label = {
                                    Text(
                                        text = "Mount IMG",
                                        fontWeight = if (selectedTab == PartitionTab.LOOP_MOUNT) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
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

                    // TAB 1: PARTITIONS (Backup Semua + Flash Whitelist)
                    if (selectedTab == PartitionTab.PARTITIONS) {
                        item {
                            PartitionCard(
                                title = "Partition Backup & Whitelist Flash",
                                icon = Icons.Filled.Storage,
                                iconTint = ThreAccentMint,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Backup output: $PARTITION_BACKUP_DIR\nFlash is strictly enabled only for unmounted boot/recovery and dual-system (*_1 / *_2) partitions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )

                                Button(
                                    onClick = {
                                        scope.launch {
                                            busyMessage = "Backing up critical partitions..."
                                            val out = withContext(Dispatchers.IO) {
                                                backupCriticalPartitions(env.partitions)
                                            }
                                            appendLog("batch-backup critical", out)
                                            busyMessage = null
                                        }
                                    },
                                    enabled = busyMessage == null && env.partitions.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Backup Critical Partitions", fontWeight = FontWeight.Bold)
                                }

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    placeholder = { Text("Filter partition name (boot, system_2, ...)") },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = !onlyFlashableFilter,
                                        onClick = { onlyFlashableFilter = false },
                                        label = { Text("All (${env.partitions.size})", color = contentTint) }
                                    )
                                    FilterChip(
                                        selected = onlyFlashableFilter,
                                        onClick = { onlyFlashableFilter = true },
                                        label = {
                                            val count = env.partitions.count { it.isFlashWhitelisted && it.mountPoint == null }
                                            Text("Flashable ($count)", color = contentTint)
                                        }
                                    )
                                }
                            }
                        }

                        val filteredPartitions = env.partitions.filter { part ->
                            val matchMode = !onlyFlashableFilter || (part.isFlashWhitelisted && part.mountPoint == null)
                            val matchQuery = searchQuery.isBlank() ||
                                part.name.contains(searchQuery.trim(), ignoreCase = true) ||
                                part.realBlockPath.contains(searchQuery.trim(), ignoreCase = true)
                            matchMode && matchQuery
                        }

                        items(filteredPartitions, key = { it.name }) { part ->
                            val canFlash = part.isFlashWhitelisted && part.mountPoint == null
                            NextCard(
                                cornerRadius = 18.dp,
                                border = cardBorder,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = part.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                        Text(
                                            text = formatPartitionBytes(part.sizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = ThreAccentBlue
                                        )
                                    }

                                    Text(
                                        text = part.realBlockPath + if (part.mountPoint != null) " • mounted: ${part.mountPoint}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = subTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    busyMessage = "Backing up ${part.name}..."
                                                    val res = withContext(Dispatchers.IO) {
                                                        backupSinglePartition(part)
                                                    }
                                                    appendLog("backup ${part.name}", res)
                                                    busyMessage = null
                                                }
                                            },
                                            enabled = busyMessage == null,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Backup")
                                        }

                                        if (canFlash) {
                                            Button(
                                                onClick = {
                                                    flashTargetEntry = part
                                                    stagedPartitionImgPath = ""
                                                    backupBeforeFlash = true
                                                },
                                                enabled = busyMessage == null,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Flash IMG", fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier.padding(horizontal = 8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Lock,
                                                        contentDescription = null,
                                                        tint = subTint,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (part.mountPoint != null) "Mounted" else "Backup Only",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = subTint
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: EXTENDED / LINUX (Burn v1.1 Engine + Manual Block Path Input)
                    if (selectedTab == PartitionTab.EXTENDED) {
                        item {
                            PartitionCard(
                                title = "Extended / Linux Raw Flasher",
                                icon = Icons.Filled.Terminal,
                                iconTint = ThreAccentOrange,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                // Status Binary e2fsck (Auto-Extract)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (env.e2fsckPath.isNotEmpty()) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = if (env.e2fsckPath.isNotEmpty()) ThreAccentMint else ThreAccentOrange,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (env.e2fsckPath.isNotEmpty()) {
                                                "e2fsck ready"
                                            } else {
                                                "e2fsck not extracted"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = contentTint
                                        )
                                    }
                                    if (env.e2fsckPath.isEmpty()) {
                                        TextButton(
                                            onClick = {
                                                scope.launch {
                                                    busyMessage = "Extracting bundled e2fsck..."
                                                    val log = withContext(Dispatchers.IO) {
                                                        ensureE2fsckBinary(context)
                                                    }
                                                    appendLog("prepare e2fsck", log)
                                                    env = withContext(Dispatchers.IO) { probePartitionEnvironment(context) }
                                                    busyMessage = null
                                                }
                                            }
                                        ) {
                                            Text("Auto Setup")
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ThreAccentOrange.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Caution: Enter the exact target block device path manually. Writing to the wrong block device will overwrite partitions permanently.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentTint,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                OutlinedTextField(
                                    value = extendedBlockInput,
                                    onValueChange = { extendedBlockInput = it.trim() },
                                    singleLine = true,
                                    label = { Text("Target Block Device Path") },
                                    placeholder = { Text("Example: /dev/block/sda22") },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedButton(
                                    onClick = { extendedImgPicker.launch(arrayOf("*/*")) },
                                    enabled = busyMessage == null,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (extendedImgPath.isEmpty()) {
                                            "Select Raw Linux / OS .img"
                                        } else {
                                            File(extendedImgPath).name
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = { confirmExtendedBurnDialog = true },
                                    enabled = busyMessage == null &&
                                        extendedBlockInput.startsWith("/dev/block/") &&
                                        extendedImgPath.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Burn Image & Run e2fsck", fontWeight = FontWeight.Bold)
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )

                                Text(
                                    text = "Extended Partition Quick Actions ($EXTENDED_MOUNT_POINT)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subTint
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val block = extendedBlockInput.trim()
                                            scope.launch {
                                                busyMessage = "Running e2fsck -fy..."
                                                val res = withContext(Dispatchers.IO) {
                                                    runStandaloneE2fsck(context, block)
                                                }
                                                appendLog("e2fsck -fy $block", res)
                                                busyMessage = null
                                            }
                                        },
                                        enabled = busyMessage == null && extendedBlockInput.startsWith("/dev/block/"),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Check FS")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val block = extendedBlockInput.trim()
                                            scope.launch {
                                                busyMessage = "Mounting to $EXTENDED_MOUNT_POINT..."
                                                val res = withContext(Dispatchers.IO) {
                                                    mountBlockToExtended(block)
                                                }
                                                appendLog("mount $block -> $EXTENDED_MOUNT_POINT", res)
                                                env = withContext(Dispatchers.IO) { probePartitionEnvironment(context) }
                                                busyMessage = null
                                            }
                                        },
                                        enabled = busyMessage == null && extendedBlockInput.startsWith("/dev/block/"),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Mount")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                busyMessage = "Unmounting $EXTENDED_MOUNT_POINT..."
                                                val res = withContext(Dispatchers.IO) {
                                                    unmountExtendedDir()
                                                }
                                                appendLog("umount $EXTENDED_MOUNT_POINT", res)
                                                env = withContext(Dispatchers.IO) { probePartitionEnvironment(context) }
                                                busyMessage = null
                                            }
                                        },
                                        enabled = busyMessage == null,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Unmount")
                                    }
                                }
                            }
                        }
                    }

                    // TAB 3: LOOP MOUNT IMAGE KE /data/local/tmp
                    if (selectedTab == PartitionTab.LOOP_MOUNT) {
                        item {
                            PartitionCard(
                                title = "Loop Mount Image to /data/local/tmp",
                                icon = Icons.Filled.DiscFull,
                                iconTint = ThreAccentBlue,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                Text(
                                    text = "Mount raw .img files (system, vendor, rootfs, or partition dumps) into $LOOP_MOUNT_BASE_DIR/mnt_<name> to inspect or edit files inside N-Term File Manager.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = mountReadWrite,
                                        onCheckedChange = { mountReadWrite = it }
                                    )
                                    Text(
                                        text = "Mount as Read-Write (rw) instead of Read-Only (ro)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentTint
                                    )
                                }

                                Button(
                                    onClick = { loopMountPicker.launch(arrayOf("*/*")) },
                                    enabled = busyMessage == null,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Select .img & Loop Mount", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            PartitionCard(
                                title = "Active Loop Mounts (${env.activeLoopMounts.size})",
                                icon = Icons.Filled.Storage,
                                iconTint = ThreAccentMint,
                                cardBorder = cardBorder,
                                contentTint = contentTint
                            ) {
                                if (env.activeLoopMounts.isEmpty()) {
                                    Text(
                                        text = "No active loop image mounts found in $LOOP_MOUNT_BASE_DIR.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                } else {
                                    env.activeLoopMounts.forEach { lm ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = lm.mountPoint,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = contentTint
                                            )
                                            Text(
                                                text = "${lm.loopDevice} • ${lm.fsType} • ${lm.backingFile}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = subTint,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(top = 2.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("Mount Path", lm.mountPoint))
                                                        Toast.makeText(context, "Copied: ${lm.mountPoint}", Toast.LENGTH_SHORT).show()
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Copy Path")
                                                }
                                                Button(
                                                    onClick = {
                                                        scope.launch {
                                                            busyMessage = "Unmounting ${lm.mountPoint}..."
                                                            val res = withContext(Dispatchers.IO) {
                                                                unmountLoopMount(lm)
                                                            }
                                                            appendLog("umount -d ${lm.mountPoint}", res)
                                                            env = withContext(Dispatchers.IO) { probePartitionEnvironment(context) }
                                                            busyMessage = null
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Icon(Icons.Filled.Eject, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Unmount")
                                                }
                                            }
                                            HorizontalDivider(
                                                modifier = Modifier.padding(top = 6.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // OPERATION LOG CARD (Tampil di semua tab)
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
                                        text = "Operation Log",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Partition Log", logOutput))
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
                                            onClick = { logOutput = "Ready." },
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
                                        .heightIn(min = 110.dp, max = 240.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = logOutput,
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

    // Dialog Flash Whitelist Partition (boot, recovery, *_1, *_2)
    flashTargetEntry?.let { target ->
        AlertDialog(
            onDismissRequest = { flashTargetEntry = null },
            title = { Text("Flash Partition: ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Target Block: ${target.realBlockPath}\nCapacity: ${formatPartitionBytes(target.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                    OutlinedButton(
                        onClick = { partitionImgPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (stagedPartitionImgPath.isEmpty()) "Choose .img File" else File(stagedPartitionImgPath).name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = backupBeforeFlash,
                            onCheckedChange = { backupBeforeFlash = it }
                        )
                        Text(
                            text = "Auto-backup ${target.name} before flashing",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val imgPath = stagedPartitionImgPath
                        val doBackup = backupBeforeFlash
                        flashTargetEntry = null
                        scope.launch {
                            busyMessage = "Flashing ${target.name}..."
                            val out = withContext(Dispatchers.IO) {
                                flashWhitelistedPartition(target, imgPath, doBackup)
                            }
                            appendLog("flash ${target.name}", out)
                            busyMessage = null
                        }
                    },
                    enabled = stagedPartitionImgPath.isNotEmpty()
                ) {
                    Text("Flash Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { flashTargetEntry = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Dialog Konfirmasi Burn Extended / Linux
    if (confirmExtendedBurnDialog) {
        val block = extendedBlockInput.trim()
        val img = extendedImgPath
        AlertDialog(
            onDismissRequest = { confirmExtendedBurnDialog = false },
            title = { Text("Confirm Extended Raw Burn", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Verify the target block path carefully:\n\n" +
                        "Target: $block\n" +
                        "Image: ${File(img).name}\n\n" +
                        "Steps to execute:\n" +
                        "1. Check Android Sparse magic header\n" +
                        "2. Unmount $block if mounted\n" +
                        "3. dd if=<image> of=$block bs=4M && sync\n" +
                        "4. Auto-repair filesystem with e2fsck -fy"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmExtendedBurnDialog = false
                        scope.launch {
                            busyMessage = "Burning image & running e2fsck on $block..."
                            val out = withContext(Dispatchers.IO) {
                                burnExtendedRawImage(context, block, img)
                            }
                            appendLog("burn $block ${File(img).name}", out)
                            env = withContext(Dispatchers.IO) { probePartitionEnvironment(context) }
                            busyMessage = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Burn Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmExtendedBurnDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PartitionCard(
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

private fun probePartitionEnvironment(context: Context): PartitionEnvSnapshot {
    val idOut = execPartRootOut("id")
    if (idOut == null || !idOut.contains("uid=0")) {
        return PartitionEnvSnapshot(hasRoot = false)
    }

    val e2fsck = resolveE2fsckPath(context)
    val mountsRaw = execPartRootOut("cat /proc/mounts 2>/dev/null").orEmpty()
    val mountMap = mutableMapOf<String, String>()
    mountsRaw.lineSequence().forEach { line ->
        val cols = line.split(' ')
        if (cols.size >= 2 && cols[0].startsWith("/dev/")) {
            mountMap[cols[0]] = cols[1]
        }
    }

    val scanScript = """
        BASE=""
        if [ -d "/dev/block/by-name" ]; then
            BASE="/dev/block/by-name"
        elif [ -d "/dev/block/bootdevice/by-name" ]; then
            BASE="/dev/block/bootdevice/by-name"
        fi
        [ -z "${'$'}BASE" ] && exit 0
        for p in "${'$'}BASE"/*; do
            [ -e "${'$'}p" ] || continue
            NAME=${'$'}(basename "${'$'}p")
            [ "${'$'}NAME" = "Riefe" ] && continue
            [ "${'$'}NAME" = "riefe" ] && continue
            [ "${'$'}NAME" = "Extended" ] && continue
            REAL=${'$'}(readlink -f "${'$'}p" 2>/dev/null || echo "${'$'}p")
            SZ=${'$'}(blockdev --getsize64 "${'$'}REAL" 2>/dev/null || echo 0)
            echo "${'$'}NAME|${'$'}p|${'$'}REAL|${'$'}SZ"
        done
    """.trimIndent()

    val partitions = execPartRootOut(scanScript)
        .orEmpty()
        .lineSequence()
        .mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 4) return@mapNotNull null
            val name = parts[0].trim()
            val sym = parts[1].trim()
            val real = parts[2].trim()
            val sz = parts[3].trim().toLongOrNull() ?: 0L
            val lower = name.lowercase(Locale.US)
            BlockPartitionEntry(
                name = name,
                symlinkPath = sym,
                realBlockPath = real,
                sizeBytes = sz,
                mountPoint = mountMap[real] ?: mountMap[sym],
                isFlashWhitelisted = lower in FLASH_WHITELIST_NAMES
            )
        }
        .sortedWith(compareByDescending<BlockPartitionEntry> { it.isFlashWhitelisted }.thenBy { it.name.lowercase(Locale.US) })
        .toList()

    // Cek active loop mounts di /data/local/tmp
    val loopMounts = mutableListOf<ActiveLoopMount>()
    mountsRaw.lineSequence().forEach { line ->
        val cols = line.split(' ')
        if (cols.size >= 4 && cols[0].startsWith("/dev/block/loop") && cols[1].startsWith(LOOP_MOUNT_BASE_DIR)) {
            val loopDev = cols[0]
            val backing = execPartRootOut("losetup \"$loopDev\" 2>/dev/null")
                ?.substringAfter('(')
                ?.substringBefore(')')
                ?.trim()
                .orEmpty()
            loopMounts += ActiveLoopMount(
                loopDevice = loopDev,
                backingFile = backing.ifEmpty { "loop image" },
                mountPoint = cols[1],
                fsType = cols[2],
                options = cols[3]
            )
        }
    }

    val extMounted = mountsRaw.lineSequence()
        .map { it.split(' ') }
        .firstOrNull { it.size >= 2 && it[1] == EXTENDED_MOUNT_POINT }
        ?.getOrNull(0)

    return PartitionEnvSnapshot(
        hasRoot = true,
        e2fsckPath = e2fsck,
        partitions = partitions,
        extendedMountedPath = extMounted,
        activeLoopMounts = loopMounts
    )
}

private fun resolveE2fsckPath(context: Context): String {
    val localBin = File(context.filesDir, "host_bin/e2fsck").absolutePath
    val candidates = listOf(
        localBin,
        "/data/adb/ksu/bin/e2fsck",
        "/data/adb/ap/bin/e2fsck",
        "/system/bin/e2fsck",
        "/vendor/bin/e2fsck"
    )
    for (path in candidates) {
        if (execPartRootOut("[ -x \"$path\" ] && echo OK")?.trim() == "OK") {
            return path
        }
    }
    if (execPartRootOut("command -v e2fsck >/dev/null 2>&1 && echo OK")?.trim() == "OK") {
        return "e2fsck"
    }
    return ""
}

private fun ensureE2fsckBinary(context: Context): String {
    val existing = resolveE2fsckPath(context)
    if (existing.isNotEmpty()) {
        return "[+] e2fsck already available at: $existing"
    }

    val outDir = File(context.filesDir, "host_bin").apply { mkdirs() }
    val outFile = File(outDir, "e2fsck")
    val rootAssets = runCatching { context.assets.list("")?.toSet() ?: emptySet() }.getOrDefault(emptySet())
    val binAssets = runCatching {
        context.assets.list("bin")?.map { "bin/$it" }?.toSet() ?: emptySet()
    }.getOrDefault(emptySet())

    val assetPath = when {
        "e2fsck" in rootAssets -> "e2fsck"
        "bin/e2fsck" in binAssets -> "bin/e2fsck"
        else -> null
    } ?: return "[-] Bundled e2fsck asset not found in APK."

    return runCatching {
        context.assets.open(assetPath).use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        outFile.setExecutable(true, false)
        execPartRootOut("chmod 0755 \"${outFile.absolutePath}\"")
        "[+] Auto-extracted e2fsck -> ${outFile.absolutePath} (${outFile.length() / 1024} KB)"
    }.getOrElse {
        "[-] Failed to extract e2fsck: ${it.message}"
    }
}

private fun backupSinglePartition(part: BlockPartitionEntry): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val outFile = "$PARTITION_BACKUP_DIR/${part.name}_$stamp.img"
    val cmd = """
        mkdir -p "$PARTITION_BACKUP_DIR"
        dd if="${part.realBlockPath}" of="$outFile" bs=4096 conv=fsync 2>&1 || exit 1
        sha256sum "$outFile" > "$outFile.sha256" 2>/dev/null
        echo "[+] Backup saved: $outFile"
    """.trimIndent()
    return execPartRootOut(cmd) ?: "[-] Backup failed for ${part.name}"
}

private fun backupCriticalPartitions(all: List<BlockPartitionEntry>): String {
    val targets = all.filter { it.name.lowercase(Locale.US) in CRITICAL_BACKUP_NAMES }
    if (targets.isEmpty()) return "[-] No critical partitions found."
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val folder = "$PARTITION_BACKUP_DIR/critical_$stamp"
    val sb = StringBuilder()
    execPartRootOut("mkdir -p \"$folder\"")
    for (part in targets) {
        val dest = "$folder/${part.name}.img"
        val ok = execPartRootOut("dd if=\"${part.realBlockPath}\" of=\"$dest\" bs=4096 conv=fsync >/dev/null 2>&1 && echo OK")?.trim() == "OK"
        if (ok) {
            execPartRootOut("sha256sum \"$dest\" > \"$dest.sha256\" 2>/dev/null")
            sb.appendLine("[+] ${part.name} -> $dest")
        } else {
            sb.appendLine("[-] Failed: ${part.name}")
        }
    }
    return sb.toString()
}

private fun flashWhitelistedPartition(
    part: BlockPartitionEntry,
    stagedImgPath: String,
    backupFirst: Boolean
): String {
    val sb = StringBuilder()
    // Re-check /proc/mounts secara real-time sebelum menulis
    val activeMount = execPartRootOut("grep -w \"${part.realBlockPath}\" /proc/mounts")
    if (!activeMount.isNullOrBlank()) {
        return "[ABORTED] ${part.realBlockPath} is currently mounted! Refusing to flash."
    }

    val imgSize = execPartRootOut("stat -c %s \"$stagedImgPath\" 2>/dev/null || wc -c < \"$stagedImgPath\"")
        ?.trim()?.toLongOrNull() ?: 0L
    if (part.sizeBytes > 0L && imgSize > part.sizeBytes) {
        return "[ABORTED] Image size (${formatPartitionBytes(imgSize)}) exceeds ${part.name} capacity (${formatPartitionBytes(part.sizeBytes)})."
    }

    if (backupFirst) {
        val bkpLog = backupSinglePartition(part)
        sb.appendLine(bkpLog)
        if (!bkpLog.contains("[+]")) {
            return "$sb[ABORTED] Auto-backup failed before flash."
        }
    }

    val flashCmd = """
        dd if="$stagedImgPath" of="${part.realBlockPath}" bs=4096 conv=fsync 2>&1
        RC=${'$'}?
        rm -f "$stagedImgPath"
        exit ${'$'}RC
    """.trimIndent()
    val out = execPartRootOut(flashCmd) ?: "dd error"
    sb.appendLine(out)
    sb.append("[+] Flashed image to ${part.name} (${part.realBlockPath})")
    return sb.toString()
}

private fun burnExtendedRawImage(
    context: Context,
    partitionPath: String,
    stagedImgPath: String
): String {
    val sb = StringBuilder()

    // 1. Pastikan binary e2fsck tersedia (auto-extract dari aset APK jika belum ada)
    val setupLog = ensureE2fsckBinary(context)
    sb.appendLine(setupLog)
    val e2fsckBin = resolveE2fsckPath(context)
    if (e2fsckBin.isEmpty()) {
        return "$sb[-] Error: e2fsck binary not available!"
    }

    // 2. Validasi block device & file image
    if (execPartRootOut("[ -b \"$partitionPath\" ] && echo OK")?.trim() != "OK") {
        return "$sb[-] Error: Block device $partitionPath not found!"
    }
    if (execPartRootOut("[ -f \"$stagedImgPath\" ] && echo OK")?.trim() != "OK") {
        return "$sb[-] Error: Staged image $stagedImgPath not found!"
    }

    // 3. Cek magic bytes Android Sparse Image (0xED87913A / little-endian 3a9187ed)
    val magic = execPartRootOut("od -An -N4 -tx4 \"$stagedImgPath\" | tr -d ' \\n'")?.trim().orEmpty()
    if (magic.equals("3a9187ed", ignoreCase = true) || magic.equals("ed26ff3a", ignoreCase = true)) {
        execPartRootOut("rm -f \"$stagedImgPath\"")
        return "$sb[-] Error: File ini adalah Android Sparse Image (magic=$magic)!\n[!] Konversi ke Raw Image terlebih dahulu sebelum burn via dd."
    }
    sb.appendLine("[+] File check passed: Raw Image detected.")

    // 4. Unmount jika sedang ter-mount
    execPartRootOut(
        """
        if mount | grep -q "$partitionPath"; then
            umount -l "$partitionPath" 2>/dev/null || umount -l "$EXTENDED_MOUNT_POINT" 2>/dev/null
        fi
        """.trimIndent()
    )

    // 5. Flash menggunakan dd bs=4M && sync
    val ddOut = execPartRootOut("dd if=\"$stagedImgPath\" of=\"$partitionPath\" bs=4M 2>&1 && sync")
        ?: "[-] dd execution failed"
    sb.appendLine(ddOut)
    execPartRootOut("rm -f \"$stagedImgPath\"")

    // 6. Auto-repair filesystem menggunakan e2fsck -fy
    val fsckCmd = """
        "$e2fsckBin" -fy "$partitionPath" 2>&1
        RES=${'$'}?
        echo "E2FSCK_EXIT=${'$'}RES"
    """.trimIndent()
    val fsckOut = execPartRootOut(fsckCmd).orEmpty()
    val exitCode = fsckOut.lines()
        .firstOrNull { it.startsWith("E2FSCK_EXIT=") }
        ?.removePrefix("E2FSCK_EXIT=")
        ?.trim()
        ?.toIntOrNull() ?: -1

    sb.appendLine(fsckOut.lines().filterNot { it.startsWith("E2FSCK_EXIT=") }.joinToString("\n"))
    when (exitCode) {
        0, 1 -> sb.append("[+] Flash & e2fsck Repair SUCCESS! (exit=$exitCode)")
        2 -> sb.append("[!] Filesystem repaired, reboot recommended (exit=2)")
        else -> sb.append("[-] Error: e2fsck failed with exit code $exitCode")
    }
    return sb.toString()
}

private fun runStandaloneE2fsck(context: Context, partitionPath: String): String {
    val setupLog = ensureE2fsckBinary(context)
    val e2fsckBin = resolveE2fsckPath(context)
    if (e2fsckBin.isEmpty()) return "$setupLog\n[-] e2fsck binary unavailable."

    val out = execPartRootOut(
        """
        if mount | grep -q "$partitionPath"; then
            umount -l "$partitionPath" 2>/dev/null || umount -l "$EXTENDED_MOUNT_POINT" 2>/dev/null
        fi
        "$e2fsckBin" -fy "$partitionPath" 2>&1
        echo "Exit code: ${'$'}?"
        """.trimIndent()
    ) ?: "[-] Failed to run e2fsck"
    return "$setupLog\n$out"
}

private fun mountBlockToExtended(partitionPath: String): String {
    if (execPartRootOut("[ -b \"$partitionPath\" ] && echo OK")?.trim() != "OK") {
        return "[-] Block device $partitionPath not found."
    }
    val cmd = """
        mkdir -p "$EXTENDED_MOUNT_POINT"
        mount -t ext4 "$partitionPath" "$EXTENDED_MOUNT_POINT" 2>&1 || mount "$partitionPath" "$EXTENDED_MOUNT_POINT" 2>&1 || exit 1
        echo "[+] Mounted $partitionPath -> $EXTENDED_MOUNT_POINT"
    """.trimIndent()
    return execPartRootOut(cmd) ?: "[-] Mount failed"
}

private fun unmountExtendedDir(): String {
    val cmd = """
        umount -l "$EXTENDED_MOUNT_POINT" 2>&1 && echo "[+] Unmounted $EXTENDED_MOUNT_POINT"
    """.trimIndent()
    return execPartRootOut(cmd) ?: "[-] Nothing mounted at $EXTENDED_MOUNT_POINT"
}

private fun mountUriImageToTmp(
    context: Context,
    uri: Uri,
    fileName: String,
    readWrite: Boolean
): String {
    val cleanBase = fileName.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_").ifEmpty { "img" }
    val imgStoreDir = "$LOOP_MOUNT_BASE_DIR/nextterm_loop_imgs"
    val imgDest = "$imgStoreDir/${cleanBase}.img"
    val mountPoint = "$LOOP_MOUNT_BASE_DIR/mnt_$cleanBase"

    val cacheTemp = File(context.cacheDir, "${cleanBase}_tmp.img")
    val copied = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(cacheTemp).use { output -> input.copyTo(output) }
        } != null
    }.getOrDefault(false)

    if (!copied) return "[-] Failed to read selected .img file."

    val modeOpt = if (readWrite) "loop,rw" else "loop,ro"
    val cmd = """
        mkdir -p "$imgStoreDir" "$mountPoint"
        cp "${cacheTemp.absolutePath}" "$imgDest"
        mount -o $modeOpt "$imgDest" "$mountPoint" 2>&1 || exit 1
        echo "[+] Mounted at $mountPoint ($modeOpt)"
    """.trimIndent()
    val res = execPartRootOut(cmd)
    cacheTemp.delete()
    return res ?: "[-] Loop mount failed (ensure raw image format, not sparse)."
}

private fun unmountLoopMount(lm: ActiveLoopMount): String {
    val cmd = """
        umount -d "${lm.mountPoint}" 2>&1 || umount -l "${lm.mountPoint}" 2>&1
        losetup -d "${lm.loopDevice}" 2>/dev/null
        rmdir "${lm.mountPoint}" 2>/dev/null
        echo "[+] Unmounted ${lm.mountPoint}"
    """.trimIndent()
    return execPartRootOut(cmd) ?: "[-] Failed to unmount ${lm.mountPoint}"
}

private fun stagePartitionUri(context: Context, uri: Uri, fileName: String): String? {
    val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val cacheFile = File(context.cacheDir, safeName)
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(cacheFile).use { output -> input.copyTo(output) }
        } ?: return null

        val destPath = "$PARTITION_STAGE_DIR/$safeName"
        execPartRootOut("mkdir -p \"$PARTITION_STAGE_DIR\" && cp \"${cacheFile.absolutePath}\" \"$destPath\" && chmod 0644 \"$destPath\"")
        cacheFile.delete()
        destPath
    }.getOrNull()
}

private fun resolvePartitionUriName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
}

private fun formatPartitionBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

private fun execPartRootOut(cmd: String): String? {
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
