/*
 *  NextTerm - Universal I/O Scheduler & TCP Congestion Tuner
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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val IONET_BOOT_SCRIPT_PATH = "/data/adb/service.d/n_ionet.sh"

private data class IoNetSnapshot(
    val rootAvailable: Boolean,
    val blockDeviceName: String,
    val activeScheduler: String,
    val availableSchedulers: List<String>,
    val readAheadKb: Int,
    val activeTcp: String,
    val availableTcp: List<String>,
    val bootScriptEnabled: Boolean
)

private val ReadAheadPresets = listOf(128, 256, 512, 1024, 2048)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IoNetScreen(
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

    var snapshot by remember { mutableStateOf<IoNetSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }

    var selectedSched by remember { mutableStateOf("") }
    var selectedReadAhead by remember { mutableStateOf(512) }
    var selectedTcp by remember { mutableStateOf("") }

    fun reloadState(syncInputs: Boolean = false) {
        scope.launch {
            isLoading = true
            val data = withContext(Dispatchers.IO) { readIoNetSnapshot() }
            snapshot = data
            if (syncInputs && data.rootAvailable) {
                selectedSched = data.activeScheduler
                selectedReadAhead = data.readAheadKb
                selectedTcp = data.activeTcp
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadState(syncInputs = true)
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
                    title = "I/O & TCP",
                    subtitle = "Storage scheduler & network congestion",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { reloadState(syncInputs = false) },
                            enabled = !isLoading && !isApplying,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh",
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
                                text = "I/O scheduler and TCP congestion controls require superuser (su) access to read and write /sys/block and /proc/sys/net/ipv4.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { reloadState(syncInputs = true) }) {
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
                    // Card 1: Storage I/O Scheduler & Read-Ahead
                    if (current.blockDeviceName.isNotBlank()) {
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
                                            imageVector = Icons.Filled.Storage,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "I/O Scheduler (${current.blockDeviceName})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = contentTint
                                            )
                                            Text(
                                                text = "Active: ${current.activeScheduler} • Read-ahead: ${current.readAheadKb} KB",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )

                                    if (current.availableSchedulers.isNotEmpty()) {
                                        Text(
                                            text = "Scheduler",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = subTint
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            current.availableSchedulers.forEach { sched ->
                                                val isSel = selectedSched == sched
                                                FilterChip(
                                                    selected = isSel,
                                                    enabled = !isApplying,
                                                    onClick = { selectedSched = sched },
                                                    label = { Text(sched) },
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

                                    Text(
                                        text = "Read-Ahead Buffer",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = subTint
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ReadAheadPresets.forEach { kb ->
                                            val isSel = selectedReadAhead == kb
                                            FilterChip(
                                                selected = isSel,
                                                enabled = !isApplying,
                                                onClick = { selectedReadAhead = kb },
                                                label = { Text("$kb KB") },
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

                    // Card 2: TCP Congestion Algorithm
                    if (current.availableTcp.isNotEmpty()) {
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
                                            imageVector = Icons.Filled.NetworkCheck,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "TCP Congestion Control",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = contentTint
                                            )
                                            Text(
                                                text = "Active: ${current.activeTcp}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        current.availableTcp.forEach { tcp ->
                                            val isSel = selectedTcp == tcp
                                            FilterChip(
                                                selected = isSel,
                                                enabled = !isApplying,
                                                onClick = { selectedTcp = tcp },
                                                label = { Text(tcp) },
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
                                        applyIoNetConfig(
                                            sched = selectedSched,
                                            readAheadKb = selectedReadAhead,
                                            tcp = selectedTcp
                                        )
                                    }
                                    val refreshed = withContext(Dispatchers.IO) { readIoNetSnapshot() }
                                    snapshot = refreshed
                                    if (refreshed.bootScriptEnabled && ok) {
                                        withContext(Dispatchers.IO) {
                                            writeIoNetBootScript(
                                                sched = selectedSched,
                                                readAheadKb = selectedReadAhead,
                                                tcp = selectedTcp
                                            )
                                        }
                                    }
                                    isApplying = false
                                    Toast.makeText(
                                        context,
                                        if (ok) "I/O & TCP applied" else "Failed to apply settings",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            enabled = !isApplying,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply I/O & TCP Configuration")
                        }
                    }

                    // Boot Persistence (/data/adb/service.d/n_ionet.sh)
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
                                            text = "Persist settings via $IONET_BOOT_SCRIPT_PATH",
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
                                                    writeIoNetBootScript(
                                                        sched = selectedSched,
                                                        readAheadKb = selectedReadAhead,
                                                        tcp = selectedTcp
                                                    )
                                                } else {
                                                    runTunerRootCmd("rm -f \"$IONET_BOOT_SCRIPT_PATH\"")
                                                }
                                            }
                                            snapshot = withContext(Dispatchers.IO) { readIoNetSnapshot() }
                                            isApplying = false
                                            Toast.makeText(
                                                context,
                                                if (ok && enable) {
                                                    "Saved n_ionet.sh to service.d"
                                                } else if (ok) {
                                                    "Removed n_ionet.sh"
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

private fun readIoNetSnapshot(): IoNetSnapshot {
    val probe = """
        if [ -f "$IONET_BOOT_SCRIPT_PATH" ]; then echo "BOOT=1"; else echo "BOOT=0"; fi
        DEV=""
        for d in /sys/block/sda /sys/block/mmcblk0 /sys/block/nvme0n1; do
            if [ -d "${'$'}d/queue" ]; then
                DEV="${'$'}d"
                break
            fi
        done
        if [ -n "${'$'}DEV" ]; then
            echo "DEV=$(basename "${'$'}DEV")"
            echo "SCHED_RAW=$(cat "${'$'}DEV/queue/scheduler" 2>/dev/null)"
            echo "RA=$(cat "${'$'}DEV/queue/read_ahead_kb" 2>/dev/null)"
        fi
        echo "TCP_CUR=$(cat /proc/sys/net/ipv4/tcp_congestion_control 2>/dev/null)"
        echo "TCP_AVAIL=$(cat /proc/sys/net/ipv4/tcp_available_congestion_control 2>/dev/null)"
    """.trimIndent()

    val out = runTunerRootOutput(probe)
        ?: return IoNetSnapshot(
            rootAvailable = false,
            blockDeviceName = "",
            activeScheduler = "",
            availableSchedulers = emptyList(),
            readAheadKb = 512,
            activeTcp = "",
            availableTcp = emptyList(),
            bootScriptEnabled = false
        )

    var bootEnabled = false
    var devName = ""
    var schedRaw = ""
    var raKb = 512
    var tcpCur = ""
    var tcpAvailRaw = ""

    out.lines().forEach { line ->
        when {
            line.startsWith("BOOT=") -> bootEnabled = line.removePrefix("BOOT=").trim() == "1"
            line.startsWith("DEV=") -> devName = line.removePrefix("DEV=").trim()
            line.startsWith("SCHED_RAW=") -> schedRaw = line.removePrefix("SCHED_RAW=").trim()
            line.startsWith("RA=") -> raKb = line.removePrefix("RA=").trim().toIntOrNull() ?: 512
            line.startsWith("TCP_CUR=") -> tcpCur = line.removePrefix("TCP_CUR=").trim()
            line.startsWith("TCP_AVAIL=") -> tcpAvailRaw = line.removePrefix("TCP_AVAIL=").trim()
        }
    }

    var activeSched = ""
    val availScheds = schedRaw.split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .map { token ->
            if (token.startsWith("[") && token.endsWith("]")) {
                val clean = token.substring(1, token.length - 1)
                activeSched = clean
                clean
            } else {
                token
            }
        }

    val availTcp = tcpAvailRaw.split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .distinct()

    return IoNetSnapshot(
        rootAvailable = true,
        blockDeviceName = devName,
        activeScheduler = activeSched,
        availableSchedulers = availScheds,
        readAheadKb = raKb,
        activeTcp = tcpCur,
        availableTcp = availTcp,
        bootScriptEnabled = bootEnabled
    )
}

private fun applyIoNetConfig(sched: String, readAheadKb: Int, tcp: String): Boolean {
    val safeSched = sched.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    val safeTcp = tcp.replace("[^a-zA-Z0-9_-]".toRegex(), "")

    val cmd = buildString {
        appendLine("for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue /sys/block/nvme*/queue; do")
        appendLine("    [ -d \"\$q\" ] || continue")
        if (safeSched.isNotBlank()) {
            appendLine("    echo \"$safeSched\" > \"\$q/scheduler\" 2>/dev/null")
        }
        appendLine("    echo \"$readAheadKb\" > \"\$q/read_ahead_kb\" 2>/dev/null")
        appendLine("done")
        if (safeTcp.isNotBlank()) {
            appendLine("sysctl -w net.ipv4.tcp_congestion_control=$safeTcp >/dev/null 2>&1 || echo \"$safeTcp\" > /proc/sys/net/ipv4/tcp_congestion_control 2>/dev/null")
        }
        appendLine("exit 0")
    }
    return runTunerRootCmd(cmd)
}

private fun writeIoNetBootScript(sched: String, readAheadKb: Int, tcp: String): Boolean {
    val safeSched = sched.replace("[^a-zA-Z0-9_-]".toRegex(), "")
    val safeTcp = tcp.replace("[^a-zA-Z0-9_-]".toRegex(), "")

    val script = buildString {
        appendLine("#!/system/bin/sh")
        appendLine("# Auto-generated by NextTerm I/O & TCP Tuner (ThRE Team)")
        appendLine("sleep 13")
        appendLine("for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue /sys/block/nvme*/queue; do")
        appendLine("    [ -d \"\$q\" ] || continue")
        if (safeSched.isNotBlank()) {
            appendLine("    echo \"$safeSched\" > \"\$q/scheduler\" 2>/dev/null")
        }
        appendLine("    echo \"$readAheadKb\" > \"\$q/read_ahead_kb\" 2>/dev/null")
        appendLine("done")
        if (safeTcp.isNotBlank()) {
            appendLine("echo \"$safeTcp\" > /proc/sys/net/ipv4/tcp_congestion_control 2>/dev/null")
        }
    }

    val cmd = """
        mkdir -p /data/adb/service.d
        cat << 'EOF' > "$IONET_BOOT_SCRIPT_PATH"
$script
EOF
        chmod 755 "$IONET_BOOT_SCRIPT_PATH"
    """.trimIndent()
    return runTunerRootCmd(cmd)
}
