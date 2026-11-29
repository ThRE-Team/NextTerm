/*
 * NextTheme - Shared Visual Config, Background, Cards & Top Bars
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.graphics.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File

val ThreAccentMint = Color(0xFF4CE0B3)
val ThreAccentBlue = Color(0xFF6EA8FF)
val ThreAccentOrange = Color(0xFFFB923C)
val ThreTextPrimary = Color(0xFFE6EDF7)
val ThreTextSecondary = Color(0xFFC8CDD5)

private val NextGeminiPurple = Color(0xFF9B72CB)
private val NextGeminiPink = Color(0xFFD96570)

data class NextVisualConfig(
    val isNextLayout: Boolean = false,
    val backgroundMode: String = "default",
    val borderStyle: String = "default",
    val wallpaperVersion: Long = 0L,
    val wallpaperOpacity: Float = 0.60f,
    val surfaceOpacity: Float = 0.75f,
    val hasCustomBg: Boolean = false
)

@Composable
fun ThreAppsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = ThreAccentMint,
            secondary = ThreAccentBlue,
            background = Color(0xFF0E1116),
            surface = Color(0xFF14171C),
            surfaceContainer = Color(0xFF1A1F28),
            onBackground = ThreTextPrimary,
            onSurface = ThreTextPrimary,
            onSurfaceVariant = ThreTextSecondary
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0F766E),
            secondary = Color(0xFF2563EB),
            background = Color(0xFFF6F8FB),
            surface = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFEFF3F8),
            onBackground = Color(0xFF111827),
            onSurface = Color(0xFF111827),
            onSurfaceVariant = Color(0xFF4B5563)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
fun rememberNextVisualConfig(): NextVisualConfig {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var homeStyle by remember { mutableStateOf(prefs.getString("home_style", "default") ?: "default") }
    var bgMode by remember { mutableStateOf(prefs.getString("background_mode", "default") ?: "default") }
    var borderStyle by remember { mutableStateOf(prefs.getString("border_style", "default") ?: "default") }
    var wallpaperVersion by remember { mutableLongStateOf(prefs.getLong("wallpaper_version", 0L)) }
    var wallpaperOpacity by remember { mutableFloatStateOf(prefs.getFloat("wallpaper_opacity", 0.60f)) }
    var surfaceOpacity by remember { mutableFloatStateOf(prefs.getFloat("card_opacity", 0.75f)) }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "home_style" -> homeStyle = sp.getString("home_style", "default") ?: "default"
                "background_mode" -> bgMode = sp.getString("background_mode", "default") ?: "default"
                "border_style" -> borderStyle = sp.getString("border_style", "default") ?: "default"
                "wallpaper_version" -> wallpaperVersion = sp.getLong("wallpaper_version", 0L)
                "wallpaper_opacity" -> wallpaperOpacity = sp.getFloat("wallpaper_opacity", 0.60f)
                "card_opacity" -> surfaceOpacity = sp.getFloat("card_opacity", 0.75f)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val isNext = homeStyle == "next_manager"
    val hasCustomBg = isNext && when (bgMode) {
        "wallpaper" -> true
        "image" -> File(context.filesDir, "custom_wallpaper").exists()
        else -> false
    }

    return NextVisualConfig(
        isNextLayout = isNext,
        backgroundMode = if (isNext) bgMode else "default",
        borderStyle = borderStyle,
        wallpaperVersion = wallpaperVersion,
        wallpaperOpacity = wallpaperOpacity.coerceIn(0f, 1f),
        surfaceOpacity = if (hasCustomBg) surfaceOpacity.coerceIn(0f, 1f) else 1f,
        hasCustomBg = hasCustomBg
    )
}

@Composable
fun NextBackgroundBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(NextVisualConfig) -> Unit
) {
    val context = LocalContext.current
    val config = rememberNextVisualConfig()
    val activity = remember(context) { context.findHostActivity() }

    SideEffect {
        val window = activity?.window ?: return@SideEffect
        if (config.hasCustomBg && config.backgroundMode == "wallpaper") {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (config.hasCustomBg) {
            val bitmap = remember(config.backgroundMode, config.wallpaperVersion) {
                when (config.backgroundMode) {
                    "image" -> loadNextSampledWallpaper(File(context.filesDir, "custom_wallpaper"))
                    "wallpaper" -> loadSystemWallpaperBitmap(context)
                    else -> null
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
            val amoled = prefs.getBoolean("enable_amoled", false)
            val scrimBase = when {
                amoled && isSystemInDarkTheme() -> Color.Black
                isSystemInDarkTheme() -> Color(0xFF121212)
                else -> Color.White
            }
            val dimAlpha = 1f - config.wallpaperOpacity
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimBase.copy(alpha = dimAlpha))
            )
        }

        content(config)
    }
}

private fun loadNextSampledWallpaper(file: File, maxDim: Int = 2048): ImageBitmap? {
    if (!file.exists()) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun loadSystemWallpaperBitmap(context: Context, maxDim: Int = 2048): ImageBitmap? {
    return try {
        val wm = WallpaperManager.getInstance(context)
        val drawable = wm.drawable ?: return null
        val origW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
        val origH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 2400
        var scale = 1
        while (origW / scale > maxDim || origH / scale > maxDim) {
            scale *= 2
        }
        val w = (origW / scale).coerceAtLeast(1)
        val h = (origH / scale).coerceAtLeast(1)
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

@Composable
fun isNextHomeStyle(): Boolean {
    return rememberNextVisualConfig().isNextLayout
}

@Composable
fun rememberNextBorder(): BorderStroke? {
    val context = LocalContext.current
    val config = rememberNextVisualConfig()
    if (!config.isNextLayout) return null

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

    val isDynamicMonet = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val resolvedMode = when (config.borderStyle) {
        "accent", "gradient", "disable" -> config.borderStyle
        else -> when {
            config.hasCustomBg -> "gradient"
            amoledEnabled || isDynamicMonet -> "accent"
            else -> "disable"
        }
    }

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
            remember(brush) { BorderStroke(1.dp, brush) }
        }
        "accent" -> {
            remember(primaryColor) { BorderStroke(1.dp, primaryColor.copy(alpha = 0.80f)) }
        }
        else -> null
    }
}

@Composable
fun NextCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    border: BorderStroke? = rememberNextBorder(),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = if (rememberNextVisualConfig().hasCustomBg) Color.White else contentColorFor(containerColor),
    content: @Composable ColumnScope.() -> Unit
) {
    val config = rememberNextVisualConfig()
    val effectiveColor = if (config.hasCustomBg) {
        containerColor.copy(alpha = config.surfaceOpacity)
    } else {
        containerColor
    }
    Card(
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = effectiveColor,
            contentColor = contentColor
        ),
        border = border,
        modifier = modifier,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextSimpleTopBar(
    title: String,
    subtitle: String? = null,
    pillBorder: BorderStroke? = rememberNextBorder(),
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val config = rememberNextVisualConfig()
    val pillColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    val pillContentColor = if (config.hasCustomBg) Color.White else contentColorFor(MaterialTheme.colorScheme.surfaceContainer)

    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                Surface(
                    shape = CircleShape,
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
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        actions = {
            if (actions != null) {
                Surface(
                    shape = CircleShape,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextSearchTopBar(
    title: String,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onClearClick: () -> Unit,
    pillBorder: BorderStroke? = rememberNextBorder(),
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    dropdownContent: (@Composable RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val config = rememberNextVisualConfig()
    val pillColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    val pillContentColor = if (config.hasCustomBg) Color.White else contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
    var isSearching by remember { mutableStateOf(searchText.isNotEmpty()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearching) {
        if (isSearching) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    TopAppBar(
        title = {
            if (isSearching) {
                Surface(
                    shape = CircleShape,
                    color = pillColor,
                    contentColor = pillContentColor,
                    border = pillBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .padding(end = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = if (config.hasCustomBg) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = searchText,
                            onValueChange = onSearchTextChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                            decorationBox = { innerTextField ->
                                if (searchText.isEmpty()) {
                                    Text(
                                        text = stringResource(android.R.string.search_go),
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
                                    onClearClick()
                                } else {
                                    isSearching = false
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            if (onBack != null && !isSearching) {
                Surface(
                    shape = CircleShape,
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
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        actions = {
            if (!isSearching) {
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
                            onClick = { isSearching = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        actions?.invoke(this)
                        dropdownContent?.invoke(this)
                    }
                }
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
