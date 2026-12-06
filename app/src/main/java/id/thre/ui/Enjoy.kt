/*
 * Enjoy - About & Customization Dialog
 * Copyright (C) 2026 ThRE Team
 */

package id.thre.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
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
import androidx.core.content.edit
import java.io.File
import kotlin.math.roundToInt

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
        cornerRadius = 20.dp,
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
                        shape = RoundedCornerShape(14.dp)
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

    var homeStyle by remember {
        mutableStateOf(prefs.getString("home_style", visualConfig.homeStyleOrDefault()) ?: "next_manager")
    }
    var backgroundMode by remember {
        mutableStateOf(prefs.getString("background_mode", "default") ?: "default")
    }
    var borderStyle by remember {
        mutableStateOf(prefs.getString("border_style", "default") ?: "default")
    }
    var wallpaperOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("wallpaper_opacity", 0.60f))
    }
    var surfaceOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("card_opacity", 0.75f))
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "home_style" -> homeStyle = sp.getString("home_style", "next_manager") ?: "next_manager"
                "background_mode" -> backgroundMode = sp.getString("background_mode", "default") ?: "default"
                "border_style" -> borderStyle = sp.getString("border_style", "default") ?: "default"
                "wallpaper_opacity" -> wallpaperOpacity = sp.getFloat("wallpaper_opacity", 0.60f)
                "card_opacity" -> surfaceOpacity = sp.getFloat("card_opacity", 0.75f)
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    "default" to "Default",
                    "wallpaper" to "System",
                    "image" to "Image"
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
                                    prefs.edit { putString("background_mode", "wallpaper") }
                                    backgroundMode = "wallpaper"
                                }
                                "image" -> {
                                    if (File(context.filesDir, "custom_wallpaper").exists()) {
                                        prefs.edit { putString("background_mode", "image") }
                                        backgroundMode = "image"
                                    } else {
                                        imagePickerLauncher.launch("image/*")
                                    }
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
                    shape = RoundedCornerShape(12.dp)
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val borderOptions = listOf(
                    "default" to "Default",
                    "accent" to "Accent",
                    "gradient" to "Gradient",
                    "disable" to "Disable"
                )
                borderOptions.forEach { (key, label) ->
                    FilterChip(
                        selected = borderStyle == key,
                        onClick = {
                            prefs.edit { putString("border_style", key) }
                            borderStyle = key
                        },
                        leadingIcon = null,
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (backgroundMode == "wallpaper" || backgroundMode == "image") {
                EnjoyOpacitySlider(
                    icon = Icons.Filled.Opacity,
                    title = if (backgroundMode == "wallpaper") "Wallpaper Opacity" else "Image Opacity",
                    value = wallpaperOpacity,
                    onValueChange = { value ->
                        wallpaperOpacity = value
                        prefs.edit { putFloat("wallpaper_opacity", value) }
                    }
                )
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
        }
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
