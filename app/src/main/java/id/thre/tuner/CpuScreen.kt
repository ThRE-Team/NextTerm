/*
 *  NextTerm - Universal CPU Core Monitor & Governor/Frequency Tuner
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.tuner

import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.ErrorOutline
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CPU_BOOT_SCRIPT_PATH = "/data/adb/service.d/n_cpu.sh"

private data class CpuPolicyState(
    val id: String,
    val sysPath: String,
    val affectedCpus: String,
    val curFreqKhz: Long,
    val minFreqKhz: Long,
    val maxFreqKhz: Long,
    val hardwareMaxKhz: Long,
    val governor: String,
    val availableGovernors: List<String>,
    val availableFreqsKhz: List<Long>
)

private data class CpuSnapshot(
    val rootAvailable: Boolean,
    val socInfo: String,
    val policies: List<CpuPolicyState>,
    val bootScriptEnabled: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CpuScreen(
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

    var snapshot by remember { mutableStateOf<CpuSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }
    var statusLog by remember { mutableStateOf<String?>(null) }

    fun reloadCpuState() {
        scope.launch {
            isLoading = true
            snapshot = withContext(Dispatchers.IO) { readCpuSnapshot() }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadCpuState()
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
                    title = "CPU Tuner",
                    subtitle = snapshot?.socInfo?.ifBlank { null } ?: "Core monitor & governor",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { reloadCpuState() },
                            enabled = !isLoading && !isApplying,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh CPU Info",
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
            } else if (current == null || !current.rootAvailable) {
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
                                text = "Root Access Required",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = "CPU frequency and governor controls require superuser (su) access to read and write /sys/devices/system/cpu/cpufreq.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                            Button(onClick = { reloadCpuState() }) {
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
                    // Status Log Banner (Output mirip CLI script cpu)
                    if (!statusLog.isNullOrBlank()) {
                        item {
                            NextCard(
                                cornerRadius = 18.dp,
                                border = cardBorder,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Last Execution Result",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = statusLog.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = contentTint
                                    )
                                }
                            }
                        }
                    }

                    // Global Governor Quick Bar (Kompatibel script `cpu <governor>`)
                    val commonGovs = remember(current.policies) {
                        current.policies
                            .flatMap { it.availableGovernors }
                            .distinct()
                    }
                    if (commonGovs.isNotEmpty()) {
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
                                        Column {
                                            Text(
                                                text = "Global Governor",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = contentTint
                                            )
                                            Text(
                                                text = "Apply governor across all CPU clusters at once",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        commonGovs.forEach { gov ->
                                            val allMatch = current.policies.isNotEmpty() &&
                                                current.policies.all { it.governor == gov }
                                            FilterChip(
                                                selected = allMatch,
                                                enabled = !isApplying,
                                                onClick = {
                                                    scope.launch {
                                                        isApplying = true
                                                        val log = withContext(Dispatchers.IO) {
                                                            applyGlobalGovernor(current.policies, gov)
                                                        }
                                                        statusLog = log
                                                        val refreshed = withContext(Dispatchers.IO) {
                                                            readCpuSnapshot()
                                                        }
                                                        snapshot = refreshed
                                                        if (refreshed.bootScriptEnabled) {
                                                            withContext(Dispatchers.IO) {
                                                                writeCpuBootScript(refreshed.policies)
                                                            }
                                                        }
                                                        isApplying = false
                                                        Toast.makeText(
                                                            context,
                                                            "Governor set: $gov",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                },
                                                label = {
                                                    Text(
                                                        text = gov,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (allMatch) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                },
                                                leadingIcon = if (allMatch) {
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
                            }
                        }
                    }

                    // Per-Cluster Cards (policy0 Little, policy4 Big, policy7 Prime, dll.)
                    itemsIndexed(
                        items = current.policies,
                        key = { _, policy -> policy.id }
                    ) { index, policy ->
                        val clusterLabel = remember(index, current.policies.size, policy.hardwareMaxKhz) {
                            resolveClusterRoleLabel(index, current.policies.size, policy.hardwareMaxKhz)
                        }
                        CpuPolicyCard(
                            policy = policy,
                            clusterLabel = clusterLabel,
                            cardBorder = cardBorder,
                            contentTint = contentTint,
                            subTint = subTint,
                            enabled = !isApplying,
                            onApplyPolicy = { newGov, newMinKhz, newMaxKhz ->
                                scope.launch {
                                    isApplying = true
                                    val log = withContext(Dispatchers.IO) {
                                        applyPolicySettings(policy, newGov, newMinKhz, newMaxKhz)
                                    }
                                    statusLog = log
                                    val refreshed = withContext(Dispatchers.IO) {
                                        readCpuSnapshot()
                                    }
                                    snapshot = refreshed
                                    if (refreshed.bootScriptEnabled) {
                                        withContext(Dispatchers.IO) {
                                            writeCpuBootScript(refreshed.policies)
                                        }
                                    }
                                    isApplying = false
                                    Toast.makeText(
                                        context,
                                        "${policy.id} updated",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }

                    // Persistence Card (/data/adb/service.d/n_cpu.sh)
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
                                            text = "Persist settings via $CPU_BOOT_SCRIPT_PATH",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subTint
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Switch(
                                    checked = current.bootScriptEnabled,
                                    enabled = !isApplying && current.policies.isNotEmpty(),
                                    onCheckedChange = { enable ->
                                        scope.launch {
                                            isApplying = true
                                            val ok = withContext(Dispatchers.IO) {
                                                if (enable) {
                                                    writeCpuBootScript(current.policies)
                                                } else {
                                                    removeCpuBootScript()
                                                }
                                            }
                                            snapshot = withContext(Dispatchers.IO) {
                                                readCpuSnapshot()
                                            }
                                            isApplying = false
                                            Toast.makeText(
                                                context,
                                                if (ok && enable) {
                                                    "Saved n_cpu.sh to service.d"
                                                } else if (ok) {
                                                    "Removed n_cpu.sh"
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
private fun CpuPolicyCard(
    policy: CpuPolicyState,
    clusterLabel: String,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    enabled: Boolean,
    onApplyPolicy: (gov: String, minKhz: Long, maxKhz: Long) -> Unit
) {
    var selectedGov by remember(policy.id, policy.governor) { mutableStateOf(policy.governor) }
    var selectedMinKhz by remember(policy.id, policy.minFreqKhz) { mutableStateOf(policy.minFreqKhz) }
    var selectedMaxKhz by remember(policy.id, policy.maxFreqKhz) { mutableStateOf(policy.maxFreqKhz) }

    var expandGovMenu by remember { mutableStateOf(false) }
    var expandMinMenu by remember { mutableStateOf(false) }
    var expandMaxMenu by remember { mutableStateOf(false) }

    val hasChanges = selectedGov != policy.governor ||
        selectedMinKhz != policy.minFreqKhz ||
        selectedMaxKhz != policy.maxFreqKhz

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeveloperBoard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "${policy.id} • $clusterLabel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                if (policy.affectedCpus.isNotBlank()) {
                                    append("Cores: ${policy.affectedCpus} • ")
                                }
                                append("Live: ${formatKhzToMhz(policy.curFreqKhz)}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = subTint
                        )
                    }
                }

                Text(
                    text = policy.governor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            // Governor Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Governor",
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentTint
                )
                Box {
                    OutlinedButton(
                        onClick = { expandGovMenu = true },
                        enabled = enabled && policy.availableGovernors.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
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
                        policy.availableGovernors.forEach { gov ->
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

            // Min & Max Frequency Pickers
            if (policy.availableFreqsKhz.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Min Freq
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { expandMinMenu = true },
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "Min Freq",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subTint
                                )
                                Text(
                                    text = formatKhzToMhz(selectedMinKhz),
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
                            policy.availableFreqsKhz.forEach { freq ->
                                DropdownMenuItem(
                                    text = { Text(formatKhzToMhz(freq)) },
                                    onClick = {
                                        selectedMinKhz = freq
                                        if (selectedMaxKhz in 1 until freq) {
                                            selectedMaxKhz = freq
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
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "Max Freq",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subTint
                                )
                                Text(
                                    text = formatKhzToMhz(selectedMaxKhz),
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
                            policy.availableFreqsKhz.forEach { freq ->
                                DropdownMenuItem(
                                    text = { Text(formatKhzToMhz(freq)) },
                                    onClick = {
                                        selectedMaxKhz = freq
                                        if (selectedMinKhz > freq) {
                                            selectedMinKhz = freq
                                        }
                                        expandMaxMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (hasChanges) {
                Button(
                    onClick = { onApplyPolicy(selectedGov, selectedMinKhz, selectedMaxKhz) },
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply ${policy.id}")
                }
            }
        }
    }
}

private fun resolveClusterRoleLabel(index: Int, totalClusters: Int, hardwareMaxKhz: Long): String {
    return when {
        totalClusters == 1 -> "Unified Cluster"
        totalClusters == 2 -> if (index == 0) "Little Cluster" else "Big Cluster"
        totalClusters >= 3 -> when (index) {
            0 -> "Little Cluster"
            totalClusters - 1 -> "Prime Cluster"
            else -> "Big Cluster"
        }
        hardwareMaxKhz >= 2_400_000L -> "Performance Cluster"
        else -> "Efficiency Cluster"
    }
}

private fun formatKhzToMhz(khz: Long): String {
    if (khz <= 0L) return "N/A"
    val mhz = khz / 1000L
    return if (mhz >= 1000L) {
        String.format(Locale.US, "%d MHz (%.2f GHz)", mhz, mhz / 1000.0)
    } else {
        "$mhz MHz"
    }
}

private fun readCpuSnapshot(): CpuSnapshot {
    val probeScript = """
        echo "SOC=$(getprop ro.board.platform) ($(getprop ro.product.device))"
        if [ -f "$CPU_BOOT_SCRIPT_PATH" ]; then echo "BOOT=1"; else echo "BOOT=0"; fi
        BASE="/sys/devices/system/cpu/cpufreq"
        DIRS=$(ls -d ${'$'}BASE/policy* 2>/dev/null)
        if [ -z "${'$'}DIRS" ]; then
            DIRS=$(ls -d /sys/devices/system/cpu/cpu[0-9]*/cpufreq 2>/dev/null)
        fi
        for d in ${'$'}DIRS; do
            [ -d "${'$'}d" ] || continue
            echo "===POLICY==="
            echo "PATH=${'$'}d"
            echo "AFFECTED=$(cat "${'$'}d/affected_cpus" 2>/dev/null)"
            echo "CUR=$(cat "${'$'}d/scaling_cur_freq" 2>/dev/null)"
            echo "MIN=$(cat "${'$'}d/scaling_min_freq" 2>/dev/null)"
            echo "MAX=$(cat "${'$'}d/scaling_max_freq" 2>/dev/null)"
            echo "HWMAX=$(cat "${'$'}d/cpuinfo_max_freq" 2>/dev/null)"
            echo "GOV=$(cat "${'$'}d/scaling_governor" 2>/dev/null)"
            echo "AVAIL_GOV=$(cat "${'$'}d/scaling_available_governors" 2>/dev/null)"
            echo "AVAIL_FREQ=$(cat "${'$'}d/scaling_available_frequencies" 2>/dev/null)"
        done
    """.trimIndent()

    val raw = runTunerRootOutput(probeScript)
        ?: return CpuSnapshot(
            rootAvailable = false,
            socInfo = "",
            policies = emptyList(),
            bootScriptEnabled = false
        )

    var socInfo = ""
    var bootEnabled = false
    val policies = mutableListOf<CpuPolicyState>()

    var curPath = ""
    var affected = ""
    var curFreq = 0L
    var minFreq = 0L
    var maxFreq = 0L
    var hwMax = 0L
    var gov = ""
    var availGov = emptyList<String>()
    var availFreq = emptyList<Long>()
    var inPolicy = false

    fun flushPolicy() {
        if (!inPolicy || curPath.isBlank()) return
        val name = curPath.substringAfterLast('/').let {
            if (it == "cpufreq") curPath.substringBeforeLast('/').substringAfterLast('/') else it
        }
        val sortedFreqs = availFreq.distinct().sorted()
        policies.add(
            CpuPolicyState(
                id = name,
                sysPath = curPath,
                affectedCpus = affected,
                curFreqKhz = curFreq,
                minFreqKhz = minFreq,
                maxFreqKhz = maxFreq,
                hardwareMaxKhz = hwMax.coerceAtLeast(maxFreq),
                governor = gov,
                availableGovernors = availGov,
                availableFreqsKhz = sortedFreqs
            )
        )
    }

    raw.lines().forEach { line ->
        when {
            line.startsWith("SOC=") -> socInfo = line.removePrefix("SOC=").trim()
            line.startsWith("BOOT=") -> bootEnabled = line.removePrefix("BOOT=").trim() == "1"
            line == "===POLICY===" -> {
                flushPolicy()
                inPolicy = true
                curPath = ""
                affected = ""
                curFreq = 0L
                minFreq = 0L
                maxFreq = 0L
                hwMax = 0L
                gov = ""
                availGov = emptyList()
                availFreq = emptyList()
            }
            line.startsWith("PATH=") -> curPath = line.removePrefix("PATH=").trim()
            line.startsWith("AFFECTED=") -> affected = line.removePrefix("AFFECTED=").trim()
            line.startsWith("CUR=") -> curFreq = line.removePrefix("CUR=").trim().toLongOrNull() ?: 0L
            line.startsWith("MIN=") -> minFreq = line.removePrefix("MIN=").trim().toLongOrNull() ?: 0L
            line.startsWith("MAX=") -> maxFreq = line.removePrefix("MAX=").trim().toLongOrNull() ?: 0L
            line.startsWith("HWMAX=") -> hwMax = line.removePrefix("HWMAX=").trim().toLongOrNull() ?: 0L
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
            }
        }
    }
    flushPolicy()

    val orderedPolicies = policies.sortedBy { policy ->
        policy.id.filter { it.isDigit() }.toIntOrNull() ?: 0
    }

    return CpuSnapshot(
        rootAvailable = true,
        socInfo = socInfo,
        policies = orderedPolicies,
        bootScriptEnabled = bootEnabled
    )
}

private fun applyGlobalGovernor(policies: List<CpuPolicyState>, targetGov: String): String {
    val safeGov = targetGov.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    if (safeGov.isBlank()) return "Invalid governor"

    val sb = StringBuilder()
    sb.append("Setting Governor to: $safeGov\n")
    policies.forEach { policy ->
        val cmd = """
            if grep -qw "$safeGov" "${policy.sysPath}/scaling_available_governors" 2>/dev/null; then
                chmod 644 "${policy.sysPath}/scaling_governor" 2>/dev/null
                echo "$safeGov" > "${policy.sysPath}/scaling_governor"
                echo "SUCCESS"
            else
                echo "FAILED (Not supported)"
            fi
        """.trimIndent()
        val res = runTunerRootOutput(cmd)?.trim().orEmpty().ifBlank { "FAILED" }
        sb.append("${policy.id}: $res\n")
    }
    return sb.toString().trim()
}

private fun applyPolicySettings(
    policy: CpuPolicyState,
    targetGov: String,
    minKhz: Long,
    maxKhz: Long
): String {
    val safeGov = targetGov.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    val path = policy.sysPath
    val cmd = buildString {
        if (safeGov.isNotBlank()) {
            appendLine("chmod 644 \"$path/scaling_governor\" 2>/dev/null")
            appendLine("echo \"$safeGov\" > \"$path/scaling_governor\" 2>/dev/null")
        }
        if (minKhz > 0L && maxKhz >= minKhz) {
            // Set max terlebih dahulu jika naik, atau min terlebih dahulu jika turun
            if (minKhz > policy.maxFreqKhz) {
                appendLine("chmod 644 \"$path/scaling_max_freq\" 2>/dev/null")
                appendLine("echo \"$maxKhz\" > \"$path/scaling_max_freq\" 2>/dev/null")
                appendLine("chmod 644 \"$path/scaling_min_freq\" 2>/dev/null")
                appendLine("echo \"$minKhz\" > \"$path/scaling_min_freq\" 2>/dev/null")
            } else {
                appendLine("chmod 644 \"$path/scaling_min_freq\" 2>/dev/null")
                appendLine("echo \"$minKhz\" > \"$path/scaling_min_freq\" 2>/dev/null")
                appendLine("chmod 644 \"$path/scaling_max_freq\" 2>/dev/null")
                appendLine("echo \"$maxKhz\" > \"$path/scaling_max_freq\" 2>/dev/null")
            }
        }
        appendLine("echo \"Gov: $(cat \"$path/scaling_governor\" 2>/dev/null) | Range: $(cat \"$path/scaling_min_freq\" 2>/dev/null)-$(cat \"$path/scaling_max_freq\" 2>/dev/null) kHz\"")
    }
    val out = runTunerRootOutput(cmd)?.trim().orEmpty().ifBlank { "Applied" }
    return "[${policy.id}] $out"
}

private fun writeCpuBootScript(policies: List<CpuPolicyState>): Boolean {
    val script = buildString {
        appendLine("#!/system/bin/sh")
        appendLine("# Auto-generated by NextTerm CPU Tuner (ThRE Team)")
        appendLine("sleep 10")
        policies.forEach { p ->
            appendLine("if [ -d \"${p.sysPath}\" ]; then")
            if (p.governor.isNotBlank()) {
                appendLine("    chmod 644 \"${p.sysPath}/scaling_governor\" 2>/dev/null")
                appendLine("    echo \"${p.governor}\" > \"${p.sysPath}/scaling_governor\" 2>/dev/null")
            }
            if (p.minFreqKhz > 0L) {
                appendLine("    chmod 644 \"${p.sysPath}/scaling_min_freq\" 2>/dev/null")
                appendLine("    echo \"${p.minFreqKhz}\" > \"${p.sysPath}/scaling_min_freq\" 2>/dev/null")
            }
            if (p.maxFreqKhz > 0L) {
                appendLine("    chmod 644 \"${p.sysPath}/scaling_max_freq\" 2>/dev/null")
                appendLine("    echo \"${p.maxFreqKhz}\" > \"${p.sysPath}/scaling_max_freq\" 2>/dev/null")
            }
            appendLine("fi")
        }
    }

    val cmd = """
        mkdir -p /data/adb/service.d
        cat << 'EOF' > "$CPU_BOOT_SCRIPT_PATH"
$script
EOF
        chmod 755 "$CPU_BOOT_SCRIPT_PATH"
    """.trimIndent()
    return runTunerRootCmd(cmd)
}

private fun removeCpuBootScript(): Boolean {
    return runTunerRootCmd("rm -f \"$CPU_BOOT_SCRIPT_PATH\"")
}

internal fun runTunerRootCmd(cmd: String): Boolean {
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

internal fun runTunerRootOutput(cmd: String): String? {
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
