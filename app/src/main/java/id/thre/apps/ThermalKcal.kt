/*
 *  NextTerm - Thermal Profile & KCAL Display Tuner with Root (su) Support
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
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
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
import kotlin.math.roundToInt

private const val THERMAL_KCAL_BOOT_SCRIPT = "/data/adb/service.d/n_thermal_kcal.sh"
private const val SCONFIG_NODE = "/sys/class/thermal/thermal_message/sconfig"
private const val KCAL_DIR = "/sys/devices/platform/kcal_ctrl.0"

private data class ThermalSensorReading(
    val name: String,
    val tempCelsius: Float
)

private data class ThermalKcalState(
    val hasRoot: Boolean = false,
    val sensors: List<ThermalSensorReading> = emptyList(),
    val peakTempCelsius: Float = 0f,
    val hasSconfigNode: Boolean = false,
    val activeSconfigCode: Int = 0,
    val hasKcalNode: Boolean = false,
    val kcalEnabled: Boolean = true,
    val kcalRed: Int = 256,
    val kcalGreen: Int = 256,
    val kcalBlue: Int = 256,
    val kcalSat: Int = 255,
    val kcalCont: Int = 255,
    val kcalVal: Int = 255,
    val kcalHue: Int = 0,
    val bootScriptEnabled: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThermalKcalScreen(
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
    var state by remember { mutableStateOf(ThermalKcalState()) }

    var selectedSconfig by remember { mutableIntStateOf(0) }
    var kcalEnabled by remember { mutableStateOf(true) }
    var redVal by remember { mutableIntStateOf(256) }
    var greenVal by remember { mutableIntStateOf(256) }
    var blueVal by remember { mutableIntStateOf(256) }
    var satVal by remember { mutableIntStateOf(255) }
    var contVal by remember { mutableIntStateOf(255) }
    var brightVal by remember { mutableIntStateOf(255) }
    var hueVal by remember { mutableIntStateOf(0) }
    var applyOnBoot by remember { mutableStateOf(false) }

    fun reloadState(syncInputs: Boolean = false) {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { readThermalKcalState() }
            state = loaded
            if (syncInputs && loaded.hasRoot) {
                selectedSconfig = loaded.activeSconfigCode
                kcalEnabled = loaded.kcalEnabled
                redVal = loaded.kcalRed
                greenVal = loaded.kcalGreen
                blueVal = loaded.kcalBlue
                satVal = loaded.kcalSat
                contVal = loaded.kcalCont
                brightVal = loaded.kcalVal
                hueVal = loaded.kcalHue
                applyOnBoot = loaded.bootScriptEnabled
            }
            isInitialLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadState(syncInputs = true)
    }

    // Live polling sensor thermal setiap 2 detik
    LaunchedEffect(state.hasRoot) {
        while (state.hasRoot) {
            delay(2000L)
            val fresh = withContext(Dispatchers.IO) { readThermalKcalState() }
            state = state.copy(
                sensors = fresh.sensors,
                peakTempCelsius = fresh.peakTempCelsius,
                activeSconfigCode = fresh.activeSconfigCode
            )
        }
    }

    fun pushLiveKcal(
        enabled: Boolean = kcalEnabled,
        r: Int = redVal,
        g: Int = greenVal,
        b: Int = blueVal,
        sat: Int = satVal,
        cont: Int = contVal,
        v: Int = brightVal,
        hue: Int = hueVal
    ) {
        if (!state.hasKcalNode) return
        scope.launch(Dispatchers.IO) {
            applyKcalValues(enabled, r, g, b, sat, cont, v, hue)
        }
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Thermal & KCAL",
                    subtitle = "SoC thermal profile & display color",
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
            } else if (!state.hasRoot) {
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
                                text = "Thermal profile switcher and KCAL display calibration require superuser (su) access to read and write /sys/class/thermal and /sys/devices/platform/kcal_ctrl.0.",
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
                    // 1. Live Thermal Sensors Card
                    item {
                        ThermalKcalSectionCard(
                            title = "Live Thermal Telemetry",
                            icon = Icons.Filled.Thermostat,
                            iconTint = if (state.peakTempCelsius >= 65f) MaterialTheme.colorScheme.error else ThreAccentOrange,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Peak SoC Temperature",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentTint
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f °C", state.peakTempCelsius),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        state.peakTempCelsius >= 70f -> MaterialTheme.colorScheme.error
                                        state.peakTempCelsius >= 50f -> ThreAccentOrange
                                        else -> ThreAccentMint
                                    }
                                )
                            }

                            if (state.sensors.isEmpty()) {
                                Text(
                                    text = "No readable thermal_zone nodes exposed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            } else {
                                state.sensors.forEach { sensor ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sensor.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = String.format(Locale.US, "%.1f °C", sensor.tempCelsius),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Thermal Profile Switcher Card
                    item {
                        ThermalKcalSectionCard(
                            title = "Thermal Profile (sconfig)",
                            icon = Icons.Filled.LocalFireDepartment,
                            iconTint = ThreAccentBlue,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            if (!state.hasSconfigNode) {
                                Text(
                                    text = "Node $SCONFIG_NODE not found on this kernel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            } else {
                                val profiles = listOf(
                                    "Default (0)" to 0,
                                    "Cool / Save (11)" to 11,
                                    "Gaming (10)" to 10,
                                    "Extreme (9)" to 9,
                                    "Evaluation (-1)" to -1
                                )
                                Text(
                                    text = "Active kernel thermal mode: ${state.activeSconfigCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    profiles.forEach { (label, code) ->
                                        val selected = selectedSconfig == code
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                selectedSconfig = code
                                                scope.launch {
                                                    val ok = withContext(Dispatchers.IO) {
                                                        applyThermalSconfig(code)
                                                    }
                                                    Toast.makeText(
                                                        context,
                                                        if (ok) "Thermal profile set: $label" else "Failed to write sconfig",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    reloadState(syncInputs = false)
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = label,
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
                                if (selectedSconfig == -1) {
                                    Text(
                                        text = "Caution: Evaluation mode (-1) relaxes thermal throttling limits. Monitor SoC & battery temperatures during heavy loads.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    // 3. KCAL Display Calibration Card
                    item {
                        ThermalKcalSectionCard(
                            title = "KCAL Display Calibration",
                            icon = Icons.Filled.ColorLens,
                            iconTint = ThreAccentMint,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            if (!state.hasKcalNode) {
                                Text(
                                    text = "KCAL driver ($KCAL_DIR) is not supported by the current kernel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTint
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Enable KCAL Engine",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = contentTint
                                        )
                                        Text(
                                            text = "Live MDP/DSI post-processing color matrix",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subTint
                                        )
                                    }
                                    Switch(
                                        checked = kcalEnabled,
                                        onCheckedChange = { checked ->
                                            kcalEnabled = checked
                                            pushLiveKcal(enabled = checked)
                                        }
                                    )
                                }

                                // Quick Color Presets
                                val colorPresets = listOf(
                                    "Stock" to intArrayOf(256, 256, 256, 255, 255, 255, 0),
                                    "Vivid" to intArrayOf(256, 256, 256, 282, 260, 255, 0),
                                    "Cool 7000K" to intArrayOf(242, 248, 256, 260, 255, 255, 0),
                                    "Warm Night" to intArrayOf(256, 236, 208, 250, 255, 250, 0)
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    colorPresets.forEach { (presetName, vals) ->
                                        val isMatch = redVal == vals[0] && greenVal == vals[1] &&
                                            blueVal == vals[2] && satVal == vals[3] && contVal == vals[4]
                                        FilterChip(
                                            selected = isMatch,
                                            onClick = {
                                                kcalEnabled = true
                                                redVal = vals[0]
                                                greenVal = vals[1]
                                                blueVal = vals[2]
                                                satVal = vals[3]
                                                contVal = vals[4]
                                                brightVal = vals[5]
                                                hueVal = vals[6]
                                                pushLiveKcal(
                                                    enabled = true,
                                                    r = vals[0],
                                                    g = vals[1],
                                                    b = vals[2],
                                                    sat = vals[3],
                                                    cont = vals[4],
                                                    v = vals[5],
                                                    hue = vals[6]
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = presetName,
                                                    fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Normal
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

                                KcalSliderRow(
                                    label = "Red Channel",
                                    value = redVal,
                                    range = 20..256,
                                    accentColor = Color(0xFFEF4444),
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onValueChange = { redVal = it; pushLiveKcal(r = it) }
                                )
                                KcalSliderRow(
                                    label = "Green Channel",
                                    value = greenVal,
                                    range = 20..256,
                                    accentColor = ThreAccentMint,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onValueChange = { greenVal = it; pushLiveKcal(g = it) }
                                )
                                KcalSliderRow(
                                    label = "Blue Channel",
                                    value = blueVal,
                                    range = 20..256,
                                    accentColor = ThreAccentBlue,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onValueChange = { blueVal = it; pushLiveKcal(b = it) }
                                )
                                KcalSliderRow(
                                    label = "Saturation",
                                    value = satVal,
                                    range = 224..383,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onValueChange = { satVal = it; pushLiveKcal(sat = it) }
                                )
                                KcalSliderRow(
                                    label = "Contrast",
                                    value = contVal,
                                    range = 224..383,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onValueChange = { contVal = it; pushLiveKcal(cont = it) }
                                )
                                KcalSliderRow(
                                    label = "Brightness / Value",
                                    value = brightVal,
                                    range = 224..383,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onValueChange = { brightVal = it; pushLiveKcal(v = it) }
                                )
                                KcalSliderRow(
                                    label = "Hue Shift",
                                    value = hueVal,
                                    range = 0..1536,
                                    accentColor = ThreAccentOrange,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onValueChange = { hueVal = it; pushLiveKcal(hue = it) }
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            kcalEnabled = true
                                            redVal = 256
                                            greenVal = 256
                                            blueVal = 256
                                            satVal = 255
                                            contVal = 255
                                            brightVal = 255
                                            hueVal = 0
                                            pushLiveKcal(true, 256, 256, 256, 255, 255, 255, 0)
                                            Toast.makeText(context, "KCAL reset to stock", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reset KCAL")
                                    }

                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val ok = withContext(Dispatchers.IO) {
                                                    val sOk = if (state.hasSconfigNode) applyThermalSconfig(selectedSconfig) else true
                                                    val kOk = applyKcalValues(kcalEnabled, redVal, greenVal, blueVal, satVal, contVal, brightVal, hueVal)
                                                    if (applyOnBoot) {
                                                        writeThermalKcalBootScript(
                                                            hasSconfig = state.hasSconfigNode,
                                                            sconfig = selectedSconfig,
                                                            hasKcal = state.hasKcalNode,
                                                            kcalEnabled = kcalEnabled,
                                                            r = redVal,
                                                            g = greenVal,
                                                            b = blueVal,
                                                            sat = satVal,
                                                            cont = contVal,
                                                            v = brightVal,
                                                            hue = hueVal,
                                                            enabled = true
                                                        )
                                                    }
                                                    sOk && kOk
                                                }
                                                Toast.makeText(
                                                    context,
                                                    if (ok) "Thermal & KCAL applied!" else "Failed to apply configuration",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Memory,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Apply", fontWeight = FontWeight.Bold)
                                    }
                                }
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
                                        text = "Persist settings via $THERMAL_KCAL_BOOT_SCRIPT",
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
                                                writeThermalKcalBootScript(
                                                    hasSconfig = state.hasSconfigNode,
                                                    sconfig = selectedSconfig,
                                                    hasKcal = state.hasKcalNode,
                                                    kcalEnabled = kcalEnabled,
                                                    r = redVal,
                                                    g = greenVal,
                                                    b = blueVal,
                                                    sat = satVal,
                                                    cont = contVal,
                                                    v = brightVal,
                                                    hue = hueVal,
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
private fun ThermalKcalSectionCard(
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
private fun KcalSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    accentColor: Color,
    contentTint: Color,
    subTint: Color,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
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
                text = value.toString(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = contentTint
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun readThermalKcalState(): ThermalKcalState {
    val idOut = execTkRootOut("id")
    if (idOut == null || !idOut.contains("uid=0")) {
        return ThermalKcalState(hasRoot = false)
    }

    val script = """
        read_node() { [ -r "$1" ] && cat "$1" 2>/dev/null || echo ""; }
        if [ -e "$SCONFIG_NODE" ]; then
            echo "HAS_SCONFIG=1"
            echo "SCONFIG_VAL=$(read_node $SCONFIG_NODE)"
        else
            echo "HAS_SCONFIG=0"
        fi
        if [ -d "$KCAL_DIR" ]; then
            echo "HAS_KCAL=1"
            echo "K_EN=$(read_node $KCAL_DIR/kcal_enable)"
            echo "K_RGB=$(read_node $KCAL_DIR/kcal)"
            echo "K_SAT=$(read_node $KCAL_DIR/kcal_sat)"
            echo "K_CONT=$(read_node $KCAL_DIR/kcal_cont)"
            echo "K_VAL=$(read_node $KCAL_DIR/kcal_val)"
            echo "K_HUE=$(read_node $KCAL_DIR/kcal_hue)"
        else
            echo "HAS_KCAL=0"
        fi
        for Z in /sys/class/thermal/thermal_zone*; do
            [ -r "${'$'}Z/temp" ] || continue
            T=$(cat "${'$'}Z/temp" 2>/dev/null)
            N=$(cat "${'$'}Z/type" 2>/dev/null)
            [ -n "${'$'}T" ] && echo "ZONE=${'$'}{N:-zone}:${'$'}T"
        done
        [ -f "$THERMAL_KCAL_BOOT_SCRIPT" ] && echo "BOOT=1" || echo "BOOT=0"
    """.trimIndent()

    val raw = execTkRootOut(script).orEmpty()
    val map = mutableMapOf<String, String>()
    val sensors = mutableListOf<ThermalSensorReading>()

    raw.lineSequence().forEach { line ->
        if (line.startsWith("ZONE=")) {
            val payload = line.removePrefix("ZONE=")
            val sep = payload.lastIndexOf(':')
            if (sep > 0) {
                val zName = payload.substring(0, sep).trim()
                val rawTemp = payload.substring(sep + 1).trim().toFloatOrNull() ?: 0f
                val tempC = if (rawTemp > 1000f) rawTemp / 1000f else rawTemp
                if (tempC in 1f..130f) {
                    sensors.add(ThermalSensorReading(name = zName, tempCelsius = tempC))
                }
            }
        } else {
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }
    }

    val sortedSensors = sensors
        .sortedByDescending { it.tempCelsius }
        .take(8)
    val peak = sortedSensors.firstOrNull()?.tempCelsius ?: 0f

    val rgbParts = map["K_RGB"]?.split(Regex("\\s+")) ?: emptyList()
    val r = rgbParts.getOrNull(0)?.toIntOrNull() ?: 256
    val g = rgbParts.getOrNull(1)?.toIntOrNull() ?: 256
    val b = rgbParts.getOrNull(2)?.toIntOrNull() ?: 256

    return ThermalKcalState(
        hasRoot = true,
        sensors = sortedSensors,
        peakTempCelsius = peak,
        hasSconfigNode = map["HAS_SCONFIG"] == "1",
        activeSconfigCode = map["SCONFIG_VAL"]?.toIntOrNull() ?: 0,
        hasKcalNode = map["HAS_KCAL"] == "1",
        kcalEnabled = (map["K_EN"]?.toIntOrNull() ?: 1) == 1,
        kcalRed = r.coerceIn(20, 256),
        kcalGreen = g.coerceIn(20, 256),
        kcalBlue = b.coerceIn(20, 256),
        kcalSat = (map["K_SAT"]?.toIntOrNull() ?: 255).coerceIn(224, 383),
        kcalCont = (map["K_CONT"]?.toIntOrNull() ?: 255).coerceIn(224, 383),
        kcalVal = (map["K_VAL"]?.toIntOrNull() ?: 255).coerceIn(224, 383),
        kcalHue = (map["K_HUE"]?.toIntOrNull() ?: 0).coerceIn(0, 1536),
        bootScriptEnabled = map["BOOT"] == "1"
    )
}

private fun applyThermalSconfig(code: Int): Boolean {
    return execTkRootCmd("chmod 0644 $SCONFIG_NODE 2>/dev/null; echo $code > $SCONFIG_NODE")
}

private fun applyKcalValues(
    enabled: Boolean,
    r: Int,
    g: Int,
    b: Int,
    sat: Int,
    cont: Int,
    v: Int,
    hue: Int
): Boolean {
    val enVal = if (enabled) 1 else 0
    val cmd = """
        echo $enVal > $KCAL_DIR/kcal_enable &&
        echo "$r $g $b" > $KCAL_DIR/kcal &&
        echo $sat > $KCAL_DIR/kcal_sat &&
        echo $cont > $KCAL_DIR/kcal_cont &&
        echo $v > $KCAL_DIR/kcal_val &&
        echo $hue > $KCAL_DIR/kcal_hue
    """.trimIndent().replace("\n", " ")
    return execTkRootCmd(cmd)
}

private fun writeThermalKcalBootScript(
    hasSconfig: Boolean,
    sconfig: Int,
    hasKcal: Boolean,
    kcalEnabled: Boolean,
    r: Int,
    g: Int,
    b: Int,
    sat: Int,
    cont: Int,
    v: Int,
    hue: Int,
    enabled: Boolean
) {
    if (!enabled) {
        execTkRootCmd("rm -f $THERMAL_KCAL_BOOT_SCRIPT")
        return
    }

    val lines = mutableListOf("#!/system/bin/sh", "sleep 5")
    if (hasSconfig) {
        lines += "[ -e $SCONFIG_NODE ] && echo $sconfig > $SCONFIG_NODE"
    }
    if (hasKcal) {
        val enVal = if (kcalEnabled) 1 else 0
        lines += "if [ -d $KCAL_DIR ]; then"
        lines += "  echo $enVal > $KCAL_DIR/kcal_enable"
        lines += "  echo \"$r $g $b\" > $KCAL_DIR/kcal"
        lines += "  echo $sat > $KCAL_DIR/kcal_sat"
        lines += "  echo $cont > $KCAL_DIR/kcal_cont"
        lines += "  echo $v > $KCAL_DIR/kcal_val"
        lines += "  echo $hue > $KCAL_DIR/kcal_hue"
        lines += "fi"
    }

    val body = lines.joinToString("\n")
    execTkRootCmd(
        "mkdir -p /data/adb/service.d && cat << 'EOF' > $THERMAL_KCAL_BOOT_SCRIPT\n$body\nEOF\nchmod 0755 $THERMAL_KCAL_BOOT_SCRIPT"
    )
}

private fun execTkRootCmd(cmd: String): Boolean {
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

private fun execTkRootOut(cmd: String): String? {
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
