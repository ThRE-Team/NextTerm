/*
 * Kieboard - Keyboard Settings Activity & EnjoyUI Screen for ThRE Ecosystem
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.thre.ui.EnjoyTheme
import id.thre.ui.EnjoyColorPickerField 
import id.thre.ui.formatEnjoyHexColor
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSearchTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlin.math.roundToInt

class Kieboard : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            EnjoyTheme {
                BackHandler { finish() }
                KieboardScreen(onBack = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KieboardScreen(
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(context) { KieboardPrefs(context) }

    val cardBorder = rememberNextBorder()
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

    // IME Status (auto-refreshes when returning from Android IME settings)
    var isImeEnabled by remember { mutableStateOf(checkKieboardEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(checkKieboardSelected(context)) }
    var testInputText by remember { mutableStateOf("") }

    // Key Borders & Keycap Opacity
    var keyBorderMode by remember {
        mutableStateOf(
            when (prefs.keyBorderMode) {
                KieboardPrefs.BORDER_KIEBOARD -> KieboardPrefs.BORDER_KIEBOARD
                KieboardPrefs.BORDER_ENJOY -> KieboardPrefs.BORDER_ENJOY
                else -> KieboardPrefs.BORDER_DISABLE
            }
        )
    }
    var enjoyKeyOpacity by remember { mutableFloatStateOf(prefs.enjoyKeyOpacity) }

    // Background Mode & Custom Background Color (Solid / 2-Color Gradient)
    var backgroundMode by remember { mutableStateOf(prefs.backgroundMode) }
    var customBgColor1 by remember { mutableIntStateOf(prefs.customBgColor1) }
    var customBgColor2 by remember { mutableIntStateOf(prefs.customBgColor2) }
    var isBgGradient by remember { mutableStateOf(prefs.isBgGradientEnabled) }
    var activeBgColorSlot by remember { mutableIntStateOf(0) }

    // Custom Font Color
    var customFontColor by remember { mutableIntStateOf(prefs.customFontColor) }

    // Dimensions, Radius & Bottom Offset
    var topCornerRadius by remember { mutableIntStateOf(prefs.topCornerRadius) }
    var keyBorderRadius by remember { mutableIntStateOf(prefs.keyBorderRadius) }
    var heightScale by remember { mutableIntStateOf(prefs.heightScale) }
    var bottomOffsetDp by remember { mutableIntStateOf(prefs.bottomOffsetDp) }

    // Layout & Key Features
    var extraKeysEnabled by remember { mutableStateOf(prefs.isExtraKeysEnabled) }
    var numberRowEnabled by remember { mutableStateOf(prefs.isNumberRowEnabled) }
    var overrideNumRowEnabled by remember { mutableStateOf(prefs.isOverrideNumberRowEnabled) }
    var customNumRowText by remember { mutableStateOf(prefs.customNumberRowItems) }
    var showHintsEnabled by remember { mutableStateOf(prefs.isShowHintsEnabled) }
    var spaceTrackpadEnabled by remember { mutableStateOf(prefs.isSpaceTrackpadEnabled) }
    var spaceTextEnabled by remember { mutableStateOf(prefs.isSpaceTextEnabled) }
    var spaceCustomText by remember { mutableStateOf(prefs.spaceText) }

    // Tap Feedback
    var vibrateEnabled by remember { mutableStateOf(prefs.isVibrateEnabled) }
    var popupEnabled by remember { mutableStateOf(prefs.isPopupEnabled) }

    val bgPresets = remember {
        listOf(
            AndroidColor.BLACK,
            AndroidColor.parseColor("#0B1218"),
            AndroidColor.parseColor("#0F2027"),
            AndroidColor.parseColor("#2C5364"),
            AndroidColor.parseColor("#1A1A2E"),
            AndroidColor.parseColor("#0D47A1"),
            AndroidColor.parseColor("#1B5E20"),
            AndroidColor.parseColor("#311B92")
        )
    }

    val fontPresets = remember {
        listOf(
            AndroidColor.WHITE,
            AndroidColor.parseColor("#E6EDF7"),
            AndroidColor.parseColor("#4CE0B3"),
            AndroidColor.parseColor("#8CC5E3"),
            AndroidColor.parseColor("#8AB4F8"),
            AndroidColor.parseColor("#FFD54F"),
            AndroidColor.parseColor("#FF8A65"),
            AndroidColor.parseColor("#1C2024")
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isImeEnabled = checkKieboardEnabled(context)
                isImeSelected = checkKieboardSelected(context)
                backgroundMode = prefs.backgroundMode
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        backgroundMode = prefs.backgroundMode
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val cropIntent = Intent(context, ImageCropActivity::class.java).apply {
                putExtra(ImageCropActivity.EXTRA_SOURCE_TYPE, KieboardPrefs.BG_CUSTOM)
                putExtra(ImageCropActivity.EXTRA_IMAGE_URI, uri.toString())
            }
            cropLauncher.launch(cropIntent)
        }
    }

    val wallpaperPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(context, ImageCropActivity::class.java).apply {
                putExtra(ImageCropActivity.EXTRA_SOURCE_TYPE, KieboardPrefs.BG_WALLPAPER)
            }
            cropLauncher.launch(intent)
        } else {
            Toast.makeText(
                context,
                "Storage permission is required to read system wallpaper",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun launchWallpaperCropWithPermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(context, ImageCropActivity::class.java).apply {
                putExtra(ImageCropActivity.EXTRA_SOURCE_TYPE, KieboardPrefs.BG_WALLPAPER)
            }
            cropLauncher.launch(intent)
        } else {
            wallpaperPermissionLauncher.launch(permission)
        }
    }

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            topBar = {
                NextSearchTopBar(
                    title = "Kieboard",
                    subtitle = "Custom PC-Style IME & Theme",
                    pillBorder = cardBorder,
                    onBack = onBack
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            )
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // --- CARD 1: KEYBOARD ACTIVATION ---
                KieboardSectionCard(
                    title = "Keyboard Activation",
                    icon = Icons.Filled.Keyboard,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    val statusText = when {
                        isImeEnabled && isImeSelected -> "Active & selected as default keyboard"
                        isImeEnabled -> "Enabled in system settings (not yet selected)"
                        else -> "Not enabled in system settings"
                    }
                    val statusColor = when {
                        isImeEnabled && isImeSelected -> ThreAccentMint
                        isImeEnabled -> ThreAccentBlue
                        else -> MaterialTheme.colorScheme.error
                    }

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                            },
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text(
                                text = "Enable IME",
                                color = primaryTint,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showInputMethodPicker()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text(
                                text = "Select IME",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = testInputText,
                        onValueChange = { testInputText = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Test typing with Kieboard here...",
                                color = secondaryTint
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = primaryTint,
                            unfocusedTextColor = primaryTint,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // --- CARD 2: KEY BORDER & KEYCAP OPACITY ---
                KieboardSectionCard(
                    title = "Key Border & Keycap Opacity",
                    icon = Icons.Filled.BorderStyle,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    val borderOptions = listOf(
                        KieboardPrefs.BORDER_DISABLE to "Disable",
                        KieboardPrefs.BORDER_KIEBOARD to "Kieboard Border",
                        KieboardPrefs.BORDER_ENJOY to "Enjoy Border"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        borderOptions.forEach { (modeKey, label) ->
                            val selected = keyBorderMode == modeKey
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    keyBorderMode = modeKey
                                    prefs.keyBorderMode = modeKey
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = primaryTint
                                )
                            )
                        }
                    }

                    val modeDescription = when (keyBorderMode) {
                        KieboardPrefs.BORDER_ENJOY ->
                            "EnjoyTheme card style (fill uses surfaceContainer + dynamic border)."
                        KieboardPrefs.BORDER_KIEBOARD ->
                            "Classic AOSP keycap style with distinct character and function key blocks."
                        else ->
                            "Clean borderless keycaps showing only character labels and highlights."
                    }

                    Text(
                        text = modeDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTint
                    )

                    KieboardSliderRow(
                        label = "Keycap Fill Opacity",
                        valueText = "${(enjoyKeyOpacity * 100).roundToInt()}%",
                        value = enjoyKeyOpacity,
                        valueRange = 0f..1f,
                        onValueChange = {
                            enjoyKeyOpacity = it
                            prefs.enjoyKeyOpacity = it
                        },
                        primaryTint = primaryTint,
                        secondaryTint = secondaryTint
                    )
                }

                // --- CARD 3: KEYBOARD BACKGROUND & COLOR PICKER ---
                KieboardSectionCard(
                    title = "Keyboard Background",
                    icon = Icons.Filled.Wallpaper,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    val bgOptions = listOf(
                        KieboardPrefs.BG_DEFAULT to "Default",
                        KieboardPrefs.BG_WALLPAPER to "Wallpaper",
                        KieboardPrefs.BG_CUSTOM to "Custom",
                        KieboardPrefs.BG_FE to "FE"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bgOptions.forEach { (modeKey, label) ->
                            val selected = backgroundMode == modeKey
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    when (modeKey) {
                                        KieboardPrefs.BG_DEFAULT -> {
                                            prefs.backgroundMode = KieboardPrefs.BG_DEFAULT
                                            val bgFile = prefs.getBackgroundImageFile()
                                            if (bgFile.exists()) bgFile.delete()
                                            backgroundMode = KieboardPrefs.BG_DEFAULT
                                        }
                                        KieboardPrefs.BG_WALLPAPER -> {
                                            launchWallpaperCropWithPermission()
                                        }
                                        KieboardPrefs.BG_CUSTOM -> {
                                            galleryLauncher.launch("image/*")
                                        }
                                        KieboardPrefs.BG_FE -> {
                                            val resId = context.resources.getIdentifier(
                                                "n_manager",
                                                "drawable",
                                                context.packageName
                                            )
                                            if (resId != 0) {
                                                val feUri = Uri.parse(
                                                    "android.resource://${context.packageName}/$resId"
                                                )
                                                val cropIntent = Intent(context, ImageCropActivity::class.java).apply {
                                                    putExtra(ImageCropActivity.EXTRA_SOURCE_TYPE, KieboardPrefs.BG_FE)
                                                    putExtra(ImageCropActivity.EXTRA_IMAGE_URI, feUri.toString())
                                                }
                                                cropLauncher.launch(cropIntent)
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "Drawable n_manager not found",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    labelColor = primaryTint
                                )
                            )
                        }
                    }

                    if (backgroundMode == KieboardPrefs.BG_DEFAULT) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable Gradient Background (2 Colors)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryTint
                                )
                                Text(
                                    text = if (isBgGradient && customBgColor1 != 0 && customBgColor2 != 0) {
                                        "${formatEnjoyHexColor(customBgColor1)} -> ${formatEnjoyHexColor(customBgColor2)}"
                                    } else {
                                        "Blend top and bottom colors smoothly"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryTint
                                )
                            }
                            Switch(
                                checked = isBgGradient,
                                onCheckedChange = { checked ->
                                    isBgGradient = checked
                                    prefs.isBgGradientEnabled = checked
                                    if (checked) {
                                        if (customBgColor1 == 0) {
                                            customBgColor1 = AndroidColor.parseColor("#0F2027")
                                            prefs.customBgColor1 = customBgColor1
                                        }
                                        if (customBgColor2 == 0) {
                                            customBgColor2 = AndroidColor.parseColor("#2C5364")
                                            prefs.customBgColor2 = customBgColor2
                                        }
                                    } else {
                                        activeBgColorSlot = 0
                                    }
                                }
                            )
                        }

                        if (isBgGradient) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = activeBgColorSlot == 0,
                                    onClick = { activeBgColorSlot = 0 },
                                    label = { Text("Color 1 (Top)") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = activeBgColorSlot == 1,
                                    onClick = { activeBgColorSlot = 1 },
                                    label = { Text("Color 2 (Bottom)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val isSlot2 = isBgGradient && activeBgColorSlot == 1
                        val slotColor = if (isSlot2) customBgColor2 else customBgColor1
                        val fallbackColor = if (isSlot2) {
                            AndroidColor.parseColor("#2C5364")
                        } else {
                            MaterialTheme.colorScheme.background.toArgb()
                        }

                        EnjoyColorPickerField(
                            title = when {
                                isSlot2 -> "Background Color 2 (Bottom)"
                                isBgGradient -> "Background Color 1 (Top)"
                                else -> "Solid Background Color"
                            },
                            currentColor = slotColor,
                            fallbackPreviewColor = fallbackColor,
                            isDefaultMode = customBgColor1 == 0,
                            defaultModeLabel = "System / EnjoyTheme Default",
                            presets = bgPresets,
                            primaryTint = primaryTint,
                            secondaryTint = secondaryTint,
                            onColorChanged = { picked ->
                                if (isSlot2) {
                                    customBgColor2 = picked
                                    prefs.customBgColor2 = picked
                                    if (customBgColor1 == 0) {
                                        customBgColor1 = AndroidColor.parseColor("#0F2027")
                                        prefs.customBgColor1 = customBgColor1
                                    }
                                } else {
                                    customBgColor1 = picked
                                    prefs.customBgColor1 = picked
                                }
                            },
                            onResetToDefault = {
                                customBgColor1 = 0
                                customBgColor2 = 0
                                isBgGradient = false
                                activeBgColorSlot = 0
                                prefs.customBgColor1 = 0
                                prefs.customBgColor2 = 0
                                prefs.isBgGradientEnabled = false
                            }
                        )
                    } else {
                        Text(
                            text = "Switch to 'Default / Color' to customize solid or 2-color gradient background.",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryTint
                        )
                    }
                }

                // --- CARD 4: FONT COLOR (HSV & HEX PICKER) ---
                KieboardSectionCard(
                    title = "Font Color (HSV & Hex)",
                    icon = Icons.Filled.FormatColorText,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    EnjoyColorPickerField(
                        title = "Keycap Font Color",
                        currentColor = customFontColor,
                        fallbackPreviewColor = primaryTint.toArgb(),
                        isDefaultMode = customFontColor == 0,
                        defaultModeLabel = "Theme Default",
                        presets = fontPresets,
                        primaryTint = primaryTint,
                        secondaryTint = secondaryTint,
                        onColorChanged = { picked ->
                            customFontColor = picked
                            prefs.customFontColor = picked
                        },
                        onResetToDefault = {
                            customFontColor = 0
                            prefs.customFontColor = 0
                        }
                    )
                }

                // --- CARD 5: DIMENSIONS, RADIUS & BOTTOM OFFSET ---
                KieboardSectionCard(
                    title = "Dimensions & Radius",
                    icon = Icons.Filled.AspectRatio,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    KieboardSliderRow(
                        label = "Top Corner Radius",
                        valueText = if (topCornerRadius == 0) "0 dp" else "$topCornerRadius dp",
                        value = topCornerRadius.toFloat(),
                        valueRange = 0f..36f,
                        onValueChange = {
                            val rounded = it.roundToInt().coerceIn(0, 36)
                            topCornerRadius = rounded
                            prefs.topCornerRadius = rounded
                        },
                        primaryTint = primaryTint,
                        secondaryTint = secondaryTint
                    )

                    KieboardSliderRow(
                        label = "Key Border Radius",
                        valueText = "$keyBorderRadius dp",
                        value = keyBorderRadius.toFloat(),
                        valueRange = 0f..24f,
                        onValueChange = {
                            val rounded = it.roundToInt().coerceIn(0, 24)
                            keyBorderRadius = rounded
                            prefs.keyBorderRadius = rounded
                        },
                        primaryTint = primaryTint,
                        secondaryTint = secondaryTint
                    )

                    KieboardSliderRow(
                        label = "Height Scale",
                        valueText = "$heightScale%",
                        value = heightScale.toFloat(),
                        valueRange = 70f..130f,
                        onValueChange = {
                            val rounded = it.roundToInt().coerceIn(70, 130)
                            heightScale = rounded
                            prefs.heightScale = rounded
                        },
                        primaryTint = primaryTint,
                        secondaryTint = secondaryTint
                    )

                    KieboardSliderRow(
                        label = "Bottom Offset (Navbar Spacing)",
                        valueText = if (bottomOffsetDp == 0) "0 dp" else "$bottomOffsetDp dp",
                        value = bottomOffsetDp.toFloat(),
                        valueRange = 0f..48f,
                        onValueChange = {
                            val rounded = it.roundToInt().coerceIn(0, 48)
                            bottomOffsetDp = rounded
                            prefs.bottomOffsetDp = rounded
                        },
                        primaryTint = primaryTint,
                        secondaryTint = secondaryTint
                    )
                }

                // --- CARD 6: LAYOUT & KEY FEATURES ---
                KieboardSectionCard(
                    title = "Layout & Key Features",
                    icon = Icons.Filled.Tune,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    KieboardSwitchRow(
                        title = "Extra Keys Row (Ctrl, Alt, Shift, Arrows)",
                        checked = extraKeysEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = {
                            extraKeysEnabled = it
                            prefs.isExtraKeysEnabled = it
                        }
                    )

                    KieboardSwitchRow(
                        title = "Number Row",
                        checked = numberRowEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = {
                            numberRowEnabled = it
                            prefs.isNumberRowEnabled = it
                        }
                    )

                    KieboardSwitchRow(
                        title = "Override Number Row (Custom Symbols)",
                        checked = overrideNumRowEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = { checked ->
                            overrideNumRowEnabled = checked
                            prefs.isOverrideNumberRowEnabled = checked
                            if (checked && !numberRowEnabled) {
                                numberRowEnabled = true
                                prefs.isNumberRowEnabled = true
                            }
                        }
                    )

                    if (overrideNumRowEnabled) {
                        OutlinedTextField(
                            value = customNumRowText,
                            onValueChange = { raw ->
                                customNumRowText = raw
                                val normalized = raw.split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .take(10)
                                if (normalized.isNotEmpty()) {
                                    prefs.customNumberRowItems = normalized.joinToString(", ")
                                }
                            },
                            singleLine = true,
                            label = { Text("Custom Number Row (max 10 comma-separated)") },
                            placeholder = { Text(KieboardPrefs.DEFAULT_CUSTOM_NUM_ITEMS) },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = primaryTint,
                                unfocusedTextColor = primaryTint,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    KieboardSwitchRow(
                        title = "Long-press Hints on Keycaps",
                        checked = showHintsEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = {
                            showHintsEnabled = it
                            prefs.isShowHintsEnabled = it
                        }
                    )

                    KieboardSwitchRow(
                        title = "Spacebar Trackpad (Cursor Swipe)",
                        checked = spaceTrackpadEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = {
                            spaceTrackpadEnabled = it
                            prefs.isSpaceTrackpadEnabled = it
                        }
                    )

                    KieboardSwitchRow(
                        title = "Show Text on Spacebar",
                        checked = spaceTextEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = {
                            spaceTextEnabled = it
                            prefs.isSpaceTextEnabled = it
                        }
                    )

                    if (spaceTextEnabled) {
                        OutlinedTextField(
                            value = spaceCustomText,
                            onValueChange = { value ->
                                spaceCustomText = value
                                prefs.spaceText = value
                            },
                            singleLine = true,
                            label = { Text("Spacebar Custom Text") },
                            placeholder = { Text(KieboardPrefs.DEFAULT_SPACE_TEXT) },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = primaryTint,
                                unfocusedTextColor = primaryTint,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // --- CARD 7: TAP FEEDBACK ---
                KieboardSectionCard(
                    title = "Tap Feedback",
                    icon = Icons.Filled.Vibration,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    KieboardSwitchRow(
                        title = "Vibrate on Keypress",
                        checked = vibrateEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = {
                            vibrateEnabled = it
                            prefs.isVibrateEnabled = it
                        }
                    )

                    KieboardSwitchRow(
                        title = "Key Preview Popup",
                        checked = popupEnabled,
                        primaryTint = primaryTint,
                        onCheckedChange = {
                            popupEnabled = it
                            prefs.isPopupEnabled = it
                        }
                    )
                }

                // --- CARD 8: ABOUT KIEBOARD ---
                KieboardSectionCard(
                    title = "About Kieboard",
                    icon = Icons.Filled.Info,
                    iconTint = ThreAccentMint,
                    border = cardBorder,
                    titleColor = primaryTint
                ) {
                    Text(
                        text = "Kieboard v3.0 is a lightweight PC-style custom keyboard featuring multi-modifier combinations (Ctrl, Alt, 2-state Shift), spacebar cursor trackpad, and full EnjoyTheme integration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTint
                    )

                    Text(
                        text = "Tip: Press & hold the comma (,) key on the keyboard anytime to open these settings directly.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = ThreAccentBlue
                    )
                }

                // --- FOOTER ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Crafting with Control",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic,
                        color = primaryTint.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun KieboardSectionCard(
    title: String,
    icon: ImageVector,
    border: BorderStroke?,
    titleColor: Color,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = border,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
            }
            content()
        }
    }
}

@Composable
private fun KieboardSwitchRow(
    title: String,
    checked: Boolean,
    primaryTint: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = primaryTint,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun KieboardSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    primaryTint: Color,
    secondaryTint: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = primaryTint
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = secondaryTint
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

private fun checkKieboardEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    val targetComponent = ComponentName(context, KieboardService::class.java)
    return imm.enabledInputMethodList.any { info ->
        info.component == targetComponent || info.packageName == context.packageName
    }
}

private fun checkKieboardSelected(context: Context): Boolean {
    val currentIme = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    ) ?: return false
    val expectedShort = ComponentName(context, KieboardService::class.java).flattenToShortString()
    val expectedFull = ComponentName(context, KieboardService::class.java).flattenToString()
    return currentIme == expectedShort || currentIme == expectedFull
}
