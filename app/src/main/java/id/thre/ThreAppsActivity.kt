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
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import id.thre.apps.BatteryTunerScreen
import id.thre.apps.DevOptionsScreen
import id.thre.apps.EditTextScreen
import id.thre.apps.FEScreen
import id.thre.apps.NextBackupScreen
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
    IDENTITY,
    SOC,
    WEAVE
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
                            onOpenTerminal = { currentRoute = LauncherRoute.TERMINAL },
                            onOpenBackup = { currentRoute = LauncherRoute.BACKUP },
                            onOpenKieboard = { currentRoute = LauncherRoute.KIEBOARD },
                            onOpenEditor = { currentRoute = LauncherRoute.EDITOR },
                            onOpenFileManager = { currentRoute = LauncherRoute.FILE_MANAGER },
                            onOpenFEBinary = { currentRoute = LauncherRoute.FE_BINARY },
                            onOpenCpu = { currentRoute = LauncherRoute.CPU },
                            onOpenZram = { currentRoute = LauncherRoute.ZRAM },
                            onOpenGpu = { currentRoute = LauncherRoute.GPU },
                            onOpenIoNet = { currentRoute = LauncherRoute.IO_NET },
                            onOpenBattery = { currentRoute = LauncherRoute.BATTERY },
                            onOpenThermalKcal = { currentRoute = LauncherRoute.THERMAL_KCAL },
                            onOpenSystemProps = { currentRoute = LauncherRoute.SYSTEM_PROPS },
                            onOpenDevOptions = { currentRoute = LauncherRoute.DEV_OPTIONS },
                            onOpenIdentity = { currentRoute = LauncherRoute.IDENTITY },
                            onOpenSoc = { currentRoute = LauncherRoute.SOC },
                            onOpenWeave = { currentRoute = LauncherRoute.WEAVE }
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
    onOpenTerminal: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenKieboard: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenFEBinary: () -> Unit,
    onOpenCpu: () -> Unit,
    onOpenZram: () -> Unit,
    onOpenGpu: () -> Unit,
    onOpenIoNet: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenThermalKcal: () -> Unit,
    onOpenSystemProps: () -> Unit,
    onOpenDevOptions: () -> Unit,
    onOpenIdentity: () -> Unit,
    onOpenSoc: () -> Unit,
    onOpenWeave: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    val versionTag = remember(context) { resolveLauncherVersionTag(context) }

    var isLimitlessSupported by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isLimitlessSupported = checkLimitlessKernelSupported()
    }

    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var amoledEnabled by remember { mutableStateOf(prefs.getBoolean("enable_amoled", false)) }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "enable_amoled") {
                amoledEnabled = sp.getBoolean("enable_amoled", false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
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
                // Row 1: N-Term & Back-UP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LauncherModuleCard(
                        title = "N-Term",
                        subtitle = "Root shell & split FM",
                        icon = Icons.Filled.Terminal,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenTerminal,
                        modifier = Modifier.weight(1f)
                    )

                    LauncherModuleCard(
                        title = "Back-UP",
                        subtitle = "App & data backup",
                        icon = Icons.Filled.Archive,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenBackup,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: Kieboard & Note
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LauncherModuleCard(
                        title = "Kieboard",
                        subtitle = "IME with extra keys",
                        icon = Icons.Filled.Keyboard,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenKieboard,
                        modifier = Modifier.weight(1f)
                    )

                    LauncherModuleCard(
                        title = "Note",
                        subtitle = "Simple text editor",
                        icon = Icons.Filled.EditNote,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenEditor,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 3: File Manager & FE Binary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LauncherModuleCard(
                        title = "File Manager",
                        subtitle = "Storage browser",
                        icon = Icons.Filled.FolderOpen,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenFileManager,
                        modifier = Modifier.weight(1f)
                    )

                    LauncherModuleCard(
                        title = "FE Binary",
                        subtitle = "CLI tools & script manager",
                        icon = Icons.Filled.Memory,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenFEBinary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 4: CPU & zRAM Kernel Tuner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LauncherModuleCard(
                        title = "CPU",
                        subtitle = "Governor & freq tuner",
                        icon = Icons.Filled.DeveloperBoard,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenCpu,
                        modifier = Modifier.weight(1f)
                    )

                    LauncherModuleCard(
                        title = "zRAM",
                        subtitle = "Swap size & compression",
                        icon = Icons.Filled.SdStorage,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenZram,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 5: GPU & I/O TCP Kernel Tuner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LauncherModuleCard(
                        title = "GPU",
                        subtitle = "Clock, gov & power level",
                        icon = Icons.Filled.GraphicEq,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenGpu,
                        modifier = Modifier.weight(1f)
                    )

                    LauncherModuleCard(
                        title = "I/O & TCP",
                        subtitle = "Scheduler & network",
                        icon = Icons.Filled.Storage,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenIoNet,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 6: Battery & Thermal / KCAL Tuner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LauncherModuleCard(
                        title = "Battery",
                        subtitle = "Power & charging control",
                        icon = Icons.Filled.BatteryChargingFull,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenBattery,
                        modifier = Modifier.weight(1f)
                    )

                    LauncherModuleCard(
                        title = "Thermal & KCAL",
                        subtitle = "SoC thermal & display color",
                        icon = Icons.Filled.Thermostat,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenThermalKcal,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 7: System Props & Stealth Developer Options
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LauncherModuleCard(
                        title = "System Props",
                        subtitle = "getprop & resetprop tweaker",
                        icon = Icons.Filled.Tune,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenSystemProps,
                        modifier = Modifier.weight(1f)
                    )

                    LauncherModuleCard(
                        title = "Dev Options",
                        subtitle = "Stealth system & debug",
                        icon = Icons.Filled.DeveloperMode,
                        iconTint = MaterialTheme.colorScheme.primary,
                        cardBorder = cardBorder,
                        contentTint = contentTint,
                        subTint = subTint,
                        onClick = onOpenDevOptions,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row X (Conditional): Limitless Addon — shown only when kernel is supported
                AnimatedVisibility(visible = isLimitlessSupported) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LauncherModuleCard(
                            title = "Identity",
                            subtitle = "Kernel uname spoofer",
                            icon = Icons.Filled.Badge,
                            iconTint = MaterialTheme.colorScheme.primary,
                            cardBorder = cardBorder,
                            contentTint = contentTint,
                            subTint = subTint,
                            onClick = onOpenIdentity,
                            modifier = Modifier.weight(1f)
                        )

                        LauncherModuleCard(
                            title = "S-OC",
                            subtitle = "Kernel power level",
                            icon = Icons.Filled.Speed,
                            iconTint = MaterialTheme.colorScheme.primary,
                            cardBorder = cardBorder,
                            contentTint = contentTint,
                            subTint = subTint,
                            onClick = onOpenSoc,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // EnjoyTheme customization card with AMOLED toggle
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    color = contentTint
                                )
                            }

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
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )

                        EnjoyCustomizationSection()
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
                        onClick = onOpenWeave,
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
}

@Composable
private fun LauncherModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    cardBorder: BorderStroke?,
    contentTint: Color,
    subTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subTint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
