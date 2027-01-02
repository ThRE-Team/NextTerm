/*
 * Enjoy - About & Customization Dialog
 * Copyright (C) 2026 ThRE Team
 */

package id.thre.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LineWeight
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

object EnjoyThemeBridge {
    var onAmoledChanged: ((Boolean) -> Unit)? = null
    var onUiScaleChanged: ((Float) -> Unit)? = null
}

@Composable
fun Enjoy(
    onOpenBackup: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isStandaloneThre = remember(context) { context.packageName == "id.thre" }
    val cardBorder = rememberNextBorder()

    NextCard(
        modifier = Modifier.fillMaxWidth(),
        border = cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Selalu tampilkan info app & versi
            EnjoyContent()

            // Munculkan tombol backup & pengaturan kustomisasi hanya untuk paket selain id.thre
            if (!isStandaloneThre) {
                if (onOpenBackup != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    FilledTonalButton(
                        onClick = {
                            onDismiss?.invoke()
                            onOpenBackup()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(rememberNextCornerRadius(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Archive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Next Backup Manager",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))
                EnjoyCustomizationSection()
            }
        }
    }
}

@Composable
fun AboutDialog(
    onOpenBackup: (() -> Unit)? = null,
    dismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = { dismiss() }
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setDimAmount(0.15f)
        }
        Enjoy(
            onOpenBackup = onOpenBackup,
            onDismiss = dismiss
        )
    }
}

private fun resolveEnjoyLogoResId(context: Context): Int {
    val resId = context.resources.getIdentifier("ic_thre_nod", "drawable", context.packageName)
    return if (resId != 0) resId else android.R.drawable.sym_def_app_icon
}

private fun resolveEnjoyVersionText(context: Context): String {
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

@Composable
private fun EnjoyContent() {
    val context = LocalContext.current
    val logoResId = remember(context) { resolveEnjoyLogoResId(context) }
    val appName = remember(context) {
        runCatching {
            val appInfo = context.applicationInfo
            context.packageManager.getApplicationLabel(appInfo).toString().ifBlank { "NextTerm" }
        }.getOrDefault("NextTerm")
    }
    val versionText = remember(context) { resolveEnjoyVersionText(context) }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(44.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape
            ) {
                Image(
                    painter = painterResource(id = logoResId),
                    contentDescription = "icon",
                    modifier = Modifier.scale(1.1f)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                )
                Text(
                    text = versionText,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "linex Project",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun EnjoyAmoledToggleIcon(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    var enableAmoled by remember {
        mutableStateOf(prefs.getBoolean("enable_amoled", false))
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "enable_amoled") {
                enableAmoled = sp.getBoolean("enable_amoled", false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    IconButton(
        onClick = {
            val next = !enableAmoled
            enableAmoled = next
            prefs.edit { putBoolean("enable_amoled", next) }
            EnjoyThemeBridge.onAmoledChanged?.invoke(next)
        },
        modifier = modifier.size(36.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Contrast,
            contentDescription = "Mode AMOLED",
            tint = if (enableAmoled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
fun EnjoyCustomizationSection() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    val visualConfig = rememberNextVisualConfig()

    val primaryTint = if (visualConfig.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTint = if (visualConfig.hasCustomBg) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    var homeStyle by remember {
        mutableStateOf(prefs.getString("home_style", visualConfig.homeStyleOrDefault()) ?: "next_manager")
    }
    var backgroundMode by remember {
        mutableStateOf(prefs.getString("background_mode", "default") ?: "default")
    }

    // Background Color & 4-Direction Gradient State
    var bgColorSolid by remember { mutableIntStateOf(prefs.getInt("bg_color_solid", 0)) }
    var isBgGradient by remember { mutableStateOf(prefs.getBoolean("bg_gradient", false)) }
    var bgGradTop by remember { mutableStateOf(prefs.getBoolean("bg_grad_top", true)) }
    var bgGradBottom by remember { mutableStateOf(prefs.getBoolean("bg_grad_bottom", true)) }
    var bgGradLeft by remember { mutableStateOf(prefs.getBoolean("bg_grad_left", false)) }
    var bgGradRight by remember { mutableStateOf(prefs.getBoolean("bg_grad_right", false)) }
    var bgColorTop by remember { mutableIntStateOf(prefs.getInt("bg_color_top", 0)) }
    var bgColorBottom by remember { mutableIntStateOf(prefs.getInt("bg_color_bottom", 0)) }
    var bgColorLeft by remember { mutableIntStateOf(prefs.getInt("bg_color_left", 0)) }
    var bgColorRight by remember { mutableIntStateOf(prefs.getInt("bg_color_right", 0)) }
    var activeBgSide by remember { mutableIntStateOf(0) } // 0=Top, 1=Bottom, 2=Left, 3=Right

    // Border Style, Thickness & 4-Direction Gradient State
    var borderStyle by remember {
        mutableStateOf(prefs.getString("border_style", "default") ?: "default")
    }
    var borderWidthDp by remember {
        mutableFloatStateOf(prefs.getFloat("border_width", 1.0f).coerceIn(0.5f, 3.0f))
    }
    var cardCornerDp by remember {
        mutableFloatStateOf(prefs.getFloat("card_corner_radius", 20f).coerceIn(0f, 33f))
    }
    var borderColorSolid by remember { mutableIntStateOf(prefs.getInt("border_color_solid", 0)) }
    var isBorderGradient by remember { mutableStateOf(prefs.getBoolean("border_gradient", false)) }
    var borderGradTop by remember { mutableStateOf(prefs.getBoolean("border_grad_top", true)) }
    var borderGradBottom by remember { mutableStateOf(prefs.getBoolean("border_grad_bottom", true)) }
    var borderGradLeft by remember { mutableStateOf(prefs.getBoolean("border_grad_left", false)) }
    var borderGradRight by remember { mutableStateOf(prefs.getBoolean("border_grad_right", false)) }
    var borderColorTop by remember { mutableIntStateOf(prefs.getInt("border_color_top", 0)) }
    var borderColorBottom by remember { mutableIntStateOf(prefs.getInt("border_color_bottom", 0)) }
    var borderColorLeft by remember { mutableIntStateOf(prefs.getInt("border_color_left", 0)) }
    var borderColorRight by remember { mutableIntStateOf(prefs.getInt("border_color_right", 0)) }
    var activeBorderSide by remember { mutableIntStateOf(0) }

    // Opacity State
    var wallpaperOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("wallpaper_opacity", 0.60f))
    }
    var surfaceOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("card_opacity", 0.75f))
    }
    var uiScale by remember {
        mutableFloatStateOf(prefs.getFloat("theme_ui_scale", 1.0f).coerceIn(0.8f, 1.2f))
    }

    val colorPresets = remember {
        listOf(
            AndroidColor.BLACK,
            AndroidColor.parseColor("#0B1218"),
            AndroidColor.parseColor("#0F2027"),
            AndroidColor.parseColor("#2C5364"),
            AndroidColor.parseColor("#1A1A2E"),
            AndroidColor.parseColor("#4CE0B3"),
            AndroidColor.parseColor("#8CC5E3"),
            AndroidColor.parseColor("#9B72CB"),
            AndroidColor.parseColor("#D96570"),
            AndroidColor.parseColor("#FB923C")
        )
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "home_style" -> homeStyle = sp.getString("home_style", "next_manager") ?: "next_manager"
                "background_mode" -> backgroundMode = sp.getString("background_mode", "default") ?: "default"
                "bg_color_solid" -> bgColorSolid = sp.getInt("bg_color_solid", 0)
                "bg_gradient" -> isBgGradient = sp.getBoolean("bg_gradient", false)
                "bg_grad_top" -> bgGradTop = sp.getBoolean("bg_grad_top", true)
                "bg_grad_bottom" -> bgGradBottom = sp.getBoolean("bg_grad_bottom", true)
                "bg_grad_left" -> bgGradLeft = sp.getBoolean("bg_grad_left", false)
                "bg_grad_right" -> bgGradRight = sp.getBoolean("bg_grad_right", false)
                "bg_color_top" -> bgColorTop = sp.getInt("bg_color_top", 0)
                "bg_color_bottom" -> bgColorBottom = sp.getInt("bg_color_bottom", 0)
                "bg_color_left" -> bgColorLeft = sp.getInt("bg_color_left", 0)
                "bg_color_right" -> bgColorRight = sp.getInt("bg_color_right", 0)
                "border_style" -> borderStyle = sp.getString("border_style", "default") ?: "default"
                "border_width" -> borderWidthDp = sp.getFloat("border_width", 1.0f).coerceIn(0.5f, 3.0f)
                "card_corner_radius" -> cardCornerDp = sp.getFloat("card_corner_radius", 20f).coerceIn(0f, 33f)
                "border_color_solid" -> borderColorSolid = sp.getInt("border_color_solid", 0)
                "border_gradient" -> isBorderGradient = sp.getBoolean("border_gradient", false)
                "border_grad_top" -> borderGradTop = sp.getBoolean("border_grad_top", true)
                "border_grad_bottom" -> borderGradBottom = sp.getBoolean("border_grad_bottom", true)
                "border_grad_left" -> borderGradLeft = sp.getBoolean("border_grad_left", false)
                "border_grad_right" -> borderGradRight = sp.getBoolean("border_grad_right", false)
                "border_color_top" -> borderColorTop = sp.getInt("border_color_top", 0)
                "border_color_bottom" -> borderColorBottom = sp.getInt("border_color_bottom", 0)
                "border_color_left" -> borderColorLeft = sp.getInt("border_color_left", 0)
                "border_color_right" -> borderColorRight = sp.getInt("border_color_right", 0)
                "wallpaper_opacity" -> wallpaperOpacity = sp.getFloat("wallpaper_opacity", 0.60f)
                "card_opacity" -> surfaceOpacity = sp.getFloat("card_opacity", 0.75f)
                "theme_ui_scale" -> uiScale = sp.getFloat("theme_ui_scale", 1.0f).coerceIn(0.8f, 1.2f)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val destFile = File(context.filesDir, "custom_wallpaper")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                prefs.edit {
                    putString("background_mode", "image")
                    putLong("wallpaper_version", System.currentTimeMillis())
                }
                backgroundMode = "image"
            } catch (_: Exception) {
            }
        }
    }

    var showWallpaperPermissionDialog by remember { mutableStateOf(false) }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (hasWallpaperStoragePermission(context)) {
            prefs.edit { putString("background_mode", "wallpaper") }
            backgroundMode = "wallpaper"
        }
    }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            prefs.edit { putString("background_mode", "wallpaper") }
            backgroundMode = "wallpaper"
        }
    }

    if (showWallpaperPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperPermissionDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null
                )
            },
            title = {
                Text("Storage Access Required")
            },
            text = {
                Text("This app requires All Files Access permission to read and display your system wallpaper.")
            },
            dismissButton = {
                TextButton(onClick = { showWallpaperPermissionDialog = false }) {
                    Text("CANCEL")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWallpaperPermissionDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            runCatching {
                                allFilesAccessLauncher.launch(intent)
                            }.onFailure {
                                allFilesAccessLauncher.launch(
                                    Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                )
                            }
                        } else {
                            legacyStoragePermissionLauncher.launch(
                                Manifest.permission.READ_EXTERNAL_STORAGE
                            )
                        }
                    }
                ) {
                    Text("ALLOW")
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- SECTION 1: HOME LAYOUT ---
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
                text = "Home Layout",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val layoutOptions = listOf(
                "default" to "Default",
                "next_manager" to "Next Manager"
            )
            layoutOptions.forEach { (style, label) ->
                FilterChip(
                    selected = homeStyle == style,
                    onClick = {
                        prefs.edit { putString("home_style", style) }
                        homeStyle = style
                    },
                    label = {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                )
            }
        }

        if (homeStyle == "next_manager") {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- SECTION 2: BACKGROUND (wallpaper, image, color, fe) ---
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
                        imageVector = Icons.Filled.Wallpaper,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Background & Opacity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = {
                        File(context.filesDir, "custom_wallpaper").delete()
                        prefs.edit { putString("background_mode", "default") }
                        backgroundMode = "default"
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = "Reset Background to Default",
                        modifier = Modifier.size(18.dp),
                        tint = if (backgroundMode != "default") {
                            MaterialTheme.colorScheme.primary
                        } else {
                            secondaryTint
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    "wallpaper" to "Wallpaper",
                    "image" to "Image",
                    "color" to "Color",
                    "fe" to "FE"
                )
                modes.forEach { (mode, label) ->
                    FilterChip(
                        selected = backgroundMode == mode,
                        onClick = {
                            when (mode) {
                                "default" -> {
                                    File(context.filesDir, "custom_wallpaper").delete()
                                    prefs.edit { putString("background_mode", "default") }
                                    backgroundMode = "default"
                                }
                                "wallpaper" -> {
                                     if (hasWallpaperStoragePermission(context)) {
                                        prefs.edit { putString("background_mode", "wallpaper") }
                                        backgroundMode = "wallpaper"
                                    } else {
                                        showWallpaperPermissionDialog = true
                                    }
                                }
                                "image" -> {
                                    if (File(context.filesDir, "custom_wallpaper").exists()) {
                                        prefs.edit { putString("background_mode", "image") }
                                        backgroundMode = "image"
                                    } else {
                                        imagePickerLauncher.launch("image/*")
                                    }
                                }
                                "color" -> {
                                    val initialSolid = if (bgColorSolid != 0) {
                                        bgColorSolid
                                    } else {
                                        AndroidColor.parseColor("#0B1218")
                                    }
                                    bgColorSolid = initialSolid
                                    prefs.edit {
                                        putString("background_mode", "color")
                                        putInt("bg_color_solid", initialSolid)
                                    }
                                    backgroundMode = "color"
                                }
                                "fe" -> {
                                    prefs.edit { putString("background_mode", "fe") }
                                    backgroundMode = "fe"
                                }
                            }
                        },
                        label = {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    )
                }
            }

            if (backgroundMode == "image") {
                OutlinedButton(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(rememberNextCornerRadius(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Select Image")
                }
            }

            if (backgroundMode == "color") {
                val bgSideFlags = listOf(bgGradTop, bgGradBottom, bgGradLeft, bgGradRight)
                val activeBgSideIndices = bgSideFlags.mapIndexedNotNull { idx, enabled ->
                    if (enabled) idx else null
                }
                val resolvedActiveBgSide = if (activeBgSide in activeBgSideIndices) {
                    activeBgSide
                } else {
                    activeBgSideIndices.firstOrNull() ?: 0
                }

                EnjoyGradientDirectionControl(
                    isGradient = isBgGradient,
                    gradientTitle = "Enable Gradient Background",
                    gradientSubtitle = "Activate 2 to 4 direction edges (Top, Bottom, Left, Right)",
                    topEnabled = bgGradTop,
                    bottomEnabled = bgGradBottom,
                    leftEnabled = bgGradLeft,
                    rightEnabled = bgGradRight,
                    activeSideIndex = resolvedActiveBgSide,
                    primaryTint = primaryTint,
                    secondaryTint = secondaryTint,
                    onGradientToggle = { checked ->
                        isBgGradient = checked
                        if (checked) {
                            val topVal = if (bgColorTop != 0) bgColorTop else AndroidColor.parseColor("#0F2027")
                            val bottomVal = if (bgColorBottom != 0) bgColorBottom else AndroidColor.parseColor("#2C5364")
                            val anyTwoActive = listOf(bgGradTop, bgGradBottom, bgGradLeft, bgGradRight).count { it } >= 2
                            if (!anyTwoActive) {
                                bgGradTop = true
                                bgGradBottom = true
                                bgGradLeft = false
                                bgGradRight = false
                            }
                            bgColorTop = topVal
                            bgColorBottom = bottomVal
                            prefs.edit {
                                putBoolean("bg_gradient", true)
                                putBoolean("bg_grad_top", bgGradTop)
                                putBoolean("bg_grad_bottom", bgGradBottom)
                                putBoolean("bg_grad_left", bgGradLeft)
                                putBoolean("bg_grad_right", bgGradRight)
                                putInt("bg_color_top", topVal)
                                putInt("bg_color_bottom", bottomVal)
                            }
                        } else {
                            prefs.edit { putBoolean("bg_gradient", false) }
                        }
                    },
                    onSideToggle = { sideIndex, nextState ->
                        val currentList = mutableListOf(bgGradTop, bgGradBottom, bgGradLeft, bgGradRight)
                        // Jaga minimal 2 switch tetap aktif
                        if (!nextState && currentList.count { it } <= 2) return@EnjoyGradientDirectionControl
                        currentList[sideIndex] = nextState
                        bgGradTop = currentList[0]
                        bgGradBottom = currentList[1]
                        bgGradLeft = currentList[2]
                        bgGradRight = currentList[3]

                        val defaultSideColors = listOf(
                            AndroidColor.parseColor("#0F2027"),
                            AndroidColor.parseColor("#2C5364"),
                            AndroidColor.parseColor("#1A1A2E"),
                            AndroidColor.parseColor("#1B4332")
                        )
                        val sideColors = mutableListOf(bgColorTop, bgColorBottom, bgColorLeft, bgColorRight)
                        if (nextState && sideColors[sideIndex] == 0) {
                            sideColors[sideIndex] = defaultSideColors[sideIndex]
                            bgColorTop = sideColors[0]
                            bgColorBottom = sideColors[1]
                            bgColorLeft = sideColors[2]
                            bgColorRight = sideColors[3]
                        }
                        if (nextState) activeBgSide = sideIndex

                        prefs.edit {
                            putBoolean("bg_grad_top", bgGradTop)
                            putBoolean("bg_grad_bottom", bgGradBottom)
                            putBoolean("bg_grad_left", bgGradLeft)
                            putBoolean("bg_grad_right", bgGradRight)
                            putInt("bg_color_top", bgColorTop)
                            putInt("bg_color_bottom", bgColorBottom)
                            putInt("bg_color_left", bgColorLeft)
                            putInt("bg_color_right", bgColorRight)
                        }
                    },
                    onSelectActiveSide = { sideIndex ->
                        activeBgSide = sideIndex
                    }
                )

                val sideNames = listOf("Top", "Bottom", "Left", "Right")
                val defaultSideColors = listOf(
                    AndroidColor.parseColor("#0F2027"),
                    AndroidColor.parseColor("#2C5364"),
                    AndroidColor.parseColor("#1A1A2E"),
                    AndroidColor.parseColor("#1B4332")
                )
                val currentSlotColor = if (isBgGradient) {
                    when (resolvedActiveBgSide) {
                        0 -> bgColorTop
                        1 -> bgColorBottom
                        2 -> bgColorLeft
                        else -> bgColorRight
                    }
                } else {
                    bgColorSolid
                }
                val fallbackSlotColor = if (isBgGradient) {
                    defaultSideColors[resolvedActiveBgSide]
                } else {
                    MaterialTheme.colorScheme.background.toArgb()
                }

                EnjoyColorPickerField(
                    title = if (isBgGradient) {
                        "Background Color (${sideNames[resolvedActiveBgSide]})"
                    } else {
                        "Solid Background Color"
                    },
                    currentColor = currentSlotColor,
                    fallbackPreviewColor = fallbackSlotColor,
                    isDefaultMode = currentSlotColor == 0,
                    defaultModeLabel = "EnjoyTheme Default",
                    presets = colorPresets,
                    primaryTint = primaryTint,
                    secondaryTint = secondaryTint,
                    onColorChanged = { picked ->
                        if (isBgGradient) {
                            when (resolvedActiveBgSide) {
                                0 -> {
                                    bgColorTop = picked
                                    prefs.edit { putInt("bg_color_top", picked) }
                                }
                                1 -> {
                                    bgColorBottom = picked
                                    prefs.edit { putInt("bg_color_bottom", picked) }
                                }
                                2 -> {
                                    bgColorLeft = picked
                                    prefs.edit { putInt("bg_color_left", picked) }
                                }
                                else -> {
                                    bgColorRight = picked
                                    prefs.edit { putInt("bg_color_right", picked) }
                                }
                            }
                        } else {
                            bgColorSolid = picked
                            prefs.edit { putInt("bg_color_solid", picked) }
                        }
                    },
                    onResetToDefault = {
                        if (isBgGradient) {
                            val resetColor = defaultSideColors[resolvedActiveBgSide]
                            when (resolvedActiveBgSide) {
                                0 -> {
                                    bgColorTop = resetColor
                                    prefs.edit { putInt("bg_color_top", resetColor) }
                                }
                                1 -> {
                                    bgColorBottom = resetColor
                                    prefs.edit { putInt("bg_color_bottom", resetColor) }
                                }
                                2 -> {
                                    bgColorLeft = resetColor
                                    prefs.edit { putInt("bg_color_left", resetColor) }
                                }
                                else -> {
                                    bgColorRight = resetColor
                                    prefs.edit { putInt("bg_color_right", resetColor) }
                                }
                            }
                        } else {
                            val resetSolid = AndroidColor.parseColor("#0B1218")
                            bgColorSolid = resetSolid
                            prefs.edit { putInt("bg_color_solid", resetSolid) }
                        }
                    }
                )
            }

            if (backgroundMode == "wallpaper" || backgroundMode == "image" || backgroundMode == "fe") {
                EnjoyOpacitySlider(
                    icon = Icons.Filled.Opacity,
                    title = if (backgroundMode == "wallpaper") "Wallpaper Opacity" else "Image Opacity",
                    value = wallpaperOpacity,
                    onValueChange = { value ->
                        wallpaperOpacity = value
                        prefs.edit { putFloat("wallpaper_opacity", value) }
                    }
                )
            }

            if (backgroundMode == "wallpaper" || backgroundMode == "image" || backgroundMode == "fe" || backgroundMode == "color") {
                EnjoyOpacitySlider(
                    icon = Icons.Filled.Opacity,
                    title = "Surface Opacity",
                    value = surfaceOpacity,
                    onValueChange = { value ->
                        surfaceOpacity = value
                        prefs.edit {
                            putFloat("card_opacity", value)
                            putFloat("topbar_opacity", value)
                        }
                    }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // --- SECTION 3: CARD BORDER (accent, gradient, color, disable + thickness) ---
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
                        imageVector = Icons.Filled.BorderStyle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Card Border",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = {
                        prefs.edit { putString("border_style", "default") }
                        borderStyle = "default"
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = "Reset Border to Default",
                        modifier = Modifier.size(18.dp),
                        tint = if (borderStyle != "default") {
                            MaterialTheme.colorScheme.primary
                        } else {
                            secondaryTint
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val borderOptions = listOf(
                    "accent" to "Accent",
                    "gradient" to "Gradient",
                    "color" to "Color",
                    "disable" to "Disable"
                )
                borderOptions.forEach { (key, label) ->
                    FilterChip(
                        selected = borderStyle == key,
                        onClick = {
                            if (key == "color" && borderColorSolid == 0) {
                                borderColorSolid = ThreAccentMint.toArgb()
                                prefs.edit {
                                    putString("border_style", key)
                                    putInt("border_color_solid", borderColorSolid)
                                }
                            } else {
                                prefs.edit { putString("border_style", key) }
                            }
                            borderStyle = key
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    )
                }
            }

            if (borderStyle == "color") {
                val borderSideFlags = listOf(borderGradTop, borderGradBottom, borderGradLeft, borderGradRight)
                val activeBorderSideIndices = borderSideFlags.mapIndexedNotNull { idx, enabled ->
                    if (enabled) idx else null
                }
                val resolvedActiveBorderSide = if (activeBorderSide in activeBorderSideIndices) {
                    activeBorderSide
                } else {
                    activeBorderSideIndices.firstOrNull() ?: 0
                }

                EnjoyGradientDirectionControl(
                    isGradient = isBorderGradient,
                    gradientTitle = "Enable Gradient Border",
                    gradientSubtitle = "Activate 2 to 4 direction edges (Top, Bottom, Left, Right)",
                    topEnabled = borderGradTop,
                    bottomEnabled = borderGradBottom,
                    leftEnabled = borderGradLeft,
                    rightEnabled = borderGradRight,
                    activeSideIndex = resolvedActiveBorderSide,
                    primaryTint = primaryTint,
                    secondaryTint = secondaryTint,
                    onGradientToggle = { checked ->
                        isBorderGradient = checked
                        if (checked) {
                            val topVal = if (borderColorTop != 0) borderColorTop else ThreAccentMint.toArgb()
                            val bottomVal = if (borderColorBottom != 0) borderColorBottom else AndroidColor.parseColor("#9B72CB")
                            val anyTwoActive = listOf(borderGradTop, borderGradBottom, borderGradLeft, borderGradRight).count { it } >= 2
                            if (!anyTwoActive) {
                                borderGradTop = true
                                borderGradBottom = true
                                borderGradLeft = false
                                borderGradRight = false
                            }
                            borderColorTop = topVal
                            borderColorBottom = bottomVal
                            prefs.edit {
                                putBoolean("border_gradient", true)
                                putBoolean("border_grad_top", borderGradTop)
                                putBoolean("border_grad_bottom", borderGradBottom)
                                putBoolean("border_grad_left", borderGradLeft)
                                putBoolean("border_grad_right", borderGradRight)
                                putInt("border_color_top", topVal)
                                putInt("border_color_bottom", bottomVal)
                            }
                        } else {
                            prefs.edit { putBoolean("border_gradient", false) }
                        }
                    },
                    onSideToggle = { sideIndex, nextState ->
                        val currentList = mutableListOf(borderGradTop, borderGradBottom, borderGradLeft, borderGradRight)
                        if (!nextState && currentList.count { it } <= 2) return@EnjoyGradientDirectionControl
                        currentList[sideIndex] = nextState
                        borderGradTop = currentList[0]
                        borderGradBottom = currentList[1]
                        borderGradLeft = currentList[2]
                        borderGradRight = currentList[3]

                        val defaultSideColors = listOf(
                            ThreAccentMint.toArgb(),
                            AndroidColor.parseColor("#9B72CB"),
                            ThreAccentBlue.toArgb(),
                            AndroidColor.parseColor("#D96570")
                        )
                        val sideColors = mutableListOf(borderColorTop, borderColorBottom, borderColorLeft, borderColorRight)
                        if (nextState && sideColors[sideIndex] == 0) {
                            sideColors[sideIndex] = defaultSideColors[sideIndex]
                            borderColorTop = sideColors[0]
                            borderColorBottom = sideColors[1]
                            borderColorLeft = sideColors[2]
                            borderColorRight = sideColors[3]
                        }
                        if (nextState) activeBorderSide = sideIndex

                        prefs.edit {
                            putBoolean("border_grad_top", borderGradTop)
                            putBoolean("border_grad_bottom", borderGradBottom)
                            putBoolean("border_grad_left", borderGradLeft)
                            putBoolean("border_grad_right", borderGradRight)
                            putInt("border_color_top", borderColorTop)
                            putInt("border_color_bottom", borderColorBottom)
                            putInt("border_color_left", borderColorLeft)
                            putInt("border_color_right", borderColorRight)
                        }
                    },
                    onSelectActiveSide = { sideIndex ->
                        activeBorderSide = sideIndex
                    }
                )

                val sideNames = listOf("Top", "Bottom", "Left", "Right")
                val defaultSideColors = listOf(
                    ThreAccentMint.toArgb(),
                    AndroidColor.parseColor("#9B72CB"),
                    ThreAccentBlue.toArgb(),
                    AndroidColor.parseColor("#D96570")
                )
                val currentSlotColor = if (isBorderGradient) {
                    when (resolvedActiveBorderSide) {
                        0 -> borderColorTop
                        1 -> borderColorBottom
                        2 -> borderColorLeft
                        else -> borderColorRight
                    }
                } else {
                    borderColorSolid
                }
                val fallbackSlotColor = if (isBorderGradient) {
                    defaultSideColors[resolvedActiveBorderSide]
                } else {
                    ThreAccentMint.toArgb()
                }

                EnjoyColorPickerField(
                    title = if (isBorderGradient) {
                        "Border Color (${sideNames[resolvedActiveBorderSide]})"
                    } else {
                        "Solid Border Color"
                    },
                    currentColor = currentSlotColor,
                    fallbackPreviewColor = fallbackSlotColor,
                    isDefaultMode = currentSlotColor == 0,
                    defaultModeLabel = "Accent Default",
                    presets = colorPresets,
                    primaryTint = primaryTint,
                    secondaryTint = secondaryTint,
                    onColorChanged = { picked ->
                        if (isBorderGradient) {
                            when (resolvedActiveBorderSide) {
                                0 -> {
                                    borderColorTop = picked
                                    prefs.edit { putInt("border_color_top", picked) }
                                }
                                1 -> {
                                    borderColorBottom = picked
                                    prefs.edit { putInt("border_color_bottom", picked) }
                                }
                                2 -> {
                                    borderColorLeft = picked
                                    prefs.edit { putInt("border_color_left", picked) }
                                }
                                else -> {
                                    borderColorRight = picked
                                    prefs.edit { putInt("border_color_right", picked) }
                                }
                            }
                        } else {
                            borderColorSolid = picked
                            prefs.edit { putInt("border_color_solid", picked) }
                        }
                    },
                    onResetToDefault = {
                        if (isBorderGradient) {
                            val resetColor = defaultSideColors[resolvedActiveBorderSide]
                            when (resolvedActiveBorderSide) {
                                0 -> {
                                    borderColorTop = resetColor
                                    prefs.edit { putInt("border_color_top", resetColor) }
                                }
                                1 -> {
                                    borderColorBottom = resetColor
                                    prefs.edit { putInt("border_color_bottom", resetColor) }
                                }
                                2 -> {
                                    borderColorLeft = resetColor
                                    prefs.edit { putInt("border_color_left", resetColor) }
                                }
                                else -> {
                                    borderColorRight = resetColor
                                    prefs.edit { putInt("border_color_right", resetColor) }
                                }
                            }
                        } else {
                            val resetSolid = ThreAccentMint.toArgb()
                            borderColorSolid = resetSolid
                            prefs.edit { putInt("border_color_solid", resetSolid) }
                        }
                    }
                )
            }

            if (borderStyle != "disable") {
                EnjoyBorderThicknessSlider(
                    valueDp = borderWidthDp,
                    onValueChange = { nextDp ->
                        borderWidthDp = nextDp
                        prefs.edit { putFloat("border_width", nextDp) }
                    }
                )
            }

            EnjoyCornerRadiusSlider(
                radiusDp = cardCornerDp,
                onValueChange = { nextDp ->
                    cardCornerDp = nextDp
                    EnjoyVisualState.cardCornerDp = nextDp
                    prefs.edit { putFloat("card_corner_radius", nextDp) }
                }
            )

            EnjoyUiScaleSlider(
                scale = uiScale,
                onValueChange = { nextScale ->
                    uiScale = nextScale
                    prefs.edit { putFloat("theme_ui_scale", nextScale) }
                    EnjoyThemeBridge.onUiScaleChanged?.invoke(nextScale)
                }
            )
        }
    }
}

private fun hasWallpaperStoragePermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

@Composable
private fun EnjoyGradientDirectionControl(
    isGradient: Boolean,
    gradientTitle: String,
    gradientSubtitle: String,
    topEnabled: Boolean,
    bottomEnabled: Boolean,
    leftEnabled: Boolean,
    rightEnabled: Boolean,
    activeSideIndex: Int,
    primaryTint: Color,
    secondaryTint: Color,
    onGradientToggle: (Boolean) -> Unit,
    onSideToggle: (Int, Boolean) -> Unit,
    onSelectActiveSide: (Int) -> Unit
) {
    val sideStates = listOf(topEnabled, bottomEnabled, leftEnabled, rightEnabled)
    val sideLabels = listOf("Top", "Bottom", "Left", "Right")
    val activeCount = sideStates.count { it }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gradientTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = primaryTint
                )
                Text(
                    text = gradientSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryTint
                )
            }
            Switch(
                checked = isGradient,
                onCheckedChange = onGradientToggle
            )
        }

        if (isGradient) {
            // 4 Switch Arah (Top, Bottom, Left, Right) — default 2 aktif, minimal 2 aktif
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EnjoyDirectionSwitchItem(
                        label = "Top",
                        checked = topEnabled,
                        enabled = !topEnabled || activeCount > 2,
                        primaryTint = primaryTint,
                        onCheckedChange = { onSideToggle(0, it) },
                        modifier = Modifier.weight(1f)
                    )
                    EnjoyDirectionSwitchItem(
                        label = "Bottom",
                        checked = bottomEnabled,
                        enabled = !bottomEnabled || activeCount > 2,
                        primaryTint = primaryTint,
                        onCheckedChange = { onSideToggle(1, it) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EnjoyDirectionSwitchItem(
                        label = "Left",
                        checked = leftEnabled,
                        enabled = !leftEnabled || activeCount > 2,
                        primaryTint = primaryTint,
                        onCheckedChange = { onSideToggle(2, it) },
                        modifier = Modifier.weight(1f)
                    )
                    EnjoyDirectionSwitchItem(
                        label = "Right",
                        checked = rightEnabled,
                        enabled = !rightEnabled || activeCount > 2,
                        primaryTint = primaryTint,
                        onCheckedChange = { onSideToggle(3, it) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Chip pemilih slot warna hanya untuk arah yang aktif
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sideLabels.forEachIndexed { idx, label ->
                    if (sideStates[idx]) {
                        FilterChip(
                            selected = activeSideIndex == idx,
                            onClick = { onSelectActiveSide(idx) },
                            label = {
                                Text(
                                    text = "$label Color",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnjoyDirectionSwitchItem(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    primaryTint: Color,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = primaryTint
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

private fun NextVisualConfig.homeStyleOrDefault(): String {
    return if (isNextLayout) "next_manager" else "default"
}

@Composable
private fun EnjoyOpacitySlider(
    icon: ImageVector,
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    modifier = Modifier.size(16.dp),
                    tint = iconTint
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EnjoyBorderThicknessSlider(
    valueDp: Float,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LineWeight,
                    contentDescription = "Border Thickness",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Border Thickness",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = String.format(Locale.US, "%.1f dp", valueDp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = valueDp,
            onValueChange = { raw ->
                val snapped = (raw * 10f).roundToInt() / 10f
                onValueChange(snapped.coerceIn(0.5f, 3.0f))
            },
            valueRange = 0.5f..3.0f,
            steps = 24,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EnjoyUiScaleSlider(
    scale: Float,
    onValueChange: (Float) -> Unit
) {
    var sliderValue by remember(scale) { mutableFloatStateOf(scale) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ZoomIn,
                    contentDescription = "UI Scale",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "UI Scale",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "${(sliderValue * 100f).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = { raw ->
                val snapped = (raw * 20f).roundToInt() / 20f
                sliderValue = snapped.coerceIn(0.8f, 1.2f)
            },
            onValueChangeFinished = {
                onValueChange(sliderValue)
            },
            valueRange = 0.8f..1.2f,
            steps = 7,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EnjoyCornerRadiusSlider(
    radiusDp: Float,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RoundedCorner,
                    contentDescription = "Corner Radius",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Corner Radius",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "${radiusDp.roundToInt()} dp",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = radiusDp,
            onValueChange = { raw ->
                onValueChange(raw.roundToInt().toFloat().coerceIn(0f, 33f))
            },
            valueRange = 0f..33f,
            steps = 32,
            modifier = Modifier.fillMaxWidth()
        )
    }
}