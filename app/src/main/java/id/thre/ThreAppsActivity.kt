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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.DiscFull
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import id.thre.apps.AdbFastbootScreen
import id.thre.apps.Aria2cScreen
import id.thre.apps.BatteryTunerScreen
import id.thre.apps.DevOptionsScreen
import id.thre.apps.EditTextScreen
import id.thre.apps.FEScreen
import id.thre.apps.NextBackupScreen
import id.thre.apps.PartitionScreen
import id.thre.apps.QdlFlashtoolScreen
import id.thre.apps.SystemPropsScreen
import id.thre.apps.ShizukuShellScreen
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
    QDL_FLASH,
    PARTITIONS,
    ARIA2C,
    SHIZUKU_SHELL,
    IDENTITY,
    SOC,
    WEAVE
}

private data class LauncherModuleSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: LauncherRoute,
    val requiresLimitless: Boolean = false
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
    LauncherModuleSpec("QDL_FLASH", "QDL Flash", "Qualcomm EDL 9008 host", Icons.Filled.FlashOn, LauncherRoute.QDL_FLASH),
    LauncherModuleSpec("PARTITIONS", "Partitions", "Backup, flash & loop mount", Icons.Filled.DiscFull, LauncherRoute.PARTITIONS),
    LauncherModuleSpec("ARIA2C", "Downloader", "Multi-protocol downloader", Icons.Filled.Download, LauncherRoute.ARIA2C),
    LauncherModuleSpec("SHIZUKU_SHELL", "Shizuku Shell", "Simple Shizuku shell", Icons.Filled.Terminal, LauncherRoute.SHIZUKU_SHELL),
    LauncherModuleSpec("IDENTITY", "Identity", "Kernel uname spoofer", Icons.Filled.Badge, LauncherRoute.IDENTITY, requiresLimitless = true),
    LauncherModuleSpec("SOC", "S-OC", "Kernel power level", Icons.Filled.Speed, LauncherRoute.SOC, requiresLimitless = true)
)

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
                    
                    LauncherRoute.QDL_FLASH -> {
                        QdlFlashtoolScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.PARTITIONS -> {
                        PartitionScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }

                    LauncherRoute.ARIA2C -> {
                        Aria2cScreen(
                            onBack = { currentRoute = LauncherRoute.HOME }
                        )
                    }
                    
                    LauncherRoute.SHIZUKU_SHELL -> {
                        ShizukuShellScreen(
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
                    var pendingReboot by remember { mutableStateOf<Pair<String, String?>?>(null) }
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
                                        pendingReboot = label to reason
                                    }
                                )
                            }
                        }
                    }

                    pendingReboot?.let { (label, reason) ->
                        AlertDialog(
                            onDismissRequest = { pendingReboot = null },
                            title = {
                                Text(
                                    text = "Confirm $label",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text("Are you sure you want to proceed with $label?")
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        pendingReboot = null
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                executeRootReboot(reason)
                                            }
                                            if (!ok) {
                                                Toast.makeText(
                                                    context,
                                                    "Root access required for $label",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                ) {
                                    Text(label, color = MaterialTheme.colorScheme.error)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { pendingReboot = null }) {
                                    Text("Cancel")
                                }
                            }
                        )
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
    var gridColumns by remember {
        mutableIntStateOf(prefs.getInt("fe_menu_grid_columns", 2).coerceIn(2, 3))
    }
    var centerAlignCards by remember {
        mutableStateOf(prefs.getBoolean("fe_menu_center_align", false))
    }

    //val defaultModuleIds = remember { ALL_LAUNCHER_MODULES.map { it.id } }
    val defaultModuleIds = remember {
        listOf(
            "TERMINAL",
            "BACKUP",
            "KIEBOARD",
            "EDITOR",
            "ARIA2C",
            "DEV_OPTIONS",
            "IDENTITY",
            "SOC"
        )
    }
    
    val allAvailableModuleIds = remember(isLimitlessSupported) {
        ALL_LAUNCHER_MODULES
            .filter { spec -> !spec.requiresLimitless || isLimitlessSupported }
            .map { it.id }
    }

    var activeModuleIds by remember {
        val saved = prefs.getString("fe_menu_active_modules", null)
        val parsed = if (saved != null) {
            if (saved.isBlank()) {
                emptyList()
            } else {
                saved.split(",").filter { id -> ALL_LAUNCHER_MODULES.any { it.id == id } }
            }
        } else {
            defaultModuleIds
        }
        mutableStateOf(parsed)
    }
    var isEditMode by remember { mutableStateOf(false) }
    var showAddModuleDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = isEditMode) {
        isEditMode = false
    }

    fun saveModuleOrder(newList: List<String>) {
        activeModuleIds = newList
        prefs.edit { putString("fe_menu_active_modules", newList.joinToString(",")) }
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "enable_amoled" -> amoledEnabled = sp.getBoolean("enable_amoled", false)
                "fe_menu_theme_expanded" -> themeCardExpanded = sp.getBoolean("fe_menu_theme_expanded", true)
                "fe_menu_grid_columns" -> gridColumns = sp.getInt("fe_menu_grid_columns", 2).coerceIn(2, 3)
                "fe_menu_center_align" -> centerAlignCards = sp.getBoolean("fe_menu_center_align", false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val visibleModules = remember(activeModuleIds, isLimitlessSupported) {
        activeModuleIds.mapNotNull { id ->
            ALL_LAUNCHER_MODULES.find { it.id == id }
        }.filter { spec ->
            !spec.requiresLimitless || isLimitlessSupported
        }
    }

    val hiddenModules = remember(activeModuleIds, isLimitlessSupported) {
        ALL_LAUNCHER_MODULES.filter { spec ->
            spec.id !in activeModuleIds && (!spec.requiresLimitless || isLimitlessSupported)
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
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Icon-only Edit Layout control bar (triggered via long-press on any card)
                AnimatedVisibility(visible = isEditMode) {
                    NextCard(
                        cornerRadius = 16.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Toggle 2 Kolom / 3 Kolom
                            IconButton(
                                onClick = {
                                    val nextCols = if (gridColumns == 2) 3 else 2
                                    gridColumns = nextCols
                                    prefs.edit { putInt("fe_menu_grid_columns", nextCols) }
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (gridColumns == 3) Icons.Filled.GridView else Icons.Filled.ViewAgenda,
                                    contentDescription = if (gridColumns == 3) "3 Columns" else "2 Columns",
                                    tint = if (gridColumns == 3) MaterialTheme.colorScheme.primary else contentTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 2. Toggle Center Alignment (berlaku pada mode 2 kolom)
                            IconButton(
                                onClick = {
                                    val nextCenter = !centerAlignCards
                                    centerAlignCards = nextCenter
                                    prefs.edit { putBoolean("fe_menu_center_align", nextCenter) }
                                },
                                enabled = gridColumns == 2,
                                modifier = Modifier.size(40.dp)
                            ) {
                                val isCenterActive = gridColumns >= 3 || centerAlignCards
                                Icon(
                                    imageVector = if (isCenterActive) {
                                        Icons.Filled.FormatAlignCenter
                                    } else {
                                        Icons.AutoMirrored.Filled.FormatAlignLeft
                                    },
                                    contentDescription = "Toggle Center Alignment",
                                    tint = when {
                                        gridColumns >= 3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        centerAlignCards -> MaterialTheme.colorScheme.primary
                                        else -> contentTint
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 3. Add Module Card (dengan badge angka jika ada modul tersembunyi)
                            IconButton(
                                onClick = { showAddModuleDialog = true },
                                enabled = hiddenModules.isNotEmpty(),
                                modifier = Modifier.size(40.dp)
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (hiddenModules.isNotEmpty()) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ) {
                                                Text(
                                                    text = hiddenModules.size.toString(),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add Module",
                                        tint = if (hiddenModules.isNotEmpty()) contentTint else subTint.copy(alpha = 0.4f),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            // 4. Clear All Cards (Hapus Semua)
                            IconButton(
                                onClick = {
                                    saveModuleOrder(emptyList())
                                },
                                enabled = visibleModules.isNotEmpty(),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear All Cards",
                                    tint = if (visibleModules.isNotEmpty()) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        subTint.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 5. Reset Default Layout
                            IconButton(
                                onClick = {
                                    saveModuleOrder(defaultModuleIds)
                                    gridColumns = 2
                                    centerAlignCards = false
                                    prefs.edit {
                                        putInt("fe_menu_grid_columns", 2)
                                        putBoolean("fe_menu_center_align", false)
                                    }
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = "Reset Layout",
                                    tint = contentTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 6. Done Editing
                            IconButton(
                                onClick = { isEditMode = false },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Done Editing",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                // Dynamic 2-column or 3-column editable launcher grid
                if (visibleModules.isEmpty()) {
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
                                text = "Tap + to add module cards back to your home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { showAddModuleDialog = true },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add")
                                }
                                TextButton(
                                    onClick = {
                                        saveModuleOrder(defaultModuleIds)
                                        isEditMode = false
                                    }
                                ) {
                                    Text("Restore Default")
                                }
                                TextButton(
                                    onClick = {
                                        saveModuleOrder(allAvailableModuleIds)
                                        isEditMode = false
                                    }
                                ) {
                                    Text("Restore All")
                                }
                            }
                        }
                    }
                } else {
                    val gridSpacing = if (gridColumns == 3) 10.dp else 12.dp
                    visibleModules.chunked(gridColumns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                        ) {
                            rowItems.forEach { spec ->
                                val visibleIdx = visibleModules.indexOf(spec)
                                val prevSpec = visibleModules.getOrNull(visibleIdx - 1)
                                val nextSpec = visibleModules.getOrNull(visibleIdx + 1)

                                EditableLauncherModuleCard(
                                    spec = spec,
                                    gridColumns = gridColumns,
                                    isCentered = centerAlignCards,
                                    isEditMode = isEditMode,
                                    canMovePrev = prevSpec != null,
                                    canMoveNext = nextSpec != null,
                                    cardBorder = cardBorder,
                                    contentTint = contentTint,
                                    subTint = subTint,
                                    onClick = {
                                        if (!isEditMode) onNavigate(spec.route)
                                    },
                                    onLongClick = {
                                        if (!isEditMode) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isEditMode = true
                                        }
                                    },
                                    onMovePrev = {
                                        if (prevSpec != null) {
                                            val fromIdx = activeModuleIds.indexOf(spec.id)
                                            val toIdx = activeModuleIds.indexOf(prevSpec.id)
                                            if (fromIdx != -1 && toIdx != -1) {
                                                val mutable = activeModuleIds.toMutableList()
                                                Collections.swap(mutable, fromIdx, toIdx)
                                                saveModuleOrder(mutable)
                                            }
                                        }
                                    },
                                    onMoveNext = {
                                        if (nextSpec != null) {
                                            val fromIdx = activeModuleIds.indexOf(spec.id)
                                            val toIdx = activeModuleIds.indexOf(nextSpec.id)
                                            if (fromIdx != -1 && toIdx != -1) {
                                                val mutable = activeModuleIds.toMutableList()
                                                Collections.swap(mutable, fromIdx, toIdx)
                                                saveModuleOrder(mutable)
                                            }
                                        }
                                    },
                                    onRemove = {
                                        saveModuleOrder(activeModuleIds.filterNot { it == spec.id })
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(gridColumns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // EnjoyTheme customization card (clean header without edit button)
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
                                    saveModuleOrder(activeModuleIds + spec.id)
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hiddenModules.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val merged = (activeModuleIds + hiddenModules.map { it.id }).distinct()
                                saveModuleOrder(merged)
                                showAddModuleDialog = false
                            }
                        ) {
                            Text("Add All (${hiddenModules.size})")
                        }
                    }
                    TextButton(onClick = { showAddModuleDialog = false }) {
                        Text("Done")
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditableLauncherModuleCard(
    spec: LauncherModuleSpec,
    gridColumns: Int,
    isCentered: Boolean,
    isEditMode: Boolean,
    canMovePrev: Boolean,
    canMoveNext: Boolean,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompactThreeCol = gridColumns >= 3

    NextCard(
        cornerRadius = if (isCompactThreeCol) 16.dp else 20.dp,
        border = if (isEditMode) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
        } else {
            cardBorder
        },
        modifier = modifier
            .clip(RoundedCornerShape(if (isCompactThreeCol) 16.dp else 20.dp))
            .combinedClickable(
                enabled = !isEditMode,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        if (isCompactThreeCol) {
            // Mode 3 Kolom: Ikon & Title saja (centered & compact)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isEditMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onMovePrev,
                            enabled = canMovePrev,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Move Left/Up",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveNext,
                            enabled = canMoveNext,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Move Right/Down",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove Card",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )

                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentTint,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            // Mode 2 Kolom: Mendukung perataan Kiri (default) atau Tengah (isCentered)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isEditMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isCentered) {
                            Arrangement.Center
                        } else {
                            Arrangement.SpaceBetween
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isCentered) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onMovePrev,
                                enabled = canMovePrev,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Move Left/Up",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onMoveNext,
                                enabled = canMoveNext,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Move Right/Down",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onRemove,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove Card",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (isCentered) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentTint,
                    textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subTint,
                    textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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