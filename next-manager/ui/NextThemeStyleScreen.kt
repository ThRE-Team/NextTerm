/*
 * NextThemeStyleScreen - KernelSU Next Theme sub-layout integrated with EnjoyTheme
 */
package com.rifsxd.ksunext.ui.screen

import android.content.Context
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.compose.dropUnlessResumed
import com.materialkolor.PaletteStyle
import com.rifsxd.ksunext.R
import com.rifsxd.ksunext.ui.LocalAmoledModeEnabled
import com.rifsxd.ksunext.ui.LocalNavBarEnabled
import com.rifsxd.ksunext.ui.LocalScrollState
import com.rifsxd.ksunext.ui.component.SectionTitle
import com.rifsxd.ksunext.ui.component.SwitchItem
import com.rifsxd.ksunext.ui.component.stackShape
import com.rifsxd.ksunext.ui.navigation.DestinationsNavigator
import com.rifsxd.ksunext.ui.rememberScrollConnection
import com.rifsxd.ksunext.ui.theme.ThemeMode
import com.rifsxd.ksunext.ui.theme.ThemeSettings
import com.rifsxd.ksunext.ui.theme.appFadeSpec
import com.rifsxd.ksunext.ui.theme.baseColorScheme
import com.rifsxd.ksunext.ui.theme.isAppInDarkTheme
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextTopBar
import id.thre.ui.NextTopBarStyle
import id.thre.ui.NextVisualConfig
import id.thre.ui.rememberNextBorder
import kotlin.math.roundToInt

private val NextBasicColors = listOf(
    0xFFE53935.toInt() to R.string.theme_color_red,
    0xFFFB8C00.toInt() to R.string.theme_color_orange,
    0xFFFDD835.toInt() to R.string.theme_color_yellow,
    0xFF43A047.toInt() to R.string.theme_color_green,
    0xFF00897B.toInt() to R.string.theme_color_teal,
    0xFF1E88E5.toInt() to R.string.theme_color_blue,
    0xFF8E24AA.toInt() to R.string.theme_color_purple,
    0xFFD81B60.toInt() to R.string.theme_color_pink,
)

private val NextWallpaperStyles = listOf(
    PaletteStyle.TonalSpot to R.string.palette_style_tonal_spot,
    PaletteStyle.Vibrant to R.string.palette_style_vibrant,
    PaletteStyle.Expressive to R.string.palette_style_expressive,
    PaletteStyle.Neutral to R.string.palette_style_neutral,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextThemeStyleScreen(navigator: DestinationsNavigator) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val scrollState = LocalScrollState.current
    val border = rememberNextBorder()
    val bottomBarScrollConnection = scrollState?.let {
        rememberScrollConnection(
            isScrollingDown = it.isScrollingDown,
            scrollOffset = it.scrollOffset,
            previousScrollOffset = it.previousScrollOffset,
            threshold = 30f
        )
    }
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    NextBackgroundBox { config ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                NextTopBar(
                    title = stringResource(R.string.theme),
                    style = NextTopBarStyle.SPLIT,
                    pillBorder = border,
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                    scrollBehavior = scrollBehavior
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .let { if (bottomBarScrollConnection != null) it.nestedScroll(bottomBarScrollConnection) else it }
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBarPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomePreview(Modifier.align(Alignment.CenterHorizontally))
                NextColorPicker(config = config, border = border)
                NextAppearanceOptions(config = config, border = border)
                NextPageScale(config = config, border = border)
            }
        }
    }
}

@Composable
private fun NextPageScale(
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val context = LocalContext.current
    val uiScale = ThemeSettings.uiScale
    var sliderValue by remember(uiScale) { mutableFloatStateOf(uiScale) }

    val cardBg = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.theme_scale))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = stackShape(isFirst = true, isLast = true),
            border = border,
            colors = CardDefaults.cardColors(containerColor = cardBg, contentColor = contentTint)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.theme_scale_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentTint,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(sliderValue * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentTint
                    )
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    onValueChangeFinished = {
                        ThemeSettings.updateUiScale(context, sliderValue)
                    },
                    valueRange = ThemeSettings.MIN_UI_SCALE..ThemeSettings.MAX_UI_SCALE,
                    steps = 7
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${(ThemeSettings.MIN_UI_SCALE * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint
                    )
                    Text(
                        text = "${(ThemeSettings.MAX_UI_SCALE * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = subTint
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun NextColorPicker(
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val context = LocalContext.current
    val hasWallpaperColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val seedColor = ThemeSettings.seedColor
    var showBasic by rememberSaveable { mutableStateOf(!hasWallpaperColors || seedColor != null) }

    val cardBg = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.theme_color))
        if (hasWallpaperColors) {
            NextConnectedOptions(
                labels = listOf(R.string.theme_wallpaper_colors, R.string.theme_basic_colors),
                selectedIndex = if (showBasic) 1 else 0,
                onSelect = { showBasic = it == 1 },
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = stackShape(isFirst = true, isLast = true),
            border = border,
            colors = CardDefaults.cardColors(containerColor = cardBg)
        ) {
            FlowRow(
                modifier = Modifier
                    .padding(16.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 4
            ) {
                if (!showBasic) {
                    NextWallpaperStyles.forEach { (style, name) ->
                        NextColorSwatch(
                            seedColor = null,
                            style = style,
                            label = stringResource(name),
                            selected = seedColor == null && ThemeSettings.paletteStyle == style,
                        ) { ThemeSettings.updateColors(context, null, style) }
                    }
                } else {
                    if (!hasWallpaperColors) {
                        NextColorSwatch(
                            seedColor = null,
                            style = PaletteStyle.TonalSpot,
                            label = stringResource(R.string.theme_color_default),
                            selected = seedColor == null,
                        ) { ThemeSettings.updateColors(context, null, PaletteStyle.TonalSpot) }
                    }
                    NextBasicColors.forEach { (color, name) ->
                        NextColorSwatch(
                            seedColor = color,
                            style = PaletteStyle.TonalSpot,
                            label = stringResource(name),
                            selected = seedColor == color,
                        ) { ThemeSettings.updateColors(context, color, PaletteStyle.TonalSpot) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextColorSwatch(
    seedColor: Int?,
    style: PaletteStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = baseColorScheme(seedColor, style, isAppInDarkTheme()) ?: MaterialTheme.colorScheme
    val ringColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label }
            .border(3.dp, ringColor, CircleShape)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        val primary by animateColorAsState(scheme.primary, appFadeSpec(), label = "nextSwatchPrimary")
        val secondary by animateColorAsState(scheme.secondaryContainer, appFadeSpec(), label = "nextSwatchSecondary")
        val tertiary by animateColorAsState(scheme.tertiary, appFadeSpec(), label = "nextSwatchTertiary")
        Canvas(Modifier.fillMaxSize()) {
            drawArc(primary, startAngle = 180f, sweepAngle = 180f, useCenter = true)
            drawArc(secondary, startAngle = 90f, sweepAngle = 90f, useCenter = true)
            drawArc(tertiary, startAngle = 0f, sweepAngle = 90f, useCenter = true)
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun NextAppearanceOptions(
    config: NextVisualConfig,
    border: BorderStroke?
) {
    val context = LocalContext.current
    val amoledMode = LocalAmoledModeEnabled.current
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var enableAmoled by remember { mutableStateOf(prefs.getBoolean("enable_amoled", false)) }
    val modes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)

    val cardBgChecked = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val cardBgUnchecked = if (config.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = config.surfaceOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val headlineTint = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.onSurface
    val supportingTint = if (config.hasCustomBg) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val iconTintChecked = if (config.hasCustomBg) Color.White else MaterialTheme.colorScheme.primary
    val iconTintUnchecked = if (config.hasCustomBg) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.theme_appearance))
        NextConnectedOptions(
            labels = listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark),
            selectedIndex = modes.indexOf(ThemeSettings.mode),
            onSelect = { ThemeSettings.updateMode(context, modes[it]) },
        )
        if (isAppInDarkTheme()) {
            val shape = stackShape(isFirst = true, isLast = true)
            Card(
                shape = shape,
                border = border,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                SwitchItem(
                    icon = Icons.Filled.Contrast,
                    title = stringResource(R.string.settings_amoled_mode),
                    summary = stringResource(R.string.settings_amoled_mode_summary),
                    checked = enableAmoled,
                    shape = shape,
                    colors = ListItemDefaults.colors(
                        containerColor = if (enableAmoled) cardBgChecked else cardBgUnchecked,
                        headlineColor = headlineTint,
                        supportingColor = supportingTint,
                        leadingIconColor = if (enableAmoled) iconTintChecked else iconTintUnchecked
                    )
                ) { checked ->
                    prefs.edit { putBoolean("enable_amoled", checked) }
                    amoledMode?.value = checked
                    enableAmoled = checked
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextConnectedOptions(labels: List<Int>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        labels.forEachIndexed { index, label ->
            ToggleButton(
                checked = index == selectedIndex,
                onCheckedChange = { onSelect(index) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
            ) {
                Text(stringResource(label), maxLines = 1)
            }
        }
    }
}