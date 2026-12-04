/*
 *  Enjoy - About & Customization Dialog
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.ui

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.edit
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private const val ENJOY_PREF_NAME = "settings"
private const val ENJOY_CUSTOM_BG_FILE = "enjoy_custom_bg.jpg"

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
            EnjoyContent()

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
    Dialog(onDismissRequest = { dismiss() }) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnjoyCustomizationSection() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(ENJOY_PREF_NAME, Context.MODE_PRIVATE)
    }
    val visualConfig = rememberNextVisualConfig()

    var homeStyle by remember {
        mutableStateOf(prefs.getString("home_style", "next_manager") ?: "next_manager")
    }
    var borderStyle by remember {
        mutableStateOf(prefs.getString("border_style", "default") ?: "default")
    }
    var bgMode by remember {
        mutableStateOf(prefs.getString("bg_mode", "default") ?: "default")
    }
    var wallpaperOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("wallpaper_opacity", 0.60f).coerceIn(0f, 1f))
    }
    var surfaceOpacity by remember {
        mutableFloatStateOf(prefs.getFloat("surface_opacity", 0.85f).coerceIn(0f, 1f))
    }

    // Sinkronisasi saat nilai preferensi (termasuk enable_amoled dari ikon launcher) berubah dari luar
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "home_style" -> homeStyle = sp.getString("home_style", "next_manager") ?: "next_manager"
                "border_style" -> borderStyle = sp.getString("border_style", "default") ?: "default"
                "bg_mode" -> bgMode = sp.getString("bg_mode", "default") ?: "default"
                "wallpaper_opacity" -> wallpaperOpacity = sp.getFloat("wallpaper_opacity", 0.60f).coerceIn(0f, 1f)
                "surface_opacity" -> surfaceOpacity = sp.getFloat("surface_opacity", 0.85f).coerceIn(0f, 1f)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyEnjoyBackgroundToInternal(context, uri)
            if (savedPath != null) {
                prefs.edit {
                    putString("custom_bg_path", savedPath)
                    putString("bg_mode", "image")
                }
                bgMode = "image"
            }
        }
    }

    val primaryTint = if (visualConfig.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTint = if (visualConfig.hasCustomBg) {
        Color.White.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Gaya Layout / Home Style
        EnjoyOptionLabel(
            icon = Icons.Filled.Dashboard,
            title = "Home Style",
            tint = secondaryTint
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "next_manager" to "Next Manager",
                "default" to "Default"
            ).forEach { (key, label) ->
                val selected = homeStyle == key
                FilterChip(
                    selected = selected,
                    onClick = {
                        homeStyle = key
                        prefs.edit { putString("home_style", key) }
                    },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        labelColor = primaryTint
                    )
                )
            }
        }

        // Gaya Border
        EnjoyOptionLabel(
            icon = Icons.Filled.BorderStyle,
            title = "Border Style",
            tint = secondaryTint
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "default" to "Default",
                "accent" to "Accent",
                "subtle" to "Subtle",
                "disable" to "Disable"
            ).forEach { (key, label) ->
                val selected = borderStyle == key
                FilterChip(
                    selected = selected,
                    onClick = {
                        borderStyle = key
                        prefs.edit { putString("border_style", key) }
                    },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        labelColor = primaryTint
                    )
                )
            }
        }

        // Mode Background (Default / Wallpaper / Custom Image)
        EnjoyOptionLabel(
            icon = Icons.Filled.Wallpaper,
            title = "Background Mode",
            tint = secondaryTint
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "default" to "Default",
                "wallpaper" to "Wallpaper",
                "image" to "Custom Image"
            ).forEach { (key, label) ->
                val selected = bgMode == key
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (key == "image") {
                            imagePicker.launch("image/*")
                        } else {
                            bgMode = key
                            prefs.edit { putString("bg_mode", key) }
                        }
                    },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        labelColor = primaryTint
                    )
                )
            }
        }

        if (bgMode == "image") {
            OutlinedButton(
                onClick = { imagePicker.launch("image/*") },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pick Background Image", fontWeight = FontWeight.Medium)
            }
        }

        // Slider Transparansi Wallpaper & Surface
        EnjoyOpacitySlider(
            icon = Icons.Filled.Wallpaper,
            title = "Wallpaper Dim / Opacity",
            value = wallpaperOpacity,
            onValueChange = { updated ->
                wallpaperOpacity = updated
                prefs.edit { putFloat("wallpaper_opacity", updated) }
            }
        )

        EnjoyOpacitySlider(
            icon = Icons.Filled.Opacity,
            title = "Surface Opacity",
            value = surfaceOpacity,
            onValueChange = { updated ->
                surfaceOpacity = updated
                prefs.edit { putFloat("surface_opacity", updated) }
            }
        )
    }
}

@Composable
private fun EnjoyOptionLabel(
    icon: ImageVector,
    title: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = tint
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

private fun NextVisualConfig.homeStyleOrDefault(): String {
    return if (isNextLayout) "next_manager" else "default"
}

private fun copyEnjoyBackgroundToInternal(context: Context, uri: Uri): String? {
    return runCatching {
        val outFile = File(context.filesDir, ENJOY_CUSTOM_BG_FILE)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        outFile.absolutePath
    }.getOrNull()
}

@Composable
private fun EnjoyOpacitySlider(
    icon: ImageVector,
    title: String,
    value: Float,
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
                    imageVector = icon,
                    contentDescription = title,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
