/*
 * Kieboard - Jetpack Compose Settings Screen
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KieboardScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(context) { KieboardPrefs(context) }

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

    // Status aktivasi IME di sistem Android
    var isImeEnabled by remember { mutableStateOf(checkKieboardEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(checkKieboardSelected(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isImeEnabled = checkKieboardEnabled(context)
                isImeSelected = checkKieboardSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // State Key Border & Opasitas
    var keyBorderMode by remember { mutableStateOf(prefs.keyBorderMode) }
    var enjoyKeyOpacity by remember { mutableFloatStateOf(prefs.enjoyKeyOpacity) }

    // State Background & Warna
    var bgMode by remember { mutableStateOf(prefs.backgroundMode) }
    var customBgColor1 by remember { mutableIntStateOf(prefs.customBgColor1) }
    var customBgColor2 by remember { mutableIntStateOf(prefs.customBgColor2) }
    var bgColor1Hex by remember {
        mutableStateOf(if (prefs.customBgColor1 != 0) formatColorHex(prefs.customBgColor1) else "")
    }
    var bgColor2Hex by remember {
        mutableStateOf(if (prefs.customBgColor2 != 0) formatColorHex(prefs.customBgColor2) else "")
    }
    var isBgGradientEnabled by remember { mutableStateOf(prefs.isBgGradientEnabled) }

    // State Font Color (0 = Default tema sistem)
    var customFontColor by remember { mutableIntStateOf(prefs.customFontColor) }
    var fontColorHex by remember {
        mutableStateOf(if (prefs.customFontColor != 0) formatColorHex(prefs.customFontColor) else "")
    }
    val initialFontBase = if (prefs.customFontColor != 0) prefs.customFontColor else AndroidColor.WHITE
    var fontHue by remember { mutableFloatStateOf(extractHue(initialFontBase)) }
    var fontSaturation by remember { mutableFloatStateOf(extractSaturation(initialFontBase)) }
    var fontValue by remember { mutableFloatStateOf(extractValue(initialFontBase)) }

    // State Dimensi & Radius
    var topCornerRadius by remember { mutableIntStateOf(prefs.topCornerRadius) }
    var keyBorderRadius by remember { mutableIntStateOf(prefs.keyBorderRadius) }
    var heightScale by remember { mutableIntStateOf(prefs.heightScale) }

    // State Tata Letak & Fitur Tombol
    var showNumberRow by remember { mutableStateOf(prefs.isNumberRowEnabled) }
    var overrideNumberRow by remember { mutableStateOf(prefs.isOverrideNumberRowEnabled) }
    var customNumberRowItems by remember { mutableStateOf(prefs.customNumberRowItems) }
    var showExtraKeysRow by remember { mutableStateOf(prefs.isExtraKeysEnabled) }
    var showHints by remember { mutableStateOf(prefs.isShowHintsEnabled) }
    var enableSpaceTrackpad by remember { mutableStateOf(prefs.isSpaceTrackpadEnabled) }
    var enableSpaceText by remember { mutableStateOf(prefs.isSpaceTextEnabled) }
    var spaceText by remember { mutableStateOf(prefs.spaceText) }

    // State Umpan Balik
    var vibrateEnabled by remember { mutableStateOf(prefs.isVibrateEnabled) }
    var popupEnabled by remember { mutableStateOf(prefs.isPopupEnabled) }

    // Kolom Uji Coba Ketik Langsung
    var testInputText by remember { mutableStateOf("") }

    // Launcher Cropper & Modern Photo Picker (API 26–35)
    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            bgMode = KieboardPrefs.BG_CUSTOM
            prefs.backgroundMode = KieboardPrefs.BG_CUSTOM
            Toast.makeText(context, "Wallpaper keyboard diterapkan", Toast.LENGTH_SHORT).show()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val cropIntent = ImageCropActivity.createIntent(context, uri)
            cropLauncher.launch(cropIntent)
        }
    }

    val bottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    NextBackgroundBox { bgConfig ->
        Scaffold(
            containerColor = if (bgConfig.hasCustomBg) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            topBar = {
                NextSimpleTopBar(
                    title = "Kieboard",
                    subtitle = "Custom PC-Style IME & Theme",
                    pillBorder = cardBorder,
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Aktivasi & Pemilihan Input Method
                item {
                    KieboardSectionCard(
                        title = "Aktivasi Keyboard",
                        icon = Icons.Filled.Keyboard,
                        iconTint = ThreAccentBlue,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        val statusText = when {
                            isImeEnabled && isImeSelected -> "Aktif & terpilih sebagai keyboard utama"
                            isImeEnabled -> "Sudah diaktifkan, silakan pilih Kieboard"
                            else -> "Belum diaktifkan di Pengaturan Sistem"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isImeSelected) ThreAccentMint else subTint
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("1. Enable IME", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                    imm?.showInputMethodPicker()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("2. Pilih IME", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = testInputText,
                            onValueChange = { testInputText = it },
                            label = { Text("Uji ketik Kieboard di sini...") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 2. Mode Key Border (Disable / Kieboard Border / Enjoy Border + Opacity)
                item {
                    KieboardSectionCard(
                        title = "Key Border & Opasitas Keycap",
                        icon = Icons.Filled.BorderStyle,
                        iconTint = ThreAccentMint,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = keyBorderMode == KieboardPrefs.BORDER_DISABLE,
                                onClick = {
                                    keyBorderMode = KieboardPrefs.BORDER_DISABLE
                                    prefs.keyBorderMode = keyBorderMode
                                },
                                label = { Text("Disable") }
                            )
                            FilterChip(
                                selected = keyBorderMode == KieboardPrefs.BORDER_KIEBOARD,
                                onClick = {
                                    keyBorderMode = KieboardPrefs.BORDER_KIEBOARD
                                    prefs.keyBorderMode = keyBorderMode
                                },
                                label = { Text("Kieboard Border") }
                            )
                            FilterChip(
                                selected = keyBorderMode == KieboardPrefs.BORDER_ENJOY,
                                onClick = {
                                    keyBorderMode = KieboardPrefs.BORDER_ENJOY
                                    prefs.keyBorderMode = keyBorderMode
                                },
                                label = { Text("Enjoy Border") }
                            )
                        }

                        val borderDesc = when (keyBorderMode) {
                            KieboardPrefs.BORDER_DISABLE ->
                                "Keycap polos tanpa latar kotak maupun garis tepi (hanya highlight saat ditekan)."
                            KieboardPrefs.BORDER_ENJOY ->
                                "Gaya kartu EnjoyTheme (isi memakai surfaceContainer + garis tepi dinamis)."
                            else ->
                                "Gaya bawaan Kieboard (kotak solid atau outline tipis saat memakai background gambar)."
                        }
                        Text(
                            text = borderDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = subTint
                        )

                        Spacer(Modifier.height(4.dp))
                        KieboardSliderItem(
                            label = "Opasitas Isi Keycap",
                            valueText = "${(enjoyKeyOpacity * 100).roundToInt()}%",
                            value = enjoyKeyOpacity,
                            valueRange = 0f..1f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                enjoyKeyOpacity = it
                                prefs.enjoyKeyOpacity = it
                            }
                        )
                    }
                }

                // 3. Background Keyboard (Default / Wallpaper / Custom Crop + Solid/Gradient)
                item {
                    KieboardSectionCard(
                        title = "Background Keyboard",
                        icon = Icons.Filled.Wallpaper,
                        iconTint = ThreAccentOrange,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_DEFAULT,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_DEFAULT
                                    prefs.backgroundMode = bgMode
                                },
                                label = { Text("Default / Warna") }
                            )
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_WALLPAPER,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_WALLPAPER
                                    prefs.backgroundMode = bgMode
                                },
                                label = { Text("Wallpaper Sistem") }
                            )
                            FilterChip(
                                selected = bgMode == KieboardPrefs.BG_CUSTOM,
                                onClick = {
                                    bgMode = KieboardPrefs.BG_CUSTOM
                                    prefs.backgroundMode = bgMode
                                },
                                label = { Text("Custom Crop") }
                            )
                        }

                        if (bgMode == KieboardPrefs.BG_CUSTOM) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Crop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Pilih Gambar & Crop Rasio Keyboard")
                            }
                        }

                        if (bgMode == KieboardPrefs.BG_DEFAULT) {
                            Spacer(Modifier.height(4.dp))
                            KieboardSwitchRow(
                                title = "Aktifkan Background Gradient (2 Warna)",
                                checked = isBgGradientEnabled,
                                contentTint = contentTint,
                                onCheckedChange = {
                                    isBgGradientEnabled = it
                                    prefs.isBgGradientEnabled = it
                                }
                            )

                            HexColorInputRow(
                                label = if (isBgGradientEnabled) "Warna Atas (Hex, kosong = Default)" else "Warna Latar Solid (Hex, kosong = Default)",
                                hexValue = bgColor1Hex,
                                previewColorInt = customBgColor1,
                                onHexChange = { raw ->
                                    bgColor1Hex = raw
                                    if (raw.isBlank()) {
                                        customBgColor1 = 0
                                        prefs.customBgColor1 = 0
                                    } else {
                                        parseHexColorOrNull(raw)?.let { parsed ->
                                            customBgColor1 = parsed
                                            prefs.customBgColor1 = parsed
                                        }
                                    }
                                },
                                onReset = {
                                    bgColor1Hex = ""
                                    customBgColor1 = 0
                                    prefs.customBgColor1 = 0
                                }
                            )

                            if (isBgGradientEnabled) {
                                Spacer(Modifier.height(6.dp))
                                HexColorInputRow(
                                    label = "Warna Bawah Gradient (Hex)",
                                    hexValue = bgColor2Hex,
                                    previewColorInt = customBgColor2,
                                    onHexChange = { raw ->
                                        bgColor2Hex = raw
                                        if (raw.isBlank()) {
                                            customBgColor2 = 0
                                            prefs.customBgColor2 = 0
                                        } else {
                                            parseHexColorOrNull(raw)?.let { parsed ->
                                                customBgColor2 = parsed
                                                prefs.customBgColor2 = parsed
                                            }
                                        }
                                    },
                                    onReset = {
                                        bgColor2Hex = ""
                                        customBgColor2 = 0
                                        prefs.customBgColor2 = 0
                                    }
                                )
                            }
                        }
                    }
                }

                // 4. Warna Font (HSV & Hex, 0 = Default Tema Sistem)
                item {
                    KieboardSectionCard(
                        title = "Warna Font (HSV & Hex)",
                        icon = Icons.Filled.ColorLens,
                        iconTint = ThreAccentBlue,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        Text(
                            text = if (customFontColor == 0) {
                                "Mode saat ini: Default (mengikuti tema terang/gelap sistem)"
                            } else {
                                "Mode saat ini: Kustom (${formatColorHex(customFontColor)})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = subTint
                        )

                        HexColorInputRow(
                            label = "Font Color Hex (kosong = Default)",
                            hexValue = fontColorHex,
                            previewColorInt = customFontColor,
                            onHexChange = { raw ->
                                fontColorHex = raw
                                if (raw.isBlank()) {
                                    customFontColor = 0
                                    prefs.customFontColor = 0
                                } else {
                                    parseHexColorOrNull(raw)?.let { parsed ->
                                        customFontColor = parsed
                                        prefs.customFontColor = parsed
                                        fontHue = extractHue(parsed)
                                        fontSaturation = extractSaturation(parsed)
                                        fontValue = extractValue(parsed)
                                    }
                                }
                            },
                            onReset = {
                                fontColorHex = ""
                                customFontColor = 0
                                prefs.customFontColor = 0
                            }
                        )

                        Spacer(Modifier.height(4.dp))
                        KieboardSliderItem(
                            label = "Hue (H)",
                            valueText = "${fontHue.roundToInt()}°",
                            value = fontHue,
                            valueRange = 0f..360f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = { h ->
                                fontHue = h
                                val colorInt = hsvToColorInt(fontHue, fontSaturation, fontValue)
                                customFontColor = colorInt
                                fontColorHex = formatColorHex(colorInt)
                                prefs.customFontColor = colorInt
                            }
                        )
                        KieboardSliderItem(
                            label = "Saturation (S)",
                            valueText = "${(fontSaturation * 100).roundToInt()}%",
                            value = fontSaturation,
                            valueRange = 0f..1f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = { s ->
                                fontSaturation = s
                                val colorInt = hsvToColorInt(fontHue, fontSaturation, fontValue)
                                customFontColor = colorInt
                                fontColorHex = formatColorHex(colorInt)
                                prefs.customFontColor = colorInt
                            }
                        )
                        KieboardSliderItem(
                            label = "Brightness / Value (V)",
                            valueText = "${(fontValue * 100).roundToInt()}%",
                            value = fontValue,
                            valueRange = 0f..1f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = { v ->
                                fontValue = v
                                val colorInt = hsvToColorInt(fontHue, fontSaturation, fontValue)
                                customFontColor = colorInt
                                fontColorHex = formatColorHex(colorInt)
                                prefs.customFontColor = colorInt
                            }
                        )
                    }
                }

                // 5. Dimensi & Radius Sudut
                item {
                    KieboardSectionCard(
                        title = "Dimensi & Radius",
                        icon = Icons.Filled.AspectRatio,
                        iconTint = ThreAccentMint,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        KieboardSliderItem(
                            label = "Top Corner Radius",
                            valueText = "$topCornerRadius dp",
                            value = topCornerRadius.toFloat(),
                            valueRange = 0f..36f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                val v = it.roundToInt().coerceIn(0, 36)
                                topCornerRadius = v
                                prefs.topCornerRadius = v
                            }
                        )
                        KieboardSliderItem(
                            label = "Key Border Radius",
                            valueText = "$keyBorderRadius dp",
                            value = keyBorderRadius.toFloat(),
                            valueRange = 0f..24f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                val v = it.roundToInt().coerceIn(0, 24)
                                keyBorderRadius = v
                                prefs.keyBorderRadius = v
                            }
                        )
                        KieboardSliderItem(
                            label = "Height Scale",
                            valueText = "$heightScale%",
                            value = heightScale.toFloat(),
                            valueRange = 70f..130f,
                            contentTint = contentTint,
                            subTint = subTint,
                            onValueChange = {
                                val v = it.roundToInt().coerceIn(70, 130)
                                heightScale = v
                                prefs.heightScale = v
                            }
                        )
                    }
                }

                // 6. Baris Tombol, Trackpad & Kustomisasi
                item {
                    KieboardSectionCard(
                        title = "Tata Letak & Fitur Tombol",
                        icon = Icons.Filled.Tune,
                        iconTint = ThreAccentOrange,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        KieboardSwitchRow(
                            title = "Extra Keys Row (Ctrl, Alt, Shift, Panah)",
                            checked = showExtraKeysRow,
                            contentTint = contentTint,
                            onCheckedChange = {
                                showExtraKeysRow = it
                                prefs.isExtraKeysEnabled = it
                            }
                        )
                        KieboardSwitchRow(
                            title = "Number Row (Baris Angka)",
                            checked = showNumberRow,
                            contentTint = contentTint,
                            onCheckedChange = {
                                showNumberRow = it
                                prefs.isNumberRowEnabled = it
                            }
                        )
                        if (showNumberRow) {
                            KieboardSwitchRow(
                                title = "Override Number Row dengan Simbol Kustom",
                                checked = overrideNumberRow,
                                contentTint = contentTint,
                                onCheckedChange = {
                                    overrideNumberRow = it
                                    prefs.isOverrideNumberRowEnabled = it
                                }
                            )
                            if (overrideNumberRow) {
                                OutlinedTextField(
                                    value = customNumberRowItems,
                                    onValueChange = {
                                        customNumberRowItems = it
                                        prefs.customNumberRowItems = it
                                    },
                                    label = { Text("Custom Number Row Items (pisahkan koma)") },
                                    placeholder = { Text(KieboardPrefs.DEFAULT_CUSTOM_NUM_ITEMS) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        KieboardSwitchRow(
                            title = "Long-press Hints pada Keycap",
                            checked = showHints,
                            contentTint = contentTint,
                            onCheckedChange = {
                                showHints = it
                                prefs.isShowHintsEnabled = it
                            }
                        )
                        KieboardSwitchRow(
                            title = "Spacebar Trackpad (Geser Kursor)",
                            checked = enableSpaceTrackpad,
                            contentTint = contentTint,
                            onCheckedChange = {
                                enableSpaceTrackpad = it
                                prefs.isSpaceTrackpadEnabled = it
                            }
                        )
                        KieboardSwitchRow(
                            title = "Tampilkan Teks pada Tombol Spasi",
                            checked = enableSpaceText,
                            contentTint = contentTint,
                            onCheckedChange = {
                                enableSpaceText = it
                                prefs.isSpaceTextEnabled = it
                            }
                        )
                        if (enableSpaceText) {
                            OutlinedTextField(
                                value = spaceText,
                                onValueChange = {
                                    spaceText = it
                                    prefs.spaceText = it
                                },
                                label = { Text("Spacebar Custom Text") },
                                placeholder = { Text(KieboardPrefs.DEFAULT_SPACE_TEXT) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 7. Umpan Balik (Vibrate & Popup)
                item {
                    KieboardSectionCard(
                        title = "Umpan Balik Ketukan",
                        icon = Icons.Filled.Vibration,
                        iconTint = ThreAccentBlue,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        KieboardSwitchRow(
                            title = "Getar saat mengetik (Vibrate)",
                            checked = vibrateEnabled,
                            contentTint = contentTint,
                            onCheckedChange = {
                                vibrateEnabled = it
                                prefs.isVibrateEnabled = it
                            }
                        )
                        KieboardSwitchRow(
                            title = "Popup pratinjau karakter",
                            checked = popupEnabled,
                            contentTint = contentTint,
                            onCheckedChange = {
                                popupEnabled = it
                                prefs.isPopupEnabled = it
                            }
                        )
                    }
                }

                // 8. Tentang Kieboard
                item {
                    KieboardSectionCard(
                        title = "About Kieboard",
                        icon = Icons.Filled.Info,
                        iconTint = ThreAccentMint,
                        cardBorder = cardBorder,
                        contentTint = contentTint
                    ) {
                        Text(
                            text = "Kieboard (id.thre.kieboard) adalah keyboard kustom bergaya PC dengan kombinasi multi-modifier (Ctrl, Alt, Shift 2-state), trackpad spasi, serta integrasi penuh dengan EnjoyTheme.",
                            style = MaterialTheme.typography.bodySmall,
                            color = subTint
                        )
                        Text(
                            text = "Tips: Tekan & tahan tombol koma (,) pada keyboard kapan saja untuk membuka pengaturan ini secara langsung.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ThreAccentBlue
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Komponen UI Pendukung
// =============================================================================

@Composable
private fun KieboardSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    cardBorder: BorderStroke?,
    contentTint: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    NextCard(
        cornerRadius = 20.dp,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            content()
        }
    }
}

@Composable
private fun KieboardSwitchRow(
    title: String,
    checked: Boolean,
    contentTint: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = contentTint,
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
private fun KieboardSliderItem(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    contentTint: Color,
    subTint: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = contentTint)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = subTint
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun HexColorInputRow(
    label: String,
    hexValue: String,
    previewColorInt: Int,
    onHexChange: (String) -> Unit,
    onReset: () -> Unit
) {
    val previewColor = remember(hexValue, previewColorInt) {
        parseHexColorOrNull(hexValue)?.let { Color(it) }
            ?: if (previewColorInt != 0) Color(previewColorInt) else Color.Transparent
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(previewColor)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
        OutlinedTextField(
            value = hexValue,
            onValueChange = onHexChange,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("#FFFFFF") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        if (previewColorInt != 0 || hexValue.isNotEmpty()) {
            TextButton(onClick = onReset) {
                Text("Reset")
            }
        }
    }
}

// =============================================================================
// Helper IME & Konversi Warna HSV / Hex
// =============================================================================

private fun checkKieboardEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    val expectedComponent = ComponentName(context, KieboardService::class.java)
    return imm.enabledInputMethodList.any { it.component == expectedComponent }
}

private fun checkKieboardSelected(context: Context): Boolean {
    val expectedId = ComponentName(context, KieboardService::class.java).flattenToShortString()
    val currentId = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    )
    return currentId == expectedId
}

private fun formatColorHex(colorInt: Int): String {
    return String.format("#%06X", 0xFFFFFF and colorInt)
}

private fun parseHexColorOrNull(raw: String): Int? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6 && cleaned.length != 8) return null
    return runCatching {
        AndroidColor.parseColor("#$cleaned")
    }.getOrNull()
}

private fun extractHue(colorInt: Int): Float {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorInt, hsv)
    return hsv[0]
}

private fun extractSaturation(colorInt: Int): Float {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorInt, hsv)
    return hsv[1]
}

private fun extractValue(colorInt: Int): Float {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorInt, hsv)
    return hsv[2]
}

private fun hsvToColorInt(h: Float, s: Float, v: Float): Int {
    return AndroidColor.HSVToColor(
        floatArrayOf(
            h.coerceIn(0f, 360f),
            s.coerceIn(0f, 1f),
            v.coerceIn(0f, 1f)
        )
    )
}
