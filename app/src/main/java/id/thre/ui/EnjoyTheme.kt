/*
 * EnjoyTheme - Shared Visual Config, System/AMOLED Theme, Background, Cards & Top Bars
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy

val ThreAccentMint = Color(0xFF4CE0B3)
val ThreAccentBlue = Color(0xFF8CC5E3)
val ThreAccentOrange = Color(0xFFFB923C)
val ThreTextPrimary = Color(0xFFE6EDF7)
val ThreTextSecondary = Color(0xFFB8C4D0)

private val NextGeminiPurple = Color(0xFF9B72CB)
private val NextGeminiPink = Color(0xFFD96570)

object EnjoyVisualState {
    var cardCornerDp by mutableFloatStateOf(20f)
}

data class NextVisualConfig(
    val isNextLayout: Boolean = false,
    val backgroundMode: String = "default",
    val borderStyle: String = "default",
    val borderWidthDp: Float = 1.0f,
    val cardCornerDp: Float = 20f,
    val wallpaperVersion: Long = 0L,
    val wallpaperOpacity: Float = 0.60f,
    val surfaceOpacity: Float = 0.75f,
    val hasCustomBg: Boolean = false,
    val isAmoled: Boolean = false,
    // Background solid & 4-direction gradient
    val bgColorSolid: Int = 0,
    val isBgGradient: Boolean = false,
    val bgGradTop: Boolean = true,
    val bgGradBottom: Boolean = true,
    val bgGradLeft: Boolean = false,
    val bgGradRight: Boolean = false,
    val bgColorTop: Int = 0,
    val bgColorBottom: Int = 0,
    val bgColorLeft: Int = 0,
    val bgColorRight: Int = 0,
    // Border solid & 4-direction gradient
    val borderColorSolid: Int = 0,
    val isBorderGradient: Boolean = false,
    val borderGradTop: Boolean = true,
    val borderGradBottom: Boolean = true,
    val borderGradLeft: Boolean = false,
    val borderGradRight: Boolean = false,
    val borderColorTop: Int = 0,
    val borderColorBottom: Int = 0,
    val borderColorLeft: Int = 0,
    val borderColorRight: Int = 0,
    // icon follow border color
    val iconFollowBorder: Boolean = false,
    // Synced with KernelSU Next ThemeSettings (SharedPreferences "settings")
    val themeMode: String = "SYSTEM",
    val isDarkTheme: Boolean = false,
    val seedColor: Int? = null,
    val paletteStyle: String = "TonalSpot",
    val uiScale: Float = 1f
)

/**
 * Membangun [Brush.linearGradient] berdasarkan 4 switch arah:
 * index 0 = Top, 1 = Bottom, 2 = Left, 3 = Right.
 */
fun buildEnjoyDirectionalBrush(
    topEnabled: Boolean,
    bottomEnabled: Boolean,
    leftEnabled: Boolean,
    rightEnabled: Boolean,
    colorTop: Color,
    colorBottom: Color,
    colorLeft: Color,
    colorRight: Color
): Brush {
    val activeEntries = buildList {
        if (topEnabled) add(0 to colorTop)
        if (bottomEnabled) add(1 to colorBottom)
        if (leftEnabled) add(2 to colorLeft)
        if (rightEnabled) add(3 to colorRight)
    }

    if (activeEntries.isEmpty()) {
        return Brush.verticalGradient(listOf(colorTop, colorBottom))
    }
    if (activeEntries.size == 1) {
        val c = activeEntries[0].second
        return Brush.verticalGradient(listOf(c, c))
    }

    if (activeEntries.size == 2) {
        val (firstIdx, firstColor) = activeEntries[0]
        val (secondIdx, secondColor) = activeEntries[1]
        val pair = setOf(firstIdx, secondIdx)

        return when (pair) {
            // Top + Bottom -> Vertikal
            setOf(0, 1) -> Brush.linearGradient(
                colors = listOf(colorTop, colorBottom),
                start = Offset(0f, 0f),
                end = Offset(0f, Float.POSITIVE_INFINITY)
            )
            // Left + Right -> Horizontal
            setOf(2, 3) -> Brush.linearGradient(
                colors = listOf(colorLeft, colorRight),
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, 0f)
            )
            // Top + Right -> Diagonal kiri-atas ke kanan-bawah
            setOf(0, 3) -> Brush.linearGradient(
                colors = listOf(colorTop, colorRight),
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
            // Top + Left -> Diagonal kanan-atas ke kiri-bawah
            setOf(0, 2) -> Brush.linearGradient(
                colors = listOf(colorTop, colorLeft),
                start = Offset(Float.POSITIVE_INFINITY, 0f),
                end = Offset(0f, Float.POSITIVE_INFINITY)
            )
            // Bottom + Right -> Diagonal kiri-bawah ke kanan-atas
            setOf(1, 3) -> Brush.linearGradient(
                colors = listOf(colorBottom, colorRight),
                start = Offset(0f, Float.POSITIVE_INFINITY),
                end = Offset(Float.POSITIVE_INFINITY, 0f)
            )
            // Bottom + Left -> Diagonal kanan-bawah ke kiri-atas
            setOf(1, 2) -> Brush.linearGradient(
                colors = listOf(colorBottom, colorLeft),
                start = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                end = Offset(0f, 0f)
            )
            else -> Brush.linearGradient(listOf(firstColor, secondColor))
        }
    }

    // Jika 3 atau 4 switch aktif, urutkan searah jarum jam: Top -> Right -> Bottom -> Left
    val clockwiseColors = buildList {
        if (topEnabled) add(colorTop)
        if (rightEnabled) add(colorRight)
        if (bottomEnabled) add(colorBottom)
        if (leftEnabled) add(colorLeft)
    }
    return Brush.linearGradient(
        colors = clockwiseColors,
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

private fun isDarkColorPalette(colors: List<Int>): Boolean {
    if (colors.isEmpty()) return true
    val avgLuminance = colors.map { AndroidColor.luminance(it) }.average()
    return avgLuminance < 0.55
}

private fun Color.enjoyBlend(other: Color, ratio: Float): Color {
    val inverse = 1f - ratio
    return Color(
        red = red * inverse + other.red * ratio,
        green = green * inverse + other.green * ratio,
        blue = blue * inverse + other.blue * ratio,
        alpha = alpha
    )
}

private fun ColorScheme.toEnjoyAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = surface.enjoyBlend(Color.Black, 0.5f),
    surfaceVariant = surfaceVariant.enjoyBlend(Color.Black, 0.5f),
    surfaceDim = surfaceDim.enjoyBlend(Color.Black, 0.5f),
    surfaceBright = surfaceBright.enjoyBlend(Color.Black, 0.5f),
    surfaceContainerLowest = surfaceContainerLowest.enjoyBlend(Color.Black, 0.5f),
    surfaceContainerLow = surfaceContainerLow.enjoyBlend(Color.Black, 0.5f),
    surfaceContainer = surfaceContainer.enjoyBlend(Color.Black, 0.5f),
    surfaceContainerHigh = surfaceContainerHigh.enjoyBlend(Color.Black, 0.5f),
    surfaceContainerHighest = surfaceContainerHighest.enjoyBlend(Color.Black, 0.5f),
    primaryContainer = primaryContainer.enjoyBlend(Color.Black, 0.5f),
    secondaryContainer = secondaryContainer.enjoyBlend(Color.Black, 0.5f),
    tertiaryContainer = tertiaryContainer.enjoyBlend(Color.Black, 0.5f),
    errorContainer = errorContainer.enjoyBlend(Color.Black, 0.5f)
)

private val EnjoyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Mengikuti key "theme_mode" milik ThemeSettings KernelSU Next ("SYSTEM", "LIGHT", "DARK").
 */
@Composable
fun isEnjoyInDarkTheme(): Boolean {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    var mode by remember(prefs) {
        mutableStateOf(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
    }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "theme_mode") {
                mode = sp.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return when (mode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
}

@Composable
fun rememberNextVisualConfig(): NextVisualConfig {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    val systemDark = isSystemInDarkTheme()

    fun readConfig(): NextVisualConfig {
        val homeStyle = prefs.getString("home_style", "next_manager") ?: "next_manager"
        val isNext = homeStyle == "next_manager"
        val bgMode = prefs.getString("background_mode", "default") ?: "default"
        val bStyle = prefs.getString("border_style", "default") ?: "default"
        val bWidth = prefs.getFloat("border_width", 1.0f).coerceIn(0.5f, 3.0f)
        val cRadius = prefs.getFloat("card_corner_radius", 20f).coerceIn(0f, 33f)
        EnjoyVisualState.cardCornerDp = cRadius
        val wVer = prefs.getLong("wallpaper_version", 0L)
        val wOpacity = prefs.getFloat("wallpaper_opacity", 0.60f).coerceIn(0f, 1f)
        val sOpacity = prefs.getFloat("card_opacity", 0.75f).coerceIn(0f, 1f)
        val themeMode = prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
        val resolvedDark = when (themeMode) {
            "LIGHT" -> false
            "DARK" -> true
            else -> systemDark
        }
        val seedColor = if (prefs.contains("theme_seed_color")) prefs.getInt("theme_seed_color", 0) else null
        val paletteStyle = prefs.getString("theme_palette_style", "TonalSpot") ?: "TonalSpot"
        val uiScale = prefs.getFloat("theme_ui_scale", 1f).coerceIn(0.8f, 1.2f)
        val amoled = resolvedDark && prefs.getBoolean("enable_amoled", false)

        val bgSolid = prefs.getInt("bg_color_solid", 0)
        val bgGrad = prefs.getBoolean("bg_gradient", false)
        val gTop = prefs.getBoolean("bg_grad_top", true)
        val gBottom = prefs.getBoolean("bg_grad_bottom", true)
        val gLeft = prefs.getBoolean("bg_grad_left", false)
        val gRight = prefs.getBoolean("bg_grad_right", false)
        val cTop = prefs.getInt("bg_color_top", 0)
        val cBottom = prefs.getInt("bg_color_bottom", 0)
        val cLeft = prefs.getInt("bg_color_left", 0)
        val cRight = prefs.getInt("bg_color_right", 0)

        val bSolid = prefs.getInt("border_color_solid", 0)
        val bGrad = prefs.getBoolean("border_gradient", false)
        val bgTop = prefs.getBoolean("border_grad_top", true)
        val bgBottom = prefs.getBoolean("border_grad_bottom", true)
        val bgLeft = prefs.getBoolean("border_grad_left", false)
        val bgRight = prefs.getBoolean("border_grad_right", false)
        val bcTop = prefs.getInt("border_color_top", 0)
        val bcBottom = prefs.getInt("border_color_bottom", 0)
        val bcLeft = prefs.getInt("border_color_left", 0)
        val bcRight = prefs.getInt("border_color_right", 0)
        val iconFollowBorder = prefs.getBoolean("icon_follow_border", false)

        val hasCustomImage = bgMode == "image" && File(context.filesDir, "custom_wallpaper").exists()
        val hasCustomColorBg = if (bgMode == "color") {
            val activeColors = if (bgGrad) {
                buildList {
                    if (gTop && cTop != 0) add(cTop)
                    if (gBottom && cBottom != 0) add(cBottom)
                    if (gLeft && cLeft != 0) add(cLeft)
                    if (gRight && cRight != 0) add(cRight)
                }
            } else {
                if (bgSolid != 0) listOf(bgSolid) else emptyList()
            }
            // Gunakan teks putih/transparan ketika warna latar gelap atau default
            activeColors.isEmpty() || isDarkColorPalette(activeColors)
        } else {
            false
        }

        val hasBg = isNext && (bgMode == "wallpaper" || bgMode == "fe" || hasCustomImage || hasCustomColorBg)

        return NextVisualConfig(
            isNextLayout = isNext,
            backgroundMode = bgMode,
            borderStyle = bStyle,
            borderWidthDp = bWidth,
            cardCornerDp = cRadius,
            wallpaperVersion = wVer,
            wallpaperOpacity = wOpacity,
            surfaceOpacity = sOpacity,
            hasCustomBg = hasBg,
            isAmoled = amoled,
            bgColorSolid = bgSolid,
            isBgGradient = bgGrad,
            bgGradTop = gTop,
            bgGradBottom = gBottom,
            bgGradLeft = gLeft,
            bgGradRight = gRight,
            bgColorTop = cTop,
            bgColorBottom = cBottom,
            bgColorLeft = cLeft,
            bgColorRight = cRight,
            borderColorSolid = bSolid,
            isBorderGradient = bGrad,
            borderGradTop = bgTop,
            borderGradBottom = bgBottom,
            borderGradLeft = bgLeft,
            borderGradRight = bgRight,
            borderColorTop = bcTop,
            borderColorBottom = bcBottom,
            borderColorLeft = bcLeft,
            borderColorRight = bcRight,
            iconFollowBorder = iconFollowBorder,
            themeMode = themeMode,
            isDarkTheme = resolvedDark,
            seedColor = seedColor,
            paletteStyle = paletteStyle,
            uiScale = uiScale
        )
    }

    var config by remember(systemDark) { mutableStateOf(readConfig()) }

    DisposableEffect(prefs, systemDark) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            config = readConfig()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    return config
}

@Composable
fun EnjoyTheme(
    darkTheme: Boolean = isEnjoyInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val visualConfig = rememberNextVisualConfig()
    val useAmoled = darkTheme && visualConfig.isAmoled
    val seedColor = visualConfig.seedColor?.let { Color(it) }

    val baseColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> {
            darkColorScheme(
                primary = seedColor ?: Color(0xFF8CC5E3),
                onPrimary = Color(0xFF0A2536),
                primaryContainer = seedColor?.enjoyBlend(Color(0xFF0B1218), 0.7f) ?: Color(0xFF1F3A4D),
                onPrimaryContainer = Color(0xFFD2ECFA),
                secondary = ThreAccentMint,
                background = Color(0xFF0B1218),
                surface = Color(0xFF0B1218),
                surfaceContainer = Color(0xFF131C24),
                surfaceContainerHigh = Color(0xFF1A2530),
                outline = Color(0xFF6E7D8C),
                outlineVariant = Color(0xFF33414F),
                onBackground = ThreTextPrimary,
                onSurface = ThreTextPrimary,
                onSurfaceVariant = ThreTextSecondary
            )
        }
        else -> {
            lightColorScheme(
                primary = seedColor ?: Color(0xFF1D5E80),
                onPrimary = Color.White,
                primaryContainer = seedColor?.enjoyBlend(Color.White, 0.75f) ?: Color(0xFFD2ECFA),
                onPrimaryContainer = Color(0xFF082230),
                secondary = Color(0xFF0F766E),
                background = Color(0xFFF5F8FB),
                surface = Color(0xFFF5F8FB),
                surfaceContainer = Color(0xFFEAF0F6),
                surfaceContainerHigh = Color(0xFFDFE8F0),
                onBackground = Color(0xFF101820),
                onSurface = Color(0xFF101820),
                onSurfaceVariant = Color(0xFF475569)
            )
        }
    }

    val seededColorScheme = if (seedColor != null && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        baseColorScheme.copy(
            primary = seedColor,
            primaryContainer = seedColor.enjoyBlend(
                if (darkTheme) Color.Black else Color.White,
                if (darkTheme) 0.7f else 0.75f
            )
        )
    } else {
        baseColorScheme
    }

    val finalColorScheme = if (useAmoled) {
        seededColorScheme.toEnjoyAmoled()
    } else {
        seededColorScheme
    }

    val resolvedBorderMode = when (visualConfig.borderStyle) {
        "accent", "gradient", "color", "disable" -> visualConfig.borderStyle
        else -> if (visualConfig.hasCustomBg) "gradient" else "accent"
    }

    val themedColorScheme = if (visualConfig.iconFollowBorder) {
        val borderPrimary = when (resolvedBorderMode) {
            "color" -> when {
                !visualConfig.isBorderGradient && visualConfig.borderColorSolid != 0 ->
                    Color(visualConfig.borderColorSolid)
                visualConfig.isBorderGradient && visualConfig.borderColorTop != 0 ->
                    Color(visualConfig.borderColorTop)
                visualConfig.isBorderGradient && visualConfig.borderColorLeft != 0 ->
                    Color(visualConfig.borderColorLeft)
                else -> finalColorScheme.primary
            }
            "gradient" -> finalColorScheme.primary
            else -> finalColorScheme.primary
        }
        finalColorScheme.copy(primary = borderPrimary)
    } else {
        finalColorScheme
    }

    val density = LocalDensity.current
    val scaledDensity = remember(density, visualConfig.uiScale) {
        Density(
            density = density.density * visualConfig.uiScale,
            fontScale = density.fontScale
        )
    }

    val resolvedShapes = remember(visualConfig.cardCornerDp) {
        if (visualConfig.cardCornerDp == 20f) {
            EnjoyShapes
        } else {
            val r = visualConfig.cardCornerDp
            Shapes(
                extraSmall = RoundedCornerShape((r * 0.25f).coerceIn(0f, 33f).dp),
                small = RoundedCornerShape((r * 0.5f).coerceIn(0f, 33f).dp),
                medium = RoundedCornerShape((r * 0.8f).coerceIn(0f, 33f).dp),
                large = RoundedCornerShape(r.coerceIn(0f, 33f).dp),
                extraLarge = RoundedCornerShape((r * 1.2f).coerceIn(0f, 33f).dp)
            )
        }
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = themedColorScheme,
            shapes = resolvedShapes,
            content = content
        )
    }
}

@Composable
fun isNextHomeStyle(): Boolean {
    return rememberNextVisualConfig().isNextLayout
}

@Composable
fun rememberNextBorder(): BorderStroke? {
    val config = rememberNextVisualConfig()
    if (!config.isNextLayout) return null

    val isDynamicMonet = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val resolvedMode = when (config.borderStyle) {
        "accent", "gradient", "color", "disable" -> config.borderStyle
        else -> when {
            config.hasCustomBg -> "gradient"
            config.isAmoled || isDynamicMonet -> "accent"
            else -> "accent"
        }
    }

    if (resolvedMode == "disable") return null

    val strokeWidth = config.borderWidthDp.dp
    val primaryColor = MaterialTheme.colorScheme.primary

    return when (resolvedMode) {
        "gradient" -> {
            val brush = remember(primaryColor) {
                Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.75f),
                        NextGeminiPurple.copy(alpha = 0.75f),
                        NextGeminiPink.copy(alpha = 0.65f)
                    )
                )
            }
            remember(brush, strokeWidth) { BorderStroke(strokeWidth, brush) }
        }
        "color" -> {
            if (config.isBorderGradient) {
                val cTop = if (config.borderColorTop != 0) Color(config.borderColorTop) else ThreAccentMint
                val cBottom = if (config.borderColorBottom != 0) Color(config.borderColorBottom) else NextGeminiPurple
                val cLeft = if (config.borderColorLeft != 0) Color(config.borderColorLeft) else ThreAccentBlue
                val cRight = if (config.borderColorRight != 0) Color(config.borderColorRight) else NextGeminiPink

                val brush = remember(
                    config.borderGradTop,
                    config.borderGradBottom,
                    config.borderGradLeft,
                    config.borderGradRight,
                    cTop,
                    cBottom,
                    cLeft,
                    cRight
                ) {
                    buildEnjoyDirectionalBrush(
                        topEnabled = config.borderGradTop,
                        bottomEnabled = config.borderGradBottom,
                        leftEnabled = config.borderGradLeft,
                        rightEnabled = config.borderGradRight,
                        colorTop = cTop,
                        colorBottom = cBottom,
                        colorLeft = cLeft,
                        colorRight = cRight
                    )
                }
                remember(brush, strokeWidth) { BorderStroke(strokeWidth, brush) }
            } else {
                val solidColor = if (config.borderColorSolid != 0) {
                    Color(config.borderColorSolid)
                } else {
                    primaryColor.copy(alpha = 0.75f)
                }
                remember(solidColor, strokeWidth) { BorderStroke(strokeWidth, solidColor) }
            }
        }
        "accent" -> {
            remember(primaryColor, strokeWidth) {
                BorderStroke(strokeWidth, primaryColor.copy(alpha = 0.75f))
            }
        }
        else -> null
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun NextBackgroundBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(NextVisualConfig) -> Unit
) {
    val context = LocalContext.current
    val config = rememberNextVisualConfig()

    // Sinkronkan window wallpaper flag saat mode wallpaper aktif
    DisposableEffect(context, config.isNextLayout, config.backgroundMode) {
        val activity = context.findActivity()
        val window = activity?.window
        if (window != null) {
            if (config.isNextLayout && config.backgroundMode == "wallpaper") {
                window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            }
        }
        onDispose { }
    }

    val customImageBitmap: ImageBitmap? = remember(config.backgroundMode, config.wallpaperVersion) {
        if (config.backgroundMode == "image") {
            val file = File(context.filesDir, "custom_wallpaper")
            if (file.exists()) {
                runCatching {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                }.getOrNull()
            } else {
                null
            }
        } else {
            null
        }
    }

    val feImageBitmap: ImageBitmap? = remember(config.backgroundMode) {
        if (config.backgroundMode == "fe") {
            val resId = context.resources.getIdentifier("n_manager", "drawable", context.packageName)
            if (resId != 0) {
                runCatching {
                    BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
                }.getOrNull()
            } else {
                null
            }
        } else {
            null
        }
    }

    val systemWallpaperBitmap: ImageBitmap? = remember(config.backgroundMode) {
        if (config.backgroundMode == "wallpaper") {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                val drawable = wm.drawable
                if (drawable != null) {
                    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
                    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 2400
                    val bmp = android.graphics.Bitmap.createBitmap(
                        w.coerceAtMost(1440),
                        h.coerceAtMost(3200),
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bmp.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        } else {
            null
        }
    }

    val colorBgModifier = if (config.isNextLayout && config.backgroundMode == "color") {
        if (config.isBgGradient) {
            val cTop = if (config.bgColorTop != 0) Color(config.bgColorTop) else Color(0xFF0F2027)
            val cBottom = if (config.bgColorBottom != 0) Color(config.bgColorBottom) else Color(0xFF2C5364)
            val cLeft = if (config.bgColorLeft != 0) Color(config.bgColorLeft) else Color(0xFF1A1A2E)
            val cRight = if (config.bgColorRight != 0) Color(config.bgColorRight) else Color(0xFF1B4332)

            val brush = remember(
                config.bgGradTop,
                config.bgGradBottom,
                config.bgGradLeft,
                config.bgGradRight,
                cTop,
                cBottom,
                cLeft,
                cRight
            ) {
                buildEnjoyDirectionalBrush(
                    topEnabled = config.bgGradTop,
                    bottomEnabled = config.bgGradBottom,
                    leftEnabled = config.bgGradLeft,
                    rightEnabled = config.bgGradRight,
                    colorTop = cTop,
                    colorBottom = cBottom,
                    colorLeft = cLeft,
                    colorRight = cRight
                )
            }
            Modifier.background(brush)
        } else {
            val solidColor = if (config.bgColorSolid != 0) {
                Color(config.bgColorSolid)
            } else {
                MaterialTheme.colorScheme.background
            }
            Modifier.background(solidColor)
        }
    } else if (config.isNextLayout && config.backgroundMode == "wallpaper") {
        Modifier
    } else {
        Modifier.background(MaterialTheme.colorScheme.background)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(colorBgModifier)
    ) {
        if (config.isNextLayout && (config.backgroundMode == "image" || config.backgroundMode == "wallpaper" || config.backgroundMode == "fe")) {
            val activeBitmap = when (config.backgroundMode) {
                "image" -> customImageBitmap
                "fe" -> feImageBitmap
                else -> systemWallpaperBitmap
            }

            if (activeBitmap != null) {
                Image(
                    bitmap = activeBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Lapisan scrim penutup agar Wallpaper Opacity 0%..100% meredupkan wallpaper dengan benar
            // (termasuk saat FLAG_SHOW_WALLPAPER aktif di belakang window)
            val scrimBase = when {
                config.isAmoled -> Color.Black
                config.isDarkTheme -> Color(0xFF0B1218)
                else -> MaterialTheme.colorScheme.background
            }
            val dimAlpha = (1f - config.wallpaperOpacity).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimBase.copy(alpha = dimAlpha))
            )
        }

        content(config)
    }
}

fun nextBarShape(cardCornerDp: Float): Shape {
    return if (cardCornerDp == 20f) {
        CircleShape
    } else {
        RoundedCornerShape(cardCornerDp.coerceIn(0f, 33f).dp)
    }
}

@Composable
fun rememberNextCornerRadius(defaultDp: Dp = 20.dp): Dp {
    val config = rememberNextVisualConfig()
    return if (config.cardCornerDp == 20f) defaultDp else config.cardCornerDp.dp
}

@Composable
fun NextCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    border: BorderStroke? = rememberNextBorder(),
    containerColor: Color? = null,
    contentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val config = rememberNextVisualConfig()
    val shape = RoundedCornerShape(if (cornerRadius == null || cornerRadius == 20.dp) config.cardCornerDp.dp else cornerRadius)
    val resolvedContainerColor = containerColor ?: if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    // Pertahankan warna teks tetap putih saat custom background aktif
    val resolvedContentColor = contentColor ?: if (config.hasCustomBg) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = resolvedContainerColor,
            contentColor = resolvedContentColor,
            border = border
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = resolvedContainerColor,
            contentColor = resolvedContentColor,
            border = border
        ) {
            Column(content = content)
        }
    }
}

enum class NextTopBarStyle {
    /** Satu kapsul penuh menyatukan tombol kembali, judul, dan aksi */
    UNIFIED,
    /** Terpisah: kapsul back di kiri, judul polos di tengah, kapsul aksi di kanan */
    SPLIT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    style: NextTopBarStyle = NextTopBarStyle.UNIFIED,
    pillBorder: BorderStroke? = rememberNextBorder(),
    onBack: (() -> Unit)? = null,
    searchText: String = "",
    onSearchTextChange: ((String) -> Unit)? = null,
    onClearClick: (() -> Unit)? = null,
    searchPlaceholder: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    dropdownContent: (@Composable RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val config = rememberNextVisualConfig()
    val hasSearch = onSearchTextChange != null
    var isSearching by remember(hasSearch) {
        mutableStateOf(hasSearch && searchText.isNotEmpty())
    }
    val focusRequester = remember { FocusRequester() }

    val contentTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(isSearching) {
        if (isSearching && hasSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    @Composable
    fun SearchInputRow(rowModifier: Modifier = Modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = rowModifier
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = subTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = searchText,
                onValueChange = { onSearchTextChange?.invoke(it) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = contentTint),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    if (searchText.isEmpty()) {
                        Text(
                            text = searchPlaceholder ?: stringResource(android.R.string.search_go),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (config.hasCustomBg) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            )
            IconButton(
                onClick = {
                    if (searchText.isNotEmpty()) {
                        onClearClick?.invoke() ?: onSearchTextChange?.invoke("")
                    } else {
                        isSearching = false
                    }
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close search",
                    tint = contentTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    when (style) {
        NextTopBarStyle.UNIFIED -> {
            val pillColor = if (config.hasCustomBg) {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }

            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = nextBarShape(config.cardCornerDp),
                color = pillColor,
                contentColor = contentTint,
                border = pillBorder
            ) {
                if (isSearching && hasSearch) {
                    SearchInputRow(
                        rowModifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .padding(horizontal = 14.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = contentTint
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (hasSearch) {
                                IconButton(
                                    onClick = { isSearching = true },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = "Search",
                                        tint = contentTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            actions?.invoke(this)
                            dropdownContent?.invoke(this)
                        }
                    }
                }
            }
        }

        NextTopBarStyle.SPLIT -> {
            val pillColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
            val pillContentColor = if (config.hasCustomBg) Color.White else contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
            val hasRightContent = hasSearch || actions != null || dropdownContent != null

            TopAppBar(
                modifier = modifier,
                title = {
                    if (isSearching && hasSearch) {
                        Surface(
                            shape = nextBarShape(config.cardCornerDp),
                            color = pillColor,
                            contentColor = pillContentColor,
                            border = pillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .padding(end = 8.dp)
                        ) {
                            SearchInputRow(
                                rowModifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    } else {
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = contentTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null && !isSearching) {
                        Surface(
                            shape = nextBarShape(config.cardCornerDp),
                            color = pillColor,
                            contentColor = pillContentColor,
                            border = pillBorder,
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (!isSearching && hasRightContent) {
                        Surface(
                            shape = nextBarShape(config.cardCornerDp),
                            color = pillColor,
                            contentColor = pillContentColor,
                            border = pillBorder,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                if (hasSearch) {
                                    IconButton(
                                        onClick = { isSearching = true },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "Search",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                actions?.invoke(this)
                                dropdownContent?.invoke(this)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = contentTint
                ),
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextSimpleTopBar(
    title: String,
    subtitle: String? = null,
    pillBorder: BorderStroke? = rememberNextBorder(),
    onBack: (() -> Unit)? = null,
    searchText: String = "",
    onSearchTextChange: ((String) -> Unit)? = null,
    onClearClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    NextTopBar(
        title = title,
        subtitle = subtitle,
        style = NextTopBarStyle.UNIFIED,
        pillBorder = pillBorder,
        onBack = onBack,
        searchText = searchText,
        onSearchTextChange = onSearchTextChange,
        onClearClick = onClearClick,
        actions = actions
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextSearchTopBar(
    title: String,
    subtitle: String? = null,
    searchText: String = "",
    onSearchTextChange: ((String) -> Unit)? = null,
    onClearClick: (() -> Unit)? = null,
    pillBorder: BorderStroke? = rememberNextBorder(),
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    dropdownContent: (@Composable RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    NextTopBar(
        title = title,
        subtitle = subtitle,
        style = NextTopBarStyle.SPLIT,
        pillBorder = pillBorder,
        onBack = onBack,
        searchText = searchText,
        onSearchTextChange = onSearchTextChange,
        onClearClick = onClearClick,
        actions = actions,
        dropdownContent = dropdownContent,
        scrollBehavior = scrollBehavior
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextHomeTopBar(
    title: String,
    subtitle: String? = null,
    pillBorder: BorderStroke? = rememberNextBorder(),
    spinLogoOnClick: Boolean = false,
    toggleIconColorOnClick: Boolean = false,
    onTitleClick: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    logo: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val config = rememberNextVisualConfig()
    val contentTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (config.hasCustomBg) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    val pillContentColor = if (config.hasCustomBg) Color.White else contentColorFor(MaterialTheme.colorScheme.surfaceContainer)

    var isSpinning by remember { mutableStateOf(false) }
    var rotationTarget by remember { mutableStateOf(0f) }
    val rotation by animateFloatAsState(
        targetValue = rotationTarget,
        animationSpec = tween(
            durationMillis = 1400,
            easing = FastOutSlowInEasing
        ),
        finishedListener = { isSpinning = false },
        label = "nextLogoSpin"
    )

    val isTitleClickable = spinLogoOnClick || toggleIconColorOnClick || onTitleClick != null

    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }

    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = if (isTitleClickable) {
                    Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        if (spinLogoOnClick && !isSpinning) {
                            isSpinning = true
                            rotationTarget += 360f * 6
                        }
                        if (toggleIconColorOnClick) {
                            prefs.edit()
                                .putBoolean("icon_follow_border", !config.iconFollowBorder)
                                .apply()
                        }
                        onTitleClick?.invoke()
                    }
                } else {
                    Modifier
                }
            ) {
                if (logo != null) {
                    Box(
                        modifier = if (spinLogoOnClick) {
                            Modifier.graphicsLayer { rotationZ = rotation }
                        } else {
                            Modifier
                        }
                    ) {
                        logo()
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = subTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        actions = {
            Surface(
                shape = nextBarShape(config.cardCornerDp),
                color = pillColor,
                contentColor = pillContentColor,
                border = pillBorder,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 2.dp),
                    content = actions
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent
        ),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        scrollBehavior = scrollBehavior
    )
}

@Composable
fun FELogo(
    modifier: Modifier = Modifier.size(44.dp),
    border: BorderStroke? = rememberNextBorder()
) {
    val config = rememberNextVisualConfig()
    val cardBgColor = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val accentColor = MaterialTheme.colorScheme.primary
    val borderBrush = border?.brush ?: SolidColor(accentColor.copy(alpha = 0.6f))
    val iconBrush = if (config.iconFollowBorder && border != null) {
        border.brush
    } else {
        SolidColor(accentColor)
    }

    Canvas(modifier = modifier) {
        val s = size.minDimension / 154f
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun px(x: Float) = (x - 120f) * s + cx
        fun py(y: Float) = (y - 120f) * s + cy
        fun pt(x: Float, y: Float) = Offset(px(x), py(y))

        // 1. Outer Hex-Shield Frame (Bg + Border)
        val hexPath = Path().apply {
            moveTo(px(120f), py(48f))
            lineTo(px(180f), py(82f))
            lineTo(px(180f), py(158f))
            lineTo(px(120f), py(192f))
            lineTo(px(60f), py(158f))
            lineTo(px(60f), py(82f))
            close()
        }
        drawPath(path = hexPath, color = cardBgColor)
        drawPath(
            path = hexPath,
            brush = borderBrush,
            style = Stroke(width = 6f * s, join = StrokeJoin.Round)
        )

        // 2. Inner Split Divider
        drawLine(
            brush = iconBrush,
            start = pt(125f, 72f),
            end = pt(125f, 168f),
            strokeWidth = 3.5f * s,
            alpha = 0.30f
        )

        // 3. Left Pane: Root Hash '#'
        val hashStroke = 6f * s
        drawLine(iconBrush, pt(88f, 94f), pt(82f, 146f), hashStroke, StrokeCap.Round)
        drawLine(iconBrush, pt(106f, 94f), pt(100f, 146f), hashStroke, StrokeCap.Round)
        drawLine(iconBrush, pt(74f, 112f), pt(114f, 112f), hashStroke, StrokeCap.Round)
        drawLine(iconBrush, pt(72f, 128f), pt(112f, 128f), hashStroke, StrokeCap.Round)

        // 4. Right Pane: 3 Layered Stack Bars
        val barStroke = 5.5f * s
        drawLine(iconBrush, pt(137f, 98f), pt(164f, 98f), barStroke, StrokeCap.Round)
        drawLine(iconBrush, pt(137f, 120f), pt(164f, 120f), barStroke, StrokeCap.Round, alpha = 0.80f)
        drawLine(iconBrush, pt(137f, 142f), pt(155f, 142f), barStroke, StrokeCap.Round)
    }
}

@Composable
fun FELogoClassic(
    modifier: Modifier = Modifier.size(44.dp)
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 154f
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun px(x: Float) = (x - 120f) * s + cx
        fun py(y: Float) = (y - 120f) * s + cy
        fun pt(x: Float, y: Float) = Offset(px(x), py(y))

        // 1. Outer Hex-Shield Frame (Bg hitam & stroke biru asli)
        val hexPath = Path().apply {
            moveTo(px(120f), py(48f))
            lineTo(px(180f), py(82f))
            lineTo(px(180f), py(158f))
            lineTo(px(120f), py(192f))
            lineTo(px(60f), py(158f))
            lineTo(px(60f), py(82f))
            close()
        }
        drawPath(path = hexPath, color = Color(0xFF101318))
        drawPath(
            path = hexPath,
            color = Color(0xFF3B82F6),
            style = Stroke(width = 6f * s, join = StrokeJoin.Round)
        )

        // 2. Inner Split Divider
        drawLine(
            color = Color(0x4D6EA8FF),
            start = pt(125f, 72f),
            end = pt(125f, 168f),
            strokeWidth = 3.5f * s
        )

        // 3. Left Pane: Root Hash '#' (Merah)
        val hashStroke = 6f * s
        val redColor = Color(0xFFF01E1E)
        drawLine(redColor, pt(88f, 94f), pt(82f, 146f), hashStroke, StrokeCap.Round)
        drawLine(redColor, pt(106f, 94f), pt(100f, 146f), hashStroke, StrokeCap.Round)
        drawLine(redColor, pt(74f, 112f), pt(114f, 112f), hashStroke, StrokeCap.Round)
        drawLine(redColor, pt(72f, 128f), pt(112f, 128f), hashStroke, StrokeCap.Round)

        // 4. Right Pane: 3 Layered Stack Bars (Mint & Biru)
        val barStroke = 5.5f * s
        val mintColor = Color(0xFF4CE0B3)
        val blueColor = Color(0xFF6EA8FF)
        drawLine(mintColor, pt(137f, 98f), pt(164f, 98f), barStroke, StrokeCap.Round)
        drawLine(blueColor, pt(137f, 120f), pt(164f, 120f), barStroke, StrokeCap.Round)
        drawLine(mintColor, pt(137f, 142f), pt(155f, 142f), barStroke, StrokeCap.Round)
    }
}

@Composable
fun FELogoDual(
    modifier: Modifier = Modifier.size(44.dp),
    border: BorderStroke? = rememberNextBorder()
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    var useBorderLogo by remember {
        mutableStateOf(prefs.getBoolean("fe_logo_dual_themed", false))
    }

    var isSpinning by remember { mutableStateOf(false) }
    var rotationTarget by remember { mutableStateOf(0f) }
    val rotation by animateFloatAsState(
        targetValue = rotationTarget,
        animationSpec = tween(
            durationMillis = 1400,
            easing = FastOutSlowInEasing
        ),
        finishedListener = { isSpinning = false },
        label = "feLogoDualSpin"
    )

    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                if (!isSpinning) {
                    isSpinning = true
                    rotationTarget += 360f * 6
                }
                val next = !useBorderLogo
                useBorderLogo = next
                prefs.edit().putBoolean("fe_logo_dual_themed", next).apply()
            }
    ) {
        if (useBorderLogo) {
            FELogo(modifier = Modifier.matchParentSize(), border = border)
        } else {
            FELogoClassic(modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
fun rememberNextIconColor(): Color {
    val config = rememberNextVisualConfig()
    val primaryColor = MaterialTheme.colorScheme.primary
    if (!config.iconFollowBorder) return primaryColor

    return when (config.borderStyle) {
        "color" -> when {
            !config.isBorderGradient && config.borderColorSolid != 0 -> Color(config.borderColorSolid)
            config.isBorderGradient && config.borderColorTop != 0 -> Color(config.borderColorTop)
            config.isBorderGradient && config.borderColorLeft != 0 -> Color(config.borderColorLeft)
            else -> primaryColor
        }
        "gradient" -> primaryColor
        else -> primaryColor
    }
}

@Composable
fun Modifier.enjoyIconBrush(border: BorderStroke? = rememberNextBorder()): Modifier {
    val config = rememberNextVisualConfig()
    if (!config.iconFollowBorder || border == null) return this

    return this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            drawRect(brush = border.brush, blendMode = BlendMode.SrcIn)
        }
}