/*
 * FE Desktop Launcher - Main Home Screen, Taskbar Dock & Root App Drawer
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.luncher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlinx.coroutines.launch

private const val PREF_LAUNCHER = "fe_desktop_launcher"
private const val KEY_PINNED_PACKAGES = "pinned_packages"

@Composable
fun DesktopWorkspaceScreen() {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(PREF_LAUNCHER, Context.MODE_PRIVATE) }

    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()
    val contentTint = if (visualConfig.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (visualConfig.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    val limitlessSupported = remember { RootLauncherHelper.isLimitlessKernelSupported() }
    val availableModules = remember(limitlessSupported) {
        DESKTOP_FE_MODULES.filter { !it.requiresLimitless || limitlessSupported }
    }

    var installedApps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    var pinnedPackages by remember {
        val raw = prefs.getString(KEY_PINNED_PACKAGES, "") ?: ""
        mutableStateOf(raw.split(",").filter { it.isNotBlank() })
    }

    fun updatePinnedPackages(newList: List<String>) {
        val distinct = newList.distinct()
        pinnedPackages = distinct
        prefs.edit { putString(KEY_PINNED_PACKAGES, distinct.joinToString(",")) }
    }

    suspend fun reloadApps() {
        installedApps = RootLauncherHelper.loadInstalledApps(context)
    }

    LaunchedEffect(Unit) {
        reloadApps()
    }

    // State daftar jendela floating ala PC
    val openWindows = remember { mutableStateListOf<FloatingWindowState>() }
    var focusedModuleId by remember { mutableStateOf<DesktopModuleId?>(null) }
    var zCounter by remember { mutableLongStateOf(1L) }

    var isDrawerOpen by remember { mutableStateOf(false) }
    var selectedAppForRootMenu by remember { mutableStateOf<InstalledAppEntry?>(null) }

    fun openOrFocusModule(spec: DesktopModuleSpec) {
        zCounter += 1L
        val existingIdx = openWindows.indexOfFirst { it.spec.id == spec.id }
        if (existingIdx >= 0) {
            val current = openWindows[existingIdx]
            openWindows[existingIdx] = current.copy(
                mode = if (current.mode == WindowDisplayMode.MINIMIZED) WindowDisplayMode.FLOATING else current.mode,
                zOrder = zCounter
            )
        } else {
            val cascade = (openWindows.size % 5) * 28f
            openWindows.add(
                FloatingWindowState(
                    spec = spec,
                    mode = WindowDisplayMode.FLOATING,
                    offsetX = 28f + cascade,
                    offsetY = 96f + cascade,
                    zOrder = zCounter
                )
            )
        }
        focusedModuleId = spec.id
        isDrawerOpen = false
    }

    fun closeModule(id: DesktopModuleId) {
        openWindows.removeAll { it.spec.id == id }
        if (focusedModuleId == id) {
            focusedModuleId = openWindows
                .filter { it.mode != WindowDisplayMode.MINIMIZED }
                .maxByOrNull { it.zOrder }
                ?.spec
                ?.id
        }
    }

    // Handle tombol Back sistem: tutup Drawer dulu -> minimize/tutup window aktif -> tahan di Home
    BackHandler(enabled = true) {
        when {
            selectedAppForRootMenu != null -> selectedAppForRootMenu = null
            isDrawerOpen -> isDrawerOpen = false
            else -> {
                val activeTop = openWindows
                    .filter { it.mode != WindowDisplayMode.MINIMIZED }
                    .maxByOrNull { it.zOrder }
                if (activeTop != null) {
                    val idx = openWindows.indexOfFirst { it.spec.id == activeTop.spec.id }
                    if (idx >= 0) {
                        openWindows[idx] = openWindows[idx].copy(mode = WindowDisplayMode.MINIMIZED)
                    }
                    focusedModuleId = openWindows
                        .filter { it.mode != WindowDisplayMode.MINIMIZED }
                        .maxByOrNull { it.zOrder }
                        ?.spec
                        ?.id
                }
            }
        }
    }

    NextBackgroundBox {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val maxW = constraints.maxWidth.toFloat()
            val maxH = constraints.maxHeight.toFloat()

            // LAYER 1: Desktop Workspace + Taskbar Dock
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .pointerInput(Unit) {
                        var totalDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDy = 0f },
                            onVerticalDrag = { _, dragAmount -> totalDy += dragAmount },
                            onDragEnd = {
                                if (totalDy < -90f) isDrawerOpen = true
                            }
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Desktop Status Pill
                Surface(
                    shape = CircleShape,
                    border = cardBorder,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                        alpha = if (visualConfig.hasCustomBg) visualConfig.surfaceOpacity else 0.92f
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4CE0B3))
                            )
                            Text(
                                text = "FE Desktop",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = contentTint
                            )
                            Text(
                                text = "• ${openWindows.size} active",
                                style = MaterialTheme.typography.labelSmall,
                                color = subTint
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { scope.launch { reloadApps() } },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh Apps",
                                    tint = contentTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { isDrawerOpen = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = "App Drawer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Desktop Grid: FE Floating Modules + Pinned Android Apps
                val pinnedAppEntries = remember(installedApps, pinnedPackages) {
                    pinnedPackages.mapNotNull { pkg -> installedApps.find { it.packageName == pkg } }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(span = { GridItemSpan(4) }) {
                        Text(
                            text = "FE Modules (Window Mode)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = subTint,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    items(availableModules, key = { "mod_${it.id.name}" }) { spec ->
                        val isRunning = openWindows.any { it.spec.id == spec.id }
                        DesktopModuleTile(
                            spec = spec,
                            isRunning = isRunning,
                            contentTint = contentTint,
                            onClick = { openOrFocusModule(spec) }
                        )
                    }

                    if (pinnedAppEntries.isNotEmpty()) {
                        item(span = { GridItemSpan(4) }) {
                            Text(
                                text = "Pinned Apps",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = subTint,
                                modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
                            )
                        }

                        items(pinnedAppEntries, key = { "pin_${it.packageName}" }) { app ->
                            DesktopAppTile(
                                app = app,
                                contentTint = contentTint,
                                onClick = { RootLauncherHelper.launchApp(context, app) },
                                onLongClick = { selectedAppForRootMenu = app }
                            )
                        }
                    }
                }

                // Bottom PC-Style Taskbar / Dock
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = cardBorder,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                        alpha = if (visualConfig.hasCustomBg) (visualConfig.surfaceOpacity + 0.1f).coerceAtMost(0.96f) else 0.95f
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Start / App Drawer Button
                        Surface(
                            onClick = { isDrawerOpen = !isDrawerOpen },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = "All Apps",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Quick N-Term Floating Shortcut
                        val nTermSpec = availableModules.first { it.id == DesktopModuleId.TERMINAL }
                        Surface(
                            onClick = { openOrFocusModule(nTermSpec) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = "N-Term Window",
                                    tint = Color(0xFF4CE0B3),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Running / Minimized Window Pills (Taskbar)
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            openWindows.forEach { win ->
                                val active = win.spec.id == focusedModuleId && win.mode != WindowDisplayMode.MINIMIZED
                                Surface(
                                    onClick = {
                                        val idx = openWindows.indexOfFirst { it.spec.id == win.spec.id }
                                        if (idx >= 0) {
                                            zCounter += 1L
                                            val nextMode = when {
                                                win.mode == WindowDisplayMode.MINIMIZED -> WindowDisplayMode.FLOATING
                                                active -> WindowDisplayMode.MINIMIZED
                                                else -> win.mode
                                            }
                                            openWindows[idx] = win.copy(mode = nextMode, zOrder = zCounter)
                                            focusedModuleId = if (nextMode == WindowDisplayMode.MINIMIZED) null else win.spec.id
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = win.spec.icon,
                                            contentDescription = win.spec.title,
                                            tint = if (active) MaterialTheme.colorScheme.primary else contentTint,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = win.spec.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = contentTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // LAYER 2: Floating PC Windows Stack (diurutkan berdasarkan zOrder)
            val sortedWindows = openWindows.sortedBy { it.zOrder }
            sortedWindows.forEach { win ->
                FloatingModuleWindow(
                    windowState = win,
                    isFocused = win.spec.id == focusedModuleId,
                    maxWidthPx = maxW,
                    maxHeightPx = maxH,
                    onFocus = {
                        val idx = openWindows.indexOfFirst { it.spec.id == win.spec.id }
                        if (idx >= 0) {
                            zCounter += 1L
                            openWindows[idx] = openWindows[idx].copy(zOrder = zCounter)
                            focusedModuleId = win.spec.id
                        }
                    },
                    onMinimize = {
                        val idx = openWindows.indexOfFirst { it.spec.id == win.spec.id }
                        if (idx >= 0) {
                            openWindows[idx] = openWindows[idx].copy(mode = WindowDisplayMode.MINIMIZED)
                            if (focusedModuleId == win.spec.id) focusedModuleId = null
                        }
                    },
                    onToggleMaximize = {
                        val idx = openWindows.indexOfFirst { it.spec.id == win.spec.id }
                        if (idx >= 0) {
                            zCounter += 1L
                            val nextMode = if (win.mode == WindowDisplayMode.MAXIMIZED) {
                                WindowDisplayMode.FLOATING
                            } else {
                                WindowDisplayMode.MAXIMIZED
                            }
                            openWindows[idx] = openWindows[idx].copy(mode = nextMode, zOrder = zCounter)
                            focusedModuleId = win.spec.id
                        }
                    },
                    onClose = { closeModule(win.spec.id) },
                    onDrag = { dx, dy ->
                        val idx = openWindows.indexOfFirst { it.spec.id == win.spec.id }
                        if (idx >= 0) {
                            val winWidthPx = with(density) { win.widthDp.dp.toPx() }
                            val newX = (win.offsetX + dx).coerceIn(-winWidthPx * 0.4f, maxW - 80f)
                            val newY = (win.offsetY + dy).coerceIn(0f, maxH - 120f)
                            openWindows[idx] = openWindows[idx].copy(offsetX = newX, offsetY = newY)
                        }
                    },
                    onResize = { dW, dH ->
                        val idx = openWindows.indexOfFirst { it.spec.id == win.spec.id }
                        if (idx >= 0) {
                            val nextW = (win.widthDp + dW).coerceIn(260f, 680f)
                            val nextH = (win.heightDp + dH).coerceIn(280f, 860f)
                            openWindows[idx] = openWindows[idx].copy(widthDp = nextW, heightDp = nextH)
                        }
                    }
                ) {
                    RenderDesktopModuleContent(
                        moduleId = win.spec.id,
                        onClose = { closeModule(win.spec.id) },
                        onOpenModule = { targetId ->
                            availableModules.find { it.id == targetId }?.let { openOrFocusModule(it) }
                        }
                    )
                }
            }

            // LAYER 3: Root App Drawer Overlay
            AnimatedVisibility(
                visible = isDrawerOpen,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 }
            ) {
                RootAppDrawerOverlay(
                    apps = installedApps,
                    pinnedPackages = pinnedPackages,
                    onDismiss = { isDrawerOpen = false },
                    onLaunchApp = { app ->
                        isDrawerOpen = false
                        RootLauncherHelper.launchApp(context, app)
                    },
                    onLongPressApp = { app -> selectedAppForRootMenu = app }
                )
            }

            // Root Context Dialog saat ikon aplikasi ditekan lama
            selectedAppForRootMenu?.let { targetApp ->
                val isPinned = pinnedPackages.contains(targetApp.packageName)
                AlertDialog(
                    onDismissRequest = { selectedAppForRootMenu = null },
                    title = {
                        Column {
                            Text(targetApp.label, fontWeight = FontWeight.Bold)
                            Text(
                                text = targetApp.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RootContextActionItem(
                                icon = Icons.Filled.PushPin,
                                title = if (isPinned) "Unpin from Desktop" else "Pin to Desktop",
                                onClick = {
                                    if (isPinned) {
                                        updatePinnedPackages(pinnedPackages - targetApp.packageName)
                                    } else {
                                        updatePinnedPackages(pinnedPackages + targetApp.packageName)
                                    }
                                    selectedAppForRootMenu = null
                                }
                            )
                            RootContextActionItem(
                                icon = Icons.Filled.AcUnit,
                                title = if (targetApp.isEnabled) "Freeze App (pm disable-user)" else "Unfreeze App (pm enable)",
                                onClick = {
                                    scope.launch {
                                        val ok = RootLauncherHelper.toggleFreezeApp(targetApp.packageName, targetApp.isEnabled)
                                        Toast.makeText(
                                            context,
                                            if (ok) "Status ${targetApp.label} updated" else "Root command failed",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        reloadApps()
                                    }
                                    selectedAppForRootMenu = null
                                }
                            )
                            RootContextActionItem(
                                icon = Icons.Filled.StopCircle,
                                title = "Force Stop (am force-stop)",
                                onClick = {
                                    scope.launch {
                                        RootLauncherHelper.forceStopApp(targetApp.packageName)
                                        Toast.makeText(context, "Force stopped ${targetApp.label}", Toast.LENGTH_SHORT).show()
                                    }
                                    selectedAppForRootMenu = null
                                }
                            )
                            RootContextActionItem(
                                icon = Icons.Filled.CleaningServices,
                                title = "Clear App Cache (Root)",
                                onClick = {
                                    scope.launch {
                                        RootLauncherHelper.clearAppCache(targetApp.packageName)
                                        Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                                    }
                                    selectedAppForRootMenu = null
                                }
                            )
                            RootContextActionItem(
                                icon = Icons.Filled.Info,
                                title = "Android App Info",
                                onClick = {
                                    RootLauncherHelper.openAppInfo(context, targetApp.packageName)
                                    selectedAppForRootMenu = null
                                }
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { selectedAppForRootMenu = null }) {
                            Text("Close")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun RenderDesktopModuleContent(
    moduleId: DesktopModuleId,
    onClose: () -> Unit,
    onOpenModule: (DesktopModuleId) -> Unit
) {
    when (moduleId) {
        DesktopModuleId.TERMINAL -> NTermScreenStandalone(onBack = onClose)
        DesktopModuleId.BACKUP -> NextBackupScreen(onBack = onClose)
        DesktopModuleId.KIEBOARD -> KieboardScreen(onBack = onClose)
        DesktopModuleId.EDITOR -> EditTextScreen(onBack = onClose)
        DesktopModuleId.FILE_MANAGER -> NTermScreenStandalone(initialFmMode = FM_MODE_FULL, onBack = onClose)
        DesktopModuleId.FE_BINARY -> FEScreen(onBack = onClose)
        DesktopModuleId.CPU -> CpuScreen(onBack = onClose)
        DesktopModuleId.ZRAM -> ZramScreen(onBack = onClose)
        DesktopModuleId.GPU -> GpuScreen(onBack = onClose)
        DesktopModuleId.IO_NET -> IoNetScreen(onBack = onClose)
        DesktopModuleId.BATTERY -> BatteryTunerScreen(onBack = onClose)
        DesktopModuleId.THERMAL_KCAL -> ThermalKcalScreen(onBack = onClose)
        DesktopModuleId.SYSTEM_PROPS -> SystemPropsScreen(onBack = onClose)
        DesktopModuleId.DEV_OPTIONS -> DevOptionsScreen(onBack = onClose)
        DesktopModuleId.IDENTITY -> IdentityScreen(onBack = onClose)
        DesktopModuleId.SOC -> SocScreen(onBack = onClose)
        DesktopModuleId.WEAVE -> WeaveScreen(
            onBack = onClose,
            onOpenTerminal = { onOpenModule(DesktopModuleId.TERMINAL) },
            onOpenBackup = { onOpenModule(DesktopModuleId.BACKUP) },
            onOpenKieboard = { onOpenModule(DesktopModuleId.KIEBOARD) }
        )
    }
}

@Composable
private fun DesktopModuleTile(
    spec: DesktopModuleSpec,
    isRunning: Boolean,
    contentTint: Color,
    onClick: () -> Unit
) {
    val cardBorder = rememberNextBorder()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            border = cardBorder,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                if (isRunning) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .width(14.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CE0B3))
                    )
                }
            }
        }
        Text(
            text = spec.title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopAppTile(
    app: InstalledAppEntry,
    contentTint: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconBitmap = remember(app.packageName) { app.icon.toSafeImageBitmap() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp)
            .alpha(if (app.isEnabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(
            bitmap = iconBitmap,
            contentDescription = app.label,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(15.dp))
        )
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RootAppDrawerOverlay(
    apps: List<InstalledAppEntry>,
    pinnedPackages: List<String>,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledAppEntry) -> Unit,
    onLongPressApp: (InstalledAppEntry) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }

    val filteredApps = remember(apps, query, filterTab) {
        apps.filter { app ->
            val matchTab = when (filterTab) {
                "USER" -> !app.isSystemApp && app.isEnabled
                "SYSTEM" -> app.isSystemApp
                "FROZEN" -> !app.isEnabled
                else -> true
            }
            val matchQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            matchTab && matchQuery
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "App Drawer (${filteredApps.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Drawer")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search app or package name...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All",
                    "USER" to "User",
                    "SYSTEM" to "System",
                    "FROZEN" to "Frozen"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filterTab == key,
                        onClick = { filterTab = key },
                        label = { Text(label) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    DesktopAppTile(
                        app = app,
                        contentTint = MaterialTheme.colorScheme.onSurface,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RootContextActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

private fun Drawable.toSafeImageBitmap(): ImageBitmap {
    val w = intrinsicWidth.takeIf { it > 0 } ?: 128
    val h = intrinsicHeight.takeIf { it > 0 } ?: 128
    val bitmap = Bitmap.createBitmap(w.coerceAtMost(192), h.coerceAtMost(192), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
