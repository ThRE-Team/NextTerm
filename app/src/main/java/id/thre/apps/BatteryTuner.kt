/*
 *  NextTerm - Battery & Charging Tuner with Root (su) Support
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

private const val BATTERY_BOOT_SCRIPT = "/data/adb/service.d/n_battery.sh"

private data class BatteryTelemetryState(
    val hasRoot: Boolean = false,
    val capacityPercent: Int = 0,
    val status: String = "Unknown",
    val powerSource: String = "Battery",
    val healthStatus: String = "Good",
    val technology: String = "Li-ion",
    val currentMa: Int = 0,
    val voltageMv: Int = 0,
    val powerWatts: Float = 0f,
    val tempCelsius: Float = 0f,
    val chargeFullMah: Int = 0,
    val chargeDesignMah: Int = 0,
    val healthPercent: Int = 0,
    val cycleCount: Int = -1,
    val suspendNodePath: String? = null,
    val suspendInverted: Boolean = false,
    val isChargingSuspended: Boolean = false,
    val maxCurrentNodePath: String? = null,
    val maxCurrentScaleToMicro: Boolean = true,
    val activeMaxCurrentMa: Int = 0,
    val bootScriptEnabled: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BatteryTunerScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    var isInitialLoading by remember { mutableStateOf(true) }
    var telemetry by remember { mutableStateOf(BatteryTelemetryState()) }

    var inputSuspendChecked by remember { mutableStateOf(false) }
    var selectedMaxCurrentMa by remember { mutableIntStateOf(0) } // 0 = Default / Unchanged
    var applyOnBoot by remember { mutableStateOf(false) }

    fun reloadState(syncInputs: Boolean = false) {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { readBatteryTelemetry() }
            telemetry = loaded
            if (syncInputs && loaded.hasRoot) {
                inputSuspendChecked = loaded.isChargingSuspended
                selectedMaxCurrentMa = loaded.activeMaxCurrentMa
                applyOnBoot = loaded.bootScriptEnabled
            }
            isInitialLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadState(syncInputs = true)
    }

    // Live polling setiap 1.5 detik selama root tersedia
    LaunchedEffect(telemetry.hasRoot) {
        while (telemetry.hasRoot) {
            delay(1500L)
            val fresh = withContext(Dispatchers.IO) { readBatteryTelemetry() }
            telemetry = fresh
        }
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Battery Tuner",
                    subtitle = "Power telemetry & charging control",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { reloadState(syncInputs = true) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (isInitialLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (!telemetry.hasRoot) {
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
                                text = "Battery telemetry and charging controls require superuser (su) access to read and write /sys/class/power_supply/battery.",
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
                    // 1. Live Power Telemetry Card
                    item {
                        BatterySectionCard(
                            title = "Live Power Telemetry",
                            icon = Icons.Filled.Bolt,
                            iconTint = ThreAccentMint,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${telemetry.capacityPercent}% • ${telemetry.status}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint
                                )
                                Text(
                                    text = telemetry.powerSource,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ThreAccentBlue
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (telemetry.capacityPercent.coerceIn(0, 100)) / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = when {
                                    telemetry.capacityPercent <= 20 -> MaterialTheme.colorScheme.error
                                    telemetry.status.equals("Charging", ignoreCase = true) -> ThreAccentMint
                                    else -> ThreAccentBlue
                                },
                                strokeCap = StrokeCap.Round
                            )

                            Spacer(Modifier.height(4.dp))

                            val currentPrefix = if (telemetry.currentMa > 0) "+" else ""
                            BatteryMetricRow(
                                label = "Current Flow",
                                value = "$currentPrefix${telemetry.currentMa} mA",
                                valueColor = if (telemetry.currentMa >= 0) ThreAccentMint else ThreAccentOrange,
                                contentTint = contentTint,
                                subTint = subTint
                            )
                            BatteryMetricRow(
                                label = "Voltage",
                                value = String.format(Locale.US, "%.3f V (%d mV)", telemetry.voltageMv / 1000f, telemetry.voltageMv),
                                valueColor = contentTint,
                                contentTint = contentTint,
                                subTint = subTint
                            )
                            BatteryMetricRow(
                                label = "Real-time Power",
                                value = String.format(Locale.US, "%.2f W", abs(telemetry.powerWatts)),
                                valueColor = ThreAccentBlue,
                                contentTint = contentTint,
                                subTint = subTint
                            )
                            BatteryMetricRow(
                                label = "Temperature",
                                value = String.format(Locale.US, "%.1f °C", telemetry.tempCelsius),
                                valueColor = if (telemetry.tempCelsius >= 42f) MaterialTheme.colorScheme.error else contentTint,
                                contentTint = contentTint,
                                subTint = subTint
                            )
                        }
                    }

                    // 2. Battery Health & Capacity Card
                    item {
                        BatterySectionCard(
                            title = "Cell Health & Capacity",
                            icon = Icons.Filled.FavoriteBorder,
                            iconTint = ThreAccentOrange,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            BatteryMetricRow(
                                label = "Kernel Health Status",
                                value = "${telemetry.healthStatus} (${telemetry.technology})",
                                valueColor = contentTint,
                                contentTint = contentTint,
                                subTint = subTint
                            )
                            if (telemetry.chargeDesignMah > 0) {
                                BatteryMetricRow(
                                    label = "Design Capacity",
                                    value = "${telemetry.chargeDesignMah} mAh",
                                    valueColor = contentTint,
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                            }
                            if (telemetry.chargeFullMah > 0) {
                                val healthLabel = if (telemetry.healthPercent > 0) {
                                    "${telemetry.chargeFullMah} mAh (~${telemetry.healthPercent}%)"
                                } else {
                                    "${telemetry.chargeFullMah} mAh"
                                }
                                BatteryMetricRow(
                                    label = "Estimated Full Capacity",
                                    value = healthLabel,
                                    valueColor = ThreAccentMint,
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                            }
                            if (telemetry.cycleCount >= 0) {
                                BatteryMetricRow(
                                    label = "Charge Cycles",
                                    value = "${telemetry.cycleCount} cycles",
                                    valueColor = contentTint,
                                    contentTint = contentTint,
                                    subTint = subTint
                                )
                            }
                        }
                    }

                    // 3. Charging Control Card
                    item {
                        BatterySectionCard(
                            title = "Charging Control",
                            icon = Icons.Filled.BatteryChargingFull,
                            iconTint = ThreAccentBlue,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            if (telemetry.suspendNodePath == null && telemetry.maxCurrentNodePath == null) {
                                Text(
                                    text = "This kernel does not expose writable charging control sysfs nodes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            } else {
                                if (telemetry.suspendNodePath != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                            Text(
                                                text = "Input Suspend (Stop Charging)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = contentTint
                                            )
                                            Text(
                                                text = "Halt battery charging while keeping charger connected",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subTint
                                            )
                                        }
                                        Switch(
                                            checked = inputSuspendChecked,
                                            onCheckedChange = { inputSuspendChecked = it }
                                        )
                                    }
                                }

                                if (telemetry.maxCurrentNodePath != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Max Charging Current Limit",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "Active kernel limit: ${if (telemetry.activeMaxCurrentMa > 0) "${telemetry.activeMaxCurrentMa} mA" else "Default"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )

                                    val currentPresets = listOf(0, 500, 1000, 1500, 2000, 2500, 3000)
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        currentPresets.forEach { presetMa ->
                                            val selected = selectedMaxCurrentMa == presetMa
                                            FilterChip(
                                                selected = selected,
                                                onClick = { selectedMaxCurrentMa = presetMa },
                                                label = {
                                                    Text(
                                                        text = if (presetMa == 0) "Default" else "$presetMa mA",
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
                                }

                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                applyBatteryConfiguration(
                                                    state = telemetry,
                                                    suspendCharging = inputSuspendChecked,
                                                    maxCurrentMa = selectedMaxCurrentMa,
                                                    persistOnBoot = applyOnBoot
                                                )
                                            }
                                            Toast.makeText(
                                                context,
                                                if (ok) "Battery configuration applied!" else "Failed to write charging nodes.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            reloadState(syncInputs = false)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Memory,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Apply Battery Configuration", fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            execBatteryRootCmd("dumpsys batterystats --reset")
                                        }
                                        Toast.makeText(
                                            context,
                                            if (ok) "Battery stats reset!" else "Failed to reset batterystats.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Reset Battery Stats")
                            }
                        }
                    }

                    // 4. Apply on Boot Card
                    item {
                        NextCard(
                            cornerRadius = 20.dp,
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Apply on Boot",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentTint
                                    )
                                    Text(
                                        text = "Persist settings via $BATTERY_BOOT_SCRIPT",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                }
                                Switch(
                                    checked = applyOnBoot,
                                    onCheckedChange = { checked ->
                                        applyOnBoot = checked
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                updateBatteryBootScript(
                                                    state = telemetry,
                                                    suspendCharging = inputSuspendChecked,
                                                    maxCurrentMa = selectedMaxCurrentMa,
                                                    enabled = checked
                                                )
                                            }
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
private fun BatterySectionCard(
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
private fun BatteryMetricRow(
    label: String,
    value: String,
    valueColor: Color,
    contentTint: Color,
    subTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = subTint
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun readBatteryTelemetry(): BatteryTelemetryState {
    val rootCheck = execBatteryRootOut("id")
    if (rootCheck == null || !rootCheck.contains("uid=0")) {
        return BatteryTelemetryState(hasRoot = false)
    }

    val script = """
        B="/sys/class/power_supply/battery"
        read_node() { [ -r "$1" ] && cat "$1" 2>/dev/null || echo ""; }
        echo "CAP=$(read_node ${'$'}B/capacity)"
        echo "STAT=$(read_node ${'$'}B/status)"
        echo "HLTH=$(read_node ${'$'}B/health)"
        echo "TECH=$(read_node ${'$'}B/technology)"
        echo "CURR=$(read_node ${'$'}B/current_now)"
        echo "VOLT=$(read_node ${'$'}B/voltage_now)"
        echo "TEMP=$(read_node ${'$'}B/temp)"
        echo "CFULL=$(read_node ${'$'}B/charge_full)"
        echo "CDES=$(read_node ${'$'}B/charge_full_design)"
        echo "CYCL=$(read_node ${'$'}B/cycle_count)"
        AC=$(read_node /sys/class/power_supply/ac/online)
        USB=$(read_node /sys/class/power_supply/usb/online)
        WLS=$(read_node /sys/class/power_supply/wireless/online)
        echo "SRC=${'$'}{AC:-0}:${'$'}{USB:-0}:${'$'}{WLS:-0}"
        for N in ${'$'}B/input_suspend ${'$'}B/charging_enabled ${'$'}B/battery_charging_enabled; do
            if [ -w "${'$'}N" ]; then
                echo "SUSP_NODE=${'$'}N"
                echo "SUSP_VAL=$(read_node ${'$'}N)"
                break
            fi
        done
        for C in ${'$'}B/constant_charge_current_max ${'$'}B/input_current_max /sys/class/power_supply/usb/current_max; do
            if [ -w "${'$'}C" ]; then
                echo "CURR_NODE=${'$'}C"
                echo "CURR_VAL=$(read_node ${'$'}C)"
                break
            fi
        done
        [ -f "$BATTERY_BOOT_SCRIPT" ] && echo "BOOT=1" || echo "BOOT=0"
    """.trimIndent()

    val raw = execBatteryRootOut(script).orEmpty()
    val map = mutableMapOf<String, String>()
    raw.lineSequence().forEach { line ->
        val idx = line.indexOf('=')
        if (idx > 0) {
            map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }
    }

    val cap = map["CAP"]?.toIntOrNull() ?: 0
    val status = map["STAT"].takeUnless { it.isNullOrBlank() } ?: "Unknown"
    val health = map["HLTH"].takeUnless { it.isNullOrBlank() } ?: "Good"
    val tech = map["TECH"].takeUnless { it.isNullOrBlank() } ?: "Li-ion"

    // Normalisasi current_now (umumnya uA di Qualcomm, kadang mA)
    val rawCurr = map["CURR"]?.toLongOrNull() ?: 0L
    val currentMa = if (abs(rawCurr) > 20_000L) (rawCurr / 1000L).toInt() else rawCurr.toInt()

    // Normalisasi voltage_now (umumnya uV -> mV)
    val rawVolt = map["VOLT"]?.toLongOrNull() ?: 0L
    val voltageMv = when {
        rawVolt > 100_000L -> (rawVolt / 1000L).toInt()
        rawVolt in 1..100 -> (rawVolt * 1000L).toInt()
        else -> rawVolt.toInt()
    }

    val powerWatts = (voltageMv / 1000f) * (currentMa / 1000f)
    val tempCelsius = (map["TEMP"]?.toFloatOrNull() ?: 0f) / 10f

    val rawFull = map["CFULL"]?.toLongOrNull() ?: 0L
    val rawDesign = map["CDES"]?.toLongOrNull() ?: 0L
    val chargeFullMah = if (rawFull > 20_000L) (rawFull / 1000L).toInt() else rawFull.toInt()
    val chargeDesignMah = if (rawDesign > 20_000L) (rawDesign / 1000L).toInt() else rawDesign.toInt()
    val healthPercent = if (chargeFullMah > 0 && chargeDesignMah > 0) {
        ((chargeFullMah.toFloat() / chargeDesignMah.toFloat()) * 100f).toInt().coerceIn(1, 105)
    } else 0

    val cycleCount = map["CYCL"]?.toIntOrNull() ?: -1

    val srcParts = map["SRC"]?.split(":") ?: emptyList()
    val powerSource = when {
        srcParts.getOrNull(0) == "1" -> "AC Charger"
        srcParts.getOrNull(1) == "1" -> "USB Power"
        srcParts.getOrNull(2) == "1" -> "Wireless"
        else -> "Battery"
    }

    val suspendNode = map["SUSP_NODE"]?.takeIf { it.isNotBlank() }
    val suspendInverted = suspendNode?.endsWith("charging_enabled") == true
    val suspRawVal = map["SUSP_VAL"]?.toIntOrNull() ?: if (suspendInverted) 1 else 0
    val isSuspended = if (suspendInverted) suspRawVal == 0 else suspRawVal == 1

    val currNode = map["CURR_NODE"]?.takeIf { it.isNotBlank() }
    val rawMaxCurr = map["CURR_VAL"]?.toLongOrNull() ?: 0L
    val scaleToMicro = rawMaxCurr == 0L || rawMaxCurr > 20_000L
    val activeMaxMa = if (rawMaxCurr > 20_000L) (rawMaxCurr / 1000L).toInt() else rawMaxCurr.toInt()

    return BatteryTelemetryState(
        hasRoot = true,
        capacityPercent = cap,
        status = status,
        powerSource = powerSource,
        healthStatus = health,
        technology = tech,
        currentMa = currentMa,
        voltageMv = voltageMv,
        powerWatts = powerWatts,
        tempCelsius = tempCelsius,
        chargeFullMah = chargeFullMah,
        chargeDesignMah = chargeDesignMah,
        healthPercent = healthPercent,
        cycleCount = cycleCount,
        suspendNodePath = suspendNode,
        suspendInverted = suspendInverted,
        isChargingSuspended = isSuspended,
        maxCurrentNodePath = currNode,
        maxCurrentScaleToMicro = scaleToMicro,
        activeMaxCurrentMa = activeMaxMa,
        bootScriptEnabled = map["BOOT"] == "1"
    )
}

private fun applyBatteryConfiguration(
    state: BatteryTelemetryState,
    suspendCharging: Boolean,
    maxCurrentMa: Int,
    persistOnBoot: Boolean
): Boolean {
    val cmds = mutableListOf<String>()

    state.suspendNodePath?.let { node ->
        val writeVal = if (state.suspendInverted) {
            if (suspendCharging) "0" else "1"
        } else {
            if (suspendCharging) "1" else "0"
        }
        cmds += "echo $writeVal > $node"
    }

    if (state.maxCurrentNodePath != null && maxCurrentMa > 0) {
        val rawVal = if (state.maxCurrentScaleToMicro) maxCurrentMa * 1000L else maxCurrentMa.toLong()
        cmds += "echo $rawVal > ${state.maxCurrentNodePath}"
    }

    val ok = if (cmds.isEmpty()) true else execBatteryRootCmd(cmds.joinToString(" && "))
    updateBatteryBootScript(state, suspendCharging, maxCurrentMa, persistOnBoot)
    return ok
}

private fun updateBatteryBootScript(
    state: BatteryTelemetryState,
    suspendCharging: Boolean,
    maxCurrentMa: Int,
    enabled: Boolean
) {
    if (!enabled) {
        execBatteryRootCmd("rm -f $BATTERY_BOOT_SCRIPT")
        return
    }

    val lines = mutableListOf("#!/system/bin/sh", "sleep 5")
    state.suspendNodePath?.let { node ->
        val writeVal = if (state.suspendInverted) {
            if (suspendCharging) "0" else "1"
        } else {
            if (suspendCharging) "1" else "0"
        }
        lines += "[ -w $node ] && echo $writeVal > $node"
    }
    if (state.maxCurrentNodePath != null && maxCurrentMa > 0) {
        val rawVal = if (state.maxCurrentScaleToMicro) maxCurrentMa * 1000L else maxCurrentMa.toLong()
        lines += "[ -w ${state.maxCurrentNodePath} ] && echo $rawVal > ${state.maxCurrentNodePath}"
    }

    val body = lines.joinToString("\n")
    execBatteryRootCmd(
        "mkdir -p /data/adb/service.d && cat << 'EOF' > $BATTERY_BOOT_SCRIPT\n$body\nEOF\nchmod 0755 $BATTERY_BOOT_SCRIPT"
    )
}

private fun execBatteryRootCmd(cmd: String): Boolean {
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

private fun execBatteryRootOut(cmd: String): String? {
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
