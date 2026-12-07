/*
 *  NextTerm - ThRE Apps Host Launcher Activity
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre

import android.app.Activity as AndroidActivity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.DiscFull
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.edit
import id.thre.apps.AdbFastbootScreen
import id.thre.apps.BatteryTunerScreen
import id.thre.apps.DevOptionsScreen
import id.thre.apps.EditTextScreen
import id.thre.apps.FEScreen
import id.thre.apps.NextBackupScreen
import id.thre.apps.PartitionScreen
import id.thre.apps.SystemPropsScreen
import id.thre.apps.ThermalKcalScreen
import id.thre.apps.WeaveScreen
import id.thre.kieboard.KieboardScreen
import id.thre.limitless.IdentityScreen
import id.thre.limitless.SocScreen
import id.thre.term.FM_MODE_FULL
import id.thre.term.NTermScreenStandalone
import id.thre.tuner.CpuScreen
import id.thre.tuner.GpuScreen
import id.thre.tuner.IoNetScreen
import id.thre.tuner.ZramScreen
import id.thre.ui.EnjoyCustomizationSection
import id.thre.ui.EnjoyTheme
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import java.io.File
import java.util.Collections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MIN_GRID_COLUMNS = 1
private const val MAX_GRID_COLUMNS = 3
private const val DEFAULT_GRID_COLUMNS = 2

private enum class LauncherRoute {
    HOME,
    TERMINAL,
    BACKUP,
    KIEBOARD,
    EDITOR,
    FILE_MANAGER,
    FE_BINARY,
    CPU,
    ZRAM,
    GPU,
    IO_NET,
    BATTERY,
    THERMAL_KCAL,
    SYSTEM_PROPS,
    DEV_OPTIONS,
    ADB_FASTBOOT,
    PARTITIONS,
    IDENTITY,
    SOC,
    WEAVE
}

private enum class LauncherLayoutPreset(val label: String) {
    CLASSIC("Classic"),
    BENTO("Bento"),
    COMPACT("Compact")
}

private data class LauncherModuleSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: LauncherRoute,
    val requiresLimitless: Boolean = false
)

private data class LauncherModulePlacement(
    val id: String,
    val columnSpan: Int = 1
)

private data class ResolvedModuleCell(
    val spec: LauncherModuleSpec,
    val placement: LauncherModulePlacement,
    val effectiveSpan: Int
)

private data class PackedLauncherRow(
    val cells: List<ResolvedModuleCell>,
    val remainingSpan: Int
)

private val ALL_LAUNCHER_MODULES = listOf(
    LauncherModuleSpec("TERMINAL", "N-Term", "Root shell & split FM", Icons.Filled.Terminal, LauncherRoute.TERMINAL),
    LauncherModuleSpec("BACKUP", "Back-UP", "App & data backup", Icons.Filled.Archive, LauncherRoute.BACKUP),
    LauncherModuleSpec("KIEBOARD", "Kieboard", "IME with extra keys", Icons.Filled.Keyboard, LauncherRoute.KIEBOARD),
    LauncherModuleSpec("EDITOR", "Note", "Simple text editor", Icons.Filled.EditNote, LauncherRoute.EDITOR),
    LauncherModuleSpec("FILE_MANAGER", "File Manager", "Storage browser", Icons.Filled.FolderOpen, LauncherRoute.FILE_MANAGER),
    LauncherModuleSpec("FE_BINARY", "FE Binary", "CLI tools & script manager", Icons.Filled.Memory, LauncherRoute.FE_BINARY),
    LauncherModuleSpec("CPU", "CPU", "Governor & freq tuner", Icons.Filled.DeveloperBoard, LauncherRoute.CPU),
    LauncherModuleSpec("ZRAM", "zRAM", "Swap size & compression", Icons.Filled.SdStorage, LauncherRoute.ZRAM),
    LauncherModuleSpec("GPU", "GPU", "Clock, gov & power level", Icons.Filled.GraphicEq, LauncherRoute.GPU),
    LauncherModuleSpec("IO_NET", "I/O & TCP", "Scheduler & network", Icons.Filled.Storage, LauncherRoute.IO_NET),
    LauncherModuleSpec("BATTERY", "Battery", "Power & charging control", Icons.Filled.BatteryChargingFull, LauncherRoute.BATTERY),
    LauncherModuleSpec("THERMAL_KCAL", "Thermal & KCAL", "SoC thermal & display color", Icons.Filled.Thermostat, LauncherRoute.THERMAL_KCAL),
    LauncherModuleSpec("SYSTEM_PROPS", "System Props", "getprop & resetprop tweaker", Icons.Filled.Tune, LauncherRoute.SYSTEM_PROPS),
    LauncherModuleSpec("DEV_OPTIONS", "Dev Options", "Stealth system & debug", Icons.Filled.DeveloperMode, LauncherRoute.DEV_OPTIONS),
    LauncherModuleSpec("ADB_FASTBOOT", "ADB & Fastboot", "OTG & Wireless host tool", Icons.Filled.Usb, LauncherRoute.ADB_FASTBOOT),
    LauncherModuleSpec("PARTITIONS", "Partitions", "Backup, flash & loop mount", Icons.Filled.DiscFull, LauncherRoute.PARTITIONS),
    LauncherModuleSpec("IDENTITY", "Identity", "Kernel uname spoofer", Icons.Filled.Badge, LauncherRoute.IDENTITY, requiresLimitless = true),
    LauncherModuleSpec("SOC", "S-OC", "Kernel power level", Icons.Filled.Speed, LauncherRoute.SOC, requiresLimitless = true)
)

private val BENTO_FEATURED_IDS = setOf("TERMINAL", "BACKUP", "EDITOR", "FILE_MANAGER", "CPU", "BATTERY")

private fun loadSavedPlacements(
    prefs: SharedPreferences,
    defaultPlacements: List<LauncherModulePlacement>
): List<LauncherModulePlacement> {
    val savedPlacementsRaw = prefs.getString("fe_menu_module_placements", null)
    if (savedPlacementsRaw != null) {
        if (savedPlacementsRaw.isBlank()) return emptyList()
        return savedPlacementsRaw.split(",").mapNotNull { token ->
            val parts = token.split(":")
            val id = parts.getOrNull(0)?.trim().orEmpty()
            val span = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, MAX_GRID_COLUMNS) ?: 1
            if (ALL_LAUNCHER_MODULES.any { it.id == id }) {
                LauncherModulePlacement(id = id, columnSpan = span)
            } else {
                null
            }
        }
    }

    val legacySaved = prefs.getString("fe_menu_active_modules", null)
    if (legacySaved != null) {
        if (legacySaved.isBlank()) return emptyList()
        return legacySaved.split(",").mapNotNull { rawId ->
            val id = rawId.trim()
            if (ALL_LAUNCHER_MODULES.any { it.id == id }) {
                LauncherModulePlacement(id = id, columnSpan = 1)
            } else {
                null
            }
        }
    }

    return defaultPlacements
}

private fun serializePlacements(placements: List<LauncherModulePlacement>): String =
    placements.joinToString(",") { "${it.id}:${it.columnSpan}" }

private fun buildPresetPlacements(
    currentOrderIds: List<String>,
    preset: LauncherLayoutPreset
): Pair<Int, List<LauncherModulePlacement>> {
    val orderedIds = currentOrderIds.distinct().filter { id ->
        ALL_LAUNCHER_MODULES.any { it.id == id }
    }.ifEmpty {
        ALL_LAUNCHER_MODULES.map { it.id }
    }

    return when (preset) {
        LauncherLayoutPreset.CLASSIC -> {
            2 to orderedIds.map { id -> LauncherModulePlacement(id = id, columnSpan = 1) }
        }

        LauncherLayoutPreset.BENTO -> {
            3 to orderedIds.map { id ->
                val span = if (id in BENTO_FEATURED_IDS) 2 else 1
                LauncherModulePlacement(id = id, columnSpan = span)
            }
        }

        LauncherLayoutPreset.COMPACT -> {
            3 to orderedIds.map { id -> LauncherModulePlacement(id = id, columnSpan = 1) }
        }
    }
}

private fun packModulesIntoRows(
    cells: List<ResolvedModuleCell>,
    maxColumns: Int
): List<PackedLauncherRow> {
    if (cells.isEmpty()) return emptyList()
    val rows = mutableListOf<PackedLauncherRow>()
    var currentRowCells = mutableListOf<ResolvedModuleCell>()
    var usedSpan = 0

    for (cell in cells) {
        val span = cell.effectiveSpan.coerceIn(1, maxColumns)
        if (usedSpan > 0 && usedSpan + span > maxColumns) {
            rows.add(
                PackedLauncherRow(
                    cells = currentRowCells.toList(),
                    remainingSpan = (maxColumns - usedSpan).coerceAtLeast(0)
                )
            )
            currentRowCells = mutableListOf()
            usedSpan = 0
        }
        currentRowCells.add(cell)
        usedSpan += span
    }

    if (currentRowCells.isNotEmpty()) {
        rows.add(
            PackedLauncherRow(
                cells = currentRowCells.toList(),
                remainingSpan = (maxColumns - usedSpan).coerceAtLeast(0)
            )
        )
    }
    return rows
}

class Activity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            EnjoyTheme {
                var currentRoute by remember { mutableStateOf(LauncherRoute.HOME) }

                BackHandler(enabled = currentRoute != LauncherRoute.HOME) {
                    currentRoute = LauncherRoute.HOME
                }

                when (currentRoute) {
                    LauncherRoute.HOME -> {
                        MainLauncherHomeScreen(
                            onNavigate = { targetRoute -> currentRoute = targetRoute }
                        )
                    }

                    LauncherRoute.TERMINAL -> {
                        NTermScreenStandalone(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.BACKUP -> {
                        NextBackupScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.KIEBOARD -> {
                        KieboardScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.EDITOR -> {
                        EditTextScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.FILE_MANAGER -> {
                        NTermScreenStandalone(
                            initialFmMode = FM_MODE_FULL,
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.FE_BINARY -> {
                        FEScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.CPU -> {
                        CpuScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.ZRAM -> {
                        ZramScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.GPU -> {
                        GpuScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.IO_NET -> {
                        IoNetScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.BATTERY -> {
                        BatteryTunerScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.THERMAL_KCAL -> {
                        ThermalKcalScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.SYSTEM_PROPS -> {
                        SystemPropsScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.DEV_OPTIONS -> {
                        DevOptionsScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.ADB_FASTBOOT -> {
                        AdbFastbootScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.PARTITIONS -> {
                        PartitionScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.IDENTITY -> {
                        IdentityScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.SOC -> {
                        SocScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.WEAVE -> {
                        WeaveScreen(
                            onBack = { currentRoute = LauncherRoute.HOME },
                            onOpenTerminal = { currentRoute = LauncherRoute.TERMINAL },
                            onOpenBackup = { currentRoute = LauncherRoute.BACKUP },
                            onOpenKieboard = { currentRoute = LauncherRoute.KIEBOARD }
                        )
                    }
                }
            }
        }
    }
}

private suspend fun checkLimitlessKernelSupported(): Boolean = withContext(Dispatchers.IO) {
    val paramDir = File("/sys/module/limitless/parameters")
    if (paramDir.exists()) return@withContext true

    runCatching {
        val proc = ProcessBuilder("su", "-c", "[ -d /sys/module/limitless/parameters ] && echo 1")
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().trim() }
        proc.waitFor() == 0 && out == "1"
    }.getOrDefault(false)
}

private fun executeRootReboot(reason: String?): Boolean {
    val cmd = when {
        reason.isNullOrEmpty() -> "svc power reboot || reboot"
        reason == "soft-reboot" -> "setprop ctl.restart surfaceflinger; setprop ctl.restart zygote"
        else -> "svc power reboot $reason || reboot $reason"
    }
    return runCatching {
        val proc = ProcessBuilder("su", "-c", cmd).start()
        proc.waitFor() == 0
    }.getOrDefault(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainLauncherTopBar(
    versionSubtitle: String,
    pillBorder: BorderStroke?,
    onMinimizeClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config = rememberNextVisualConfig()

    val pillColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    val pillContentColor = if (config.hasCustomBg) {
        Color.White
    } else {
        contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
    }
    val effectiveMenuBorder = pillBorder ?: BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
    val logoResId = remember(context) {
        val id = context.resources.getIdentifier("ic_thre_logo", "drawable", context.packageName)
        if (id != 0) id else android.R.drawable.sym_def_app_icon
    }

    TopAppBar(
        title = {
            val density = LocalDensity.current
            var textBlockHeightDp by remember { mutableStateOf(36.dp) }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = logoResId),
                    contentDescription = "NextTerm Logo",
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(textBlockHeightDp)
                )
                Column(
                    modifier = Modifier.onSizeChanged { size ->
                        if (size.height > 0) {
                            textBlockHeightDp = with(density) { size.height.toDp() }
                        }
                    }
                ) {
                    Text(
                        text = "FE Menu",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (versionSubtitle.isNotEmpty()) {
                        Text(
                            text = versionSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (config.hasCustomBg) {
                                Color.White.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        actions = {
            Surface(
                shape = CircleShape,
                color = pillColor,
                contentColor = pillContentColor,
                border = pillBorder,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    IconButton(
                        onClick = onMinimizeClick,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Minimize",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    var showRebootMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { showRebootMenu = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PowerSettingsNew,
                                contentDescription = "Advanced Reboot",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showRebootMenu,
                            onDismissRequest = { showRebootMenu = false },
                            shape = RoundedCornerShape(16.dp),
                            border = effectiveMenuBorder,
                            containerColor = if (config.hasCustomBg) {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                                    alpha = config.surfaceOpacity.coerceIn(0.70f, 0.96f)
                                )
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                            val rebootOptions = buildList {
                                add("Reboot" to null)
                                add("Soft Reboot" to "soft-reboot")
                                @Suppress("DEPRECATION")
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm?.isRebootingUserspaceSupported == true) {
                                    add("Userspace Reboot" to "userspace")
                                }
                                add("Recovery" to "recovery")
                                add("Bootloader" to "bootloader")
                                add("Download" to "download")
                                add("EDL" to "edl")
                            }

                            rebootOptions.forEach { (label, reason) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    onClick = {
                                        showRebootMenu = false
                                        scope.launch(Dispatchers.IO) {
                                            val ok = executeRootReboot(reason)
                                            if (!ok) {
                                                launch(Dispatchers.Main) {
                                                    Toast.makeText(
                                                        context,
                                                        "Root access required for $label",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onCloseClick,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close App",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent
        ),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    )
}

@Composable
private fun MainLauncherHomeScreen(
    onNavigate: (LauncherRoute) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val activity = remember(context) { context.findHostActivity() }
    val versionTag = remember(context) { resolveLauncherVersionTag(context) }

    var isLimitlessSupported by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isLimitlessSupported = checkLimitlessKernelSupported()
    }

    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var amoledEnabled by remember { mutableStateOf(prefs.getBoolean("enable_amoled", false)) }
    var themeCardExpanded by remember { mutableStateOf(prefs.getBoolean("fe_menu_theme_expanded", true)) }
    var centerCardContent by remember { mutableStateOf(prefs.getBoolean("fe_menu_card_center", false)) }
    var gridColumns by remember {
        mutableIntStateOf(
            prefs.getInt("fe_menu_grid_columns", DEFAULT_GRID_COLUMNS)
                .coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS)
        )
    }

    val defaultPlacements = remember {
        ALL_LAUNCHER_MODULES.map { LauncherModulePlacement(id = it.id, columnSpan = 1) }
    }
    var modulePlacements by remember {
        mutableStateOf(loadSavedPlacements(prefs, defaultPlacements))
    }

    var isEditMode by remember { mutableStateOf(false) }
    var showAddModuleDialog by remember { mutableStateOf(false) }

    // Free-form launcher drag-and-drop state using root pointer coordinates
    var draggingModuleId by remember { mutableStateOf<String?>(null) }
    var dragOriginRoot by remember { mutableStateOf(Offset.Zero) }
    var dragCurrentRoot by remember { mutableStateOf(Offset.Zero) }
    val cardBoundsMap = remember { mutableStateMapOf<String, Rect>() }

    BackHandler(enabled = isEditMode) {
        isEditMode = false
        draggingModuleId = null
    }

    fun savePlacements(newList: List<LauncherModulePlacement>) {
        modulePlacements = newList
        prefs.edit {
            putString("fe_menu_module_placements", serializePlacements(newList))
        }
    }

    fun updateGridColumns(newCols: Int) {
        val clamped = newCols.coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS)
        gridColumns = clamped
        prefs.edit {
            putInt("fe_menu_grid_columns", clamped)
        }
    }

    fun updateCenterAlignment(centered: Boolean) {
        centerCardContent = centered
        prefs.edit {
            putBoolean("fe_menu_card_center", centered)
        }
    }

    fun applyPreset(preset: LauncherLayoutPreset) {
        val currentIds = modulePlacements.map { it.id }
        val (presetCols, presetPlacements) = buildPresetPlacements(currentIds, preset)
        gridColumns = presetCols
        modulePlacements = presetPlacements
        prefs.edit {
            putInt("fe_menu_grid_columns", presetCols)
            putString("fe_menu_module_placements", serializePlacements(presetPlacements))
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun updateCardSpan(moduleId: String, newSpan: Int) {
        val clampedSpan = newSpan.coerceIn(1, gridColumns)
        val updated = modulePlacements.map { item ->
            if (item.id == moduleId) item.copy(columnSpan = clampedSpan) else item
        }
        savePlacements(updated)
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "enable_amoled" -> amoledEnabled = sp.getBoolean("enable_amoled", false)
                "fe_menu_theme_expanded" -> themeCardExpanded = sp.getBoolean("fe_menu_theme_expanded", true)
                "fe_menu_card_center" -> centerCardContent = sp.getBoolean("fe_menu_card_center", false)
                "fe_menu_grid_columns" -> gridColumns = sp.getInt("fe_menu_grid_columns", DEFAULT_GRID_COLUMNS)
                    .coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val visibleCells = remember(modulePlacements, isLimitlessSupported, gridColumns) {
        modulePlacements.mapNotNull { placement ->
            val spec = ALL_LAUNCHER_MODULES.find { it.id == placement.id } ?: return@mapNotNull null
            if (spec.requiresLimitless && !isLimitlessSupported) return@mapNotNull null
            ResolvedModuleCell(
                spec = spec,
                placement = placement,
                effectiveSpan = placement.columnSpan.coerceIn(1, gridColumns)
            )
        }
    }

    val packedRows = remember(visibleCells, gridColumns) {
        packModulesIntoRows(visibleCells, gridColumns)
    }

    val hiddenModules = remember(modulePlacements, isLimitlessSupported) {
        val activeIds = modulePlacements.map { it.id }.toSet()
        ALL_LAUNCHER_MODULES.filter { spec ->
            spec.id !in activeIds && (!spec.requiresLimitless || isLimitlessSupported)
        }
    }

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

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                MainLauncherTopBar(
                    versionSubtitle = versionTag,
                    pillBorder = cardBorder,
                    onMinimizeClick = { activity?.moveTaskToBack(true) },
                    onCloseClick = { activity?.finishAndRemoveTask() }
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Floating Edit Control Bar (triggered by long-pressing any module card)
                AnimatedVisibility(visible = isEditMode) {
                    NextCard(
                        cornerRadius = 18.dp,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Drag freely • Slide right edge to resize",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (hiddenModules.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = { showAddModuleDialog = true },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Add (${hiddenModules.size})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }

                                    TextButton(
                                        onClick = {
                                            savePlacements(defaultPlacements)
                                            updateGridColumns(DEFAULT_GRID_COLUMNS)
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }

                                    Surface(
                                        onClick = {
                                            isEditMode = false
                                            draggingModuleId = null
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Done Editing",
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Done",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Column Count Selector (Min 1, Max 3)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ViewColumn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Columns:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentTint
                                )
                                (MIN_GRID_COLUMNS..MAX_GRID_COLUMNS).forEach { colCount ->
                                    FilterChip(
                                        selected = gridColumns == colCount,
                                        onClick = {
                                            updateGridColumns(colCount)
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                        label = {
                                            Text(
                                                text = "$colCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.height(28.dp)
                                    )
                                }
                            }

                            // Quick Layout Presets inside Edit Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Dashboard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Preset:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentTint
                                )
                                LauncherLayoutPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { applyPreset(preset) },
                                        label = {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        modifier = Modifier.height(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic Bento Grid (1..3 Columns with equal row height & free-form drag)
                if (packedRows.isEmpty()) {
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No module cards pinned",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = "Tap Add Module to restore cards to your home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                            OutlinedButton(
                                onClick = { showAddModuleDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Module")
                            }
                        }
                    }
                } else {
                    packedRows.forEach { row ->
                        val rowHasDraggingItem = row.cells.any { it.spec.id == draggingModuleId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                                .zIndex(if (rowHasDraggingItem) 10f else 0f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.cells.forEach { cell ->
                                val spec = cell.spec
                                val isDragging = draggingModuleId == spec.id
                                val isCompactCell = gridColumns == 3 && cell.effectiveSpan == 1
                                val visualTranslation = if (isDragging) {
                                    dragCurrentRoot - dragOriginRoot
                                } else {
                                    Offset.Zero
                                }

                                BentoLauncherModuleCard(
                                    spec = spec,
                                    effectiveSpan = cell.effectiveSpan,
                                    maxColumns = gridColumns,
                                    isCompactCell = isCompactCell,
                                    centerContent = centerCardContent,
                                    isEditMode = isEditMode,
                                    isDragging = isDragging,
                                    dragTranslation = visualTranslation,
                                    cardBorder = cardBorder,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onBoundsChanged = { rect ->
                                        cardBoundsMap[spec.id] = rect
                                    },
                                    onClick = {
                                        if (!isEditMode) {
                                            onNavigate(spec.route)
                                        }
                                    },
                                    onLongPress = {
                                        if (!isEditMode) {
                                            isEditMode = true
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    },
                                    onDragStart = { startRootPos ->
                                        draggingModuleId = spec.id
                                        dragOriginRoot = startRootPos
                                        dragCurrentRoot = startRootPos
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragMove = { currentRootPos ->
                                        dragCurrentRoot = currentRootPos
                                        val targetEntry = cardBoundsMap.entries.firstOrNull { (targetId, targetRect) ->
                                            targetId != spec.id && targetRect.contains(currentRootPos)
                                        }

                                        if (targetEntry != null) {
                                            val fromIdx = modulePlacements.indexOfFirst { it.id == spec.id }
                                            val toIdx = modulePlacements.indexOfFirst { it.id == targetEntry.key }
                                            if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
                                                val mutable = modulePlacements.toMutableList()
                                                Collections.swap(mutable, fromIdx, toIdx)
                                                savePlacements(mutable)
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggingModuleId = null
                                        dragOriginRoot = Offset.Zero
                                        dragCurrentRoot = Offset.Zero
                                    },
                                    onSpanChange = { newSpan ->
                                        if (newSpan != cell.effectiveSpan) {
                                            updateCardSpan(spec.id, newSpan)
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onRemove = {
                                        cardBoundsMap.remove(spec.id)
                                        savePlacements(modulePlacements.filterNot { it.id == spec.id })
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    modifier = Modifier
                                        .weight(cell.effectiveSpan.toFloat())
                                        .fillMaxHeight()
                                        .zIndex(if (isDragging) 20f else 1f)
                                )
                            }

                            // Keep trailing slots empty when the next card does not fit in this row
                            if (row.remainingSpan > 0) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(row.remainingSpan.toFloat())
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }

                // EnjoyTheme customization card with AMOLED, Grid Columns, Alignment, Presets & collapse toggle
                NextCard(
                    cornerRadius = 20.dp,
                    border = cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val nextExpanded = !themeCardExpanded
                                        themeCardExpanded = nextExpanded
                                        prefs.edit { putBoolean("fe_menu_theme_expanded", nextExpanded) }
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Theme & Appearance",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val nextState = !amoledEnabled
                                        amoledEnabled = nextState
                                        prefs.edit { putBoolean("enable_amoled", nextState) }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Contrast,
                                        contentDescription = "Toggle AMOLED Mode",
                                        tint = if (amoledEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            subTint
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val nextExpanded = !themeCardExpanded
                                        themeCardExpanded = nextExpanded
                                        prefs.edit { putBoolean("fe_menu_theme_expanded", nextExpanded) }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (themeCardExpanded) {
                                            Icons.Filled.ExpandLess
                                        } else {
                                            Icons.Filled.ExpandMore
                                        },
                                        contentDescription = if (themeCardExpanded) "Collapse Theme" else "Expand Theme",
                                        tint = subTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = themeCardExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                // Grid Columns setting (Min 1, Max 3)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ViewColumn,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Grid Columns",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (MIN_GRID_COLUMNS..MAX_GRID_COLUMNS).forEach { colCount ->
                                            FilterChip(
                                                selected = gridColumns == colCount,
                                                onClick = { updateGridColumns(colCount) },
                                                label = {
                                                    Text(
                                                        text = "$colCount",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                },
                                                modifier = Modifier.height(30.dp)
                                            )
                                        }
                                    }
                                }

                                // Card Content Alignment (Left vs Center)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (centerCardContent) {
                                                Icons.Filled.FormatAlignCenter
                                            } else {
                                                Icons.Filled.FormatAlignLeft
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Card Alignment",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = !centerCardContent,
                                            onClick = { updateCenterAlignment(false) },
                                            label = {
                                                Text(
                                                    text = "Left",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            modifier = Modifier.height(30.dp)
                                        )
                                        FilterChip(
                                            selected = centerCardContent,
                                            onClick = { updateCenterAlignment(true) },
                                            label = {
                                                Text(
                                                    text = "Center",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            modifier = Modifier.height(30.dp)
                                        )
                                    }
                                }

                                // Layout Presets
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Dashboard,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Layout Presets",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = contentTint
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        LauncherLayoutPreset.entries.forEach { preset ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { applyPreset(preset) },
                                                label = {
                                                    Text(
                                                        text = preset.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                modifier = Modifier.height(30.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                EnjoyCustomizationSection()
                            }
                        }
                    }
                }

                // linex Project pill entry to Weave
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = { onNavigate(LauncherRoute.WEAVE) },
                        shape = CircleShape,
                        border = cardBorder,
                        color = if (bgConfig.hasCustomBg) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = bgConfig.surfaceOpacity)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = contentTint
                    ) {
                        Text(
                            text = "linex Project",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddModuleDialog) {
        AlertDialog(
            onDismissRequest = { showAddModuleDialog = false },
            title = {
                Text(
                    text = "Add Module Card",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (hiddenModules.isEmpty()) {
                    Text("All available modules are already on your home screen.")
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hiddenModules.forEach { spec ->
                            Surface(
                                onClick = {
                                    savePlacements(
                                        modulePlacements + LauncherModulePlacement(
                                            id = spec.id,
                                            columnSpan = 1
                                        )
                                    )
                                    if (hiddenModules.size <= 1) {
                                        showAddModuleDialog = false
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = spec.title,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = spec.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add ${spec.title}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddModuleDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BentoLauncherModuleCard(
    spec: LauncherModuleSpec,
    effectiveSpan: Int,
    maxColumns: Int,
    isCompactCell: Boolean,
    centerContent: Boolean,
    isEditMode: Boolean,
    isDragging: Boolean,
    dragTranslation: Offset,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    onBoundsChanged: (Rect) -> Unit,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onSpanChange: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.06f else 1f,
        label = "cardDragScale"
    )
    var cardBounds by remember { mutableStateOf(Rect.Zero) }
    var pointerRootPos by remember { mutableStateOf(Offset.Zero) }
    var resizeDragAccumulator by remember { mutableFloatStateOf(0f) }

    val currentSpan by rememberUpdatedState(effectiveSpan)
    val currentMaxCols by rememberUpdatedState(maxColumns)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnSpanChange by rememberUpdatedState(onSpanChange)

    val dragReorderModifier = if (isEditMode) {
        Modifier.pointerInput(spec.id, isEditMode) {
            detectDragGestures(
                onDragStart = { localOffset ->
                    val startRoot = cardBounds.topLeft + localOffset
                    pointerRootPos = startRoot
                    currentOnDragStart(startRoot)
                },
                onDragEnd = {
                    currentOnDragEnd()
                },
                onDragCancel = {
                    currentOnDragEnd()
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    pointerRootPos += dragAmount
                    currentOnDragMove(pointerRootPos)
                }
            )
        }
    } else {
        Modifier
    }

    NextCard(
        cornerRadius = 20.dp,
        border = when {
            isDragging -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            isEditMode -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
            else -> cardBorder
        },
        modifier = modifier
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInRoot()
                cardBounds = bounds
                if (!isDragging) {
                    onBoundsChanged(bounds)
                }
            }
            .graphicsLayer {
                translationX = dragTranslation.x
                translationY = dragTranslation.y
                scaleX = scale
                scaleY = scale
                alpha = if (isDragging) 0.94f else 1f
            }
            .animateContentSize()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .then(dragReorderModifier)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isEditMode) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(24.dp)
                        .zIndex(2f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove Card",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isCompactCell) 12.dp else 16.dp,
                        end = if (isEditMode && maxColumns > 1) 24.dp else if (isCompactCell) 12.dp else 16.dp,
                        top = if (isCompactCell) 14.dp else 16.dp,
                        bottom = if (isCompactCell) 14.dp else 16.dp
                    ),
                horizontalAlignment = if (centerContent) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = if (centerContent) Arrangement.Center else Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (isCompactCell) 23.dp else 26.dp)
                )

                if (centerContent) {
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Text(
                    text = spec.title,
                    style = if (isCompactCell) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.Bold,
                    color = contentTint,
                    textAlign = if (centerContent) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!isCompactCell) {
                    if (centerContent) {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = spec.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint,
                        textAlign = if (centerContent) TextAlign.Center else TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right-edge Drag & Tap Resize Handle (shown in edit mode when columns > 1)
            if (isEditMode && maxColumns > 1) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(22.dp)
                        .height(54.dp)
                        .clickable {
                            val nextSpan = if (currentSpan >= currentMaxCols) 1 else currentSpan + 1
                            currentOnSpanChange(nextSpan)
                        }
                        .pointerInput(spec.id, maxColumns) {
                            detectHorizontalDragGestures(
                                onDragStart = { resizeDragAccumulator = 0f },
                                onDragEnd = { resizeDragAccumulator = 0f },
                                onDragCancel = { resizeDragAccumulator = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    resizeDragAccumulator += dragAmount
                                    val singleColWidthPx = if (cardBounds.width > 0f && currentSpan > 0) {
                                        (cardBounds.width / currentSpan.toFloat()).coerceAtLeast(48f)
                                    } else {
                                        96f
                                    }
                                    val thresholdPx = singleColWidthPx * 0.55f
                                    if (resizeDragAccumulator >= thresholdPx && currentSpan < currentMaxCols) {
                                        resizeDragAccumulator = 0f
                                        currentOnSpanChange(currentSpan + 1)
                                    } else if (resizeDragAccumulator <= -thresholdPx && currentSpan > 1) {
                                        resizeDragAccumulator = 0f
                                        currentOnSpanChange(currentSpan - 1)
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight(0.55f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                    )
                }
            }
        }
    }
}

/**
 * Optional helper to open a separate Activity via standard Android Intent.
 */
fun launchModuleActivity(context: Context, targetClass: Class<out AndroidActivity>) {
    val intent = Intent(context, targetClass).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private tailrec fun Context.findHostActivity(): AndroidActivity? = when (this) {
    is AndroidActivity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun resolveLauncherVersionTag(context: Context): String {
    val gitTag = runCatching {
        val cls = Class.forName("${context.packageName}.BuildConfig")
        cls.getField("GIT_TAG_COMMIT").get(null) as? String
    }.getOrNull()
    if (!gitTag.isNullOrBlank()) return gitTag

    val pkg = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()
    return pkg?.versionName?.takeIf { it.isNotBlank() } ?: ""
}
