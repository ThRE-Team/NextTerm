/*
 *  NextTerm - Universal zRAM Resizer & Compression Tuner
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.tuner

import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ZRAM_BOOT_SCRIPT_PATH = "/data/adb/service.d/n_zram.sh"

private data class ZramSnapshot(
    val rootAvailable: Boolean,
    val deviceSupported: Boolean,
    val totalRamBytes: Long,
    val diskSizeBytes: Long,
    val origDataSizeBytes: Long,
    val comprDataSizeBytes: Long,
    val memUsedTotalBytes: Long,
    val activeAlgo: String,
    val availableAlgos: List<String>,
    val swappiness: Int,
    val bootScriptEnabled: Boolean
)

private val ZramSizePresets = listOf(
    "Off (0)" to "0",
    "1 GB" to "1G",
    "2 GB" to "2G",
    "3 GB" to "3G",
    "4 GB" to "4G",
    "6 GB" to "6G",
    "8 GB" to "8G"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ZramScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subTint = if (visualConfig.hasCustomBg) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    var snapshot by remember { mutableStateOf<ZramSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }

    var sizeInput by remember { mutableStateOf("2G") }
    var selectedAlgo by remember { mutableStateOf("lz4") }
    var swappinessSlider by remember { mutableFloatStateOf(100f) }

    fun reloadZramState(syncInputs: Boolean = false) {
        scope.launch {
            isLoading = true
            val data = withContext(Dispatchers.IO) { readZramSnapshot() }
            snapshot = data
            if (syncInputs && data.deviceSupported) {
                sizeInput = suggestSizeToken(data.diskSizeBytes)
                if (data.activeAlgo.isNotBlank()) {
                    selectedAlgo = data.activeAlgo
                }
                swappinessSlider = data.swappiness.coerceIn(0, 200).toFloat()
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadZramState(syncInputs = true)
    }

    if (isApplying) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Reconfiguring zRAM") },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text(
                        text = "Flushing swap pages, resetting /dev/block/zram0, and activating new size...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {}
        )
    }

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            topBar = {
                NextSimpleTopBar(
                    title = "zRAM Tuner",
                    subtitle = "Swap resizer & compression",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { reloadZramState(syncInputs = false) },
                            enabled = !isLoading && !isApplying,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh zRAM Info",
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
            val current = snapshot

            if (isLoading && current == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (current == null || !current.rootAvailable || !current.deviceSupported) {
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
                            modifier = Modifier.padding(20.dp),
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
                                text = if (current?.rootAvailable == false) {
                                    "Root Access Required"
                                } else {
                                    "zRAM Device Not Found"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = if (current?.rootAvailable == false) {
                                    "Root (su) permission is required to resize and configure /dev/block/zram0."
                                } else {
                                    "Kernel does not expose /dev/block/zram0 on this device."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                            Button(onClick = { reloadZramState(syncInputs = true) }) {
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
                    // Card 1: Live zRAM Telemetry
                    item {
                        NextCard(
                            cornerRadius = 20.dp,
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SdStorage,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Active zRAM Status",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                val ramRatioText = if (current.totalRamBytes > 0L && current.diskSizeBytes > 0L) {
                                    val pct = ((current.diskSizeBytes.toDouble() / current.totalRamBytes.toDouble()) * 100.0).roundToInt()
                                    " ($pct% of ${formatZramBytes(current.totalRamBytes)} RAM)"
                                } else {
                                    ""
                                }

                                ZramInfoRow(
                                    label = "Disksize",
                                    value = if (current.diskSizeBytes == 0L) {
                                        "Disabled (0 B)"
                                    } else {
                                        "${formatZramBytes(current.diskSizeBytes)}$ramRatioText"
                                    },
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                ZramInfoRow(
                                    label = "Algorithm",
                                    value = current.activeAlgo.ifBlank { "default" },
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                ZramInfoRow(
                                    label = "Original Data",
                                    value = formatZramBytes(current.origDataSizeBytes),
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                ZramInfoRow(
                                    label = "Compressed in RAM",
                                    value = formatZramBytes(current.memUsedTotalBytes),
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                ZramInfoRow(
                                    label = "VM Swappiness",
                                    value = "${current.swappiness}",
                                    contentTint = contentTint,
                                    subTint = subTint
                                )

                                if (current.diskSizeBytes > 0L) {
                                    val usageFraction = (current.origDataSizeBytes.toFloat() /
                                        current.diskSizeBytes.toFloat()).coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { usageFraction },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Card 2: Size & Compression Configurator
                    item {
                        NextCard(
                            cornerRadius = 20.dp,
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Compress,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Resize & Compression",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                Text(
                                    text = "Size Presets",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subTint
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ZramSizePresets.forEach { (label, token) ->
                                        val selected = sizeInput.trim().equals(token, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            enabled = !isApplying,
                                            onClick = { sizeInput = token },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = sizeInput,
                                    onValueChange = { sizeInput = it },
                                    singleLine = true,
                                    enabled = !isApplying,
                                    label = { Text("Custom Size (e.g. 2G, 3072M, 0)") },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (current.availableAlgos.isNotEmpty()) {
                                    Text(
                                        text = "Compression Algorithm",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = subTint
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        current.availableAlgos.forEach { algo ->
                                            val isSelected = selectedAlgo == algo
                                            FilterChip(
                                                selected = isSelected,
                                                enabled = !isApplying,
                                                onClick = { selectedAlgo = algo },
                                                label = { Text(algo) },
                                                leadingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            )
                                        }
                                    }
                                }

                                // Swappiness Slider
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "vm.swappiness",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = subTint
                                        )
                                        Text(
                                            text = "${swappinessSlider.roundToInt()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = swappinessSlider,
                                        onValueChange = { swappinessSlider = it },
                                        valueRange = 0f..200f,
                                        steps = 19,
                                        enabled = !isApplying
                                    )
                                }

                                Button(
                                    onClick = {
                                        val cleanSize = sizeInput.trim()
                                        if (cleanSize.isEmpty()) {
                                            Toast.makeText(
                                                context,
                                                "Enter valid zRAM size (e.g. 2G or 0)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@Button
                                        }
                                        val targetSwappiness = swappinessSlider.roundToInt()
                                        scope.launch {
                                            isApplying = true
                                            val ok = withContext(Dispatchers.IO) {
                                                applyZramConfig(
                                                    sizeToken = cleanSize,
                                                    algo = selectedAlgo,
                                                    swappiness = targetSwappiness
                                                )
                                            }
                                            val refreshed = withContext(Dispatchers.IO) {
                                                readZramSnapshot()
                                            }
                                            snapshot = refreshed
                                            if (refreshed.bootScriptEnabled && ok) {
                                                withContext(Dispatchers.IO) {
                                                    writeZramBootScript(
                                                        sizeToken = cleanSize,
                                                        algo = selectedAlgo,
                                                        swappiness = targetSwappiness
                                                    )
                                                }
                                            }
                                            isApplying = false
                                            Toast.makeText(
                                                context,
                                                if (ok) "zRAM updated ($cleanSize • $selectedAlgo)" else "Failed to apply zRAM",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    enabled = !isApplying,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Memory,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Apply zRAM Configuration")
                                }
                            }
                        }
                    }

                    // Card 3: Persistence (/data/adb/service.d/n_zram.sh)
                    item {
                        NextCard(
                            cornerRadius = 20.dp,
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RestartAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Apply on Boot",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                        Text(
                                            text = "Persist settings via $ZRAM_BOOT_SCRIPT_PATH",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subTint
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Switch(
                                    checked = current.bootScriptEnabled,
                                    enabled = !isApplying,
                                    onCheckedChange = { enable ->
                                        scope.launch {
                                            isApplying = true
                                            val token = sizeInput.trim().ifEmpty {
                                                suggestSizeToken(current.diskSizeBytes)
                                            }
                                            val ok = withContext(Dispatchers.IO) {
                                                if (enable) {
                                                    writeZramBootScript(
                                                        sizeToken = token,
                                                        algo = selectedAlgo,
                                                        swappiness = swappinessSlider.roundToInt()
                                                    )
                                                } else {
                                                    removeZramBootScript()
                                                }
                                            }
                                            snapshot = withContext(Dispatchers.IO) {
                                                readZramSnapshot()
                                            }
                                            isApplying = false
                                            Toast.makeText(
                                                context,
                                                if (ok && enable) {
                                                    "Saved n_zram.sh to service.d"
                                                } else if (ok) {
                                                    "Removed n_zram.sh"
                                                } else {
                                                    "Failed to update service.d script"
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZramInfoRow(
    label: String,
    value: String,
    contentTint: Color,
    subTint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = subTint
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = contentTint
        )
    }
}

private fun formatZramBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

private fun suggestSizeToken(bytes: Long): String {
    if (bytes <= 0L) return "0"
    val gb = bytes / (1024L * 1024L * 1024L)
    if (gb > 0L && bytes % (1024L * 1024L * 1024L) == 0L) {
        return "${gb}G"
    }
    val mb = bytes / (1024L * 1024L)
    return "${mb}M"
}

private fun readZramSnapshot(): ZramSnapshot {
    val probe = """
        if [ -e "/dev/block/zram0" ]; then echo "DEV=1"; else echo "DEV=0"; fi
        if [ -f "$ZRAM_BOOT_SCRIPT_PATH" ]; then echo "BOOT=1"; else echo "BOOT=0"; fi
        echo "MEMTOTAL=$(awk '/MemTotal:/ {print $2 * 1024}' /proc/meminfo 2>/dev/null)"
        echo "DISKSIZE=$(cat /sys/block/zram0/disksize 2>/dev/null)"
        echo "ALGO_RAW=$(cat /sys/block/zram0/comp_algorithm 2>/dev/null)"
        echo "MM_STAT=$(cat /sys/block/zram0/mm_stat 2>/dev/null)"
        echo "SWAPPINESS=$(cat /proc/sys/vm/swappiness 2>/dev/null)"
    """.trimIndent()

    val out = runTunerRootOutput(probe)
        ?: return ZramSnapshot(
            rootAvailable = false,
            deviceSupported = false,
            totalRamBytes = 0L,
            diskSizeBytes = 0L,
            origDataSizeBytes = 0L,
            comprDataSizeBytes = 0L,
            memUsedTotalBytes = 0L,
            activeAlgo = "",
            availableAlgos = emptyList(),
            swappiness = 60,
            bootScriptEnabled = false
        )

    var devExists = false
    var bootEnabled = false
    var memTotal = 0L
    var diskSize = 0L
    var algoRaw = ""
    var mmStat = ""
    var swappiness = 60

    out.lines().forEach { line ->
        when {
            line.startsWith("DEV=") -> devExists = line.removePrefix("DEV=").trim() == "1"
            line.startsWith("BOOT=") -> bootEnabled = line.removePrefix("BOOT=").trim() == "1"
            line.startsWith("MEMTOTAL=") -> memTotal = line.removePrefix("MEMTOTAL=").trim().toLongOrNull() ?: 0L
            line.startsWith("DISKSIZE=") -> diskSize = line.removePrefix("DISKSIZE=").trim().toLongOrNull() ?: 0L
            line.startsWith("ALGO_RAW=") -> algoRaw = line.removePrefix("ALGO_RAW=").trim()
            line.startsWith("MM_STAT=") -> mmStat = line.removePrefix("MM_STAT=").trim()
            line.startsWith("SWAPPINESS=") -> swappiness = line.removePrefix("SWAPPINESS=").trim().toIntOrNull() ?: 60
        }
    }

    var activeAlgo = ""
    val availableAlgos = algoRaw
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .map { token ->
            if (token.startsWith("[") && token.endsWith("]")) {
                val clean = token.substring(1, token.length - 1)
                activeAlgo = clean
                clean
            } else {
                token
            }
        }

    val mmParts = mmStat.split("\\s+".toRegex()).mapNotNull { it.toLongOrNull() }
    val origData = mmParts.getOrElse(0) { 0L }
    val comprData = mmParts.getOrElse(1) { 0L }
    val memUsed = mmParts.getOrElse(2) { comprData }

    return ZramSnapshot(
        rootAvailable = true,
        deviceSupported = devExists,
        totalRamBytes = memTotal,
        diskSizeBytes = diskSize,
        origDataSizeBytes = origData,
        comprDataSizeBytes = comprData,
        memUsedTotalBytes = memUsed,
        activeAlgo = activeAlgo,
        availableAlgos = availableAlgos,
        swappiness = swappiness,
        bootScriptEnabled = bootEnabled
    )
}

private fun applyZramConfig(sizeToken: String, algo: String, swappiness: Int): Boolean {
    val safeSize = sizeToken.replace("[^0-9a-zA-Z]".toRegex(), "")
    val safeAlgo = algo.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    if (safeSize.isEmpty()) return false

    val cmd = buildString {
        appendLine("ZRAM_DEV=\"/dev/block/zram0\"")
        appendLine("ZRAM_SYS=\"/sys/block/zram0\"")
        appendLine("[ -e \"\$ZRAM_DEV\" ] || exit 1")
        appendLine("swapoff \"\$ZRAM_DEV\" 2>/dev/null")
        appendLine("echo 1 > \"\$ZRAM_SYS/reset\"")
        if (safeSize == "0" || safeSize.equals("0M", true) || safeSize.equals("0G", true)) {
            appendLine("echo 0 > \"\$ZRAM_SYS/disksize\" 2>/dev/null")
            appendLine("sysctl -w vm.swappiness=$swappiness >/dev/null 2>&1 || echo $swappiness > /proc/sys/vm/swappiness")
            appendLine("exit 0")
        } else {
            if (safeAlgo.isNotBlank()) {
                appendLine("echo \"$safeAlgo\" > \"\$ZRAM_SYS/comp_algorithm\" 2>/dev/null")
            }
            appendLine("CORES=$(nproc 2>/dev/null || echo 4)")
            appendLine("echo \"\$CORES\" > \"\$ZRAM_SYS/max_comp_streams\" 2>/dev/null")
            appendLine("chmod 644 \"\$ZRAM_SYS/disksize\" 2>/dev/null")
            appendLine("echo \"$safeSize\" > \"\$ZRAM_SYS/disksize\" || exit 1")
            appendLine("chmod 444 \"\$ZRAM_SYS/disksize\" 2>/dev/null")
            appendLine("mkswap \"\$ZRAM_DEV\" >/dev/null 2>&1 || exit 1")
            appendLine("swapon \"\$ZRAM_DEV\" >/dev/null 2>&1 || exit 1")
            appendLine("sysctl -w vm.swappiness=$swappiness >/dev/null 2>&1 || echo $swappiness > /proc/sys/vm/swappiness")
            appendLine("exit 0")
        }
    }

    return runTunerRootCmd(cmd)
}

private fun writeZramBootScript(sizeToken: String, algo: String, swappiness: Int): Boolean {
    val safeSize = sizeToken.replace("[^0-9a-zA-Z]".toRegex(), "")
    val safeAlgo = algo.replace("[^a-zA-Z0-9_-]".toRegex(), "")

    val script = buildString {
        appendLine("#!/system/bin/sh")
        appendLine("# Auto-generated by NextTerm zRAM Tuner (ThRE Team)")
        appendLine("sleep 12")
        appendLine("ZRAM_DEV=\"/dev/block/zram0\"")
        appendLine("ZRAM_SYS=\"/sys/block/zram0\"")
        appendLine("[ -e \"\$ZRAM_DEV\" ] || exit 0")
        appendLine("swapoff \"\$ZRAM_DEV\" 2>/dev/null")
        appendLine("echo 1 > \"\$ZRAM_SYS/reset\"")
        if (safeSize == "0" || safeSize.equals("0M", true) || safeSize.equals("0G", true)) {
            appendLine("echo 0 > \"\$ZRAM_SYS/disksize\" 2>/dev/null")
        } else {
            if (safeAlgo.isNotBlank()) {
                appendLine("echo \"$safeAlgo\" > \"\$ZRAM_SYS/comp_algorithm\" 2>/dev/null")
            }
            appendLine("CORES=\$(nproc 2>/dev/null || echo 4)")
            appendLine("echo \"\$CORES\" > \"\$ZRAM_SYS/max_comp_streams\" 2>/dev/null")
            appendLine("chmod 644 \"\$ZRAM_SYS/disksize\" 2>/dev/null")
            appendLine("echo \"$safeSize\" > \"\$ZRAM_SYS/disksize\"")
            appendLine("chmod 444 \"\$ZRAM_SYS/disksize\" 2>/dev/null")
            appendLine("mkswap \"\$ZRAM_DEV\" >/dev/null 2>&1")
            appendLine("swapon \"\$ZRAM_DEV\" >/dev/null 2>&1")
        }
        appendLine("echo $swappiness > /proc/sys/vm/swappiness 2>/dev/null")
    }

    val cmd = """
        mkdir -p /data/adb/service.d
        cat << 'EOF' > "$ZRAM_BOOT_SCRIPT_PATH"
$script
EOF
        chmod 755 "$ZRAM_BOOT_SCRIPT_PATH"
    """.trimIndent()
    return runTunerRootCmd(cmd)
}

private fun removeZramBootScript(): Boolean {
    return runTunerRootCmd("rm -f \"$ZRAM_BOOT_SCRIPT_PATH\"")
}
