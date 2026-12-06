/*
 *  NextTerm - Stealth Developer Options Manager with Root (su) Support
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DEVOPTS_BOOT_SCRIPT = "/data/adb/service.d/n_devopts.sh"

private data class DevOptionsState(
    val hasRoot: Boolean = false,
    val masterDevEnabled: Boolean = false,
    val adbEnabled: Boolean = false,
    val adbWifiEnabled: Boolean = false,
    val adbdState: String = "stopped",
    val stayAwake: Boolean = false,
    val windowAnimScale: String = "1.0",
    val transitionAnimScale: String = "1.0",
    val animatorDurationScale: String = "1.0",
    val forcedDensity: String = "",
    val physicalDensity: String = "",
    val showTouches: Boolean = false,
    val pointerLocation: Boolean = false,
    val forceDark: Boolean = false,
    val bgAppsLimit: Int = -1,
    val bootScriptEnabled: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DevOptionsScreen(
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
    var state by remember { mutableStateOf(DevOptionsState()) }

    var dpiInput by remember { mutableStateOf("") }
    var showRefreshRateOverlay by remember { mutableStateOf(false) }
    var applyOnBoot by remember { mutableStateOf(false) }

    fun reloadDevOptions(syncInputs: Boolean = false) {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { readDevOptionsState() }
            state = loaded
            if (syncInputs && loaded.hasRoot) {
                dpiInput = loaded.forcedDensity
                applyOnBoot = loaded.bootScriptEnabled
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadDevOptions(syncInputs = true)
    }

    fun runImmediateSetting(
        cmd: String,
        toastMsg: String? = null,
        updateBoot: Boolean = applyOnBoot
    ) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { execDevRootCmd(cmd) }
            if (!ok) {
                Toast.makeText(context, "Failed to apply setting", Toast.LENGTH_SHORT).show()
            } else if (toastMsg != null) {
                Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            }
            val fresh = withContext(Dispatchers.IO) { readDevOptionsState() }
            state = fresh
            if (updateBoot) {
                withContext(Dispatchers.IO) {
                    writeDevOptionsBootScript(fresh, enabled = true)
                }
            }
        }
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                NextSimpleTopBar(
                    title = "Developer Options",
                    subtitle = "Stealth system & debug controls",
                    pillBorder = cardBorder,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { reloadDevOptions(syncInputs = true) },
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
            if (isLoading) {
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
                                text = "Stealth Developer Options requires superuser (su) access to modify Settings.Global, Settings.Secure, and SurfaceFlinger without exposing development_settings_enabled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { reloadDevOptions(syncInputs = true) }) {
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
                    // 1. Stealth Status & Master Switch Card
                    item {
                        DevSectionCard(
                            title = "Stealth Visibility Status",
                            icon = Icons.Filled.VisibilityOff,
                            iconTint = if (!state.masterDevEnabled) ThreAccentMint else ThreAccentOrange,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Master Developer Flag",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (!state.masterDevEnabled) {
                                                ThreAccentMint.copy(alpha = 0.18f)
                                            } else {
                                                ThreAccentOrange.copy(alpha = 0.18f)
                                            }
                                        ) {
                                            Text(
                                                text = if (!state.masterDevEnabled) "STEALTH (OFF)" else "EXPOSED (ON)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!state.masterDevEnabled) ThreAccentMint else ThreAccentOrange,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "Keep OFF so apps checking development_settings_enabled see Developer Options as disabled while tweaks below stay active.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTint
                                    )
                                }
                                Switch(
                                    checked = state.masterDevEnabled,
                                    onCheckedChange = { enabled ->
                                        val v = if (enabled) 1 else 0
                                        runImmediateSetting(
                                            cmd = "settings put global development_settings_enabled $v",
                                            toastMsg = if (enabled) "Master Dev Options: ON" else "Stealth Mode: Active (Master OFF)"
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // 2. Debugging & Connectivity Card
                    item {
                        DevSectionCard(
                            title = "Debugging & Power",
                            icon = Icons.Filled.BugReport,
                            iconTint = ThreAccentBlue,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            DevToggleRow(
                                title = "USB Debugging (ADB)",
                                subtitle = "Daemon status: ${state.adbdState} (adb_enabled)",
                                checked = state.adbEnabled,
                                contentTint = contentTint,
                                subTint = subTint,
                                onCheckedChange = { enabled ->
                                    val v = if (enabled) 1 else 0
                                    runImmediateSetting("settings put global adb_enabled $v")
                                }
                            )
                            DevToggleRow(
                                title = "Wireless Debugging",
                                subtitle = "Enable ADB over Wi-Fi (adb_wifi_enabled)",
                                checked = state.adbWifiEnabled,
                                contentTint = contentTint,
                                subTint = subTint,
                                onCheckedChange = { enabled ->
                                    val v = if (enabled) 1 else 0
                                    runImmediateSetting("settings put global adb_wifi_enabled $v")
                                }
                            )
                            DevToggleRow(
                                title = "Stay Awake While Charging",
                                subtitle = "Screen never sleeps on AC, USB, or Wireless",
                                checked = state.stayAwake,
                                contentTint = contentTint,
                                subTint = subTint,
                                onCheckedChange = { enabled ->
                                    val v = if (enabled) 7 else 0
                                    runImmediateSetting("settings put global stay_on_while_plugged_in $v")
                                }
                            )
                        }
                    }

                    // 3. Animation Scales Card
                    item {
                        val animPresets = listOf(
                            "Off" to "0.0",
                            "0.5x" to "0.5",
                            "1.0x" to "1.0",
                            "1.5x" to "1.5",
                            "2.0x" to "2.0"
                        )
                        DevSectionCard(
                            title = "Animation Scales",
                            icon = Icons.Filled.Animation,
                            iconTint = ThreAccentMint,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            // Quick All-in-One Preset
                            Text(
                                text = "Apply All Scales At Once",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = subTint
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                animPresets.forEach { (label, scaleVal) ->
                                    val allMatch = normalizeScale(state.windowAnimScale) == scaleVal &&
                                        normalizeScale(state.transitionAnimScale) == scaleVal &&
                                        normalizeScale(state.animatorDurationScale) == scaleVal
                                    FilterChip(
                                        selected = allMatch,
                                        onClick = {
                                            runImmediateSetting(
                                                cmd = "settings put global window_animation_scale $scaleVal && " +
                                                    "settings put global transition_animation_scale $scaleVal && " +
                                                    "settings put global animator_duration_scale $scaleVal",
                                                toastMsg = "All animations set to $label"
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                fontWeight = if (allMatch) FontWeight.Bold else FontWeight.Normal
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

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )

                            ScaleSelectorGroup(
                                label = "Window Animation Scale",
                                currentScale = state.windowAnimScale,
                                presets = animPresets,
                                contentTint = contentTint,
                                subTint = subTint,
                                onSelect = { v ->
                                    runImmediateSetting("settings put global window_animation_scale $v")
                                }
                            )
                            ScaleSelectorGroup(
                                label = "Transition Animation Scale",
                                currentScale = state.transitionAnimScale,
                                presets = animPresets,
                                contentTint = contentTint,
                                subTint = subTint,
                                onSelect = { v ->
                                    runImmediateSetting("settings put global transition_animation_scale $v")
                                }
                            )
                            ScaleSelectorGroup(
                                label = "Animator Duration Scale",
                                currentScale = state.animatorDurationScale,
                                presets = animPresets,
                                contentTint = contentTint,
                                subTint = subTint,
                                onSelect = { v ->
                                    runImmediateSetting("settings put global animator_duration_scale $v")
                                }
                            )
                        }
                    }

                    // 4. Display & Rendering Overlays Card
                    item {
                        DevSectionCard(
                            title = "Display & Visual Overlays",
                            icon = Icons.Filled.DisplaySettings,
                            iconTint = ThreAccentOrange,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            Text(
                                text = "Display Density (DPI)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint
                            )
                            Text(
                                text = "Physical: ${state.physicalDensity.ifEmpty { "Default" }} • Active Override: ${state.forcedDensity.ifEmpty { "None" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = dpiInput,
                                    onValueChange = { dpiInput = it.filter { ch -> ch.isDigit() }.take(4) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    placeholder = { Text("e.g. 420") },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val dpi = dpiInput.toIntOrNull()
                                        if (dpi != null && dpi in 120..1200) {
                                            runImmediateSetting(
                                                cmd = "wm density $dpi",
                                                toastMsg = "Display density set to $dpi DPI"
                                            )
                                        } else {
                                            Toast.makeText(context, "Enter valid DPI (120-1200)", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    Text("Apply")
                                }
                                OutlinedButton(
                                    onClick = {
                                        dpiInput = ""
                                        runImmediateSetting(
                                            cmd = "wm density reset",
                                            toastMsg = "Display density reset to default"
                                        )
                                    }
                                ) {
                                    Text("Reset")
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )

                            DevToggleRow(
                                title = "Show Refresh Rate Overlay",
                                subtitle = "SurfaceFlinger real-time Hz / FPS corner counter",
                                checked = showRefreshRateOverlay,
                                contentTint = contentTint,
                                subTint = subTint,
                                onCheckedChange = { enabled ->
                                    showRefreshRateOverlay = enabled
                                    val v = if (enabled) 1 else 0
                                    runImmediateSetting(
                                        cmd = "service call SurfaceFlinger 1034 i32 $v",
                                        updateBoot = false
                                    )
                                }
                            )
                            DevToggleRow(
                                title = "Show Taps",
                                subtitle = "Display visual feedback for screen touches",
                                checked = state.showTouches,
                                contentTint = contentTint,
                                subTint = subTint,
                                onCheckedChange = { enabled ->
                                    val v = if (enabled) 1 else 0
                                    runImmediateSetting("settings put system show_touches $v")
                                }
                            )
                            DevToggleRow(
                                title = "Pointer Location",
                                subtitle = "Screen overlay showing current touch coordinates",
                                checked = state.pointerLocation,
                                contentTint = contentTint,
                                subTint = subTint,
                                onCheckedChange = { enabled ->
                                    val v = if (enabled) 1 else 0
                                    runImmediateSetting("settings put system pointer_location $v")
                                }
                            )
                            DevToggleRow(
                                title = "Force Dark Mode (HWUI)",
                                subtitle = "Force dark rendering on unsupported apps",
                                checked = state.forceDark,
                                contentTint = contentTint,
                                subTint = subTint,
                                onCheckedChange = { enabled ->
                                    runImmediateSetting("setprop debug.hwui.force_dark $enabled")
                                }
                            )
                        }
                    }

                    // 5. Background Process Limit Card
                    item {
                        val bgLimits = listOf(
                            "Standard" to -1,
                            "No BG" to 0,
                            "At most 1" to 1,
                            "At most 2" to 2,
                            "At most 3" to 3,
                            "At most 4" to 4
                        )
                        DevSectionCard(
                            title = "Background Process Limit",
                            icon = Icons.Filled.Memory,
                            iconTint = ThreAccentBlue,
                            cardBorder = cardBorder,
                            contentTint = contentTint
                        ) {
                            Text(
                                text = "Limit cached background processes (persist.sys.bg_apps_limit)",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                bgLimits.forEach { (label, limitVal) ->
                                    val selected = state.bgAppsLimit == limitVal
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            runImmediateSetting(
                                                cmd = "setprop persist.sys.bg_apps_limit $limitVal",
                                                toastMsg = "Background limit: $label"
                                            )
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
                        }
                    }

                    // 6. Apply on Boot Card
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
                                        text = "Persist non-sticky props & stealth flag via $DEVOPTS_BOOT_SCRIPT",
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
                                                writeDevOptionsBootScript(state, enabled = checked)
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
private fun DevSectionCard(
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
private fun DevToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    contentTint: Color,
    subTint: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentTint
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subTint
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScaleSelectorGroup(
    label: String,
    currentScale: String,
    presets: List<Pair<String, String>>,
    contentTint: Color,
    subTint: Color,
    onSelect: (String) -> Unit
) {
    val norm = normalizeScale(currentScale)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "$label ($norm)",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = subTint
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presets.forEach { (title, valStr) ->
                val selected = norm == valStr
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(valStr) },
                    label = {
                        Text(
                            text = title,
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
}

private fun normalizeScale(raw: String): String {
    val f = raw.trim().toFloatOrNull() ?: return "1.0"
    return when {
        f <= 0.01f -> "0.0"
        f in 0.45f..0.55f -> "0.5"
        f in 0.95f..1.05f -> "1.0"
        f in 1.45f..1.55f -> "1.5"
        f in 1.95f..2.05f -> "2.0"
        else -> raw.trim()
    }
}

private fun readDevOptionsState(): DevOptionsState {
    val idOut = execDevRootOut("id")
    if (idOut == null || !idOut.contains("uid=0")) {
        return DevOptionsState(hasRoot = false)
    }

    val script = """
        clean_set() {
            V=$(settings get "$1" "$2" 2>/dev/null)
            [ "${'$'}V" = "null" ] && V=""
            echo "${'$'}V"
        }
        echo "MASTER=$(clean_set global development_settings_enabled)"
        echo "ADB=$(clean_set global adb_enabled)"
        echo "ADBWIFI=$(clean_set global adb_wifi_enabled)"
        echo "ADBD=$(getprop init.svc.adbd 2>/dev/null)"
        echo "AWAKE=$(clean_set global stay_on_while_plugged_in)"
        echo "WIN_ANIM=$(clean_set global window_animation_scale)"
        echo "TRN_ANIM=$(clean_set global transition_animation_scale)"
        echo "DUR_ANIM=$(clean_set global animator_duration_scale)"
        echo "DPI_RAW=$(wm density 2>/dev/null | tr '\n' '|')"
        echo "TOUCH=$(clean_set system show_touches)"
        echo "PTR=$(clean_set system pointer_location)"
        echo "FDARK=$(getprop debug.hwui.force_dark 2>/dev/null)"
        echo "BGLIM=$(getprop persist.sys.bg_apps_limit 2>/dev/null)"
        [ -f "$DEVOPTS_BOOT_SCRIPT" ] && echo "BOOT=1" || echo "BOOT=0"
    """.trimIndent()

    val raw = execDevRootOut(script).orEmpty()
    val map = mutableMapOf<String, String>()
    raw.lineSequence().forEach { line ->
        val idx = line.indexOf('=')
        if (idx > 0) {
            map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }
    }

    val dpiRaw = map["DPI_RAW"].orEmpty()
    val physDpi = Regex("Physical density:\\s*(\\d+)").find(dpiRaw)?.groupValues?.getOrNull(1).orEmpty()
    val ovrDpi = Regex("Override density:\\s*(\\d+)").find(dpiRaw)?.groupValues?.getOrNull(1).orEmpty()

    return DevOptionsState(
        hasRoot = true,
        masterDevEnabled = map["MASTER"] == "1",
        adbEnabled = map["ADB"] == "1",
        adbWifiEnabled = map["ADBWIFI"] == "1",
        adbdState = map["ADBD"].takeUnless { it.isNullOrBlank() } ?: "stopped",
        stayAwake = (map["AWAKE"]?.toIntOrNull() ?: 0) > 0,
        windowAnimScale = map["WIN_ANIM"].takeUnless { it.isNullOrBlank() } ?: "1.0",
        transitionAnimScale = map["TRN_ANIM"].takeUnless { it.isNullOrBlank() } ?: "1.0",
        animatorDurationScale = map["DUR_ANIM"].takeUnless { it.isNullOrBlank() } ?: "1.0",
        forcedDensity = ovrDpi,
        physicalDensity = physDpi,
        showTouches = map["TOUCH"] == "1",
        pointerLocation = map["PTR"] == "1",
        forceDark = map["FDARK"].equals("true", ignoreCase = true) || map["FDARK"] == "1",
        bgAppsLimit = map["BGLIM"]?.toIntOrNull() ?: -1,
        bootScriptEnabled = map["BOOT"] == "1"
    )
}

private fun writeDevOptionsBootScript(state: DevOptionsState, enabled: Boolean) {
    if (!enabled) {
        execDevRootCmd("rm -f $DEVOPTS_BOOT_SCRIPT")
        return
    }

    val masterVal = if (state.masterDevEnabled) 1 else 0
    val adbVal = if (state.adbEnabled) 1 else 0
    val lines = mutableListOf(
        "#!/system/bin/sh",
        "sleep 5",
        "settings put global development_settings_enabled $masterVal",
        "settings put global adb_enabled $adbVal",
        "settings put global window_animation_scale ${normalizeScale(state.windowAnimScale)}",
        "settings put global transition_animation_scale ${normalizeScale(state.transitionAnimScale)}",
        "settings put global animator_duration_scale ${normalizeScale(state.animatorDurationScale)}",
        "setprop debug.hwui.force_dark ${state.forceDark}",
        "setprop persist.sys.bg_apps_limit ${state.bgAppsLimit}"
    )

    val body = lines.joinToString("\n")
    execDevRootCmd(
        "mkdir -p /data/adb/service.d && cat << 'EOF' > $DEVOPTS_BOOT_SCRIPT\n$body\nEOF\nchmod 0755 $DEVOPTS_BOOT_SCRIPT"
    )
}

private fun execDevRootCmd(cmd: String): Boolean {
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

private fun execDevRootOut(cmd: String): String? {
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
