/*
 * NextTerm - Main Activity
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import id.thre.apps.backup.NextBackupScreen
import id.thre.apps.manager.AboutDialog
import id.thre.apps.manager.EnjoyCustomizationSection
import id.thre.apps.term.NextTermScreenStandalone
import id.thre.apps.ui.NextBackgroundBox
import id.thre.apps.ui.NextCard
import id.thre.apps.ui.ThreAppsTheme
import id.thre.apps.ui.rememberNextBorder
import id.thre.apps.ui.rememberNextVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private enum class ScreenRoute {
    HOME,
    TERMINAL,
    BACKUP
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            val prefs = remember(this) {
                getSharedPreferences("settings", Context.MODE_PRIVATE)
            }
            var amoledEnabled by remember {
                mutableStateOf(prefs.getBoolean("enable_amoled", false))
            }

            DisposableEffect(prefs) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
                    if (key == "enable_amoled") {
                        amoledEnabled = sp.getBoolean("enable_amoled", false)
                    }
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }

            ThreAppsTheme {
                var currentRoute by remember { mutableStateOf(ScreenRoute.HOME) }

                BackHandler(enabled = currentRoute != ScreenRoute.HOME) {
                    currentRoute = ScreenRoute.HOME
                }

                when (currentRoute) {
                    ScreenRoute.HOME -> {
                        MainThemeHomeScreen(
                            amoledEnabled = amoledEnabled,
                            onToggleAmoled = { enabled ->
                                prefs.edit { putBoolean("enable_amoled", enabled) }
                                amoledEnabled = enabled
                            },
                            onOpenTerminal = { currentRoute = ScreenRoute.TERMINAL },
                            onOpenBackup = { currentRoute = ScreenRoute.BACKUP }
                        )
                    }

                    ScreenRoute.TERMINAL -> {
                        NextTermScreenStandalone(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }

                    ScreenRoute.BACKUP -> {
                        NextBackupScreen(
                            onBack = { currentRoute = ScreenRoute.HOME }
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveTagCommitVersion(context: Context): String {
    val buildConfigTag = runCatching {
        val clazz = Class.forName("${context.packageName}.BuildConfig")
        clazz.getField("GIT_TAG_COMMIT").get(null) as? String
    }.getOrNull()?.takeIf { it.isNotBlank() }

    if (buildConfigTag != null) return buildConfigTag

    return runCatching {
        @Suppress("DEPRECATION")
        val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val vName = pInfo.versionName ?: "1.0"
        @Suppress("DEPRECATION")
        val vCode = pInfo.longVersionCode
        "$vName ($vCode)"
    }.getOrDefault("1.0")
}

private fun executeRootReboot(reason: String?): Boolean {
    val cmd = if (reason.isNullOrEmpty()) {
        "svc power reboot || reboot"
    } else if (reason == "soft-reboot") {
        "setprop ctl.restart surfaceflinger; setprop ctl.restart zygote"
    } else {
        "svc power reboot $reason || reboot $reason"
    }
    return runCatching {
        val proc = ProcessBuilder("su", "-c", cmd).start()
        proc.waitFor() == 0
    }.getOrDefault(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainHomeTopBar(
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

    TopAppBar(
        title = {
            Column {
                Text(
                    text = "NextTerm",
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
                    // 1. Minimize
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

                    // 2. Advanced Reboot Menu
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

                    // 3. Close App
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainThemeHomeScreen(
    amoledEnabled: Boolean,
    onToggleAmoled: (Boolean) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val versionTag = remember(context) { resolveTagCommitVersion(context) }

    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()
    val isDarkSystem = isSystemInDarkTheme()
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

    var showAboutDialog by remember { mutableStateOf(false) }
    if (showAboutDialog) {
        AboutDialog(
            onOpenBackup = onOpenBackup,
            dismiss = { showAboutDialog = false }
        )
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                MainHomeTopBar(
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenTerminal)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "NextTerm",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = "Root shell & split FM",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                        }
                    }

                    NextCard(
                        cornerRadius = 20.dp,
                        border = cardBorder,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenBackup)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Archive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "NextBackup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = "App backup & spoof",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTint
                            )
                        }
                    }
                }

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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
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

                            if (isDarkSystem) {
                                FilterChip(
                                    selected = amoledEnabled,
                                    onClick = { onToggleAmoled(!amoledEnabled) },
                                    shape = RoundedCornerShape(12.dp),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Contrast,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "AMOLED",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )

                        EnjoyCustomizationSection()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = { showAboutDialog = true },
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
