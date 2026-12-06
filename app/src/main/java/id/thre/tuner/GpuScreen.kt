/*
 *  NextTerm - Universal GPU Frequency, Governor & Adreno Power Level Tuner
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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

private const val GPU_BOOT_SCRIPT_PATH = "/data/adb/service.d/n_gpu.sh"

private data class GpuSnapshot(
    val rootAvailable: Boolean,
    val backendType: String, // "kgsl" (Adreno) or "devfreq" (Generic/Mali)
    val basePath: String,
    val gpuModel: String,
    val curFreqHz: Long,
    val minFreqHz: Long,
    val maxFreqHz: Long,
    val loadPercent: Int?,
    val governor: String,
    val availableGovernors: List<String>,
    val availableFreqsHz: List<Long>,
    // KGSL Adreno specifics (beryllium / platina)
    val defaultPwrlevel: Int?,
    val minPwrlevel: Int?,
    val maxPwrlevel: Int?,
    val numPwrlevels: Int?,
    val adrenoBoost: Int?, // 0=Off, 1=Low, 2=Med, 3=High
    val adrenoIdler: Boolean?,
    val bootScriptEnabled: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GpuScreen(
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

    var snapshot by remember { mutableStateOf<GpuSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }

    var selectedGov by remember { mutableStateOf("") }
    var selectedMinHz by remember { mutableStateOf(0L) }
    var selectedMaxHz by remember { mutableStateOf(0L) }
    var selectedPwrLevel by remember { mutableStateOf<Int?>(null) }
    var selectedAdrenoBoost by remember { mutableStateOf<Int?>(null) }
    var selectedAdrenoIdler by remember { mutableStateOf<Boolean?>(null) }

    var expandGovMenu by remember { mutableStateOf(false) }
    var expandMinMenu by remember { mutableStateOf(false) }
    var expandMaxMenu by remember { mutableStateOf(false) }
    var expandPwrMenu by remember { mutableStateOf(false) }

    fun reloadGpuState(syncInputs: Boolean = false) {
        scope.launch {
            isLoading = true
            val data = withContext(Dispatchers.IO) { readGpuSnapshot() }
            snapshot = data
            if (syncInputs && data.basePath.isNotBlank()) {
                selectedGov = data.governor
                selectedMinHz = data.minFreqHz
                selectedMaxHz = data.maxFreqHz
                selectedPwrLevel = data.defaultPwrlevel
                selectedAdrenoBoost = data.adrenoBoost
                selectedAdrenoIdler = data.adrenoIdler
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadGpuState(syncInputs = true)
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
                    title = "GPU Tuner",
                    subtitle = snapshot?.gpuModel?.ifBlank { null } ?: "Clock, governor & power level",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { reloadGpuState(syncInputs = false) },
                            enabled = !isLoading && !isApplying,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh GPU Info",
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
            } else if (current == null || !current.rootAvailable || current.basePath.isBlank()) {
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
                                    "GPU Sysfs Node Not Found"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = if (current?.rootAvailable == false) {
                                    "Superuser (su) permission is required to read and tune GPU sysfs parameters."
                                } else {
                                    "Neither /sys/class/kgsl/kgsl-3d0 nor a devfreq GPU node was detected."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                            Button(onClick = { reloadGpuState(syncInputs = true) }) {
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
                    // Card 1: Live GPU Telemetry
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
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Live GPU Telemetry (${current.backendType.uppercase(Locale.US)})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                GpuTelemetryRow(
                                    label = "Current Clock",
                                    value = formatHzToMhz(current.curFreqHz),
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                GpuTelemetryRow(
                                    label = "Clock Range",
                                    value = "${formatHzToMhz(current.minFreqHz)} – ${formatHzToMhz(current.maxFreqHz)}",
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                GpuTelemetryRow(
                                    label = "Active Governor",
                                    value = current.governor.ifBlank { "default" },
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                                if (current.defaultPwrlevel != null) {
                                    GpuTelemetryRow(
                                        label = "Default Power Level",
                                        value = "Level ${current.defaultPwrlevel}",
                                        contentTint = contentTint,
                                        subTint = subTint
                                    )
                                }
                                if (current.loadPercent != null) {
                                    GpuTelemetryRow(
                                        label = "GPU Busy Load",
                                        value = "${current.loadPercent}%",
                                        contentTint = contentTint,
                                        subTint = subTint
                                    )
                                    LinearProgressIndicator(
                                        progress = { (current.loadPercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Card 2: Clock & Governor Tuner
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
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Frequency & Governor",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                // Governor selector
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "GPU Governor",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = contentTint
                                    )
                                    Box {
                                        OutlinedButton(
                                            onClick = { expandGovMenu = true },
                                            enabled = !isApplying && current.availableGovernors.isNotEmpty(),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = selectedGov.ifBlank { "default" },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = expandGovMenu,
                                            onDismissRequest = { expandGovMenu = false },
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            current.availableGovernors.forEach { gov ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = gov,
                                                            fontWeight = if (gov == selectedGov) {
                                                                FontWeight.Bold
                                                            } else {
                                                                FontWeight.Normal
                                                            }
                                                        )
                                                    },
                                                    onClick = {
                                                        selectedGov = gov
                                                        expandGovMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Min & Max Clock Pickers
                                if (current.availableFreqsHz.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Min Freq
                                        Box(modifier = Modifier.weight(1f)) {
                                            OutlinedButton(
                                                onClick = { expandMinMenu = true },
                                                enabled = !isApplying,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Column(horizontalAlignment = Alignment.Start) {
                                                    Text(
                                                        text = "Min Clock",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = subTint
                                                    )
                                                    Text(
                                                        text = formatHzToMhz(selectedMinHz),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = expandMinMenu,
                                                onDismissRequest = { expandMinMenu = false },
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                current.availableFreqsHz.forEach { freq ->
                                                    DropdownMenuItem(
                                                        text = { Text(formatHzToMhz(freq)) },
                                                        onClick = {
                                                            selectedMinHz = freq
                                                            if (selectedMaxHz in 1 until freq) {
                                                                selectedMaxHz = freq
                                                            }
                                                            expandMinMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        // Max Freq
                                        Box(modifier = Modifier.weight(1f)) {
                                            OutlinedButton(
                                                onClick = { expandMaxMenu = true },
                                                enabled = !isApplying,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Column(horizontalAlignment = Alignment.Start) {
                                                    Text(
                                                        text = "Max Clock",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = subTint
                                                    )
                                                    Text(
                                                        text = formatHzToMhz(selectedMaxHz),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = expandMaxMenu,
                                                onDismissRequest = { expandMaxMenu = false },
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                current.availableFreqsHz.forEach { freq ->
                                                    DropdownMenuItem(
                                                        text = { Text(formatHzToMhz(freq)) },
                                                        onClick = {
                                                            selectedMaxHz = freq
                                                            if (selectedMinHz > freq) {
                                                                selectedMinHz = freq
                                                            }
                                                            expandMaxMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Adreno KGSL Default Power Level
                                if (current.backendType == "kgsl" && current.numPwrlevels != null && current.numPwrlevels > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Default Power Level",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = contentTint
                                            )
                                            Text(
                                                text = "0 = Max performance, higher = power save",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                        Box {
                                            OutlinedButton(
                                                onClick = { expandPwrMenu = true },
                                                enabled = !isApplying,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "Level ${selectedPwrLevel ?: 0}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = expandPwrMenu,
                                                onDismissRequest = { expandPwrMenu = false },
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                for (lvl in 0 until current.numPwrlevels) {
                                                    DropdownMenuItem(
                                                        text = {
                                                            val tag = when (lvl) {
                                                                0 -> "Level 0 (Highest)"
                                                                current.numPwrlevels - 1 -> "Level $lvl (Lowest)"
                                                                else -> "Level $lvl"
                                                            }
                                                            Text(tag)
                                                        },
                                                        onClick = {
                                                            selectedPwrLevel = lvl
                                                            expandPwrMenu = false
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

                    // Card 3: Adreno Boost & Idler (Jika didukung kernel)
                    if (current.adrenoBoost != null || current.adrenoIdler != null) {
                        item {
                            NextCard(
                                cornerRadius = 20.dp,
                                border = cardBorder,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Adreno Kernel Features",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                    }

                                    if (current.adrenoBoost != null) {
                                        Text(
                                            text = "Adreno Boost",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = subTint
                                        )
                                        val boostLevels = listOf(
                                            0 to "Off",
                                            1 to "Low",
                                            2 to "Medium",
                                            3 to "High"
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            boostLevels.forEach { (lvl, label) ->
                                                val isSel = selectedAdrenoBoost == lvl
                                                FilterChip(
                                                    selected = isSel,
                                                    enabled = !isApplying,
                                                    onClick = { selectedAdrenoBoost = lvl },
                                                    label = { Text(label) },
                                                    leadingIcon = if (isSel) {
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

                                    if (current.adrenoIdler != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Adreno Idler",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = contentTint
                                                )
                                                Text(
                                                    text = "Drop GPU frequency aggressively when idle",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = subTint
                                                )
                                            }
                                            Switch(
                                                checked = selectedAdrenoIdler == true,
                                                enabled = !isApplying,
                                                onCheckedChange = { selectedAdrenoIdler = it }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Apply Button
                    item {
                        Button(
                            onClick = {
                                scope.launch {
                                    isApplying = true
                                    val ok = withContext(Dispatchers.IO) {
                                        applyGpuConfig(
                                            snap = current,
                                            gov = selectedGov,
                                            minHz = selectedMinHz,
                                            maxHz = selectedMaxHz,
                                            pwrLevel = selectedPwrLevel,
                                            adrenoBoost = selectedAdrenoBoost,
                                            adrenoIdler = selectedAdrenoIdler
                                        )
                                    }
                                    val refreshed = withContext(Dispatchers.IO) { readGpuSnapshot() }
                                    snapshot = refreshed
                                    if (refreshed.bootScriptEnabled && ok) {
                                        withContext(Dispatchers.IO) {
                                            writeGpuBootScript(
                                                snap = current,
                                                gov = selectedGov,
                                                minHz = selectedMinHz,
                                                maxHz = selectedMaxHz,
                                                pwrLevel = selectedPwrLevel,
                                                adrenoBoost = selectedAdrenoBoost,
                                                adrenoIdler = selectedAdrenoIdler
                                            )
                                        }
                                    }
                                    isApplying = false
                                    Toast.makeText(
                                        context,
                                        if (ok) "GPU configuration applied" else "Failed to apply GPU settings",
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
                            Text("Apply GPU Configuration")
                        }
                    }

                    // Persistence Card (/data/adb/service.d/n_gpu.sh)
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
                                            text = "Persist settings via $GPU_BOOT_SCRIPT_PATH",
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
                                            val ok = withContext(Dispatchers.IO) {
                                                if (enable) {
                                                    writeGpuBootScript(
                                                        snap = current,
                                                        gov = selectedGov,
                                                        minHz = selectedMinHz,
                                                        maxHz = selectedMaxHz,
                                                        pwrLevel = selectedPwrLevel,
                                                        adrenoBoost = selectedAdrenoBoost,
                                                        adrenoIdler = selectedAdrenoIdler
                                                    )
                                                } else {
                                                    removeGpuBootScript()
                                                }
                                            }
                                            snapshot = withContext(Dispatchers.IO) { readGpuSnapshot() }
                                            isApplying = false
                                            Toast.makeText(
                                                context,
                                                if (ok && enable) {
                                                    "Saved n_gpu.sh to service.d"
                                                } else if (ok) {
                                                    "Removed n_gpu.sh"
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
private fun GpuTelemetryRow(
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

private fun formatHzToMhz(hz: Long): String {
    if (hz <= 0L) return "N/A"
    // Jika kernel sudah melaporkan dalam kHz (misal < 10.000.000), konversi ke MHz dengan tepat
    val mhz = if (hz >= 10_000_000L) hz / 1_000_000L else hz / 1_000L
    return String.format(Locale.US, "%d MHz", mhz)
}

private fun readGpuSnapshot(): GpuSnapshot {
    val probe = """
        if [ -f "$GPU_BOOT_SCRIPT_PATH" ]; then echo "BOOT=1"; else echo "BOOT=0"; fi
        if [ -d "/sys/class/kgsl/kgsl-3d0" ]; then
            G="/sys/class/kgsl/kgsl-3d0"
            echo "TYPE=kgsl"
            echo "PATH=${'$'}G"
            echo "MODEL=$(cat "${'$'}G/gpu_model" 2>/dev/null)"
            echo "CUR=$(cat "${'$'}G/gpuclk" 2>/dev/null)"
            echo "MIN=$(cat "${'$'}G/min_gpuclk" 2>/dev/null)"
            echo "MAX=$(cat "${'$'}G/max_gpuclk" 2>/dev/null)"
            echo "BUSY=$(cat "${'$'}G/gpubusy" 2>/dev/null)"
            echo "GOV=$(cat "${'$'}G/devfreq/governor" 2>/dev/null)"
            echo "AVAIL_GOV=$(cat "${'$'}G/devfreq/available_governors" 2>/dev/null)"
            echo "AVAIL_FREQ=$(cat "${'$'}G/gpu_available_frequencies" 2>/dev/null)"
            echo "DEF_PWR=$(cat "${'$'}G/default_pwrlevel" 2>/dev/null)"
            echo "MIN_PWR=$(cat "${'$'}G/min_pwrlevel" 2>/dev/null)"
            echo "MAX_PWR=$(cat "${'$'}G/max_pwrlevel" 2>/dev/null)"
            echo "NUM_PWR=$(cat "${'$'}G/num_pwrlevels" 2>/dev/null)"
            if [ -f "${'$'}G/devfreq/adrenoboost" ]; then
                echo "BOOST=$(cat "${'$'}G/devfreq/adrenoboost" 2>/dev/null)"
            fi
            if [ -f "/sys/module/adreno_idler/parameters/adreno_idler_active" ]; then
                echo "IDLER=$(cat /sys/module/adreno_idler/parameters/adreno_idler_active 2>/dev/null)"
            fi
        else
            DF=$(ls -d /sys/class/devfreq/*gpu* /sys/class/devfreq/*mali* /sys/class/devfreq/*.gpu 2>/dev/null | head -n 1)
            if [ -n "${'$'}DF" ] && [ -d "${'$'}DF" ]; then
                echo "TYPE=devfreq"
                echo "PATH=${'$'}DF"
                echo "MODEL=$(basename "${'$'}DF")"
                echo "CUR=$(cat "${'$'}DF/cur_freq" 2>/dev/null)"
                echo "MIN=$(cat "${'$'}DF/min_freq" 2>/dev/null)"
                echo "MAX=$(cat "${'$'}DF/max_freq" 2>/dev/null)"
                echo "GOV=$(cat "${'$'}DF/governor" 2>/dev/null)"
                echo "AVAIL_GOV=$(cat "${'$'}DF/available_governors" 2>/dev/null)"
                echo "AVAIL_FREQ=$(cat "${'$'}DF/available_frequencies" 2>/dev/null)"
            fi
        fi
    """.trimIndent()

    val out = runTunerRootOutput(probe)
        ?: return GpuSnapshot(
            rootAvailable = false,
            backendType = "",
            basePath = "",
            gpuModel = "",
            curFreqHz = 0L,
            minFreqHz = 0L,
            maxFreqHz = 0L,
            loadPercent = null,
            governor = "",
            availableGovernors = emptyList(),
            availableFreqsHz = emptyList(),
            defaultPwrlevel = null,
            minPwrlevel = null,
            maxPwrlevel = null,
            numPwrlevels = null,
            adrenoBoost = null,
            adrenoIdler = null,
            bootScriptEnabled = false
        )

    var bootEnabled = false
    var type = ""
    var path = ""
    var model = ""
    var cur = 0L
    var min = 0L
    var max = 0L
    var busyRaw = ""
    var gov = ""
    var availGov = emptyList<String>()
    var availFreq = emptyList<Long>()
    var defPwr: Int? = null
    var minPwr: Int? = null
    var maxPwr: Int? = null
    var numPwr: Int? = null
    var boost: Int? = null
    var idler: Boolean? = null

    out.lines().forEach { line ->
        when {
            line.startsWith("BOOT=") -> bootEnabled = line.removePrefix("BOOT=").trim() == "1"
            line.startsWith("TYPE=") -> type = line.removePrefix("TYPE=").trim()
            line.startsWith("PATH=") -> path = line.removePrefix("PATH=").trim()
            line.startsWith("MODEL=") -> model = line.removePrefix("MODEL=").trim()
            line.startsWith("CUR=") -> cur = line.removePrefix("CUR=").trim().toLongOrNull() ?: 0L
            line.startsWith("MIN=") -> min = line.removePrefix("MIN=").trim().toLongOrNull() ?: 0L
            line.startsWith("MAX=") -> max = line.removePrefix("MAX=").trim().toLongOrNull() ?: 0L
            line.startsWith("BUSY=") -> busyRaw = line.removePrefix("BUSY=").trim()
            line.startsWith("GOV=") -> gov = line.removePrefix("GOV=").trim()
            line.startsWith("AVAIL_GOV=") -> {
                availGov = line.removePrefix("AVAIL_GOV=")
                    .trim()
                    .split("\\s+".toRegex())
                    .filter { it.isNotBlank() }
            }
            line.startsWith("AVAIL_FREQ=") -> {
                availFreq = line.removePrefix("AVAIL_FREQ=")
                    .trim()
                    .split("\\s+".toRegex())
                    .mapNotNull { it.toLongOrNull() }
                    .filter { it > 0L }
                    .distinct()
                    .sorted()
            }
            line.startsWith("DEF_PWR=") -> defPwr = line.removePrefix("DEF_PWR=").trim().toIntOrNull()
            line.startsWith("MIN_PWR=") -> minPwr = line.removePrefix("MIN_PWR=").trim().toIntOrNull()
            line.startsWith("MAX_PWR=") -> maxPwr = line.removePrefix("MAX_PWR=").trim().toIntOrNull()
            line.startsWith("NUM_PWR=") -> numPwr = line.removePrefix("NUM_PWR=").trim().toIntOrNull()
            line.startsWith("BOOST=") -> boost = line.removePrefix("BOOST=").trim().toIntOrNull()
            line.startsWith("IDLER=") -> {
                val rawIdler = line.removePrefix("IDLER=").trim()
                idler = rawIdler == "Y" || rawIdler == "1" || rawIdler.equals("true", true)
            }
        }
    }

    val loadPct = busyRaw.split("\\s+".toRegex())
        .mapNotNull { it.toLongOrNull() }
        .let { parts ->
            if (parts.size >= 2 && parts[1] > 0L) {
                ((parts[0].toDouble() / parts[1].toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                null
            }
        }

    return GpuSnapshot(
        rootAvailable = true,
        backendType = type,
        basePath = path,
        gpuModel = model,
        curFreqHz = cur,
        minFreqHz = min,
        maxFreqHz = max,
        loadPercent = loadPct,
        governor = gov,
        availableGovernors = availGov,
        availableFreqsHz = availFreq,
        defaultPwrlevel = defPwr,
        minPwrlevel = minPwr,
        maxPwrlevel = maxPwr,
        numPwrlevels = numPwr,
        adrenoBoost = boost,
        adrenoIdler = idler,
        bootScriptEnabled = bootEnabled
    )
}

private fun applyGpuConfig(
    snap: GpuSnapshot,
    gov: String,
    minHz: Long,
    maxHz: Long,
    pwrLevel: Int?,
    adrenoBoost: Int?,
    adrenoIdler: Boolean?
): Boolean {
    val safeGov = gov.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    val p = snap.basePath
    if (p.isBlank()) return false

    val cmd = buildString {
        if (snap.backendType == "kgsl") {
            if (safeGov.isNotBlank()) {
                appendLine("chmod 644 \"$p/devfreq/governor\" 2>/dev/null")
                appendLine("echo \"$safeGov\" > \"$p/devfreq/governor\" 2>/dev/null")
            }
            if (minHz > 0L && maxHz >= minHz) {
                appendLine("chmod 644 \"$p/min_gpuclk\" \"$p/max_gpuclk\" \"$p/devfreq/min_freq\" \"$p/devfreq/max_freq\" 2>/dev/null")
                appendLine("echo \"$maxHz\" > \"$p/max_gpuclk\" 2>/dev/null")
                appendLine("echo \"$minHz\" > \"$p/min_gpuclk\" 2>/dev/null")
                appendLine("echo \"$maxHz\" > \"$p/devfreq/max_freq\" 2>/dev/null")
                appendLine("echo \"$minHz\" > \"$p/devfreq/min_freq\" 2>/dev/null")
            }
            if (pwrLevel != null) {
                appendLine("chmod 644 \"$p/default_pwrlevel\" 2>/dev/null")
                appendLine("echo \"$pwrLevel\" > \"$p/default_pwrlevel\" 2>/dev/null")
            }
            if (adrenoBoost != null) {
                appendLine("chmod 644 \"$p/devfreq/adrenoboost\" 2>/dev/null")
                appendLine("echo \"$adrenoBoost\" > \"$p/devfreq/adrenoboost\" 2>/dev/null")
            }
            if (adrenoIdler != null) {
                val valStr = if (adrenoIdler) "Y" else "N"
                appendLine("chmod 644 /sys/module/adreno_idler/parameters/adreno_idler_active 2>/dev/null")
                appendLine("echo \"$valStr\" > /sys/module/adreno_idler/parameters/adreno_idler_active 2>/dev/null")
            }
        } else {
            if (safeGov.isNotBlank()) {
                appendLine("chmod 644 \"$p/governor\" 2>/dev/null")
                appendLine("echo \"$safeGov\" > \"$p/governor\" 2>/dev/null")
            }
            if (minHz > 0L && maxHz >= minHz) {
                appendLine("chmod 644 \"$p/min_freq\" \"$p/max_freq\" 2>/dev/null")
                appendLine("echo \"$maxHz\" > \"$p/max_freq\" 2>/dev/null")
                appendLine("echo \"$minHz\" > \"$p/min_freq\" 2>/dev/null")
            }
        }
        appendLine("exit 0")
    }
    return runTunerRootCmd(cmd)
}

private fun writeGpuBootScript(
    snap: GpuSnapshot,
    gov: String,
    minHz: Long,
    maxHz: Long,
    pwrLevel: Int?,
    adrenoBoost: Int?,
    adrenoIdler: Boolean?
): Boolean {
    val safeGov = gov.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    val p = snap.basePath
    if (p.isBlank()) return false

    val script = buildString {
        appendLine("#!/system/bin/sh")
        appendLine("# Auto-generated by NextTerm GPU Tuner (ThRE Team)")
        appendLine("sleep 11")
        appendLine("if [ -d \"$p\" ]; then")
        if (snap.backendType == "kgsl") {
            if (safeGov.isNotBlank()) {
                appendLine("    chmod 644 \"$p/devfreq/governor\" 2>/dev/null")
                appendLine("    echo \"$safeGov\" > \"$p/devfreq/governor\" 2>/dev/null")
            }
            if (minHz > 0L && maxHz >= minHz) {
                appendLine("    chmod 644 \"$p/min_gpuclk\" \"$p/max_gpuclk\" \"$p/devfreq/min_freq\" \"$p/devfreq/max_freq\" 2>/dev/null")
                appendLine("    echo \"$maxHz\" > \"$p/max_gpuclk\" 2>/dev/null")
                appendLine("    echo \"$minHz\" > \"$p/min_gpuclk\" 2>/dev/null")
                appendLine("    echo \"$maxHz\" > \"$p/devfreq/max_freq\" 2>/dev/null")
                appendLine("    echo \"$minHz\" > \"$p/devfreq/min_freq\" 2>/dev/null")
            }
            if (pwrLevel != null) {
                appendLine("    chmod 644 \"$p/default_pwrlevel\" 2>/dev/null")
                appendLine("    echo \"$pwrLevel\" > \"$p/default_pwrlevel\" 2>/dev/null")
            }
            if (adrenoBoost != null) {
                appendLine("    chmod 644 \"$p/devfreq/adrenoboost\" 2>/dev/null")
                appendLine("    echo \"$adrenoBoost\" > \"$p/devfreq/adrenoboost\" 2>/dev/null")
            }
            if (adrenoIdler != null) {
                val valStr = if (adrenoIdler) "Y" else "N"
                appendLine("    chmod 644 /sys/module/adreno_idler/parameters/adreno_idler_active 2>/dev/null")
                appendLine("    echo \"$valStr\" > /sys/module/adreno_idler/parameters/adreno_idler_active 2>/dev/null")
            }
        } else {
            if (safeGov.isNotBlank()) {
                appendLine("    chmod 644 \"$p/governor\" 2>/dev/null")
                appendLine("    echo \"$safeGov\" > \"$p/governor\" 2>/dev/null")
            }
            if (minHz > 0L && maxHz >= minHz) {
                appendLine("    chmod 644 \"$p/min_freq\" \"$p/max_freq\" 2>/dev/null")
                appendLine("    echo \"$maxHz\" > \"$p/max_freq\" 2>/dev/null")
                appendLine("    echo \"$minHz\" > \"$p/min_freq\" 2>/dev/null")
            }
        }
        appendLine("fi")
    }

    val cmd = """
        mkdir -p /data/adb/service.d
        cat << 'EOF' > "$GPU_BOOT_SCRIPT_PATH"
$script
EOF
        chmod 755 "$GPU_BOOT_SCRIPT_PATH"
    """.trimIndent()
    return runTunerRootCmd(cmd)
}

private fun removeGpuBootScript(): Boolean {
    return runTunerRootCmd("rm -f \"$GPU_BOOT_SCRIPT_PATH\"")
}
